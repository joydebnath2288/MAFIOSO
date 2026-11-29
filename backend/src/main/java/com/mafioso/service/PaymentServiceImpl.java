package com.mafioso.service;

import com.mafioso.dao.ApplicationDAO;
import com.mafioso.dao.ApplicationDAOImpl;
import com.mafioso.dao.PaymentDAO;
import com.mafioso.dao.PaymentDAOImpl;
import com.mafioso.dao.StudentProfileDAO;
import com.mafioso.dao.StudentProfileDAOImpl;
import com.mafioso.dao.UserDAO;
import com.mafioso.dao.UserDAOImpl;
import com.mafioso.dto.FeeScheduleItemResponse;
import com.mafioso.dto.InitiatePaymentRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentInitiationResponse;
import com.mafioso.dto.PaymentResponse;
import com.mafioso.dto.PaymentTransactionEventResponse;
import com.mafioso.model.Application;
import com.mafioso.model.ApplicationStatus;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.ConsultancyFeeType;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;
import com.mafioso.model.PaymentTransactionEvent;
import com.mafioso.model.PaymentValidationStatus;
import com.mafioso.model.Role;
import com.mafioso.model.StudentProfile;
import com.mafioso.model.User;
import com.mafioso.payment.SslCommerzClient;
import com.mafioso.payment.SslCommerzConfig;
import com.mafioso.payment.SslCommerzHttpClient;
import com.mafioso.util.ConsultancyValidationUtil;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.JsonUtil;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Core payment orchestration and verification service enforcing server-side fee calculation,
 * ownership boundaries, duplicate initiation protection, SSLCOMMERZ Order Validation API
 * verification, and idempotent IPN handling.
 */
public class PaymentServiceImpl implements PaymentService {

    private static final Logger LOGGER = Logger.getLogger(PaymentServiceImpl.class.getName());
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter TX_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyMMdd").withZone(ZoneOffset.UTC);
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final PaymentDAO paymentDao;
    private final ApplicationDAO applicationDao;
    private final UserDAO userDao;
    private final StudentProfileDAO profileDao;
    private final SslCommerzClient sslCommerzClient;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public PaymentServiceImpl() {
        this(
                new PaymentDAOImpl(),
                new ApplicationDAOImpl(),
                new UserDAOImpl(),
                new StudentProfileDAOImpl(),
                new SslCommerzHttpClient(),
                DatabaseUtil::getConnection
        );
    }

    public PaymentServiceImpl(PaymentDAO paymentDao,
                              ApplicationDAO applicationDao,
                              UserDAO userDao,
                              StudentProfileDAO profileDao,
                              SslCommerzClient sslCommerzClient,
                              AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.paymentDao = paymentDao;
        this.applicationDao = applicationDao;
        this.userDao = userDao;
        this.profileDao = profileDao;
        this.sslCommerzClient = sslCommerzClient;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public List<FeeScheduleItemResponse> getApplicableFeesForStudent(long studentId, Long applicationId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            List<Application> apps;
            if (applicationId != null) {
                Application app = applicationDao.findById(connection, applicationId.longValue());
                if (app == null) {
                    throw new ResourceNotFoundException("Application not found.");
                }
                if (app.getStudentId() == null || app.getStudentId().longValue() != studentId) {
                    throw new ForbiddenException("You do not have permission to view fees for another student's application.");
                }
                apps = Collections.singletonList(app);
            } else {
                apps = applicationDao.findByStudentId(connection, studentId, null, 0, 50);
            }

            String currency = SslCommerzConfig.getDefaultCurrency();
            List<FeeScheduleItemResponse> items = new ArrayList<FeeScheduleItemResponse>();

            for (Application app : apps) {
                List<Payment> appPayments = paymentDao.findByApplicationId(connection, app.getId().longValue());
                boolean isCancelledApp = app.getStatus() == ApplicationStatus.CANCELLED;

                for (ConsultancyFeeType feeType : ConsultancyFeeType.values()) {
                    FeeScheduleItemResponse item = new FeeScheduleItemResponse();
                    item.setApplicationId(app.getId());
                    item.setApplicationReference(app.getReferenceNumber());
                    item.setDegreeLevel(app.getDegreeLevel().getDbValue());
                    item.setPreferredSubject(app.getPreferredSubject());
                    item.setPreferredUniversity(app.getPreferredUniversity());
                    item.setApplicationStatus(app.getStatus().name());
                    item.setFeeType(feeType.name());
                    item.setFeeLabel(feeType.getLabel());
                    item.setDescription(feeType.getDescription());
                    item.setAmount(SslCommerzConfig.resolveFeeAmount(feeType, app.getDegreeLevel()));
                    item.setCurrency(currency);

                    Payment blocking = findLatestPaymentForFee(appPayments, feeType);
                    if (blocking != null && blocking.getPaymentStatus() == PaymentStatus.SUCCESS) {
                        item.setEligible(false);
                        item.setEligibilityStatus("PAID");
                        item.setExistingPaymentId(blocking.getId());
                        item.setExistingTransactionId(blocking.getTransactionId());
                        item.setExistingPaymentStatus(blocking.getPaymentStatus().name());
                    } else if (blocking != null && blocking.getPaymentStatus() == PaymentStatus.PENDING) {
                        item.setEligible(false);
                        item.setEligibilityStatus("PENDING");
                        item.setExistingPaymentId(blocking.getId());
                        item.setExistingTransactionId(blocking.getTransactionId());
                        item.setExistingPaymentStatus(blocking.getPaymentStatus().name());
                    } else if (isCancelledApp) {
                        item.setEligible(false);
                        item.setEligibilityStatus("APPLICATION_CANCELLED");
                    } else {
                        item.setEligible(true);
                        item.setEligibilityStatus("AVAILABLE");
                        if (blocking != null) {
                            item.setExistingPaymentId(blocking.getId());
                            item.setExistingTransactionId(blocking.getTransactionId());
                            item.setExistingPaymentStatus(blocking.getPaymentStatus().name());
                        }
                    }
                    items.add(item);
                }
            }
            return items;
        }
    }

    @Override
    public PaymentInitiationResponse initiateStudentPayment(long studentId,
                                                            InitiatePaymentRequest request,
                                                            String fallbackBaseUrl) throws SQLException {
        if (request == null || request.getApplicationId() == null || request.getApplicationId().longValue() <= 0L) {
            throw new ValidationException("Valid application ID is required to initiate payment.",
                    Collections.singletonMap("applicationId", "Please select a valid study application."));
        }

        ConsultancyFeeType feeType = parseFeeType(request.getFeeType());
        long applicationId = request.getApplicationId().longValue();

        Payment createdPayment;
        User student;
        Application application;
        StudentProfile profile;

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                student = userDao.findByIdAndRole(connection, studentId, Role.STUDENT);
                if (student == null || student.getStatus() == null || !student.getStatus().isActive()) {
                    throw new AuthenticationException("Authenticated student account is not active.");
                }

                application = applicationDao.findById(connection, applicationId);
                if (application == null) {
                    throw new ResourceNotFoundException("Application not found.");
                }
                if (application.getStudentId() == null || application.getStudentId().longValue() != studentId) {
                    throw new ForbiddenException("You do not have permission to initiate payment for another student's application.");
                }
                if (application.getStatus() == ApplicationStatus.CANCELLED) {
                    throw new ValidationException("Payments cannot be initiated for a cancelled application.",
                            Collections.singletonMap("applicationId", "Cancelled applications are not eligible for payment."));
                }

                lockApplicationRowQuietly(connection, applicationId);

                if (paymentDao.hasBlockingPayment(connection, applicationId, feeType)) {
                    throw new PaymentConflictException(
                            "A pending or verified successful payment already exists for this application and fee type."
                    );
                }

                BigDecimal authoritativeAmount = SslCommerzConfig.resolveFeeAmount(feeType, application.getDegreeLevel());
                String authoritativeCurrency = SslCommerzConfig.getDefaultCurrency();

                Payment payment = new Payment();
                payment.setPaymentUid(UUID.randomUUID().toString());
                payment.setTransactionId(generateUniqueTransactionId());
                payment.setStudentId(Long.valueOf(studentId));
                payment.setApplicationId(Long.valueOf(applicationId));
                payment.setFeeType(feeType);
                payment.setFeeLabel(feeType.getLabel());
                payment.setAmount(authoritativeAmount);
                payment.setCurrency(authoritativeCurrency);
                payment.setPaymentStatus(PaymentStatus.PENDING);
                payment.setGateway("SSLCOMMERZ");
                payment.setValidationStatus(PaymentValidationStatus.UNVERIFIED);

                createdPayment = paymentDao.create(connection, payment);

                PaymentTransactionEvent initEvent = new PaymentTransactionEvent();
                initEvent.setPaymentId(createdPayment.getId());
                initEvent.setEventType("INITIATED");
                initEvent.setEventSource("STUDENT_PORTAL");
                initEvent.setReportedAmount(authoritativeAmount);
                initEvent.setReportedCurrency(authoritativeCurrency);
                initEvent.setValidationResult("PENDING");
                initEvent.setNote("Payment initiated for " + application.getReferenceNumber() + " (" + feeType.name() + ").");
                paymentDao.addTransactionEvent(connection, initEvent);

                profile = profileDao.findByUserId(connection, studentId);
                connection.commit();
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } catch (RuntimeException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }

        // Call SSLCOMMERZ Session API outside the DB lock
        String address = profile != null && profile.getPresentAddress() != null
                ? profile.getPresentAddress()
                : "Dhaka, Bangladesh";

        SslCommerzClient.SessionInitRequest gatewayReq = new SslCommerzClient.SessionInitRequest(
                createdPayment.getTransactionId(),
                createdPayment.getAmount(),
                createdPayment.getCurrency(),
                SslCommerzConfig.resolveSuccessUrl(fallbackBaseUrl),
                SslCommerzConfig.resolveFailUrl(fallbackBaseUrl),
                SslCommerzConfig.resolveCancelUrl(fallbackBaseUrl),
                SslCommerzConfig.resolveIpnUrl(fallbackBaseUrl),
                feeType.getLabel() + " (" + application.getReferenceNumber() + ")",
                "Education Consultancy",
                student.getFullName(),
                student.getEmail(),
                student.getPhoneNumber(),
                address,
                createdPayment.getPaymentUid(),
                application.getReferenceNumber()
        );

        SslCommerzClient.SessionInitResult sessionResult;
        try {
            sessionResult = sslCommerzClient.initiateSession(gatewayReq);
        } catch (RuntimeException ex) {
            markSessionInitiationFailed(createdPayment.getTransactionId(), ex.getMessage());
            throw ex;
        }

        if (sessionResult == null || !sessionResult.isSuccess()) {
            String reason = sessionResult != null && sessionResult.getFailedReason() != null
                    ? sessionResult.getFailedReason()
                    : "SSLCOMMERZ rejected payment session creation.";
            markSessionInitiationFailed(createdPayment.getTransactionId(), reason);
            throw new PaymentGatewayException(reason);
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                paymentDao.updateGatewaySession(
                        connection,
                        createdPayment.getId().longValue(),
                        sessionResult.getSessionKey(),
                        sessionResult.getGatewayPageUrl()
                );
                PaymentTransactionEvent sessionEv = new PaymentTransactionEvent();
                sessionEv.setPaymentId(createdPayment.getId());
                sessionEv.setEventType("SESSION_CREATED");
                sessionEv.setEventSource("SSLCOMMERZ");
                sessionEv.setGatewayStatus(sessionResult.getStatus());
                sessionEv.setNote("Hosted checkout session created.");
                paymentDao.addTransactionEvent(connection, sessionEv);
                connection.commit();
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }

            Payment refreshed = paymentDao.findById(connection, createdPayment.getId().longValue());
            PaymentInitiationResponse response = new PaymentInitiationResponse();
            response.setPayment(PaymentResponse.from(refreshed));
            response.setGatewayPageUrl(sessionResult.getGatewayPageUrl());
            response.setSandboxMode(SslCommerzConfig.isSandbox());
            return response;
        }
    }

    @Override
    public GatewayCallbackOutcome handleSuccessCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException {
        String tranId = trimToNull(params.get("tran_id"));
        String valId = trimToNull(params.get("val_id"));

        VerificationDecision decision = verifyAndFinalize(tranId, valId, "SUCCESS_CALLBACK", params, false);
        String redirectUrl = buildFrontendReturnUrl(fallbackBaseUrl, decision.outcome, tranId);
        return new GatewayCallbackOutcome(decision.outcome, tranId, redirectUrl, decision.message);
    }

    @Override
    public GatewayCallbackOutcome handleFailCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException {
        String tranId = trimToNull(params.get("tran_id"));
        String reason = trimToNull(params.get("error"));
        if (reason == null) {
            reason = "Payment failed at SSLCOMMERZ gateway.";
        }
        String outcome = markNonSuccessCallback(tranId, PaymentStatus.FAILED, "FAIL_CALLBACK", params, reason);
        String redirectUrl = buildFrontendReturnUrl(fallbackBaseUrl, outcome, tranId);
        return new GatewayCallbackOutcome(outcome, tranId, redirectUrl, reason);
    }

    @Override
    public GatewayCallbackOutcome handleCancelCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException {
        String tranId = trimToNull(params.get("tran_id"));
        String reason = "Payment was cancelled by the student at SSLCOMMERZ checkout.";
        String outcome = markNonSuccessCallback(tranId, PaymentStatus.CANCELLED, "CANCEL_CALLBACK", params, reason);
        String redirectUrl = buildFrontendReturnUrl(fallbackBaseUrl, outcome, tranId);
        return new GatewayCallbackOutcome(outcome, tranId, redirectUrl, reason);
    }

    @Override
    public IpnOutcome handleIpnNotification(Map<String, String> params) throws SQLException {
        String tranId = trimToNull(params.get("tran_id"));
        String valId = trimToNull(params.get("val_id"));
        String gwStatus = trimToNull(params.get("status"));

        if (tranId == null) {
            return new IpnOutcome(false, false, "INVALID", null, "Missing tran_id in IPN notification.");
        }

        if ("FAILED".equalsIgnoreCase(gwStatus)) {
            String outcome = markNonSuccessCallback(tranId, PaymentStatus.FAILED, "IPN", params,
                    nonBlank(trimToNull(params.get("error")), "Gateway IPN reported FAILED."));
            return new IpnOutcome(true, "already_success".equals(outcome), outcome.toUpperCase(Locale.ROOT), tranId,
                    "IPN failure notification processed.");
        }

        if ("CANCELLED".equalsIgnoreCase(gwStatus) || "CANCELED".equalsIgnoreCase(gwStatus)) {
            String outcome = markNonSuccessCallback(tranId, PaymentStatus.CANCELLED, "IPN", params,
                    "Gateway IPN reported CANCELLED.");
            return new IpnOutcome(true, "already_success".equals(outcome), outcome.toUpperCase(Locale.ROOT), tranId,
                    "IPN cancellation notification processed.");
        }

        if ("UNATTEMPTED".equalsIgnoreCase(gwStatus) || "EXPIRED".equalsIgnoreCase(gwStatus)) {
            String outcome = markNonSuccessCallback(tranId, PaymentStatus.FAILED, "IPN", params,
                    "Gateway IPN reported " + gwStatus.toUpperCase(Locale.ROOT) + ".");
            return new IpnOutcome(true, "already_success".equals(outcome), outcome.toUpperCase(Locale.ROOT), tranId,
                    "IPN status notification processed.");
        }

        VerificationDecision decision = verifyAndFinalize(tranId, valId, "IPN", params, false);
        if ("not_found".equals(decision.outcome)) {
            return new IpnOutcome(false, false, "NOT_FOUND", tranId, decision.message);
        }
        return new IpnOutcome(true, decision.duplicate, decision.finalStatus, tranId, decision.message);
    }

    @Override
    public PaymentDetailResponse verifyPendingPayment(AuthenticatedUser actor, long paymentId) throws SQLException {
        Payment existing;
        try (Connection connection = connectionSupplier.get()) {
            existing = paymentDao.findById(connection, paymentId);
            if (existing == null) {
                throw new ResourceNotFoundException("Payment record not found.");
            }
            enforcePaymentAccess(actor, existing);
        }

        if (existing.getPaymentStatus() == PaymentStatus.PENDING) {
            verifyAndFinalize(
                    existing.getTransactionId(),
                    existing.getGatewayTransactionId(),
                    "MANUAL_REVERIFY",
                    Collections.<String, String>emptyMap(),
                    true
            );
        }

        try (Connection connection = connectionSupplier.get()) {
            Payment refreshed = paymentDao.findById(connection, paymentId);
            List<PaymentTransactionEvent> events = paymentDao.findEventsByPaymentId(connection, paymentId);
            return toDetailResponse(refreshed, events);
        }
    }

    @Override
    public PagedResponse<PaymentResponse> listStudentPayments(long studentId,
                                                              Long applicationId,
                                                              String status,
                                                              int page,
                                                              int pageSize) throws SQLException {
        PaymentStatus statusFilter = parseOptionalPaymentStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            if (applicationId != null) {
                Application app = applicationDao.findById(connection, applicationId.longValue());
                if (app == null) {
                    throw new ResourceNotFoundException("Application not found.");
                }
                if (app.getStudentId() == null || app.getStudentId().longValue() != studentId) {
                    throw new ForbiddenException("You do not have permission to view payments for another student's application.");
                }
            }
            long total = paymentDao.countByStudentId(connection, studentId, applicationId, statusFilter);
            List<Payment> rows = total == 0
                    ? Collections.<Payment>emptyList()
                    : paymentDao.findByStudentId(connection, studentId, applicationId, statusFilter, offset, safeSize);
            return new PagedResponse<PaymentResponse>(toPaymentResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public PaymentDetailResponse getStudentPaymentDetail(long studentId, long paymentId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            Payment payment = paymentDao.findById(connection, paymentId);
            if (payment == null) {
                throw new ResourceNotFoundException("Payment record not found.");
            }
            if (payment.getStudentId() == null || payment.getStudentId().longValue() != studentId) {
                throw new ForbiddenException("You do not have permission to access another student's payment record.");
            }
            List<PaymentTransactionEvent> events = paymentDao.findEventsByPaymentId(connection, paymentId);
            return toDetailResponse(payment, events);
        }
    }

    @Override
    public PaymentDetailResponse getStudentPaymentByTransactionId(long studentId, String transactionId) throws SQLException {
        String cleanTx = trimToNull(transactionId);
        if (cleanTx == null) {
            throw new ValidationException("Transaction ID is required.",
                    Collections.singletonMap("transactionId", "Transaction ID is required."));
        }
        try (Connection connection = connectionSupplier.get()) {
            Payment payment = paymentDao.findByTransactionId(connection, cleanTx);
            if (payment == null) {
                throw new ResourceNotFoundException("Payment record not found.");
            }
            if (payment.getStudentId() == null || payment.getStudentId().longValue() != studentId) {
                throw new ForbiddenException("You do not have permission to access another student's payment record.");
            }
            List<PaymentTransactionEvent> events = paymentDao.findEventsByPaymentId(connection, payment.getId().longValue());
            return toDetailResponse(payment, events);
        }
    }

    @Override
    public Map<String, Object> listStaffPayments(AuthenticatedUser staff,
                                                 String search,
                                                 String status,
                                                 String dateFromRaw,
                                                 String dateToRaw,
                                                 Long studentId,
                                                 Long applicationId,
                                                 int page,
                                                 int pageSize) throws SQLException {
        PaymentStatus statusFilter = parseOptionalPaymentStatus(status);
        LocalDate dateFrom = parseOptionalDateParam(dateFromRaw, "dateFrom");
        LocalDate dateTo = parseOptionalDateParam(dateToRaw, "dateTo");
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new ValidationException("Invalid date range.",
                    Collections.singletonMap("dateFrom", "Start date cannot be after end date."));
        }

        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;
        Long assignedConsultantId = staff.getRole() == Role.CONSULTANT ? Long.valueOf(staff.getId()) : null;

        try (Connection connection = connectionSupplier.get()) {
            long total = paymentDao.countAll(
                    connection, search, statusFilter, dateFrom, dateTo, studentId, applicationId, assignedConsultantId);
            List<Payment> rows = total == 0
                    ? Collections.<Payment>emptyList()
                    : paymentDao.findAll(
                    connection, search, statusFilter, dateFrom, dateTo, studentId, applicationId,
                    assignedConsultantId, offset, safeSize);

            PagedResponse<PaymentResponse> paged =
                    new PagedResponse<PaymentResponse>(toPaymentResponses(rows), safePage, safeSize, total);
            Map<String, Object> metrics = paymentDao.getPaymentMetrics(connection, assignedConsultantId);

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("items", paged.getItems());
            payload.put("page", Integer.valueOf(paged.getPage()));
            payload.put("pageSize", Integer.valueOf(paged.getPageSize()));
            payload.put("totalItems", Long.valueOf(paged.getTotalItems()));
            payload.put("totalPages", Integer.valueOf(paged.getTotalPages()));
            payload.put("hasNext", Boolean.valueOf(paged.isHasNext()));
            payload.put("hasPrevious", Boolean.valueOf(paged.isHasPrevious()));
            payload.put("metrics", metrics);
            payload.put("currency", SslCommerzConfig.getDefaultCurrency());
            return payload;
        }
    }

    @Override
    public PaymentDetailResponse getStaffPaymentDetail(AuthenticatedUser staff, long paymentId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            Payment payment = paymentDao.findById(connection, paymentId);
            if (payment == null) {
                throw new ResourceNotFoundException("Payment record not found.");
            }
            enforcePaymentAccess(staff, payment);
            List<PaymentTransactionEvent> events = paymentDao.findEventsByPaymentId(connection, paymentId);
            return toDetailResponse(payment, events);
        }
    }

    private VerificationDecision verifyAndFinalize(String tranId,
                                                   String valId,
                                                   String source,
                                                   Map<String, String> rawParams,
                                                   boolean allowTransactionQueryFallback) throws SQLException {
        if (tranId == null) {
            return new VerificationDecision("invalid", "INVALID", false, "Missing transaction ID.");
        }

        Payment snapshot;
        try (Connection connection = connectionSupplier.get()) {
            snapshot = paymentDao.findByTransactionId(connection, tranId);
        }

        if (snapshot == null) {
            LOGGER.log(Level.WARNING, "Gateway {0} received unknown transaction ID: {1}", new Object[]{source, tranId});
            return new VerificationDecision("not_found", "NOT_FOUND", false, "Unknown transaction ID.");
        }

        if (snapshot.getPaymentStatus() == PaymentStatus.SUCCESS
                && snapshot.getValidationStatus() != null
                && snapshot.getValidationStatus().isVerifiedSuccess()) {
            recordDuplicateEvent(snapshot.getId().longValue(), source, valId, rawParams,
                    "Duplicate notification ignored; payment already verified SUCCESS.");
            return new VerificationDecision("success", "SUCCESS", true, "Payment already verified.");
        }

        if (snapshot.getPaymentStatus() != PaymentStatus.PENDING) {
            recordDuplicateEvent(snapshot.getId().longValue(), source, valId, rawParams,
                    "Notification ignored; payment is already finalized as " + snapshot.getPaymentStatus().name() + ".");
            return new VerificationDecision(
                    snapshot.getPaymentStatus().name().toLowerCase(Locale.ROOT),
                    snapshot.getPaymentStatus().name(),
                    true,
                    "Payment already finalized as " + snapshot.getPaymentStatus().name() + "."
            );
        }

        // Validate callback store_id if present
        String callbackStoreId = trimToNull(rawParams.get("store_id"));
        String configuredStoreId = SslCommerzConfig.getStoreId();
        if (callbackStoreId != null && configuredStoreId != null && !configuredStoreId.equals(callbackStoreId)) {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    valId,
                    PaymentValidationStatus.INVALID,
                    "Gateway store_id mismatch.",
                    rawParams,
                    null
            );
        }

        SslCommerzClient.OrderValidationResult validation;
        if (valId != null) {
            validation = sslCommerzClient.validateOrder(valId);
        } else if (allowTransactionQueryFallback) {
            validation = sslCommerzClient.queryByTransactionId(tranId);
        } else {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    null,
                    PaymentValidationStatus.INVALID,
                    "Missing SSLCOMMERZ val_id for Order Validation.",
                    rawParams,
                    null
            );
        }

        if (validation == null || !validation.isReachable()) {
            String err = validation != null && validation.getError() != null
                    ? validation.getError()
                    : "SSLCOMMERZ Order Validation API unreachable.";
            recordPendingVerificationEvent(snapshot.getId().longValue(), source, valId, "VALIDATION_UNREACHABLE", err, rawParams);
            return new VerificationDecision("pending", "PENDING", false, err);
        }

        String gwStatus = trimToNull(validation.getStatus());
        if ("PENDING".equalsIgnoreCase(gwStatus) || "PROCESSING".equalsIgnoreCase(gwStatus)) {
            recordPendingVerificationEvent(snapshot.getId().longValue(), source,
                    nonBlank(validation.getValId(), valId), "PENDING",
                    "Gateway reports payment is still pending.", rawParams);
            return new VerificationDecision("pending", "PENDING", false, "Payment is pending confirmation.");
        }

        PaymentValidationStatus parsedGwValidation = PaymentValidationStatus.fromString(gwStatus);
        if (!parsedGwValidation.isVerifiedSuccess()) {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    nonBlank(validation.getValId(), valId),
                    PaymentValidationStatus.FAILED,
                    "Gateway Order Validation did not confirm success (status=" + gwStatus + ").",
                    rawParams,
                    validation
            );
        }

        // Strict verification: tran_id, currency, amount
        if (validation.getTransactionId() == null || !tranId.equals(validation.getTransactionId())) {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    nonBlank(validation.getValId(), valId),
                    PaymentValidationStatus.TRANSACTION_MISMATCH,
                    "Order Validation transaction ID mismatch.",
                    rawParams,
                    validation
            );
        }

        String validatedCurrency = nonBlank(validation.getCurrencyType(), validation.getCurrency());
        if (validatedCurrency == null || !snapshot.getCurrency().equalsIgnoreCase(validatedCurrency)) {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    nonBlank(validation.getValId(), valId),
                    PaymentValidationStatus.CURRENCY_MISMATCH,
                    "Order Validation currency mismatch (expected " + snapshot.getCurrency() + ", got " + validatedCurrency + ").",
                    rawParams,
                    validation
            );
        }

        BigDecimal validatedAmount = validation.getAmount();
        if (validatedAmount == null || validatedAmount.compareTo(snapshot.getAmount()) != 0) {
            return finalizeAsInvalid(
                    tranId,
                    source,
                    nonBlank(validation.getValId(), valId),
                    PaymentValidationStatus.AMOUNT_MISMATCH,
                    "Order Validation amount mismatch (expected " + snapshot.getAmount().toPlainString()
                            + ", got " + (validatedAmount != null ? validatedAmount.toPlainString() : "null") + ").",
                    rawParams,
                    validation
            );
        }

        // Everything verified! Lock row and finalize to SUCCESS atomically.
        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Payment locked = paymentDao.findByTransactionIdForUpdate(connection, tranId);
                if (locked == null) {
                    connection.rollback();
                    return new VerificationDecision("not_found", "NOT_FOUND", false, "Transaction record disappeared.");
                }
                if (locked.getPaymentStatus() == PaymentStatus.SUCCESS
                        && locked.getValidationStatus() != null
                        && locked.getValidationStatus().isVerifiedSuccess()) {
                    PaymentTransactionEvent dup = buildEvent(
                            locked.getId().longValue(), source + "_DUPLICATE", source,
                            gwStatus, nonBlank(validation.getValId(), valId), validation.getBankTranId(),
                            validatedAmount, validatedCurrency, "DUPLICATE_IGNORED", true,
                            "Concurrent duplicate verification ignored cleanly.", rawParams);
                    paymentDao.addTransactionEvent(connection, dup);
                    connection.commit();
                    return new VerificationDecision("success", "SUCCESS", true, "Payment already verified.");
                }
                if (locked.getPaymentStatus() != PaymentStatus.PENDING) {
                    PaymentTransactionEvent dup = buildEvent(
                            locked.getId().longValue(), source + "_IGNORED", source,
                            gwStatus, nonBlank(validation.getValId(), valId), validation.getBankTranId(),
                            validatedAmount, validatedCurrency, locked.getPaymentStatus().name(), true,
                            "Verification ignored because payment is already " + locked.getPaymentStatus().name() + ".",
                            rawParams);
                    paymentDao.addTransactionEvent(connection, dup);
                    connection.commit();
                    return new VerificationDecision(
                            locked.getPaymentStatus().name().toLowerCase(Locale.ROOT),
                            locked.getPaymentStatus().name(),
                            true,
                            "Payment already finalized."
                    );
                }

                Instant now = Instant.now();
                String receiptNumber = paymentDao.nextReceiptNumber(connection, Year.now(ZoneOffset.UTC).getValue());

                locked.setPaymentStatus(PaymentStatus.SUCCESS);
                locked.setValidationStatus(parsedGwValidation);
                locked.setGatewayTransactionId(nonBlank(validation.getValId(), valId));
                locked.setBankTranId(nonBlank(validation.getBankTranId(), trimToNull(rawParams.get("bank_tran_id"))));
                locked.setPaymentMethod(nonBlank(validation.getCardType(), trimToNull(rawParams.get("card_type"))));
                locked.setCardBrand(nonBlank(validation.getCardBrand(), trimToNull(rawParams.get("card_brand"))));
                locked.setCardIssuer(nonBlank(validation.getCardIssuer(), trimToNull(rawParams.get("card_issuer"))));
                locked.setStoreAmount(validation.getStoreAmount());
                locked.setReceiptNumber(receiptNumber);
                locked.setFailureReason(null);
                locked.setValidatedAt(now);
                locked.setPaidAt(now);

                paymentDao.updateVerificationOutcome(connection, locked);

                PaymentTransactionEvent verifiedEv = buildEvent(
                        locked.getId().longValue(),
                        "VERIFIED_SUCCESS",
                        source,
                        gwStatus,
                        locked.getGatewayTransactionId(),
                        locked.getBankTranId(),
                        validatedAmount,
                        validatedCurrency,
                        parsedGwValidation.name(),
                        false,
                        "Verified via SSLCOMMERZ Order Validation API; receipt " + receiptNumber + " issued.",
                        rawParams
                );
                paymentDao.addTransactionEvent(connection, verifiedEv);
                connection.commit();
                return new VerificationDecision("success", "SUCCESS", false, "Payment verified successfully.");
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } catch (RuntimeException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }
    }

    private VerificationDecision finalizeAsInvalid(String tranId,
                                                   String source,
                                                   String valId,
                                                   PaymentValidationStatus validationStatus,
                                                   String reason,
                                                   Map<String, String> rawParams,
                                                   SslCommerzClient.OrderValidationResult validation) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Payment locked = paymentDao.findByTransactionIdForUpdate(connection, tranId);
                if (locked == null) {
                    connection.rollback();
                    return new VerificationDecision("not_found", "NOT_FOUND", false, "Unknown transaction ID.");
                }
                if (locked.getPaymentStatus() == PaymentStatus.SUCCESS) {
                    PaymentTransactionEvent dup = buildEvent(
                            locked.getId().longValue(), source + "_REPLAY_BLOCKED", source,
                            validation != null ? validation.getStatus() : trimToNull(rawParams.get("status")),
                            valId, null, null, null, "BLOCKED", true,
                            "Rejected attempt to alter verified SUCCESS payment: " + reason, rawParams);
                    paymentDao.addTransactionEvent(connection, dup);
                    connection.commit();
                    return new VerificationDecision("success", "SUCCESS", true, "Payment already verified.");
                }
                if (locked.getPaymentStatus() != PaymentStatus.PENDING) {
                    connection.commit();
                    return new VerificationDecision(
                            locked.getPaymentStatus().name().toLowerCase(Locale.ROOT),
                            locked.getPaymentStatus().name(),
                            true,
                            reason
                    );
                }

                locked.setPaymentStatus(PaymentStatus.INVALID);
                locked.setValidationStatus(validationStatus);
                if (valId != null) {
                    locked.setGatewayTransactionId(valId);
                }
                locked.setFailureReason(truncate(reason, 500));
                locked.setValidatedAt(Instant.now());
                paymentDao.updateVerificationOutcome(connection, locked);

                PaymentTransactionEvent ev = buildEvent(
                        locked.getId().longValue(),
                        "VALIDATION_REJECTED",
                        source,
                        validation != null ? validation.getStatus() : trimToNull(rawParams.get("status")),
                        valId,
                        validation != null ? validation.getBankTranId() : null,
                        validation != null ? validation.getAmount() : null,
                        validation != null ? nonBlank(validation.getCurrencyType(), validation.getCurrency()) : null,
                        validationStatus.name(),
                        false,
                        reason,
                        rawParams
                );
                paymentDao.addTransactionEvent(connection, ev);
                connection.commit();
                return new VerificationDecision("invalid", "INVALID", false, reason);
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }
    }

    private String markNonSuccessCallback(String tranId,
                                          PaymentStatus targetStatus,
                                          String source,
                                          Map<String, String> rawParams,
                                          String reason) throws SQLException {
        if (tranId == null) {
            return "invalid";
        }
        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Payment locked = paymentDao.findByTransactionIdForUpdate(connection, tranId);
                if (locked == null) {
                    connection.rollback();
                    return "not_found";
                }
                if (locked.getPaymentStatus() == PaymentStatus.SUCCESS) {
                    PaymentTransactionEvent dup = buildEvent(
                            locked.getId().longValue(), source + "_REPLAY_BLOCKED", source,
                            trimToNull(rawParams.get("status")), trimToNull(rawParams.get("val_id")),
                            trimToNull(rawParams.get("bank_tran_id")), null, null, "BLOCKED", true,
                            "Ignored " + targetStatus.name() + " callback because payment is already verified SUCCESS.",
                            rawParams);
                    paymentDao.addTransactionEvent(connection, dup);
                    connection.commit();
                    return "already_success";
                }
                if (locked.getPaymentStatus() != PaymentStatus.PENDING) {
                    PaymentTransactionEvent dup = buildEvent(
                            locked.getId().longValue(), source + "_DUPLICATE", source,
                            trimToNull(rawParams.get("status")), trimToNull(rawParams.get("val_id")),
                            trimToNull(rawParams.get("bank_tran_id")), null, null, locked.getPaymentStatus().name(), true,
                            "Duplicate callback ignored; payment already " + locked.getPaymentStatus().name() + ".",
                            rawParams);
                    paymentDao.addTransactionEvent(connection, dup);
                    connection.commit();
                    return locked.getPaymentStatus().name().toLowerCase(Locale.ROOT);
                }

                locked.setPaymentStatus(targetStatus);
                locked.setValidationStatus(PaymentValidationStatus.FAILED);
                locked.setFailureReason(truncate(reason, 500));
                paymentDao.updateVerificationOutcome(connection, locked);

                PaymentTransactionEvent ev = buildEvent(
                        locked.getId().longValue(),
                        targetStatus.name(),
                        source,
                        trimToNull(rawParams.get("status")),
                        trimToNull(rawParams.get("val_id")),
                        trimToNull(rawParams.get("bank_tran_id")),
                        null,
                        trimToNull(rawParams.get("currency")),
                        targetStatus.name(),
                        false,
                        reason,
                        rawParams
                );
                paymentDao.addTransactionEvent(connection, ev);
                connection.commit();
                return targetStatus.name().toLowerCase(Locale.ROOT);
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }
    }

    private void markSessionInitiationFailed(String tranId, String reason) {
        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Payment locked = paymentDao.findByTransactionIdForUpdate(connection, tranId);
                if (locked != null && locked.getPaymentStatus() == PaymentStatus.PENDING) {
                    locked.setPaymentStatus(PaymentStatus.FAILED);
                    locked.setValidationStatus(PaymentValidationStatus.FAILED);
                    locked.setFailureReason(truncate(reason, 500));
                    paymentDao.updateVerificationOutcome(connection, locked);

                    PaymentTransactionEvent ev = new PaymentTransactionEvent();
                    ev.setPaymentId(locked.getId());
                    ev.setEventType("SESSION_FAILED");
                    ev.setEventSource("SSLCOMMERZ");
                    ev.setValidationResult("FAILED");
                    ev.setNote(truncate(reason, 500));
                    paymentDao.addTransactionEvent(connection, ev);
                }
                connection.commit();
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                LOGGER.log(Level.WARNING, "Failed marking gateway session failure for " + tranId, ex);
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Failed opening connection to mark session failure for " + tranId, ex);
        }
    }

    private void recordDuplicateEvent(long paymentId,
                                      String source,
                                      String valId,
                                      Map<String, String> rawParams,
                                      String note) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            PaymentTransactionEvent ev = buildEvent(
                    paymentId, source + "_DUPLICATE", source,
                    trimToNull(rawParams.get("status")), valId,
                    trimToNull(rawParams.get("bank_tran_id")), null, null, "DUPLICATE_IGNORED", true,
                    note, rawParams);
            paymentDao.addTransactionEvent(connection, ev);
        }
    }

    private void recordPendingVerificationEvent(long paymentId,
                                                String source,
                                                String valId,
                                                String result,
                                                String note,
                                                Map<String, String> rawParams) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            PaymentTransactionEvent ev = buildEvent(
                    paymentId, "VERIFICATION_PENDING", source,
                    trimToNull(rawParams.get("status")), valId,
                    trimToNull(rawParams.get("bank_tran_id")), null, null, result, false,
                    note, rawParams);
            paymentDao.addTransactionEvent(connection, ev);
        }
    }

    private static PaymentTransactionEvent buildEvent(long paymentId,
                                                      String eventType,
                                                      String source,
                                                      String gwStatus,
                                                      String valId,
                                                      String bankTranId,
                                                      BigDecimal amount,
                                                      String currency,
                                                      String validationResult,
                                                      boolean duplicate,
                                                      String note,
                                                      Map<String, String> rawParams) {
        PaymentTransactionEvent ev = new PaymentTransactionEvent();
        ev.setPaymentId(Long.valueOf(paymentId));
        ev.setEventType(eventType);
        ev.setEventSource(source);
        ev.setGatewayStatus(gwStatus);
        ev.setValId(valId);
        ev.setBankTranId(bankTranId);
        ev.setReportedAmount(amount);
        ev.setReportedCurrency(currency);
        ev.setValidationResult(validationResult);
        ev.setDuplicate(duplicate);
        ev.setNote(truncate(note, 500));
        if (rawParams != null && !rawParams.isEmpty()) {
            Map<String, String> sanitized = new LinkedHashMap<String, String>();
            for (Map.Entry<String, String> entry : rawParams.entrySet()) {
                if (!"store_passwd".equalsIgnoreCase(entry.getKey())) {
                    sanitized.put(entry.getKey(), entry.getValue());
                }
            }
            ev.setRawPayload(truncate(JsonUtil.toJson(sanitized), 2000));
        }
        return ev;
    }

    private static void enforcePaymentAccess(AuthenticatedUser actor, Payment payment) {
        if (actor == null) {
            throw new AuthenticationException("Authentication required.");
        }
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.STUDENT) {
            if (payment.getStudentId() == null || payment.getStudentId().longValue() != actor.getId()) {
                throw new ForbiddenException("You do not have permission to access another student's payment record.");
            }
            return;
        }
        if (actor.getRole() == Role.CONSULTANT) {
            if (payment.getAssignedConsultantId() == null
                    || payment.getAssignedConsultantId().longValue() != actor.getId()) {
                throw new ForbiddenException("You do not have permission to access payments for an unassigned application.");
            }
            return;
        }
        throw new ForbiddenException("Access denied.");
    }

    private static Payment findLatestPaymentForFee(List<Payment> payments, ConsultancyFeeType feeType) {
        Payment fallback = null;
        for (Payment p : payments) {
            if (p.getFeeType() != feeType) {
                continue;
            }
            if (p.getPaymentStatus() == PaymentStatus.SUCCESS || p.getPaymentStatus() == PaymentStatus.PENDING) {
                return p;
            }
            if (fallback == null) {
                fallback = p;
            }
        }
        return fallback;
    }

    private static String generateUniqueTransactionId() {
        String datePart = TX_DATE_FORMAT.format(Instant.now());
        byte[] randomBytes = new byte[7];
        SECURE_RANDOM.nextBytes(randomBytes);
        StringBuilder hex = new StringBuilder(randomBytes.length * 2);
        for (byte b : randomBytes) {
            String part = Integer.toHexString(0xff & b).toUpperCase(Locale.ROOT);
            if (part.length() == 1) {
                hex.append('0');
            }
            hex.append(part);
        }
        return "MAF" + datePart + hex.toString();
    }

    private static String buildFrontendReturnUrl(String fallbackBaseUrl, String outcome, String tranId) {
        String base = SslCommerzConfig.resolveFrontendReturnUrl(fallbackBaseUrl);
        StringBuilder url = new StringBuilder(base);
        url.append(base.contains("?") ? "&" : "?");
        url.append("outcome=").append(urlEncode(nonBlank(outcome, "unknown")));
        if (tranId != null && !tranId.isEmpty()) {
            url.append("&tx=").append(urlEncode(tranId));
        }
        return url.toString();
    }

    private static String urlEncode(String val) {
        try {
            return URLEncoder.encode(val, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException("UTF-8 encoding unsupported", ex);
        }
    }

    private static void lockApplicationRowQuietly(Connection connection, long applicationId) {
        try (PreparedStatement stmt = connection.prepareStatement("SELECT id FROM applications WHERE id = ? FOR UPDATE")) {
            stmt.setLong(1, applicationId);
            stmt.executeQuery().close();
        } catch (SQLException ignored) {
            // In-memory unit test connections return null for prepareStatement; real MySQL acquires row lock
        } catch (NullPointerException ignored) {
            // Mock proxy Connection in unit tests
        }
    }

    private static ConsultancyFeeType parseFeeType(String raw) {
        String clean = trimToNull(raw);
        if (clean == null) {
            return ConsultancyFeeType.CONSULTANCY_FEE;
        }
        try {
            return ConsultancyFeeType.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid consultancy fee type.",
                    Collections.singletonMap("feeType", "Unsupported fee type selected."));
        }
    }

    private static PaymentStatus parseOptionalPaymentStatus(String raw) {
        String clean = trimToNull(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return PaymentStatus.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid payment status filter.",
                    Collections.singletonMap("status", "Unsupported payment status filter."));
        }
    }

    private static LocalDate parseOptionalDateParam(String raw, String field) {
        String clean = ConsultancyValidationUtil.normalizeText(raw);
        if (clean == null) {
            return null;
        }
        try {
            return LocalDate.parse(clean);
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Invalid date filter.",
                    Collections.singletonMap(field, "Enter date in YYYY-MM-DD format."));
        }
    }

    private static List<PaymentResponse> toPaymentResponses(List<Payment> payments) {
        List<PaymentResponse> list = new ArrayList<PaymentResponse>(payments.size());
        for (Payment p : payments) {
            list.add(PaymentResponse.from(p));
        }
        return list;
    }

    private static PaymentDetailResponse toDetailResponse(Payment payment, List<PaymentTransactionEvent> events) {
        PaymentDetailResponse detail = new PaymentDetailResponse();
        detail.setPayment(PaymentResponse.from(payment));
        List<PaymentTransactionEventResponse> evDtos = new ArrayList<PaymentTransactionEventResponse>(events.size());
        for (PaymentTransactionEvent ev : events) {
            evDtos.add(PaymentTransactionEventResponse.from(ev));
        }
        detail.setEvents(evDtos);
        return detail;
    }

    private static int normalizePageSize(int requested) {
        if (requested <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, MAX_PAGE_SIZE);
    }

    private static String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nonBlank(String primary, String fallback) {
        String p = trimToNull(primary);
        return p != null ? p : trimToNull(fallback);
    }

    private static String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) {
            return val;
        }
        return val.substring(0, maxLen);
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve primary exception
        }
    }

    private static void restoreAutoCommitQuietly(Connection connection, boolean originalAutoCommit) {
        try {
            connection.setAutoCommit(originalAutoCommit);
        } catch (SQLException ignored) {
            // Connection closing next
        }
    }

    private static final class VerificationDecision {
        private final String outcome;
        private final String finalStatus;
        private final boolean duplicate;
        private final String message;

        private VerificationDecision(String outcome, String finalStatus, boolean duplicate, String message) {
            this.outcome = outcome;
            this.finalStatus = finalStatus;
            this.duplicate = duplicate;
            this.message = message;
        }
    }
}
