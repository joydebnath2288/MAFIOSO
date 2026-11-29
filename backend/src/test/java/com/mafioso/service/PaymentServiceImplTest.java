package com.mafioso.service;

import com.mafioso.dao.ApplicationDAO;
import com.mafioso.dao.PaymentDAO;
import com.mafioso.dao.StudentProfileDAO;
import com.mafioso.dao.UserDAO;
import com.mafioso.dto.DashboardMetricsResponse;
import com.mafioso.dto.FeeScheduleItemResponse;
import com.mafioso.dto.InitiatePaymentRequest;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentInitiationResponse;
import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.model.AccountStatus;
import com.mafioso.model.Application;
import com.mafioso.model.ApplicationStatus;
import com.mafioso.model.ApplicationStatusHistory;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.ConsultancyFeeType;
import com.mafioso.model.DegreeLevel;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;
import com.mafioso.model.PaymentTransactionEvent;
import com.mafioso.model.PaymentValidationStatus;
import com.mafioso.model.Role;
import com.mafioso.model.StudentProfile;
import com.mafioso.model.User;
import com.mafioso.payment.SslCommerzClient;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Unit tests covering all Milestone 5 SSLCOMMERZ payment scenarios:
 * server-side fee calculation, session initiation, Order Validation API verification,
 * failed/cancelled/pending/invalid transitions, amount & transaction mismatches,
 * idempotent duplicate IPN handling, duplicate initiation prevention, ownership isolation,
 * and verified-only receipt generation.
 */
public class PaymentServiceImplTest {

    private InMemoryUserDao userDao;
    private InMemoryApplicationDao applicationDao;
    private InMemoryPaymentDao paymentDao;
    private InMemoryProfileDao profileDao;
    private StubSslCommerzClient gatewayClient;
    private PaymentServiceImpl paymentService;
    private PaymentReceiptServiceImpl receiptService;

    private User studentA;
    private User studentB;
    private User consultant1;
    private User admin;
    private Application appA;
    private Application appB;

    @Before
    public void setUp() {
        userDao = new InMemoryUserDao();
        applicationDao = new InMemoryApplicationDao(userDao);
        paymentDao = new InMemoryPaymentDao(userDao, applicationDao);
        profileDao = new InMemoryProfileDao();
        gatewayClient = new StubSslCommerzClient();

        Connection dummyConn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getAutoCommit".equals(name)) return Boolean.TRUE;
                    if ("isClosed".equals(name)) return Boolean.FALSE;
                    return null;
                }
        );
        AuthServiceImpl.ConnectionSupplier connSupplier = () -> dummyConn;

        paymentService = new PaymentServiceImpl(
                paymentDao, applicationDao, userDao, profileDao, gatewayClient, connSupplier);
        receiptService = new PaymentReceiptServiceImpl(paymentDao, connSupplier);

        admin = seedUser("Admin User", "admin@mafioso.test", Role.ADMIN);
        studentA = seedUser("Amina Student", "amina@mafioso.test", Role.STUDENT);
        studentB = seedUser("Bilal Student", "bilal@mafioso.test", Role.STUDENT);
        consultant1 = seedUser("Consultant One", "consultant1@mafioso.test", Role.CONSULTANT);

        appA = seedApp(studentA.getId(), "MAF-2026-000001", DegreeLevel.MSc, consultant1.getId());
        appB = seedApp(studentB.getId(), "MAF-2026-000002", DegreeLevel.BSc, null);
    }

    @Test
    public void scenario1_successfulSandboxPaymentVerifiesViaOrderValidationAndIssuesReceipt() throws Exception {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appA.getId());
        req.setFeeType("CONSULTANCY_FEE");

        PaymentInitiationResponse initiated = paymentService.initiateStudentPayment(
                studentA.getId(), req, "http://localhost");
        assertNotNull(initiated.getGatewayPageUrl());
        assertEquals(PaymentStatus.PENDING.name(), initiated.getPayment().getPaymentStatus());
        assertEquals(new BigDecimal("20000.00"), initiated.getPayment().getAmount());
        assertEquals("BDT", initiated.getPayment().getCurrency());
        assertFalse(initiated.getPayment().isReceiptAvailable());

        String txId = initiated.getPayment().getTransactionId();
        gatewayClient.nextValidation = validResult(txId, "VAL-12345", new BigDecimal("20000.00"), "BDT");

        Map<String, String> cbParams = new LinkedHashMap<String, String>();
        cbParams.put("tran_id", txId);
        cbParams.put("val_id", "VAL-12345");
        cbParams.put("status", "VALID");

        PaymentService.GatewayCallbackOutcome outcome =
                paymentService.handleSuccessCallback(cbParams, "http://localhost");
        assertEquals("success", outcome.getOutcome());
        assertTrue(outcome.getRedirectUrl().contains("outcome=success"));

        PaymentDetailResponse detail = paymentService.getStudentPaymentByTransactionId(studentA.getId(), txId);
        assertEquals("SUCCESS", detail.getPayment().getPaymentStatus());
        assertEquals("VALID", detail.getPayment().getValidationStatus());
        assertTrue(detail.getPayment().isReceiptAvailable());
        assertNotNull(detail.getPayment().getReceiptNumber());
        assertEquals("BKASH-BKash", detail.getPayment().getPaymentMethod());

        AuthenticatedUser studentPrincipal = principal(studentA);
        PaymentReceiptResponse receipt =
                receiptService.getAuthorizedReceipt(studentPrincipal, detail.getPayment().getId());
        assertEquals("MAFIOSO", receipt.getBrandName());
        assertEquals(txId, receipt.getTransactionId());
        assertEquals(new BigDecimal("20000.00"), receipt.getAmount());
        assertTrue(receiptService.renderReceiptHtml(receipt).contains(receipt.getReceiptNumber()));
    }

    @Test
    public void scenario2And3_failedAndCancelledPaymentsAllowSubsequentRetry() throws Exception {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appA.getId());
        req.setFeeType("APPLICATION_PROCESSING");

        PaymentInitiationResponse first = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        String tx1 = first.getPayment().getTransactionId();

        Map<String, String> failParams = new LinkedHashMap<String, String>();
        failParams.put("tran_id", tx1);
        failParams.put("error", "Insufficient balance");
        PaymentService.GatewayCallbackOutcome failOutcome =
                paymentService.handleFailCallback(failParams, "http://localhost");
        assertEquals("failed", failOutcome.getOutcome());

        PaymentDetailResponse afterFail = paymentService.getStudentPaymentByTransactionId(studentA.getId(), tx1);
        assertEquals("FAILED", afterFail.getPayment().getPaymentStatus());
        assertFalse(afterFail.getPayment().isReceiptAvailable());

        // Retry allowed after FAILED -> cancel second attempt
        PaymentInitiationResponse second = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        String tx2 = second.getPayment().getTransactionId();
        assertFalse(tx1.equals(tx2));

        Map<String, String> cancelParams = new LinkedHashMap<String, String>();
        cancelParams.put("tran_id", tx2);
        PaymentService.GatewayCallbackOutcome cancelOutcome =
                paymentService.handleCancelCallback(cancelParams, "http://localhost");
        assertEquals("cancelled", cancelOutcome.getOutcome());

        PaymentDetailResponse afterCancel = paymentService.getStudentPaymentByTransactionId(studentA.getId(), tx2);
        assertEquals("CANCELLED", afterCancel.getPayment().getPaymentStatus());
    }

    @Test
    public void scenario4And10_pendingPaymentBlocksReceiptAndBlocksDuplicateInitiation() throws Exception {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appA.getId());
        req.setFeeType("VISA_GUIDANCE");

        PaymentInitiationResponse initiated = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        long paymentId = initiated.getPayment().getId().longValue();

        // Scenario 4: gateway reports PENDING
        gatewayClient.nextValidation = new SslCommerzClient.OrderValidationResult(
                true, "PENDING", initiated.getPayment().getTransactionId(), "VAL-PEND",
                new BigDecimal("12000.00"), null, "BDT", "BDT", null, null, null, null, null, null, "{}"
        );
        PaymentDetailResponse rechecked = paymentService.verifyPendingPayment(principal(studentA), paymentId);
        assertEquals("PENDING", rechecked.getPayment().getPaymentStatus());

        // Scenario 10: Receipt access before verification must fail
        try {
            receiptService.getAuthorizedReceipt(principal(studentA), paymentId);
            fail("Expected ValidationException for unverified payment receipt");
        } catch (ValidationException expected) {
            assertTrue(expected.getMessage().contains("not been verified"));
        }

        // Scenario 11: Repeated payment initiation while PENDING must fail with PaymentConflictException
        try {
            paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
            fail("Expected PaymentConflictException for duplicate pending payment");
        } catch (PaymentConflictException expected) {
            assertTrue(expected.getMessage().contains("already exists"));
        }
    }

    @Test
    public void scenario5And6And12_invalidTransactionIncorrectAmountAndInvalidGatewayResponseNeverMarkSuccess() throws Exception {
        // Unknown transaction ID on IPN
        Map<String, String> unknownIpn = new LinkedHashMap<String, String>();
        unknownIpn.put("tran_id", "MAF-UNKNOWN-999");
        unknownIpn.put("val_id", "VAL-X");
        PaymentService.IpnOutcome unknownOutcome = paymentService.handleIpnNotification(unknownIpn);
        assertFalse(unknownOutcome.isAccepted());
        assertEquals("NOT_FOUND", unknownOutcome.getStatus());

        // Scenario 6: Incorrect amount returned by Order Validation API
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appA.getId());
        req.setFeeType("APPLICATION_PROCESSING");
        PaymentInitiationResponse p1 = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        String tx1 = p1.getPayment().getTransactionId();

        gatewayClient.nextValidation = validResult(tx1, "VAL-AMT", new BigDecimal("100.00"), "BDT");
        Map<String, String> cb1 = new LinkedHashMap<String, String>();
        cb1.put("tran_id", tx1);
        cb1.put("val_id", "VAL-AMT");
        PaymentService.GatewayCallbackOutcome out1 = paymentService.handleSuccessCallback(cb1, "http://localhost");
        assertEquals("invalid", out1.getOutcome());

        PaymentDetailResponse d1 = paymentService.getStudentPaymentByTransactionId(studentA.getId(), tx1);
        assertEquals("INVALID", d1.getPayment().getPaymentStatus());
        assertEquals("AMOUNT_MISMATCH", d1.getPayment().getValidationStatus());
        assertNull(d1.getPayment().getReceiptNumber());

        // Scenario 12: Invalid gateway response (INVALID_TRANSACTION)
        PaymentInitiationResponse p2 = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        String tx2 = p2.getPayment().getTransactionId();
        gatewayClient.nextValidation = new SslCommerzClient.OrderValidationResult(
                true, "INVALID_TRANSACTION", tx2, "VAL-BAD",
                new BigDecimal("7500.00"), null, "BDT", "BDT", null, null, null, null, null, "Invalid", "{}"
        );
        Map<String, String> cb2 = new LinkedHashMap<String, String>();
        cb2.put("tran_id", tx2);
        cb2.put("val_id", "VAL-BAD");
        PaymentService.GatewayCallbackOutcome out2 = paymentService.handleSuccessCallback(cb2, "http://localhost");
        assertEquals("invalid", out2.getOutcome());
        assertEquals("INVALID", paymentService.getStudentPaymentByTransactionId(studentA.getId(), tx2).getPayment().getPaymentStatus());

        // Scenario 12b: Gateway session creation failure does not leave dangling PENDING record
        gatewayClient.failNextSession = true;
        try {
            paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
            fail("Expected PaymentGatewayException");
        } catch (PaymentGatewayException expected) {
            assertTrue(expected.getMessage().contains("Gateway rejected"));
        }
        gatewayClient.failNextSession = false;
        // Student can retry immediately because failed session initiation was marked FAILED
        PaymentInitiationResponse p3 = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        assertEquals("PENDING", p3.getPayment().getPaymentStatus());
    }

    @Test
    public void scenario7_duplicateIpnNotificationIsIdempotentAndBlocksReplayDowngrade() throws Exception {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appB.getId());
        req.setFeeType("CONSULTANCY_FEE");
        PaymentInitiationResponse initiated = paymentService.initiateStudentPayment(studentB.getId(), req, "http://localhost");
        String txId = initiated.getPayment().getTransactionId();

        gatewayClient.nextValidation = validResult(txId, "VAL-IPN-1", new BigDecimal("15000.00"), "BDT");
        Map<String, String> ipn1 = new LinkedHashMap<String, String>();
        ipn1.put("tran_id", txId);
        ipn1.put("val_id", "VAL-IPN-1");
        ipn1.put("status", "VALID");

        PaymentService.IpnOutcome first = paymentService.handleIpnNotification(ipn1);
        assertTrue(first.isAccepted());
        assertFalse(first.isDuplicate());
        assertEquals("SUCCESS", first.getStatus());

        // Duplicate IPN must be idempotent and keep original receipt
        PaymentService.IpnOutcome second = paymentService.handleIpnNotification(ipn1);
        assertTrue(second.isAccepted());
        assertTrue(second.isDuplicate());
        assertEquals("SUCCESS", second.getStatus());

        // Replay of fail callback cannot downgrade verified SUCCESS payment
        Map<String, String> replayFail = new LinkedHashMap<String, String>();
        replayFail.put("tran_id", txId);
        PaymentService.GatewayCallbackOutcome failReplay =
                paymentService.handleFailCallback(replayFail, "http://localhost");
        assertEquals("already_success", failReplay.getOutcome());

        PaymentDetailResponse detail = paymentService.getStudentPaymentByTransactionId(studentB.getId(), txId);
        assertEquals("SUCCESS", detail.getPayment().getPaymentStatus());
        assertTrue(detail.getEvents().size() >= 4);
    }

    @Test
    public void scenario8And9_ownershipAndRoleIsolationEnforcedAcrossPaymentsAndReceipts() throws Exception {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setApplicationId(appA.getId());
        req.setFeeType("CONSULTANCY_FEE");
        PaymentInitiationResponse initiated = paymentService.initiateStudentPayment(studentA.getId(), req, "http://localhost");
        long paymentId = initiated.getPayment().getId().longValue();

        // Student B cannot initiate payment on Student A's application
        try {
            paymentService.initiateStudentPayment(studentB.getId(), req, "http://localhost");
            fail("Expected ForbiddenException");
        } catch (ForbiddenException ignored) {
        }

        // Student B cannot inspect Student A's payment
        try {
            paymentService.getStudentPaymentDetail(studentB.getId(), paymentId);
            fail("Expected ForbiddenException");
        } catch (ForbiddenException ignored) {
        }

        // Verify payment A to SUCCESS, then confirm Student B cannot download Student A's receipt
        String txId = initiated.getPayment().getTransactionId();
        gatewayClient.nextValidation = validResult(txId, "VAL-OWN-1", new BigDecimal("20000.00"), "BDT");
        Map<String, String> cb = new LinkedHashMap<String, String>();
        cb.put("tran_id", txId);
        cb.put("val_id", "VAL-OWN-1");
        paymentService.handleSuccessCallback(cb, "http://localhost");

        try {
            receiptService.getAuthorizedReceipt(principal(studentB), paymentId);
            fail("Expected ForbiddenException for cross-student receipt access");
        } catch (ForbiddenException ignored) {
        }

        // Assigned consultant1 CAN view payment & receipt for appA, but NOT for unassigned appB
        assertNotNull(paymentService.getStaffPaymentDetail(principal(consultant1), paymentId));
        assertNotNull(receiptService.getAuthorizedReceipt(principal(consultant1), paymentId));

        InitiatePaymentRequest reqB = new InitiatePaymentRequest();
        reqB.setApplicationId(appB.getId());
        reqB.setFeeType("APPLICATION_PROCESSING");
        PaymentInitiationResponse initiatedB = paymentService.initiateStudentPayment(studentB.getId(), reqB, "http://localhost");

        try {
            paymentService.getStaffPaymentDetail(principal(consultant1), initiatedB.getPayment().getId().longValue());
            fail("Expected ForbiddenException for unassigned consultant");
        } catch (ForbiddenException ignored) {
        }

        // Admin can list payments across all students
        Map<String, Object> adminList = paymentService.listStaffPayments(
                principal(admin), null, null, null, null, null, null, 1, 10);
        assertEquals(Long.valueOf(2L), adminList.get("totalItems"));

        // Fee schedule reflects PAID status after verification
        List<FeeScheduleItemResponse> feesA = paymentService.getApplicableFeesForStudent(studentA.getId(), appA.getId());
        FeeScheduleItemResponse consultancyFee = feesA.stream()
                .filter(f -> "CONSULTANCY_FEE".equals(f.getFeeType()))
                .findFirst().orElse(null);
        assertNotNull(consultancyFee);
        assertFalse(consultancyFee.isEligible());
        assertEquals("PAID", consultancyFee.getEligibilityStatus());
    }

    private User seedUser(String name, String email, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhoneNumber("+8801711000000");
        u.setPasswordHash("hashed");
        u.setRole(role);
        u.setStatus(AccountStatus.ACTIVE);
        u.setCreatedAt(Instant.now());
        return userDao.createUser(null, u);
    }

    private Application seedApp(long studentId, String ref, DegreeLevel degree, Long consultantId) {
        Application app = new Application();
        app.setReferenceNumber(ref);
        app.setStudentId(Long.valueOf(studentId));
        app.setDegreeLevel(degree);
        app.setPreferredSubject("Computer Science");
        app.setIntendedIntake("September 2026");
        app.setPreferredUniversity("University of Manchester");
        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setAssignedConsultantId(consultantId);
        return applicationDao.create(null, app);
    }

    private static AuthenticatedUser principal(User u) {
        return new AuthenticatedUser(u.getId(), u.getFullName(), u.getEmail(), u.getRole());
    }

    private static SslCommerzClient.OrderValidationResult validResult(String txId,
                                                                      String valId,
                                                                      BigDecimal amount,
                                                                      String currency) {
        return new SslCommerzClient.OrderValidationResult(
                true, "VALID", txId, valId, amount, amount.multiply(new BigDecimal("0.975")),
                currency, currency, "BANK-TX-001", "BKASH-BKash", "MOBILEBANKING",
                "bKash", "2026-11-29 13:15:00", null, "{\"status\":\"VALID\"}"
        );
    }

    private static final class StubSslCommerzClient implements SslCommerzClient {
        private boolean failNextSession = false;
        private OrderValidationResult nextValidation;

        @Override
        public SessionInitResult initiateSession(SessionInitRequest request) {
            if (failNextSession) {
                return new SessionInitResult(false, "FAILED", null, null, "Gateway rejected session");
            }
            return new SessionInitResult(
                    true,
                    "SUCCESS",
                    "SESS-" + request.getTransactionId(),
                    "https://sandbox.sslcommerz.com/EasyCheckOut/test-" + request.getTransactionId(),
                    null
            );
        }

        @Override
        public OrderValidationResult validateOrder(String valId) {
            return nextValidation;
        }

        @Override
        public OrderValidationResult queryByTransactionId(String transactionId) {
            return nextValidation;
        }
    }

    private static final class InMemoryUserDao implements UserDAO {
        private final AtomicLong seq = new AtomicLong(1L);
        private final Map<Long, User> users = new ConcurrentHashMap<Long, User>();

        @Override
        public User findByEmail(String normalizedEmail) {
            return findByEmail(null, normalizedEmail);
        }

        @Override
        public User findByEmail(Connection connection, String normalizedEmail) {
            return users.values().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase(normalizedEmail))
                    .findFirst().orElse(null);
        }

        @Override
        public User findById(long userId) {
            return users.get(Long.valueOf(userId));
        }

        @Override
        public User findById(Connection connection, long userId) {
            return users.get(Long.valueOf(userId));
        }

        @Override
        public User findByIdAndRole(Connection connection, long userId, Role expectedRole) {
            User u = users.get(Long.valueOf(userId));
            return (u != null && u.getRole() == expectedRole) ? u : null;
        }

        @Override
        public boolean existsByEmail(Connection connection, String normalizedEmail) {
            return findByEmail(normalizedEmail) != null;
        }

        @Override
        public boolean existsAnyByRole(Connection connection, Role role) {
            return users.values().stream().anyMatch(u -> u.getRole() == role);
        }

        @Override
        public User createUser(Connection connection, User user) {
            long id = seq.getAndIncrement();
            user.setId(id);
            users.put(Long.valueOf(id), user);
            return user;
        }

        @Override
        public void updateLastLoginAt(long userId, Instant loginTime) {
        }

        @Override
        public void updateLastLoginAt(Connection connection, long userId, Instant loginTime) {
        }

        @Override
        public boolean updateAccountStatus(Connection connection, long userId, Role expectedRole, AccountStatus status) {
            return false;
        }

        @Override
        public Map<Role, Long> countUsersByRole() {
            return Collections.emptyMap();
        }

        @Override
        public DashboardMetricsResponse getDashboardMetrics() {
            return new DashboardMetricsResponse();
        }

        @Override
        public List<User> findUsersByRole(Role role, String search, AccountStatus statusFilter, int offset, int limit) {
            return Collections.emptyList();
        }

        @Override
        public long countUsersByRoleAndFilter(Role role, String search, AccountStatus statusFilter) {
            return 0L;
        }
    }

    private static final class InMemoryProfileDao implements StudentProfileDAO {
        @Override
        public StudentProfile findByUserId(Connection connection, long userId) {
            return null;
        }

        @Override
        public StudentProfile upsert(Connection connection, StudentProfile profile) {
            return profile;
        }

        @Override
        public boolean updateUserIdentity(Connection connection, long userId, String fullName, String phoneNumber) {
            return true;
        }
    }

    private static final class InMemoryApplicationDao implements ApplicationDAO {
        private final AtomicLong seq = new AtomicLong(1L);
        private final Map<Long, Application> apps = new ConcurrentHashMap<Long, Application>();
        private final InMemoryUserDao userDao;

        private InMemoryApplicationDao(InMemoryUserDao userDao) {
            this.userDao = userDao;
        }

        @Override
        public String nextReferenceNumber(Connection connection, int year) {
            return "MAF-" + year + "-" + seq.get();
        }

        @Override
        public Application create(Connection connection, Application application) {
            long id = seq.getAndIncrement();
            application.setId(Long.valueOf(id));
            User s = userDao.findById(application.getStudentId().longValue());
            if (s != null) {
                application.setStudentName(s.getFullName());
                application.setStudentEmail(s.getEmail());
                application.setStudentPhoneNumber(s.getPhoneNumber());
            }
            apps.put(Long.valueOf(id), application);
            return application;
        }

        @Override
        public Application findById(Connection connection, long applicationId) {
            return apps.get(Long.valueOf(applicationId));
        }

        @Override
        public List<Application> findByStudentId(Connection connection, long studentId, ApplicationStatus statusFilter, int offset, int limit) {
            List<Application> out = new ArrayList<Application>();
            for (Application a : apps.values()) {
                if (a.getStudentId().longValue() == studentId) {
                    out.add(a);
                }
            }
            return out;
        }

        @Override
        public long countByStudentId(Connection connection, long studentId, ApplicationStatus statusFilter) {
            return findByStudentId(connection, studentId, statusFilter, 0, 100).size();
        }

        @Override
        public List<Application> findByConsultantId(Connection connection, long consultantId, String search, ApplicationStatus statusFilter, int offset, int limit) {
            return Collections.emptyList();
        }

        @Override
        public long countByConsultantId(Connection connection, long consultantId, String search, ApplicationStatus statusFilter) {
            return 0L;
        }

        @Override
        public List<Application> findAll(Connection connection, String search, ApplicationStatus statusFilter, DegreeLevel degreeFilter, Long consultantId, boolean unassignedOnly, int offset, int limit) {
            return new ArrayList<Application>(apps.values());
        }

        @Override
        public long countAll(Connection connection, String search, ApplicationStatus statusFilter, DegreeLevel degreeFilter, Long consultantId, boolean unassignedOnly) {
            return apps.size();
        }

        @Override
        public boolean updateStatus(Connection connection, long applicationId, ApplicationStatus newStatus) {
            return false;
        }

        @Override
        public boolean updateAssignedConsultant(Connection connection, long applicationId, Long consultantId) {
            return false;
        }

        @Override
        public void addStatusHistory(Connection connection, ApplicationStatusHistory history) {
        }

        @Override
        public List<ApplicationStatusHistory> findStatusHistoryByApplicationId(Connection connection, long applicationId) {
            return Collections.emptyList();
        }

        @Override
        public Map<String, Long> getApplicationMetrics(Connection connection) {
            return Collections.emptyMap();
        }

        @Override
        public Map<String, Long> getConsultantApplicationMetrics(Connection connection, long consultantId) {
            return Collections.emptyMap();
        }
    }

    private static final class InMemoryPaymentDao implements PaymentDAO {
        private final AtomicLong seq = new AtomicLong(1L);
        private final AtomicLong receiptSeq = new AtomicLong(1L);
        private final AtomicLong eventSeq = new AtomicLong(1L);
        private final Map<Long, Payment> byId = new ConcurrentHashMap<Long, Payment>();
        private final Map<Long, List<PaymentTransactionEvent>> eventsByPayment = new ConcurrentHashMap<Long, List<PaymentTransactionEvent>>();
        private final InMemoryUserDao userDao;
        private final InMemoryApplicationDao applicationDao;

        private InMemoryPaymentDao(InMemoryUserDao userDao, InMemoryApplicationDao applicationDao) {
            this.userDao = userDao;
            this.applicationDao = applicationDao;
        }

        @Override
        public Payment create(Connection connection, Payment p) {
            long id = seq.getAndIncrement();
            p.setId(Long.valueOf(id));
            p.setCreatedAt(Instant.now());
            p.setUpdatedAt(Instant.now());
            User s = userDao.findById(p.getStudentId().longValue());
            if (s != null) {
                p.setStudentName(s.getFullName());
                p.setStudentEmail(s.getEmail());
                p.setStudentPhoneNumber(s.getPhoneNumber());
            }
            Application a = applicationDao.findById(null, p.getApplicationId().longValue());
            if (a != null) {
                p.setApplicationReference(a.getReferenceNumber());
                p.setApplicationDegreeLevel(a.getDegreeLevel().getDbValue());
                p.setApplicationSubject(a.getPreferredSubject());
                p.setApplicationUniversity(a.getPreferredUniversity());
                p.setApplicationIntake(a.getIntendedIntake());
                p.setAssignedConsultantId(a.getAssignedConsultantId());
            }
            byId.put(Long.valueOf(id), p);
            return p;
        }

        @Override
        public Payment findById(Connection connection, long paymentId) {
            return byId.get(Long.valueOf(paymentId));
        }

        @Override
        public Payment findByTransactionId(Connection connection, String transactionId) {
            return byId.values().stream()
                    .filter(p -> p.getTransactionId().equals(transactionId))
                    .findFirst().orElse(null);
        }

        @Override
        public Payment findByTransactionIdForUpdate(Connection connection, String transactionId) {
            return findByTransactionId(connection, transactionId);
        }

        @Override
        public boolean hasBlockingPayment(Connection connection, long applicationId, ConsultancyFeeType feeType) {
            return byId.values().stream().anyMatch(p ->
                    p.getApplicationId().longValue() == applicationId
                            && p.getFeeType() == feeType
                            && p.getPaymentStatus().blocksNewInitiation());
        }

        @Override
        public List<Payment> findByApplicationId(Connection connection, long applicationId) {
            List<Payment> out = new ArrayList<Payment>();
            for (Payment p : byId.values()) {
                if (p.getApplicationId().longValue() == applicationId) {
                    out.add(p);
                }
            }
            return out;
        }

        @Override
        public List<Payment> findByStudentId(Connection connection, long studentId, Long applicationId, PaymentStatus statusFilter, int offset, int limit) {
            List<Payment> out = new ArrayList<Payment>();
            for (Payment p : byId.values()) {
                if (p.getStudentId().longValue() != studentId) continue;
                if (applicationId != null && p.getApplicationId().longValue() != applicationId.longValue()) continue;
                if (statusFilter != null && p.getPaymentStatus() != statusFilter) continue;
                out.add(p);
            }
            return out;
        }

        @Override
        public long countByStudentId(Connection connection, long studentId, Long applicationId, PaymentStatus statusFilter) {
            return findByStudentId(connection, studentId, applicationId, statusFilter, 0, 100).size();
        }

        @Override
        public List<Payment> findAll(Connection connection, String search, PaymentStatus statusFilter, LocalDate dateFrom, LocalDate dateTo, Long studentId, Long applicationId, Long assignedConsultantId, int offset, int limit) {
            List<Payment> out = new ArrayList<Payment>();
            for (Payment p : byId.values()) {
                if (statusFilter != null && p.getPaymentStatus() != statusFilter) continue;
                if (assignedConsultantId != null && (p.getAssignedConsultantId() == null || p.getAssignedConsultantId().longValue() != assignedConsultantId.longValue())) continue;
                out.add(p);
            }
            return out;
        }

        @Override
        public long countAll(Connection connection, String search, PaymentStatus statusFilter, LocalDate dateFrom, LocalDate dateTo, Long studentId, Long applicationId, Long assignedConsultantId) {
            return findAll(connection, search, statusFilter, dateFrom, dateTo, studentId, applicationId, assignedConsultantId, 0, 100).size();
        }

        @Override
        public Map<String, Object> getPaymentMetrics(Connection connection, Long assignedConsultantId) {
            return new HashMap<String, Object>();
        }

        @Override
        public boolean updateGatewaySession(Connection connection, long paymentId, String sessionKey, String gatewayUrl) {
            Payment p = byId.get(Long.valueOf(paymentId));
            if (p == null) return false;
            p.setGatewaySessionKey(sessionKey);
            p.setGatewayUrl(gatewayUrl);
            return true;
        }

        @Override
        public boolean updateVerificationOutcome(Connection connection, Payment payment) {
            byId.put(payment.getId(), payment);
            return true;
        }

        @Override
        public String nextReceiptNumber(Connection connection, int year) {
            return String.format(Locale.ROOT, "RCP-%04d-%06d", year, receiptSeq.getAndIncrement());
        }

        @Override
        public void addTransactionEvent(Connection connection, PaymentTransactionEvent event) {
            event.setId(Long.valueOf(eventSeq.getAndIncrement()));
            event.setCreatedAt(Instant.now());
            eventsByPayment.computeIfAbsent(event.getPaymentId(), k -> new ArrayList<PaymentTransactionEvent>()).add(event);
        }

        @Override
        public List<PaymentTransactionEvent> findEventsByPaymentId(Connection connection, long paymentId) {
            return eventsByPayment.getOrDefault(Long.valueOf(paymentId), Collections.<PaymentTransactionEvent>emptyList());
        }
    }
}
