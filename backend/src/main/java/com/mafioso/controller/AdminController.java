package com.mafioso.controller;

import com.mafioso.dto.AccommodationGuideRequest;
import com.mafioso.dto.AccommodationGuideResponse;
import com.mafioso.dto.ApiResponse;
import com.mafioso.dto.ApplicationDocumentResponse;
import com.mafioso.dto.ApplicationResponse;
import com.mafioso.dto.ApplicationVisaChecklistItemResponse;
import com.mafioso.dto.ApplicationVisaChecklistResponse;
import com.mafioso.dto.AssignConsultantRequest;
import com.mafioso.dto.AuditLogResponse;
import com.mafioso.dto.ConsultantSummaryResponse;
import com.mafioso.dto.ConsultationResponse;
import com.mafioso.dto.CourseRequest;
import com.mafioso.dto.CourseResponse;
import com.mafioso.dto.CreateConsultantRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.dto.ReviewDocumentRequest;
import com.mafioso.dto.ScholarshipRequest;
import com.mafioso.dto.ScholarshipResponse;
import com.mafioso.dto.UniversityRequest;
import com.mafioso.dto.UniversityResponse;
import com.mafioso.dto.UpdateApplicationStatusRequest;
import com.mafioso.dto.UpdateConsultationRequest;
import com.mafioso.dto.UpdateUserStatusRequest;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.dto.UserResponse;
import com.mafioso.dto.VisaChecklistTemplateRequest;
import com.mafioso.dto.VisaChecklistTemplateResponse;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.service.AccommodationGuideService;
import com.mafioso.service.AccommodationGuideServiceImpl;
import com.mafioso.service.AdminUserService;
import com.mafioso.service.AdminUserServiceImpl;
import com.mafioso.service.ApplicationService;
import com.mafioso.service.ApplicationServiceImpl;
import com.mafioso.service.AuditLogService;
import com.mafioso.service.AuditLogServiceImpl;
import com.mafioso.service.AuthenticationException;
import com.mafioso.service.ConflictException;
import com.mafioso.service.ConsultationService;
import com.mafioso.service.ConsultationServiceImpl;
import com.mafioso.service.DocumentService;
import com.mafioso.service.DocumentServiceImpl;
import com.mafioso.service.DuplicateEmailException;
import com.mafioso.service.ForbiddenException;
import com.mafioso.service.PaymentConflictException;
import com.mafioso.service.PaymentGatewayException;
import com.mafioso.service.PaymentReceiptService;
import com.mafioso.service.PaymentReceiptServiceImpl;
import com.mafioso.service.PaymentService;
import com.mafioso.service.PaymentServiceImpl;
import com.mafioso.service.ResourceNotFoundException;
import com.mafioso.service.UkDirectoryService;
import com.mafioso.service.UkDirectoryServiceImpl;
import com.mafioso.service.ValidationException;
import com.mafioso.service.VisaChecklistService;
import com.mafioso.service.VisaChecklistServiceImpl;
import com.mafioso.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Protected administrative endpoints under {@code /api/v1/admin/*}.
 * Strictly restricted to {@code ADMIN} role by {@link com.mafioso.filter.AuthorizationFilter}.
 */
@WebServlet(name = "AdminController", urlPatterns = {"/api/v1/admin/*"})
public class AdminController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(AdminController.class.getName());

    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^/students/(\\d+)$");
    private static final Pattern STUDENT_STATUS_PATTERN = Pattern.compile("^/students/(\\d+)/status$");
    private static final Pattern CONSULTANT_ID_PATTERN = Pattern.compile("^/consultants/(\\d+)$");
    private static final Pattern CONSULTANT_STATUS_PATTERN = Pattern.compile("^/consultants/(\\d+)/status$");
    private static final Pattern APPLICATION_ID_PATTERN = Pattern.compile("^/applications/(\\d+)$");
    private static final Pattern APPLICATION_STATUS_PATTERN = Pattern.compile("^/applications/(\\d+)/status$");
    private static final Pattern APPLICATION_ASSIGN_PATTERN = Pattern.compile("^/applications/(\\d+)/assign-consultant$");
    private static final Pattern DOCUMENT_REVIEW_PATTERN = Pattern.compile("^/documents/(\\d+)/review$");
    private static final Pattern PAYMENT_ID_PATTERN = Pattern.compile("^/payments/(\\d+)$");
    private static final Pattern PAYMENT_VERIFY_PATTERN = Pattern.compile("^/payments/(\\d+)/verify$");
    private static final Pattern PAYMENT_RECEIPT_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt$");
    private static final Pattern PAYMENT_RECEIPT_DOWNLOAD_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt/download$");
    private static final Pattern UNIVERSITY_ID_PATTERN = Pattern.compile("^/universities/(\\d+)$");
    private static final Pattern COURSE_ID_PATTERN = Pattern.compile("^/courses/(\\d+)$");
    private static final Pattern SCHOLARSHIP_ID_PATTERN = Pattern.compile("^/scholarships/(\\d+)$");
    private static final Pattern VISA_TEMPLATE_ID_PATTERN = Pattern.compile("^/visa-checklist-templates/(\\d+)$");
    private static final Pattern APPLICATION_VISA_PATTERN = Pattern.compile("^/applications/(\\d+)/visa-checklist$");
    private static final Pattern APPLICATION_VISA_ITEM_PATTERN =
            Pattern.compile("^/applications/(\\d+)/visa-checklist/(\\d+)$");
    private static final Pattern ACCOMMODATION_ID_PATTERN = Pattern.compile("^/accommodation-guides/(\\d+)$");
    private static final Pattern CONSULTATION_ID_PATTERN = Pattern.compile("^/consultations/(\\d+)$");

    private final transient AdminUserService adminUserService;
    private final transient ApplicationService applicationService;
    private final transient DocumentService documentService;
    private final transient PaymentService paymentService;
    private final transient PaymentReceiptService paymentReceiptService;
    private final transient UkDirectoryService directoryService;
    private final transient VisaChecklistService visaChecklistService;
    private final transient AccommodationGuideService accommodationGuideService;
    private final transient ConsultationService consultationService;
    private final transient AuditLogService auditLogService;

    public AdminController() {
        this(
                new AdminUserServiceImpl(),
                new ApplicationServiceImpl(),
                new DocumentServiceImpl(),
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new UkDirectoryServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl(),
                new AuditLogServiceImpl()
        );
    }

    public AdminController(AdminUserService adminUserService) {
        this(
                adminUserService,
                new ApplicationServiceImpl(),
                new DocumentServiceImpl(),
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new UkDirectoryServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public AdminController(AdminUserService adminUserService,
                           ApplicationService applicationService,
                           DocumentService documentService) {
        this(
                adminUserService,
                applicationService,
                documentService,
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new UkDirectoryServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public AdminController(AdminUserService adminUserService,
                           ApplicationService applicationService,
                           DocumentService documentService,
                           PaymentService paymentService,
                           PaymentReceiptService paymentReceiptService) {
        this(
                adminUserService,
                applicationService,
                documentService,
                paymentService,
                paymentReceiptService,
                new UkDirectoryServiceImpl(),
                new VisaChecklistServiceImpl(),
                new AccommodationGuideServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public AdminController(AdminUserService adminUserService,
                           ApplicationService applicationService,
                           DocumentService documentService,
                           PaymentService paymentService,
                           PaymentReceiptService paymentReceiptService,
                           UkDirectoryService directoryService,
                           VisaChecklistService visaChecklistService,
                           AccommodationGuideService accommodationGuideService,
                           ConsultationService consultationService) {
        this(
                adminUserService,
                applicationService,
                documentService,
                paymentService,
                paymentReceiptService,
                directoryService,
                visaChecklistService,
                accommodationGuideService,
                consultationService,
                new AuditLogServiceImpl()
        );
    }

    public AdminController(AdminUserService adminUserService,
                           ApplicationService applicationService,
                           DocumentService documentService,
                           PaymentService paymentService,
                           PaymentReceiptService paymentReceiptService,
                           UkDirectoryService directoryService,
                           VisaChecklistService visaChecklistService,
                           AccommodationGuideService accommodationGuideService,
                           ConsultationService consultationService,
                           AuditLogService auditLogService) {
        this.adminUserService = adminUserService;
        this.applicationService = applicationService;
        this.documentService = documentService;
        this.paymentService = paymentService;
        this.paymentReceiptService = paymentReceiptService;
        this.directoryService = directoryService;
        this.visaChecklistService = visaChecklistService;
        this.accommodationGuideService = accommodationGuideService;
        this.consultationService = consultationService;
        this.auditLogService = auditLogService;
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
            if (subPath.isEmpty() || "/dashboard".equals(subPath)) {
                Map<String, Object> dashboard = adminUserService.getAdminDashboard(principal.getId());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(dashboard));
                return;
            }

            if ("/students".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                PagedResponse<UserResponse> result = adminUserService.listStudents(search, status, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher studentMatcher = STUDENT_ID_PATTERN.matcher(subPath);
            if (studentMatcher.matches()) {
                long studentId = ControllerSupport.parsePathId(studentMatcher.group(1));
                Map<String, Object> detail = adminUserService.getStudentDetails(studentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/consultants".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                PagedResponse<ConsultantSummaryResponse> result =
                        adminUserService.listConsultants(search, status, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher consultantMatcher = CONSULTANT_ID_PATTERN.matcher(subPath);
            if (consultantMatcher.matches()) {
                long consultantId = ControllerSupport.parsePathId(consultantMatcher.group(1));
                Map<String, Object> detail = adminUserService.getConsultantDetails(consultantId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/applications".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                String degreeLevel = req.getParameter("degreeLevel");
                Long consultantId = ControllerSupport.parseOptionalLongParam(req.getParameter("consultantId"), "consultantId");
                boolean unassignedOnly = "true".equalsIgnoreCase(req.getParameter("unassignedOnly"));
                PagedResponse<ApplicationResponse> result = applicationService.listAdminApplications(
                        search, status, degreeLevel, consultantId, unassignedOnly, page, pageSize
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher appMatcher = APPLICATION_ID_PATTERN.matcher(subPath);
            if (appMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appMatcher.group(1));
                Map<String, Object> detail = applicationService.getAdminApplicationDetail(applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/payments".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                String dateFrom = req.getParameter("dateFrom");
                String dateTo = req.getParameter("dateTo");
                Long studentId = ControllerSupport.parseOptionalLongParam(req.getParameter("studentId"), "studentId");
                Long applicationId = ControllerSupport.parseOptionalLongParam(req.getParameter("applicationId"), "applicationId");
                Map<String, Object> result = paymentService.listStaffPayments(
                        principal, search, status, dateFrom, dateTo, studentId, applicationId, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher payReceiptDlMatcher = PAYMENT_RECEIPT_DOWNLOAD_PATTERN.matcher(subPath);
            if (payReceiptDlMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(payReceiptDlMatcher.group(1));
                PaymentReceiptResponse receipt = paymentReceiptService.getAuthorizedReceipt(principal, paymentId);
                String html = paymentReceiptService.renderReceiptHtml(receipt);
                ControllerSupport.writeHtmlReceiptDownload(resp, receipt.getReceiptNumber(), html);
                return;
            }

            Matcher payReceiptMatcher = PAYMENT_RECEIPT_PATTERN.matcher(subPath);
            if (payReceiptMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(payReceiptMatcher.group(1));
                PaymentReceiptResponse receipt = paymentReceiptService.getAuthorizedReceipt(principal, paymentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(receipt));
                return;
            }

            Matcher payIdMatcher = PAYMENT_ID_PATTERN.matcher(subPath);
            if (payIdMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(payIdMatcher.group(1));
                PaymentDetailResponse detail = paymentService.getStaffPaymentDetail(principal, paymentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/universities".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                String city = req.getParameter("city");
                String status = req.getParameter("status");
                PagedResponse<UniversityResponse> result =
                        directoryService.listAdminUniversities(search, city, status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/courses".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                Long universityId = ControllerSupport.parseOptionalLongParam(req.getParameter("universityId"), "universityId");
                String degreeLevel = req.getParameter("degreeLevel");
                String status = req.getParameter("status");
                PagedResponse<CourseResponse> result =
                        directoryService.listAdminCourses(search, universityId, degreeLevel, status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/scholarships".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                Long universityId = ControllerSupport.parseOptionalLongParam(req.getParameter("universityId"), "universityId");
                String degreeLevel = req.getParameter("degreeLevel");
                String status = req.getParameter("status");
                PagedResponse<ScholarshipResponse> result =
                        directoryService.listAdminScholarships(search, universityId, degreeLevel, status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/visa-checklist-templates".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 20);
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                PagedResponse<VisaChecklistTemplateResponse> result =
                        visaChecklistService.listAdminTemplates(search, status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher appVisaMatcher = APPLICATION_VISA_PATTERN.matcher(subPath);
            if (appVisaMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appVisaMatcher.group(1));
                ApplicationVisaChecklistResponse checklist =
                        visaChecklistService.getStaffApplicationChecklist(principal, applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(checklist));
                return;
            }

            if ("/accommodation-guides".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                String city = req.getParameter("city");
                String type = req.getParameter("type");
                String status = req.getParameter("status");
                PagedResponse<AccommodationGuideResponse> result =
                        accommodationGuideService.listAdminGuides(search, city, type, status, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/consultations".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 10);
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                String mode = req.getParameter("mode");
                Long consultantId = ControllerSupport.parseOptionalLongParam(req.getParameter("consultantId"), "consultantId");
                boolean unassignedOnly = "true".equalsIgnoreCase(req.getParameter("unassignedOnly"));
                String dateFrom = req.getParameter("dateFrom");
                String dateTo = req.getParameter("dateTo");
                PagedResponse<ConsultationResponse> result = consultationService.listAdminConsultations(
                        search, status, mode, consultantId, unassignedOnly, dateFrom, dateTo, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/audit-logs".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 20);
                String action = req.getParameter("action");
                String entityType = req.getParameter("entityType");
                String outcome = req.getParameter("outcome");
                PagedResponse<AuditLogResponse> result =
                        auditLogService.listAuditLogs(action, entityType, outcome, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Admin endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException | PaymentConflictException | PaymentGatewayException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling admin GET request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to complete administration request."));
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
            if ("/consultants".equals(subPath)) {
                CreateConsultantRequest request = readJsonOrBadRequest(req, resp, CreateConsultantRequest.class);
                if (request == null) {
                    return;
                }
                ConsultantSummaryResponse created = adminUserService.createConsultant(request);
                auditLogService.record(principal, "CONSULTANT_CREATED", "USER",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("email", created.getEmail()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Consultant account created.", created));
                return;
            }

            Matcher assignMatcher = APPLICATION_ASSIGN_PATTERN.matcher(subPath);
            if (assignMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(assignMatcher.group(1));
                AssignConsultantRequest request = readJsonOrBadRequest(req, resp, AssignConsultantRequest.class);
                if (request == null) {
                    return;
                }
                Map<String, Object> result =
                        applicationService.assignConsultant(principal.getId(), applicationId, request);
                auditLogService.record(principal, "CONSULTANT_ASSIGNED", "APPLICATION",
                        Long.toString(applicationId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("consultantId", request.getConsultantId()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultant assigned to application.", result));
                return;
            }

            Matcher payVerifyMatcher = PAYMENT_VERIFY_PATTERN.matcher(subPath);
            if (payVerifyMatcher.matches()) {
                long paymentId = ControllerSupport.parsePathId(payVerifyMatcher.group(1));
                PaymentDetailResponse verified = paymentService.verifyPendingPayment(principal, paymentId);
                auditLogService.record(principal, "PAYMENT_VERIFIED_BY_ADMIN", "PAYMENT",
                        Long.toString(paymentId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("status",
                                verified.getPayment() != null ? verified.getPayment().getPaymentStatus() : null));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Gateway verification check completed.", verified));
                return;
            }

            if ("/universities".equals(subPath)) {
                UniversityRequest request = readJsonOrBadRequest(req, resp, UniversityRequest.class);
                if (request == null) return;
                UniversityResponse created = directoryService.createUniversity(request);
                auditLogService.record(principal, "UNIVERSITY_CREATED", "UNIVERSITY",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("name", created.getName()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("University created.", created));
                return;
            }

            if ("/courses".equals(subPath)) {
                CourseRequest request = readJsonOrBadRequest(req, resp, CourseRequest.class);
                if (request == null) return;
                CourseResponse created = directoryService.createCourse(request);
                auditLogService.record(principal, "COURSE_CREATED", "COURSE",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("courseName", created.getCourseName()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Course created.", created));
                return;
            }

            if ("/scholarships".equals(subPath)) {
                ScholarshipRequest request = readJsonOrBadRequest(req, resp, ScholarshipRequest.class);
                if (request == null) return;
                ScholarshipResponse created = directoryService.createScholarship(request);
                auditLogService.record(principal, "SCHOLARSHIP_CREATED", "SCHOLARSHIP",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("title", created.getTitle()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Scholarship created.", created));
                return;
            }

            if ("/visa-checklist-templates".equals(subPath)) {
                VisaChecklistTemplateRequest request = readJsonOrBadRequest(req, resp, VisaChecklistTemplateRequest.class);
                if (request == null) return;
                VisaChecklistTemplateResponse created = visaChecklistService.createTemplate(request);
                auditLogService.record(principal, "VISA_TEMPLATE_CREATED", "VISA_CHECKLIST_TEMPLATE",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("itemKey", created.getItemKey()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Visa checklist template created.", created));
                return;
            }

            if ("/accommodation-guides".equals(subPath)) {
                AccommodationGuideRequest request = readJsonOrBadRequest(req, resp, AccommodationGuideRequest.class);
                if (request == null) return;
                AccommodationGuideResponse created = accommodationGuideService.createGuide(request);
                auditLogService.record(principal, "ACCOMMODATION_GUIDE_CREATED", "ACCOMMODATION_GUIDE",
                        created.getId() != null ? created.getId().toString() : null,
                        "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("title", created.getTitle()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Accommodation guide created.", created));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Admin endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException | PaymentConflictException | PaymentGatewayException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (DuplicateEmailException ex) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CONFLICT,
                    ApiResponse.error("EMAIL_EXISTS", ex.getMessage()));
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling admin POST request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to complete administrative action."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        Matcher studentStatusMatcher = STUDENT_STATUS_PATTERN.matcher(subPath);
        Matcher consultantStatusMatcher = CONSULTANT_STATUS_PATTERN.matcher(subPath);
        Matcher appStatusMatcher = APPLICATION_STATUS_PATTERN.matcher(subPath);
        Matcher docReviewMatcher = DOCUMENT_REVIEW_PATTERN.matcher(subPath);
        Matcher univMatcher = UNIVERSITY_ID_PATTERN.matcher(subPath);
        Matcher courseMatcher = COURSE_ID_PATTERN.matcher(subPath);
        Matcher scholarshipMatcher = SCHOLARSHIP_ID_PATTERN.matcher(subPath);
        Matcher visaTemplateMatcher = VISA_TEMPLATE_ID_PATTERN.matcher(subPath);
        Matcher appVisaItemMatcher = APPLICATION_VISA_ITEM_PATTERN.matcher(subPath);
        Matcher accommodationMatcher = ACCOMMODATION_ID_PATTERN.matcher(subPath);
        Matcher consultationMatcher = CONSULTATION_ID_PATTERN.matcher(subPath);

        try {
            if (studentStatusMatcher.matches()) {
                UpdateUserStatusRequest body = readJsonOrBadRequest(req, resp, UpdateUserStatusRequest.class);
                if (body == null) return;
                long studentId = ControllerSupport.parsePathId(studentStatusMatcher.group(1));
                UserResponse updated = adminUserService.updateStudentStatus(studentId, body.getStatus(), principal.getId());
                auditLogService.record(principal, "STUDENT_STATUS_UPDATED", "USER",
                        Long.toString(studentId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("status", updated.getStatus()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Student account status updated.", updated));
                return;
            }

            if (consultantStatusMatcher.matches()) {
                UpdateUserStatusRequest body = readJsonOrBadRequest(req, resp, UpdateUserStatusRequest.class);
                if (body == null) return;
                long consultantId = ControllerSupport.parsePathId(consultantStatusMatcher.group(1));
                ConsultantSummaryResponse updated =
                        adminUserService.updateConsultantStatus(consultantId, body.getStatus(), principal.getId());
                auditLogService.record(principal, "CONSULTANT_STATUS_UPDATED", "USER",
                        Long.toString(consultantId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("status", updated.getStatus()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultant account status updated.", updated));
                return;
            }

            if (appStatusMatcher.matches()) {
                UpdateApplicationStatusRequest body = readJsonOrBadRequest(req, resp, UpdateApplicationStatusRequest.class);
                if (body == null) return;
                long applicationId = ControllerSupport.parsePathId(appStatusMatcher.group(1));
                Map<String, Object> result =
                        applicationService.updateAdminApplicationStatus(principal.getId(), applicationId, body);
                auditLogService.record(principal, "APPLICATION_STATUS_UPDATED", "APPLICATION",
                        Long.toString(applicationId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("status", body.getStatus()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Application status updated.", result));
                return;
            }

            if (docReviewMatcher.matches()) {
                ReviewDocumentRequest body = readJsonOrBadRequest(req, resp, ReviewDocumentRequest.class);
                if (body == null) return;
                long documentId = ControllerSupport.parsePathId(docReviewMatcher.group(1));
                ApplicationDocumentResponse reviewed =
                        documentService.reviewDocumentAsAdmin(principal.getId(), documentId, body);
                auditLogService.record(principal, "DOCUMENT_REVIEWED", "APPLICATION_DOCUMENT",
                        Long.toString(documentId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("reviewStatus", reviewed.getReviewStatus()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Document review updated.", reviewed));
                return;
            }

            if (univMatcher.matches()) {
                UniversityRequest body = readJsonOrBadRequest(req, resp, UniversityRequest.class);
                if (body == null) return;
                long universityId = ControllerSupport.parsePathId(univMatcher.group(1));
                UniversityResponse updated = directoryService.updateUniversity(universityId, body);
                auditLogService.record(principal, "UNIVERSITY_UPDATED", "UNIVERSITY",
                        Long.toString(universityId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("name", updated.getName()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("University updated.", updated));
                return;
            }

            if (courseMatcher.matches()) {
                CourseRequest body = readJsonOrBadRequest(req, resp, CourseRequest.class);
                if (body == null) return;
                long courseId = ControllerSupport.parsePathId(courseMatcher.group(1));
                CourseResponse updated = directoryService.updateCourse(courseId, body);
                auditLogService.record(principal, "COURSE_UPDATED", "COURSE",
                        Long.toString(courseId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("courseName", updated.getCourseName()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Course updated.", updated));
                return;
            }

            if (scholarshipMatcher.matches()) {
                ScholarshipRequest body = readJsonOrBadRequest(req, resp, ScholarshipRequest.class);
                if (body == null) return;
                long scholarshipId = ControllerSupport.parsePathId(scholarshipMatcher.group(1));
                ScholarshipResponse updated = directoryService.updateScholarship(scholarshipId, body);
                auditLogService.record(principal, "SCHOLARSHIP_UPDATED", "SCHOLARSHIP",
                        Long.toString(scholarshipId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("title", updated.getTitle()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Scholarship updated.", updated));
                return;
            }

            if (visaTemplateMatcher.matches()) {
                VisaChecklistTemplateRequest body = readJsonOrBadRequest(req, resp, VisaChecklistTemplateRequest.class);
                if (body == null) return;
                long templateId = ControllerSupport.parsePathId(visaTemplateMatcher.group(1));
                VisaChecklistTemplateResponse updated = visaChecklistService.updateTemplate(templateId, body);
                auditLogService.record(principal, "VISA_TEMPLATE_UPDATED", "VISA_CHECKLIST_TEMPLATE",
                        Long.toString(templateId), "SUCCESS", req.getRemoteAddr(),
                        Collections.<String, Object>singletonMap("itemKey", updated.getItemKey()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Visa checklist template updated.", updated));
                return;
            }

            if (appVisaItemMatcher.matches()) {
                UpdateVisaChecklistItemRequest body = readJsonOrBadRequest(req, resp, UpdateVisaChecklistItemRequest.class);
                if (body == null) return;
                long applicationId = ControllerSupport.parsePathId(appVisaItemMatcher.group(1));
                long itemId = ControllerSupport.parsePathId(appVisaItemMatcher.group(2));
                ApplicationVisaChecklistItemResponse updated =
                        visaChecklistService.updateStaffChecklistItem(principal, applicationId, itemId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Visa checklist item updated.", updated));
                return;
            }

            if (accommodationMatcher.matches()) {
                AccommodationGuideRequest body = readJsonOrBadRequest(req, resp, AccommodationGuideRequest.class);
                if (body == null) return;
                long guideId = ControllerSupport.parsePathId(accommodationMatcher.group(1));
                AccommodationGuideResponse updated = accommodationGuideService.updateGuide(guideId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Accommodation guide updated.", updated));
                return;
            }

            if (consultationMatcher.matches()) {
                UpdateConsultationRequest body = readJsonOrBadRequest(req, resp, UpdateConsultationRequest.class);
                if (body == null) return;
                long consultationId = ControllerSupport.parsePathId(consultationMatcher.group(1));
                ConsultationResponse updated =
                        consultationService.updateAdminConsultation(principal.getId(), consultationId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultation updated.", updated));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Admin endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling admin PUT request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to update record."));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        Matcher assignMatcher = APPLICATION_ASSIGN_PATTERN.matcher(subPath);
        Matcher univMatcher = UNIVERSITY_ID_PATTERN.matcher(subPath);
        Matcher courseMatcher = COURSE_ID_PATTERN.matcher(subPath);
        Matcher scholarshipMatcher = SCHOLARSHIP_ID_PATTERN.matcher(subPath);
        Matcher visaTemplateMatcher = VISA_TEMPLATE_ID_PATTERN.matcher(subPath);
        Matcher accommodationMatcher = ACCOMMODATION_ID_PATTERN.matcher(subPath);

        try {
            if (assignMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(assignMatcher.group(1));
                String note = req.getParameter("note");
                Map<String, Object> result =
                        applicationService.removeConsultantAssignment(principal.getId(), applicationId, note);
                auditLogService.record(principal, "CONSULTANT_UNASSIGNED", "APPLICATION",
                        Long.toString(applicationId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultant assignment removed.", result));
                return;
            }

            if (univMatcher.matches()) {
                long universityId = ControllerSupport.parsePathId(univMatcher.group(1));
                directoryService.deleteUniversity(universityId);
                auditLogService.record(principal, "UNIVERSITY_DELETED", "UNIVERSITY",
                        Long.toString(universityId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("University deleted.", Collections.singletonMap("id", Long.valueOf(universityId))));
                return;
            }

            if (courseMatcher.matches()) {
                long courseId = ControllerSupport.parsePathId(courseMatcher.group(1));
                directoryService.deleteCourse(courseId);
                auditLogService.record(principal, "COURSE_DELETED", "COURSE",
                        Long.toString(courseId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Course deleted.", Collections.singletonMap("id", Long.valueOf(courseId))));
                return;
            }

            if (scholarshipMatcher.matches()) {
                long scholarshipId = ControllerSupport.parsePathId(scholarshipMatcher.group(1));
                directoryService.deleteScholarship(scholarshipId);
                auditLogService.record(principal, "SCHOLARSHIP_DELETED", "SCHOLARSHIP",
                        Long.toString(scholarshipId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Scholarship deleted.", Collections.singletonMap("id", Long.valueOf(scholarshipId))));
                return;
            }

            if (visaTemplateMatcher.matches()) {
                long templateId = ControllerSupport.parsePathId(visaTemplateMatcher.group(1));
                visaChecklistService.deleteTemplate(templateId);
                auditLogService.record(principal, "VISA_TEMPLATE_DELETED", "VISA_CHECKLIST_TEMPLATE",
                        Long.toString(templateId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Visa checklist template deleted.", Collections.singletonMap("id", Long.valueOf(templateId))));
                return;
            }

            if (accommodationMatcher.matches()) {
                long guideId = ControllerSupport.parsePathId(accommodationMatcher.group(1));
                accommodationGuideService.deleteGuide(guideId);
                auditLogService.record(principal, "ACCOMMODATION_GUIDE_DELETED", "ACCOMMODATION_GUIDE",
                        Long.toString(guideId), "SUCCESS", req.getRemoteAddr(), null);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Accommodation guide deleted.", Collections.singletonMap("id", Long.valueOf(guideId))));
                return;
            }

            ControllerSupport.writeMethodNotAllowed(resp);
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling admin DELETE request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to delete record."));
        }
    }

    private static <T> T readJsonOrBadRequest(HttpServletRequest req,
                                              HttpServletResponse resp,
                                              Class<T> type) throws IOException {
        try {
            return JsonUtil.readJsonBody(req, type);
        } catch (IllegalArgumentException ex) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.error("INVALID_JSON", ex.getMessage()));
            return null;
        }
    }
}
