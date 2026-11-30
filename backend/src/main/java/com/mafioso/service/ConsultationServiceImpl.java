package com.mafioso.service;

import com.mafioso.dao.ApplicationDAO;
import com.mafioso.dao.ApplicationDAOImpl;
import com.mafioso.dao.ConsultationDAO;
import com.mafioso.dao.ConsultationDAOImpl;
import com.mafioso.dao.UserDAO;
import com.mafioso.dao.UserDAOImpl;
import com.mafioso.dto.ConsultationResponse;
import com.mafioso.dto.CreateConsultationRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.UpdateConsultationRequest;
import com.mafioso.model.Application;
import com.mafioso.model.ApplicationStatus;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Consultation;
import com.mafioso.model.ConsultationMode;
import com.mafioso.model.ConsultationStatus;
import com.mafioso.model.Role;
import com.mafioso.model.User;
import com.mafioso.util.ConsultancyValidationUtil;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.UkServicesValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic for student-consultant consultation scheduling and lifecycle management.
 */
public class ConsultationServiceImpl implements ConsultationService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final ConsultationDAO consultationDao;
    private final ApplicationDAO applicationDao;
    private final UserDAO userDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public ConsultationServiceImpl() {
        this(new ConsultationDAOImpl(), new ApplicationDAOImpl(), new UserDAOImpl(), DatabaseUtil::getConnection);
    }

    public ConsultationServiceImpl(ConsultationDAO consultationDao,
                                   ApplicationDAO applicationDao,
                                   UserDAO userDao,
                                   AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.consultationDao = consultationDao;
        this.applicationDao = applicationDao;
        this.userDao = userDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public PagedResponse<ConsultationResponse> listStudentConsultations(long studentId,
                                                                        String status,
                                                                        int page,
                                                                        int pageSize) throws SQLException {
        ConsultationStatus statusFilter = parseOptionalStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = consultationDao.countByStudentId(connection, studentId, statusFilter);
            List<Consultation> rows = total == 0
                    ? Collections.<Consultation>emptyList()
                    : consultationDao.findByStudentId(connection, studentId, statusFilter, offset, safeSize);
            return new PagedResponse<ConsultationResponse>(toResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public ConsultationResponse bookStudentConsultation(long studentId,
                                                        CreateConsultationRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateCreateConsultation(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted consultation fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                User student = userDao.findByIdAndRole(connection, studentId, Role.STUDENT);
                if (student == null || student.getStatus() == null || !student.getStatus().isActive()) {
                    throw new AuthenticationException("Authenticated student account is not active.");
                }

                Long consultantId = null;
                Long applicationId = request.getApplicationId();
                if (applicationId != null) {
                    Application app = applicationDao.findById(connection, applicationId.longValue());
                    if (app == null) {
                        throw new ResourceNotFoundException("Selected application was not found.");
                    }
                    if (app.getStudentId() == null || app.getStudentId().longValue() != studentId) {
                        throw new ForbiddenException("You cannot link a consultation to another student's application.");
                    }
                    if (app.getStatus() == ApplicationStatus.CANCELLED) {
                        throw new ValidationException("Cannot link consultation to a cancelled application.",
                                Collections.singletonMap("applicationId", "Choose an active study application."));
                    }
                    consultantId = app.getAssignedConsultantId();
                }

                if (consultantId == null) {
                    consultantId = consultationDao.findLatestActiveConsultantForStudent(connection, studentId);
                }

                Map<String, String> scratch = new LinkedHashMap<String, String>();
                Consultation consultation = new Consultation();
                consultation.setStudentId(Long.valueOf(studentId));
                consultation.setConsultantId(consultantId);
                consultation.setApplicationId(applicationId);
                consultation.setTopic(UkServicesValidationUtil.normalizeText(request.getTopic()));
                consultation.setPreferredDate(
                        ConsultancyValidationUtil.parseOptionalDate(request.getPreferredDate(), "preferredDate", scratch));
                consultation.setPreferredTimeSlot(UkServicesValidationUtil.normalizeText(request.getPreferredTimeSlot()));
                consultation.setMode(ConsultationMode.fromString(request.getMode()));
                consultation.setStatus(ConsultationStatus.REQUESTED);
                consultation.setStudentNotes(UkServicesValidationUtil.normalizeText(request.getStudentNotes()));
                consultation.setUpdatedByUserId(Long.valueOf(studentId));

                Consultation created = consultationDao.create(connection, consultation);
                connection.commit();
                return ConsultationResponse.from(created);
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
    public ConsultationResponse cancelStudentConsultation(long studentId, long consultationId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            Consultation existing = consultationDao.findById(connection, consultationId);
            if (existing == null) {
                throw new ResourceNotFoundException("Consultation record not found.");
            }
            if (existing.getStudentId() == null || existing.getStudentId().longValue() != studentId) {
                throw new ForbiddenException("You do not have permission to cancel another student's consultation.");
            }
            if (!existing.getStatus().canStudentCancel()) {
                throw new ConflictException("Only REQUESTED, CONFIRMED, or RESCHEDULED consultations can be cancelled.");
            }
            existing.setStatus(ConsultationStatus.CANCELLED);
            existing.setUpdatedByUserId(Long.valueOf(studentId));
            return ConsultationResponse.from(consultationDao.update(connection, existing));
        }
    }

    @Override
    public PagedResponse<ConsultationResponse> listConsultantConsultations(long consultantId,
                                                                           String search,
                                                                           String status,
                                                                           String dateFrom,
                                                                           String dateTo,
                                                                           int page,
                                                                           int pageSize) throws SQLException {
        ConsultationStatus statusFilter = parseOptionalStatus(status);
        LocalDate from = parseOptionalFilterDate(dateFrom, "dateFrom");
        LocalDate to = parseOptionalFilterDate(dateTo, "dateTo");
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = consultationDao.countByConsultantId(connection, consultantId, search, statusFilter, from, to);
            List<Consultation> rows = total == 0
                    ? Collections.<Consultation>emptyList()
                    : consultationDao.findByConsultantId(
                            connection, consultantId, search, statusFilter, from, to, offset, safeSize);
            return new PagedResponse<ConsultationResponse>(toResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public ConsultationResponse updateConsultantConsultation(AuthenticatedUser principal,
                                                             long consultationId,
                                                             UpdateConsultationRequest request) throws SQLException {
        if (principal == null || principal.getRole() == Role.STUDENT) {
            throw new ForbiddenException("Staff access is required.");
        }

        Map<String, String> fieldErrors =
                UkServicesValidationUtil.validateUpdateConsultation(request, principal.getRole());
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted consultation fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            Consultation existing = consultationDao.findById(connection, consultationId);
            if (existing == null) {
                throw new ResourceNotFoundException("Consultation record not found.");
            }
            if (principal.getRole() == Role.CONSULTANT) {
                if (existing.getConsultantId() == null
                        || existing.getConsultantId().longValue() != principal.getId()) {
                    throw new ForbiddenException(
                            "You do not have permission to update a consultation not assigned to you.");
                }
            }
            applyStaffUpdates(existing, request, principal.getId(), false, connection);
            return ConsultationResponse.from(consultationDao.update(connection, existing));
        }
    }

    @Override
    public PagedResponse<ConsultationResponse> listAdminConsultations(String search,
                                                                      String status,
                                                                      String mode,
                                                                      Long consultantId,
                                                                      boolean unassignedOnly,
                                                                      String dateFrom,
                                                                      String dateTo,
                                                                      int page,
                                                                      int pageSize) throws SQLException {
        ConsultationStatus statusFilter = parseOptionalStatus(status);
        ConsultationMode modeFilter = parseOptionalMode(mode);
        LocalDate from = parseOptionalFilterDate(dateFrom, "dateFrom");
        LocalDate to = parseOptionalFilterDate(dateTo, "dateTo");
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = consultationDao.countAll(
                    connection, search, statusFilter, modeFilter, consultantId, unassignedOnly, from, to);
            List<Consultation> rows = total == 0
                    ? Collections.<Consultation>emptyList()
                    : consultationDao.findAll(
                            connection, search, statusFilter, modeFilter, consultantId, unassignedOnly, from, to, offset, safeSize);
            return new PagedResponse<ConsultationResponse>(toResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public ConsultationResponse updateAdminConsultation(long adminId,
                                                        long consultationId,
                                                        UpdateConsultationRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateUpdateConsultation(request, Role.ADMIN);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted consultation fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            Consultation existing = consultationDao.findById(connection, consultationId);
            if (existing == null) {
                throw new ResourceNotFoundException("Consultation record not found.");
            }
            applyStaffUpdates(existing, request, adminId, true, connection);
            return ConsultationResponse.from(consultationDao.update(connection, existing));
        }
    }

    private void applyStaffUpdates(Consultation target,
                                   UpdateConsultationRequest req,
                                   long actorId,
                                   boolean allowConsultantReassign,
                                   Connection connection) throws SQLException {
        if (allowConsultantReassign && req.getConsultantId() != null) {
            User consultant = userDao.findByIdAndRole(connection, req.getConsultantId().longValue(), Role.CONSULTANT);
            if (consultant == null || consultant.getStatus() == null || !consultant.getStatus().isActive()) {
                throw new ValidationException("Selected consultant must be an active consultant account.",
                        Collections.singletonMap("consultantId", "Select an active consultant."));
            }
            target.setConsultantId(req.getConsultantId());
        }

        String statusRaw = UkServicesValidationUtil.normalizeText(req.getStatus());
        if (statusRaw != null) {
            target.setStatus(ConsultationStatus.fromString(statusRaw));
        }

        Map<String, String> scratch = new LinkedHashMap<String, String>();
        LocalDate newDate = ConsultancyValidationUtil.parseOptionalDate(req.getPreferredDate(), "preferredDate", scratch);
        if (newDate != null) {
            target.setPreferredDate(newDate);
        }
        String newSlot = UkServicesValidationUtil.normalizeText(req.getPreferredTimeSlot());
        if (newSlot != null) {
            target.setPreferredTimeSlot(newSlot);
        }
        String modeRaw = UkServicesValidationUtil.normalizeText(req.getMode());
        if (modeRaw != null) {
            target.setMode(ConsultationMode.fromString(modeRaw));
        }
        if (req.getMeetingLink() != null) {
            target.setMeetingLink(UkServicesValidationUtil.normalizeText(req.getMeetingLink()));
        }
        if (req.getLocationDetails() != null) {
            target.setLocationDetails(UkServicesValidationUtil.normalizeText(req.getLocationDetails()));
        }
        if (req.getConsultantNotes() != null) {
            target.setConsultantNotes(UkServicesValidationUtil.normalizeText(req.getConsultantNotes()));
        }
        target.setUpdatedByUserId(Long.valueOf(actorId));
    }

    private static ConsultationStatus parseOptionalStatus(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return ConsultationStatus.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid consultation status filter.",
                    Collections.singletonMap("status", ex.getMessage()));
        }
    }

    private static ConsultationMode parseOptionalMode(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return ConsultationMode.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid consultation mode filter.",
                    Collections.singletonMap("mode", ex.getMessage()));
        }
    }

    private static LocalDate parseOptionalFilterDate(String raw, String field) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        LocalDate parsed = ConsultancyValidationUtil.parseOptionalDate(raw, field, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Invalid date filter.", errors);
        }
        return parsed;
    }

    private static int normalizePageSize(int requested) {
        if (requested <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, MAX_PAGE_SIZE);
    }

    private static List<ConsultationResponse> toResponses(List<Consultation> rows) {
        List<ConsultationResponse> list = new ArrayList<ConsultationResponse>(rows.size());
        for (Consultation row : rows) {
            list.add(ConsultationResponse.from(row));
        }
        return list;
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
