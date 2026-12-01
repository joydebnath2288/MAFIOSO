package com.mafioso.controller;

import com.mafioso.dto.AccommodationGuideResponse;
import com.mafioso.dto.ApiResponse;
import com.mafioso.dto.ApplicationDocumentResponse;
import com.mafioso.dto.ApplicationResponse;
import com.mafioso.dto.ApplicationVisaChecklistItemResponse;
import com.mafioso.dto.ApplicationVisaChecklistResponse;
import com.mafioso.dto.ConsultationResponse;
import com.mafioso.dto.CreateApplicationRequest;
import com.mafioso.dto.CreateConsultationRequest;
import com.mafioso.dto.FeeScheduleItemResponse;
import com.mafioso.dto.InitiatePaymentRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentInitiationResponse;
import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.dto.PaymentResponse;
import com.mafioso.dto.StudentProfileRequest;
import com.mafioso.dto.StudentProfileResponse;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.dto.UserResponse;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.service.AccommodationGuideService;
import com.mafioso.service.AccommodationGuideServiceImpl;
import com.mafioso.service.ApplicationService;
import com.mafioso.service.ApplicationServiceImpl;
import com.mafioso.service.AuthService;
import com.mafioso.service.AuthServiceImpl;
import com.mafioso.service.AuthenticationException;
import com.mafioso.service.ConflictException;
import com.mafioso.service.ConsultationService;
import com.mafioso.service.ConsultationServiceImpl;
import com.mafioso.service.DocumentService;
import com.mafioso.service.DocumentServiceImpl;
import com.mafioso.service.ForbiddenException;
import com.mafioso.service.PaymentConflictException;
import com.mafioso.service.PaymentGatewayException;
import com.mafioso.service.PaymentReceiptService;
import com.mafioso.service.PaymentReceiptServiceImpl;
import com.mafioso.service.PaymentService;
import com.mafioso.service.PaymentServiceImpl;
import com.mafioso.service.ResourceNotFoundException;
import com.mafioso.service.StudentProfileService;
import com.mafioso.service.StudentProfileServiceImpl;
import com.mafioso.service.ValidationException;
import com.mafioso.service.VisaChecklistService;
import com.mafioso.service.VisaChecklistServiceImpl;
import com.mafioso.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Protected student endpoints under {@code /api/v1/student/*}.
 * Enforces self-only access scoped strictly to the authenticated session user ID.
 */
@WebServlet(name = "StudentController", urlPatterns = {"/api/v1/student/*"})
@MultipartConfig(fileSizeThreshold = 65536, maxFileSize = 15728640L, maxRequestSize = 16777216L)
public class StudentController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(StudentController.class.getName());

    private static final Pattern APPLICATION_ID_PATTERN = Pattern.compile("^/applications/(\\d+)$");
    private static final Pattern APPLICATION_DOCS_PATTERN = Pattern.compile("^/applications/(\\d+)/documents$");
    private static final Pattern APPLICATION_VISA_PATTERN = Pattern.compile("^/applications/(\\d+)/visa-checklist$");
    private static final Pattern APPLICATION_VISA_ITEM_PATTERN =
            Pattern.compile("^/applications/(\\d+)/visa-checklist/(\\d+)$");
    private static final Pattern CONSULTATION_CANCEL_PATTERN = Pattern.compile("^/consultations/(\\d+)/cancel$");
    private static final Pattern PAYMENT_ID_PATTERN = Pattern.compile("^/payments/(\\d+)$");
    private static final Pattern PAYMENT_BY_TX_PATTERN = Pattern.compile("^/payments/by-tx/([A-Za-z0-9\\-_]+)$");
    private static final Pattern PAYMENT_VERIFY_PATTERN = Pattern.compile("^/payments/(\\d+)/verify$");
    private static final Pattern PAYMENT_RECEIPT_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt$");
    private static final Pattern PAYMENT_RECEIPT_DOWNLOAD_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt/download$");

    private final transient AuthService authService;
    private final transient StudentProfileService profileService;
    private final transient ApplicationService applicationService;
    private final transient DocumentService documentService;
    private final transient PaymentService paymentService;
    private final transient PaymentReceiptService paymentReceiptService;
    private final transient VisaChecklistService visaChecklistService;
    private final transient AccommodationGuideService accommodationGuideService;
    private final transient ConsultationService consultationService;

    public StudentController() {
        this(
                new AuthServiceImpl(),
                new StudentProfileServiceImpl(),
                new ApplicationServiceImpl(),
                new DocumentServiceImpl(),
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public StudentController(AuthService authService,
                             StudentProfileService profileService,
                             ApplicationService applicationService,
                             DocumentService documentService) {
        this(
                authService,
                profileService,
                applicationService,
                documentService,
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public StudentController(AuthService authService,
                             StudentProfileService profileService,
                             ApplicationService applicationService,
                             DocumentService documentService,
                             PaymentService paymentService,
                             PaymentReceiptService paymentReceiptService) {
        this(
                authService,
                profileService,
                applicationService,
                documentService,
                paymentService,
                paymentReceiptService,
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public StudentController(AuthService authService,
                             StudentProfileService profileService,
                             ApplicationService applicationService,
                             DocumentService documentService,
                             PaymentService paymentService,
                             PaymentReceiptService paymentReceiptService,
                             VisaChecklistService visaChecklistService,
                             AccommodationGuideService accommodationGuideService,
                             ConsultationService consultationService) {
        this.authService = authService;
        this.profileService = profileService;
        this.applicationService = applicationService;
        this.documentService = documentService;
        this.paymentService = paymentService;
        this.paymentReceiptService = paymentReceiptService;
        this.visaChecklistService = visaChecklistService;
        this.accommodationGuideService = accommodationGuideService;
        this.consultationService = consultationService;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            ControllerSupport.writeMethodNotAllowed(resp);
            return;
        }
        super.service(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if (subPath.isEmpty() || "/dashboard".equals(subPath) || "/me".equals(subPath)) {
                Map<String, Object> summary = applicationService.getStudentDashboardSummary(principal.getId());
                Map<String, Object> payload = new LinkedHashMap<String, Object>(summary);
                payload.put("workspace", "STUDENT_PORTAL");
                payload.put("accessScope", "SELF_ONLY");
                payload.put("academicProfileAvailable", Boolean.TRUE);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payload));
                return;
            }

            if ("/profile".equals(subPath)) {
                UserResponse account = authService.getActiveUserProfile(principal.getId());
                StudentProfileResponse profile = profileService.getOwnProfile(principal.getId());
                Map<String, Object> payload = new LinkedHashMap<String, Object>();
                payload.put("workspace", "STUDENT_PROFILE");
                payload.put("account", account);
                payload.put("profile", profile);
                payload.put("accessScope", "SELF_ONLY");
                payload.put("academicProfileAvailable", Boolean.TRUE);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payload));
                return;
            }

            if ("/applications".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String status = req.getParameter("status");
                PagedResponse<ApplicationResponse> result =
                        applicationService.listStudentApplications(principal.getId(), status, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher appMatcher = APPLICATION_ID_PATTERN.matcher(subPath);
            if (appMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appMatcher.group(1));
                Map<String, Object> detail =
                        applicationService.getStudentApplicationDetail(principal.getId(), applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            Matcher appDocsMatcher = APPLICATION_DOCS_PATTERN.matcher(subPath);
            if (appDocsMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appDocsMatcher.group(1));
                List<ApplicationDocumentResponse> docs =
                        documentService.listApplicationDocumentsForStudent(principal.getId(), applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(Collections.singletonMap("items", docs)));
                return;
            }

            if ("/documents".equals(subPath)) {
                String category = req.getParameter("category");
                String reviewStatus = req.getParameter("reviewStatus");
                Long applicationId = ControllerSupport.parseOptionalLongParam(req.getParameter("applicationId"), "applicationId");
                List<ApplicationDocumentResponse> docs =
                        documentService.listStudentDocuments(principal.getId(), category, reviewStatus, applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(Collections.singletonMap("items", docs)));
                return;
            }

            if ("/payments/fees".equals(subPath)) {
                Long applicationId = ControllerSupport.parseOptionalLongParam(req.getParameter("applicationId"), "applicationId");
                List<FeeScheduleItemResponse> fees = paymentService.getApplicableFeesForStudent(principal.getId(), applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(Collections.singletonMap("items", fees)));
                return;
            }

            if ("/payments".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                Long applicationId = ControllerSupport.parseOptionalLongParam(req.getParameter("applicationId"), "applicationId");
                String status = req.getParameter("status");
                PagedResponse<PaymentResponse> payments =
                        paymentService.listStudentPayments(principal.getId(), applicationId, status, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payments));
                return;
            }

            Matcher paymentByTxMatcher = PAYMENT_BY_TX_PATTERN.matcher(subPath);
            if (paymentByTxMatcher.matches()) {
                PaymentDetailResponse detail =
                        paymentService.getStudentPaymentByTransactionId(principal.getId(), paymentByTxMatcher.group(1));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            Matcher paymentReceiptDlMatcher = PAYMENT_RECEIPT_DOWNLOAD_PATTERN.matcher(subPath);
            if (paymentReceiptDlMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(paymentReceiptDlMatcher.group(1));
                PaymentReceiptResponse receipt = paymentReceiptService.getAuthorizedReceipt(principal, paymentId);
                String html = paymentReceiptService.renderReceiptHtml(receipt);
                ControllerSupport.writeHtmlReceiptDownload(resp, receipt.getReceiptNumber(), html);
                return;
            }

            Matcher paymentReceiptMatcher = PAYMENT_RECEIPT_PATTERN.matcher(subPath);
            if (paymentReceiptMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(paymentReceiptMatcher.group(1));
                PaymentReceiptResponse receipt = paymentReceiptService.getAuthorizedReceipt(principal, paymentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(receipt));
                return;
            }

            Matcher paymentIdMatcher = PAYMENT_ID_PATTERN.matcher(subPath);
            if (paymentIdMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(paymentIdMatcher.group(1));
                PaymentDetailResponse detail = paymentService.getStudentPaymentDetail(principal.getId(), paymentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            Matcher visaMatcher = APPLICATION_VISA_PATTERN.matcher(subPath);
            if (visaMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(visaMatcher.group(1));
                ApplicationVisaChecklistResponse checklist =
                        visaChecklistService.getStudentApplicationChecklist(principal.getId(), applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(checklist));
                return;
            }

            if ("/accommodation-guides/cities".equals(subPath)) {
                List<String> cities = accommodationGuideService.listActiveCities();
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok(Collections.singletonMap("cities", cities)));
                return;
            }

            if ("/accommodation-guides".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                String city = req.getParameter("city");
                String type = req.getParameter("type");
                PagedResponse<AccommodationGuideResponse> guides =
                        accommodationGuideService.listActiveGuides(search, city, type, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(guides));
                return;
            }

            if ("/consultations".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 10);
                String status = req.getParameter("status");
                PagedResponse<ConsultationResponse> consultations =
                        consultationService.listStudentConsultations(principal.getId(), status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(consultations));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Student endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException | PaymentConflictException | PaymentGatewayException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling student GET request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to load student workspace."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if ("/applications".equals(subPath)) {
                CreateApplicationRequest request;
                try {
                    request = JsonUtil.readJsonBody(req, CreateApplicationRequest.class);
                } catch (IllegalArgumentException ex) {
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                            ApiResponse.error("INVALID_JSON", ex.getMessage()));
                    return;
                }
                ApplicationResponse created = applicationService.createApplication(principal.getId(), request);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Application submitted successfully.", created));
                return;
            }

            Matcher appDocsMatcher = APPLICATION_DOCS_PATTERN.matcher(subPath);
            if (appDocsMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appDocsMatcher.group(1));
                handleMultipartUpload(req, resp, principal.getId(), Long.valueOf(applicationId));
                return;
            }

            if ("/documents".equals(subPath)) {
                handleMultipartUpload(req, resp, principal.getId(), null);
                return;
            }

            if ("/payments/initiate".equals(subPath)) {
                InitiatePaymentRequest request;
                try {
                    request = JsonUtil.readJsonBody(req, InitiatePaymentRequest.class);
                } catch (IllegalArgumentException ex) {
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                            ApiResponse.error("INVALID_JSON", ex.getMessage()));
                    return;
                }
                PaymentInitiationResponse initiated = paymentService.initiateStudentPayment(
                        principal.getId(),
                        request,
                        ControllerSupport.resolveFallbackBaseUrl(req)
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Payment session created. Redirecting to SSLCOMMERZ checkout.", initiated));
                return;
            }

            Matcher paymentVerifyMatcher = PAYMENT_VERIFY_PATTERN.matcher(subPath);
            if (paymentVerifyMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(paymentVerifyMatcher.group(1));
                PaymentDetailResponse verified = paymentService.verifyPendingPayment(principal, paymentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Payment verification check completed.", verified));
                return;
            }

            if ("/consultations".equals(subPath)) {
                CreateConsultationRequest request =
                        ControllerSupport.readJsonOrBadRequest(req, resp, CreateConsultationRequest.class);
                if (request == null) {
                    return;
                }
                ConsultationResponse created =
                        consultationService.bookStudentConsultation(principal.getId(), request);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Consultation request submitted.", created));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Student endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException | PaymentConflictException | PaymentGatewayException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling student POST request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to complete student request."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if ("/profile".equals(subPath)) {
                StudentProfileRequest request =
                        ControllerSupport.readJsonOrBadRequest(req, resp, StudentProfileRequest.class);
                if (request == null) {
                    return;
                }
                StudentProfileResponse updated = profileService.updateOwnProfile(principal.getId(), request);
                UserResponse account = authService.getActiveUserProfile(principal.getId());
                Map<String, Object> payload = new LinkedHashMap<String, Object>();
                payload.put("account", account);
                payload.put("profile", updated);
                payload.put("academicProfileAvailable", Boolean.TRUE);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Student profile updated.", payload));
                return;
            }

            Matcher visaItemMatcher = APPLICATION_VISA_ITEM_PATTERN.matcher(subPath);
            if (visaItemMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(visaItemMatcher.group(1));
                long itemId = ControllerSupport.parsePathId(visaItemMatcher.group(2));
                UpdateVisaChecklistItemRequest request =
                        ControllerSupport.readJsonOrBadRequest(req, resp, UpdateVisaChecklistItemRequest.class);
                if (request == null) {
                    return;
                }
                ApplicationVisaChecklistItemResponse updated = visaChecklistService.updateStudentChecklistItem(
                        principal.getId(), applicationId, itemId, request);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Visa checklist item updated.", updated));
                return;
            }

            Matcher consultCancelMatcher = CONSULTATION_CANCEL_PATTERN.matcher(subPath);
            if (consultCancelMatcher.matches()) {
                long consultationId = ControllerSupport.parsePathId(consultCancelMatcher.group(1));
                ConsultationResponse cancelled =
                        consultationService.cancelStudentConsultation(principal.getId(), consultationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultation cancelled.", cancelled));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Student endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling student PUT request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to complete student update."));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }

    private void handleMultipartUpload(HttpServletRequest req,
                                       HttpServletResponse resp,
                                       long studentId,
                                       Long fixedApplicationId) throws IOException, SQLException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT).startsWith("multipart/form-data")) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.error("INVALID_CONTENT_TYPE", "Document upload requires multipart/form-data."));
            return;
        }

        Part filePart;
        String category;
        Long applicationId = fixedApplicationId;
        try {
            filePart = req.getPart("file");
            category = ControllerSupport.readPartAsString(req.getPart("category"), 128);
            if (category == null) {
                category = req.getParameter("category");
            }
            if (applicationId == null) {
                String appIdStr = ControllerSupport.readPartAsString(req.getPart("applicationId"), 32);
                if (appIdStr == null) {
                    appIdStr = req.getParameter("applicationId");
                }
                applicationId = ControllerSupport.parseOptionalLongParam(appIdStr, "applicationId");
            }
        } catch (IllegalStateException ex) {
            throw new ValidationException("Uploaded file exceeds the maximum allowed request size.",
                    Collections.singletonMap("file", "Uploaded file exceeds size limit."));
        } catch (ServletException ex) {
            throw new ValidationException("Invalid multipart upload payload.",
                    Collections.singletonMap("file", "Unable to parse uploaded file."));
        }

        if (filePart == null || filePart.getSize() <= 0L) {
            throw new ValidationException("Document file is required.",
                    Collections.singletonMap("file", "Please select a document file to upload."));
        }

        String submittedName = filePart.getSubmittedFileName();
        try (InputStream stream = filePart.getInputStream()) {
            ApplicationDocumentResponse saved = documentService.uploadStudentDocument(
                    studentId,
                    applicationId,
                    category,
                    submittedName,
                    stream
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                    ApiResponse.ok("Document uploaded successfully.", saved));
        } catch (SecurityException ex) {
            LOGGER.log(Level.WARNING, "Security rejection during document upload", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN,
                    ApiResponse.error("FORBIDDEN", "Invalid document upload path."));
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "I/O error persisting student document upload", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("STORAGE_ERROR", "Unable to store uploaded document at this time."));
        }
    }
}
