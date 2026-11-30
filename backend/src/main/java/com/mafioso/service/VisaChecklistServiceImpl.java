package com.mafioso.service;

import com.mafioso.dao.ApplicationDAO;
import com.mafioso.dao.ApplicationDAOImpl;
import com.mafioso.dao.VisaChecklistDAO;
import com.mafioso.dao.VisaChecklistDAOImpl;
import com.mafioso.dto.ApplicationVisaChecklistItemResponse;
import com.mafioso.dto.ApplicationVisaChecklistResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.dto.VisaChecklistTemplateRequest;
import com.mafioso.dto.VisaChecklistTemplateResponse;
import com.mafioso.model.Application;
import com.mafioso.model.ApplicationVisaChecklistItem;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.Role;
import com.mafioso.model.VisaChecklistStatus;
import com.mafioso.model.VisaChecklistTemplate;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.UkServicesValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Business logic for UK Student Visa checklist templates and application-linked tracking.
 */
public class VisaChecklistServiceImpl implements VisaChecklistService {

    private static final String GOV_UK_DISCLAIMER =
            "Visa checklist requirements follow official GOV.UK Student Visa guidance and are subject to UKVI updates. "
                    + "MAFIOSO provides advisory verification only and does not guarantee visa approval.";

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private final VisaChecklistDAO visaChecklistDao;
    private final ApplicationDAO applicationDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public VisaChecklistServiceImpl() {
        this(new VisaChecklistDAOImpl(), new ApplicationDAOImpl(), DatabaseUtil::getConnection);
    }

    public VisaChecklistServiceImpl(VisaChecklistDAO visaChecklistDao,
                                    ApplicationDAO applicationDao,
                                    AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.visaChecklistDao = visaChecklistDao;
        this.applicationDao = applicationDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public PagedResponse<VisaChecklistTemplateResponse> listAdminTemplates(String search,
                                                                           String status,
                                                                           int page,
                                                                           int pageSize) throws SQLException {
        PublishStatus statusFilter = parseOptionalPublishStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = visaChecklistDao.countTemplates(connection, search, statusFilter);
            List<VisaChecklistTemplate> rows = total == 0
                    ? Collections.<VisaChecklistTemplate>emptyList()
                    : visaChecklistDao.findAllTemplates(connection, search, statusFilter, offset, safeSize);
            List<VisaChecklistTemplateResponse> dtos = new ArrayList<VisaChecklistTemplateResponse>(rows.size());
            for (VisaChecklistTemplate row : rows) {
                dtos.add(VisaChecklistTemplateResponse.from(row));
            }
            return new PagedResponse<VisaChecklistTemplateResponse>(dtos, safePage, safeSize, total);
        }
    }

    @Override
    public VisaChecklistTemplateResponse createTemplate(VisaChecklistTemplateRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateVisaTemplate(request, true);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted visa template fields.", fieldErrors);
        }

        String normalizedKey = UkServicesValidationUtil.normalizeText(request.getItemKey()).toUpperCase(Locale.ROOT);
        try (Connection connection = connectionSupplier.get()) {
            VisaChecklistTemplate existing = visaChecklistDao.findTemplateByKey(connection, normalizedKey);
            if (existing != null) {
                throw new ConflictException("A visa checklist template with this key already exists.");
            }
            VisaChecklistTemplate tpl = buildTemplateEntity(new VisaChecklistTemplate(), request, normalizedKey);
            return VisaChecklistTemplateResponse.from(visaChecklistDao.createTemplate(connection, tpl));
        }
    }

    @Override
    public VisaChecklistTemplateResponse updateTemplate(long templateId,
                                                        VisaChecklistTemplateRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateVisaTemplate(request, false);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted visa template fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            VisaChecklistTemplate existing = visaChecklistDao.findTemplateById(connection, templateId);
            if (existing == null) {
                throw new ResourceNotFoundException("Visa checklist template not found.");
            }
            String rawKey = UkServicesValidationUtil.normalizeText(request.getItemKey());
            String normalizedKey = rawKey == null ? existing.getItemKey() : rawKey.toUpperCase(Locale.ROOT);
            VisaChecklistTemplate duplicate = visaChecklistDao.findTemplateByKey(connection, normalizedKey);
            if (duplicate != null && duplicate.getId().longValue() != templateId) {
                throw new ConflictException("Another visa checklist template already uses this key.");
            }
            VisaChecklistTemplate updated = buildTemplateEntity(existing, request, normalizedKey);
            return VisaChecklistTemplateResponse.from(visaChecklistDao.updateTemplate(connection, updated));
        }
    }

    @Override
    public void deleteTemplate(long templateId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            if (!visaChecklistDao.deleteTemplateById(connection, templateId)) {
                throw new ResourceNotFoundException("Visa checklist template not found.");
            }
        }
    }

    @Override
    public ApplicationVisaChecklistResponse getStudentApplicationChecklist(long studentId,
                                                                           long applicationId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Application app = loadOwnedApplication(connection, studentId, applicationId);
                visaChecklistDao.initializeApplicationChecklistFromActiveTemplates(connection, applicationId);
                List<ApplicationVisaChecklistItem> items =
                        visaChecklistDao.findItemsByApplicationId(connection, applicationId);
                connection.commit();
                return buildChecklistSummary(app, items);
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

    @Override
    public ApplicationVisaChecklistItemResponse updateStudentChecklistItem(long studentId,
                                                                           long applicationId,
                                                                           long itemId,
                                                                           UpdateVisaChecklistItemRequest request) throws SQLException {
        if (request != null && request.getStatus() != null) {
            try {
                VisaChecklistStatus requested = VisaChecklistStatus.fromString(request.getStatus());
                if (!requested.isStudentAllowedTarget()) {
                    throw new ForbiddenException(
                            "Students cannot mark checklist items as VERIFIED or NOT_APPLICABLE.");
                }
            } catch (IllegalArgumentException ignored) {
                // Handled by validateVisaChecklistItemUpdate below
            }
        }

        Map<String, String> fieldErrors =
                UkServicesValidationUtil.validateVisaChecklistItemUpdate(request, Role.STUDENT);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted checklist fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                loadOwnedApplication(connection, studentId, applicationId);
                ApplicationVisaChecklistItem item = visaChecklistDao.findItemById(connection, itemId);
                if (item == null || item.getApplicationId().longValue() != applicationId) {
                    throw new ResourceNotFoundException("Visa checklist item not found for this application.");
                }
                if (item.getStatus() == VisaChecklistStatus.VERIFIED) {
                    throw new ConflictException(
                            "Verified checklist items cannot be altered by the student. Contact your consultant.");
                }

                item.setStatus(VisaChecklistStatus.fromString(request.getStatus()));
                if (request.getStudentNotes() != null) {
                    item.setStudentNotes(UkServicesValidationUtil.normalizeText(request.getStudentNotes()));
                }
                item.setUpdatedByUserId(Long.valueOf(studentId));

                ApplicationVisaChecklistItem updated = visaChecklistDao.updateItem(connection, item);
                connection.commit();
                return ApplicationVisaChecklistItemResponse.from(updated);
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

    @Override
    public ApplicationVisaChecklistResponse getStaffApplicationChecklist(AuthenticatedUser principal,
                                                                         long applicationId) throws SQLException {
        if (principal == null || principal.getRole() == Role.STUDENT) {
            throw new ForbiddenException("Staff access is required.");
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                Application app = loadStaffAuthorizedApplication(connection, principal, applicationId);
                visaChecklistDao.initializeApplicationChecklistFromActiveTemplates(connection, applicationId);
                List<ApplicationVisaChecklistItem> items =
                        visaChecklistDao.findItemsByApplicationId(connection, applicationId);
                connection.commit();
                return buildChecklistSummary(app, items);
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

    @Override
    public ApplicationVisaChecklistItemResponse updateStaffChecklistItem(AuthenticatedUser principal,
                                                                         long applicationId,
                                                                         long itemId,
                                                                         UpdateVisaChecklistItemRequest request) throws SQLException {
        if (principal == null || principal.getRole() == Role.STUDENT) {
            throw new ForbiddenException("Staff access is required.");
        }

        Map<String, String> fieldErrors =
                UkServicesValidationUtil.validateVisaChecklistItemUpdate(request, principal.getRole());
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted checklist fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                loadStaffAuthorizedApplication(connection, principal, applicationId);
                ApplicationVisaChecklistItem item = visaChecklistDao.findItemById(connection, itemId);
                if (item == null || item.getApplicationId().longValue() != applicationId) {
                    throw new ResourceNotFoundException("Visa checklist item not found for this application.");
                }

                VisaChecklistStatus nextStatus = VisaChecklistStatus.fromString(request.getStatus());
                item.setStatus(nextStatus);
                if (request.getConsultantNotes() != null) {
                    item.setConsultantNotes(UkServicesValidationUtil.normalizeText(request.getConsultantNotes()));
                }
                item.setUpdatedByUserId(Long.valueOf(principal.getId()));
                if (nextStatus == VisaChecklistStatus.VERIFIED) {
                    item.setVerifiedByUserId(Long.valueOf(principal.getId()));
                    item.setVerifiedAt(Instant.now());
                } else {
                    item.setVerifiedByUserId(null);
                    item.setVerifiedAt(null);
                }

                ApplicationVisaChecklistItem updated = visaChecklistDao.updateItem(connection, item);
                connection.commit();
                return ApplicationVisaChecklistItemResponse.from(updated);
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

    private Application loadOwnedApplication(Connection connection, long studentId, long applicationId) throws SQLException {
        Application app = applicationDao.findById(connection, applicationId);
        if (app == null) {
            throw new ResourceNotFoundException("Application not found.");
        }
        if (app.getStudentId() == null || app.getStudentId().longValue() != studentId) {
            throw new ForbiddenException("You do not have permission to access another student's visa checklist.");
        }
        return app;
    }

    private Application loadStaffAuthorizedApplication(Connection connection,
                                                       AuthenticatedUser principal,
                                                       long applicationId) throws SQLException {
        Application app = applicationDao.findById(connection, applicationId);
        if (app == null) {
            throw new ResourceNotFoundException("Application not found.");
        }
        if (principal.getRole() == Role.CONSULTANT) {
            if (app.getAssignedConsultantId() == null
                    || app.getAssignedConsultantId().longValue() != principal.getId()) {
                throw new ForbiddenException(
                        "You do not have permission to access the visa checklist for an unassigned application.");
            }
        }
        return app;
    }

    private static ApplicationVisaChecklistResponse buildChecklistSummary(Application app,
                                                                          List<ApplicationVisaChecklistItem> items) {
        int pending = 0;
        int inProgress = 0;
        int submitted = 0;
        int verified = 0;
        int notApplicable = 0;

        List<ApplicationVisaChecklistItemResponse> itemDtos =
                new ArrayList<ApplicationVisaChecklistItemResponse>(items.size());
        for (ApplicationVisaChecklistItem item : items) {
            itemDtos.add(ApplicationVisaChecklistItemResponse.from(item));
            switch (item.getStatus()) {
                case PENDING:
                    pending++;
                    break;
                case IN_PROGRESS:
                    inProgress++;
                    break;
                case SUBMITTED:
                    submitted++;
                    break;
                case VERIFIED:
                    verified++;
                    break;
                case NOT_APPLICABLE:
                    notApplicable++;
                    break;
                default:
                    break;
            }
        }

        int total = items.size();
        int applicable = Math.max(0, total - notApplicable);
        int progressPercent = applicable == 0
                ? 0
                : (int) Math.round(((submitted + verified) * 100.0) / applicable);
        int verifiedPercent = applicable == 0
                ? 0
                : (int) Math.round((verified * 100.0) / applicable);

        ApplicationVisaChecklistResponse summary = new ApplicationVisaChecklistResponse();
        summary.setApplicationId(app.getId());
        summary.setReferenceNumber(app.getReferenceNumber());
        summary.setTotalItems(total);
        summary.setApplicableCount(applicable);
        summary.setPendingCount(pending);
        summary.setInProgressCount(inProgress);
        summary.setSubmittedCount(submitted);
        summary.setVerifiedCount(verified);
        summary.setNotApplicableCount(notApplicable);
        summary.setProgressPercent(progressPercent);
        summary.setVerifiedPercent(verifiedPercent);
        summary.setGuidanceDisclaimer(GOV_UK_DISCLAIMER);
        summary.setItems(itemDtos);
        return summary;
    }

    private static VisaChecklistTemplate buildTemplateEntity(VisaChecklistTemplate target,
                                                             VisaChecklistTemplateRequest req,
                                                             String normalizedKey) {
        Map<String, String> scratch = new LinkedHashMap<String, String>();
        target.setItemKey(normalizedKey);
        target.setItemTitle(UkServicesValidationUtil.normalizeText(req.getItemTitle()));
        target.setCategory(UkServicesValidationUtil.normalizeText(req.getCategory()));
        target.setDescription(UkServicesValidationUtil.normalizeText(req.getDescription()));
        target.setOfficialGuidanceUrl(UkServicesValidationUtil.normalizeText(req.getOfficialGuidanceUrl()));
        target.setRequired(req.getRequired() == null ? true : req.getRequired().booleanValue());
        target.setDisplayOrder(req.getDisplayOrder() == null ? 1 : req.getDisplayOrder().intValue());
        target.setStatus(UkServicesValidationUtil.parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, scratch));
        return target;
    }

    private static PublishStatus parseOptionalPublishStatus(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return PublishStatus.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid status filter.",
                    Collections.singletonMap("status", ex.getMessage()));
        }
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve original exception
        }
    }

    private static void restoreAutoCommitQuietly(Connection connection, boolean originalAutoCommit) {
        try {
            connection.setAutoCommit(originalAutoCommit);
        } catch (SQLException ignored) {
            // Connection closing next
        }
    }
}
