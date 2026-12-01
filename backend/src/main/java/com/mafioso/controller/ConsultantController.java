package com.mafioso.controller;

import com.mafioso.dto.ApiResponse;
import com.mafioso.dto.ApplicationDocumentResponse;
import com.mafioso.dto.ApplicationResponse;
import com.mafioso.dto.ApplicationVisaChecklistItemResponse;
import com.mafioso.dto.ApplicationVisaChecklistResponse;
import com.mafioso.dto.AssignedStudentSummaryResponse;
import com.mafioso.dto.ConsultationResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.dto.ReviewDocumentRequest;
import com.mafioso.dto.UpdateApplicationStatusRequest;
import com.mafioso.dto.UpdateConsultationRequest;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.model.AuthenticatedUser;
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
import com.mafioso.service.ForbiddenException;
import com.mafioso.service.PaymentConflictException;
import com.mafioso.service.PaymentGatewayException;
import com.mafioso.service.PaymentReceiptService;
import com.mafioso.service.PaymentReceiptServiceImpl;
import com.mafioso.service.PaymentService;
import com.mafioso.service.PaymentServiceImpl;
import com.mafioso.service.ResourceNotFoundException;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Protected staff endpoints under {@code /api/v1/consultant/*}.
 * Consultants only access students and applications actively assigned to them.
 */
@WebServlet(name = "ConsultantController", urlPatterns = {"/api/v1/consultant/*"})
public class ConsultantController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ConsultantController.class.getName());

    private static final Pattern ASSIGNED_STUDENT_ID_PATTERN = Pattern.compile("^/assigned-students/(\\d+)$");
    private static final Pattern APPLICATION_ID_PATTERN = Pattern.compile("^/applications/(\\d+)$");
    private static final Pattern APPLICATION_STATUS_PATTERN = Pattern.compile("^/applications/(\\d+)/status$");
    private static final Pattern APPLICATION_VISA_PATTERN = Pattern.compile("^/applications/(\\d+)/visa-checklist$");
    private static final Pattern APPLICATION_VISA_ITEM_PATTERN =
            Pattern.compile("^/applications/(\\d+)/visa-checklist/(\\d+)$");
    private static final Pattern CONSULTATION_ID_PATTERN = Pattern.compile("^/consultations/(\\d+)$");
    private static final Pattern DOCUMENT_REVIEW_PATTERN = Pattern.compile("^/documents/(\\d+)/review$");
    private static final Pattern PAYMENT_ID_PATTERN = Pattern.compile("^/payments/(\\d+)$");
    private static final Pattern PAYMENT_RECEIPT_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt$");
    private static final Pattern PAYMENT_RECEIPT_DOWNLOAD_PATTERN = Pattern.compile("^/payments/(\\d+)/receipt/download$");

    private final transient ApplicationService applicationService;
    private final transient DocumentService documentService;
    private final transient PaymentService paymentService;
    private final transient PaymentReceiptService paymentReceiptService;
    private final transient VisaChecklistService visaChecklistService;
    private final transient ConsultationService consultationService;
    private final transient AuditLogService auditLogService;

    public ConsultantController() {
        this(
                new ApplicationServiceImpl(),
                new DocumentServiceImpl(),
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new VisaChecklistServiceImpl(),
                new ConsultationServiceImpl(),
                new AuditLogServiceImpl()
        );
    }

    public ConsultantController(ApplicationService applicationService, DocumentService documentService) {
        this(
                applicationService,
                documentService,
                new PaymentServiceImpl(),
                new PaymentReceiptServiceImpl(),
                new VisaChecklistServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public ConsultantController(ApplicationService applicationService,
                                DocumentService documentService,
                                PaymentService paymentService,
                                PaymentReceiptService paymentReceiptService) {
        this(
                applicationService,
                documentService,
                paymentService,
                paymentReceiptService,
                new VisaChecklistServiceImpl(),
                new ConsultationServiceImpl()
        );
    }

    public ConsultantController(ApplicationService applicationService,
                                DocumentService documentService,
                                PaymentService paymentService,
                                PaymentReceiptService paymentReceiptService,
                                VisaChecklistService visaChecklistService,
                                ConsultationService consultationService) {
        this(
                applicationService,
                documentService,
                paymentService,
                paymentReceiptService,
                visaChecklistService,
                consultationService,
                new AuditLogServiceImpl()
        );
    }

    public ConsultantController(ApplicationService applicationService,
                                DocumentService documentService,
                                PaymentService paymentService,
                                PaymentReceiptService paymentReceiptService,
                                VisaChecklistService visaChecklistService,
                                ConsultationService consultationService,
                                AuditLogService auditLogService) {
        this.applicationService = applicationService;
        this.documentService = documentService;
        this.paymentService = paymentService;
        this.paymentReceiptService = paymentReceiptService;
        this.visaChecklistService = visaChecklistService;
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
                Map<String, Object> dashboard = applicationService.getConsultantDashboard(principal.getId());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(dashboard));
                return;
            }

            if ("/assigned-students".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                PagedResponse<AssignedStudentSummaryResponse> paged =
                        applicationService.listConsultantAssignedStudents(principal.getId(), search, page, pageSize);

                Map<String, Object> payload = new LinkedHashMap<String, Object>();
                payload.put("assignmentTrackingAvailable", Boolean.TRUE);
                payload.put("items", paged.getItems());
                payload.put("page", Integer.valueOf(paged.getPage()));
                payload.put("pageSize", Integer.valueOf(paged.getPageSize()));
                payload.put("totalItems", Long.valueOf(paged.getTotalItems()));
                payload.put("totalPages", Integer.valueOf(paged.getTotalPages()));
                payload.put("hasNext", Boolean.valueOf(paged.isHasNext()));
                payload.put("hasPrevious", Boolean.valueOf(paged.isHasPrevious()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payload));
                return;
            }

            Matcher studentMatcher = ASSIGNED_STUDENT_ID_PATTERN.matcher(subPath);
            if (studentMatcher.matches()) {
                long studentId = ControllerSupport.parsePathId(studentMatcher.group(1));
                Map<String, Object> detail =
                        applicationService.getConsultantAssignedStudentDetail(principal.getId(), studentId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/applications".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int pageSize = ControllerSupport.parsePositiveInt(req.getParameter("pageSize"), 10, "pageSize");
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                PagedResponse<ApplicationResponse> result =
                        applicationService.listConsultantApplications(principal.getId(), search, status, page, pageSize);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher appMatcher = APPLICATION_ID_PATTERN.matcher(subPath);
            if (appMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(appMatcher.group(1));
                Map<String, Object> detail =
                        applicationService.getConsultantApplicationDetail(principal.getId(), applicationId);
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

            Matcher visaMatcher = APPLICATION_VISA_PATTERN.matcher(subPath);
            if (visaMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(visaMatcher.group(1));
                ApplicationVisaChecklistResponse checklist =
                        visaChecklistService.getStaffApplicationChecklist(principal, applicationId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(checklist));
                return;
            }

            if ("/consultations".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 10);
                String search = req.getParameter("search");
                String status = req.getParameter("status");
                String dateFrom = req.getParameter("dateFrom");
                String dateTo = req.getParameter("dateTo");
                PagedResponse<ConsultationResponse> result = consultationService.listConsultantConsultations(
                        principal.getId(), search, status, dateFrom, dateTo, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Consultant endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException | PaymentConflictException | PaymentGatewayException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling consultant GET request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to load consultant workspace."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        Matcher statusMatcher = APPLICATION_STATUS_PATTERN.matcher(subPath);
        Matcher docReviewMatcher = DOCUMENT_REVIEW_PATTERN.matcher(subPath);
        Matcher visaItemMatcher = APPLICATION_VISA_ITEM_PATTERN.matcher(subPath);
        Matcher consultationMatcher = CONSULTATION_ID_PATTERN.matcher(subPath);

        try {
            if (statusMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(statusMatcher.group(1));
                UpdateApplicationStatusRequest body =
                        ControllerSupport.readJsonOrBadRequest(req, resp, UpdateApplicationStatusRequest.class);
                if (body == null) {
                    return;
                }
                Map<String, Object> result =
                        applicationService.updateConsultantApplicationStatus(principal.getId(), applicationId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Application status updated.", result));
                return;
            }

            if (docReviewMatcher.matches()) {
                long documentId = ControllerSupport.parsePathId(docReviewMatcher.group(1));
                ReviewDocumentRequest body =
                        ControllerSupport.readJsonOrBadRequest(req, resp, ReviewDocumentRequest.class);
                if (body == null) {
                    return;
                }
                ApplicationDocumentResponse reviewed =
                        documentService.reviewDocumentAsConsultant(principal.getId(), documentId, body);
                auditLogService.record(
                        principal,
                        "DOCUMENT_REVIEWED",
                        "APPLICATION_DOCUMENT",
                        Long.toString(documentId),
                        "SUCCESS",
                        req.getRemoteAddr(),
                        java.util.Collections.<String, Object>singletonMap("reviewStatus", reviewed.getReviewStatus())
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Document review updated.", reviewed));
                return;
            }

            if (visaItemMatcher.matches()) {
                long applicationId = ControllerSupport.parsePathId(visaItemMatcher.group(1));
                long itemId = ControllerSupport.parsePathId(visaItemMatcher.group(2));
                UpdateVisaChecklistItemRequest body =
                        ControllerSupport.readJsonOrBadRequest(req, resp, UpdateVisaChecklistItemRequest.class);
                if (body == null) {
                    return;
                }
                ApplicationVisaChecklistItemResponse updated = visaChecklistService.updateStaffChecklistItem(
                        principal, applicationId, itemId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Visa checklist item updated.", updated));
                return;
            }

            if (consultationMatcher.matches()) {
                long consultationId = ControllerSupport.parsePathId(consultationMatcher.group(1));
                UpdateConsultationRequest body =
                        ControllerSupport.readJsonOrBadRequest(req, resp, UpdateConsultationRequest.class);
                if (body == null) {
                    return;
                }
                ConsultationResponse updated = consultationService.updateConsultantConsultation(
                        principal, consultationId, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                        ApiResponse.ok("Consultation updated.", updated));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Consultant endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException
                | ConflictException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling consultant PUT request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to update consultant record."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }
}
