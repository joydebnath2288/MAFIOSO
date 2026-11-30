package com.mafioso.dao;

import com.mafioso.model.Consultation;
import com.mafioso.model.ConsultationMode;
import com.mafioso.model.ConsultationStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link ConsultationDAO}.
 */
public class ConsultationDAOImpl implements ConsultationDAO {

    private static final String BASE_SELECT =
            "SELECT c.id, c.student_id, s.full_name AS student_name, s.email AS student_email, "
                    + "s.phone_number AS student_phone, c.consultant_id, "
                    + "con.full_name AS consultant_name, con.email AS consultant_email, "
                    + "c.application_id, a.reference_number AS application_reference, "
                    + "c.topic, c.preferred_date, c.preferred_time_slot, c.mode, c.status, "
                    + "c.student_notes, c.consultant_notes, c.meeting_link, c.location_details, "
                    + "c.updated_by_user_id, c.created_at, c.updated_at "
                    + "FROM consultations c "
                    + "INNER JOIN users s ON s.id = c.student_id "
                    + "LEFT JOIN users con ON con.id = c.consultant_id "
                    + "LEFT JOIN applications a ON a.id = c.application_id ";

    @Override
    public Consultation create(Connection connection, Consultation c) throws SQLException {
        String sql = "INSERT INTO consultations ("
                + "student_id, consultant_id, application_id, topic, preferred_date, preferred_time_slot, "
                + "mode, status, student_notes, consultant_notes, meeting_link, location_details, updated_by_user_id"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, c.getStudentId().longValue());
            JdbcDaoHelper.setNullableLong(stmt, 2, c.getConsultantId());
            JdbcDaoHelper.setNullableLong(stmt, 3, c.getApplicationId());
            stmt.setString(4, c.getTopic());
            stmt.setDate(5, Date.valueOf(c.getPreferredDate()));
            stmt.setString(6, c.getPreferredTimeSlot());
            stmt.setString(7, c.getMode().name());
            stmt.setString(8, c.getStatus().name());
            JdbcDaoHelper.setNullableString(stmt, 9, c.getStudentNotes());
            JdbcDaoHelper.setNullableString(stmt, 10, c.getConsultantNotes());
            JdbcDaoHelper.setNullableString(stmt, 11, c.getMeetingLink());
            JdbcDaoHelper.setNullableString(stmt, 12, c.getLocationDetails());
            JdbcDaoHelper.setNullableLong(stmt, 13, c.getUpdatedByUserId());

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted consultation row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated consultation ID");
                }
                return findById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public Consultation update(Connection connection, Consultation c) throws SQLException {
        String sql = "UPDATE consultations SET "
                + "consultant_id = ?, preferred_date = ?, preferred_time_slot = ?, mode = ?, "
                + "status = ?, consultant_notes = ?, meeting_link = ?, location_details = ?, "
                + "updated_by_user_id = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            JdbcDaoHelper.setNullableLong(stmt, 1, c.getConsultantId());
            stmt.setDate(2, Date.valueOf(c.getPreferredDate()));
            stmt.setString(3, c.getPreferredTimeSlot());
            stmt.setString(4, c.getMode().name());
            stmt.setString(5, c.getStatus().name());
            JdbcDaoHelper.setNullableString(stmt, 6, c.getConsultantNotes());
            JdbcDaoHelper.setNullableString(stmt, 7, c.getMeetingLink());
            JdbcDaoHelper.setNullableString(stmt, 8, c.getLocationDetails());
            JdbcDaoHelper.setNullableLong(stmt, 9, c.getUpdatedByUserId());
            stmt.setLong(10, c.getId().longValue());
            stmt.executeUpdate();
        }
        return findById(connection, c.getId().longValue());
    }

    @Override
    public Consultation findById(Connection connection, long consultationId) throws SQLException {
        String sql = BASE_SELECT + "WHERE c.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, consultationId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<Consultation> findByStudentId(Connection connection,
                                              long studentId,
                                              ConsultationStatus statusFilter,
                                              int offset,
                                              int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE c.student_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(studentId));
        if (statusFilter != null) {
            sql.append("AND c.status = ? ");
            params.add(statusFilter.name());
        }
        sql.append("ORDER BY c.preferred_date DESC, c.id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));
        return queryList(connection, sql.toString(), params);
    }

    @Override
    public long countByStudentId(Connection connection, long studentId, ConsultationStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM consultations c WHERE c.student_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(studentId));
        if (statusFilter != null) {
            sql.append("AND c.status = ? ");
            params.add(statusFilter.name());
        }
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<Consultation> findByConsultantId(Connection connection,
                                                 long consultantId,
                                                 String search,
                                                 ConsultationStatus statusFilter,
                                                 LocalDate dateFrom,
                                                 LocalDate dateTo,
                                                 int offset,
                                                 int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE c.consultant_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(consultantId));
        appendStaffFilters(sql, params, search, statusFilter, null, dateFrom, dateTo);
        sql.append("ORDER BY c.preferred_date ASC, c.id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));
        return queryList(connection, sql.toString(), params);
    }

    @Override
    public long countByConsultantId(Connection connection,
                                    long consultantId,
                                    String search,
                                    ConsultationStatus statusFilter,
                                    LocalDate dateFrom,
                                    LocalDate dateTo) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total FROM consultations c INNER JOIN users s ON s.id = c.student_id "
                        + "LEFT JOIN applications a ON a.id = c.application_id WHERE c.consultant_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(consultantId));
        appendStaffFilters(sql, params, search, statusFilter, null, dateFrom, dateTo);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<Consultation> findAll(Connection connection,
                                      String search,
                                      ConsultationStatus statusFilter,
                                      ConsultationMode modeFilter,
                                      Long consultantId,
                                      boolean unassignedOnly,
                                      LocalDate dateFrom,
                                      LocalDate dateTo,
                                      int offset,
                                      int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        if (unassignedOnly) {
            sql.append("AND c.consultant_id IS NULL ");
        } else if (consultantId != null) {
            sql.append("AND c.consultant_id = ? ");
            params.add(consultantId);
        }
        appendStaffFilters(sql, params, search, statusFilter, modeFilter, dateFrom, dateTo);
        sql.append("ORDER BY c.preferred_date DESC, c.id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));
        return queryList(connection, sql.toString(), params);
    }

    @Override
    public long countAll(Connection connection,
                         String search,
                         ConsultationStatus statusFilter,
                         ConsultationMode modeFilter,
                         Long consultantId,
                         boolean unassignedOnly,
                         LocalDate dateFrom,
                         LocalDate dateTo) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total FROM consultations c INNER JOIN users s ON s.id = c.student_id "
                        + "LEFT JOIN applications a ON a.id = c.application_id WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        if (unassignedOnly) {
            sql.append("AND c.consultant_id IS NULL ");
        } else if (consultantId != null) {
            sql.append("AND c.consultant_id = ? ");
            params.add(consultantId);
        }
        appendStaffFilters(sql, params, search, statusFilter, modeFilter, dateFrom, dateTo);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public Long findLatestActiveConsultantForStudent(Connection connection, long studentId) throws SQLException {
        String sql = "SELECT ca.consultant_id FROM consultant_assignments ca "
                + "INNER JOIN users u ON u.id = ca.consultant_id "
                + "WHERE ca.student_id = ? AND ca.is_active = 1 AND u.status = 'ACTIVE' AND u.role = 'CONSULTANT' "
                + "ORDER BY ca.assigned_at DESC, ca.id DESC LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    long id = rs.getLong("consultant_id");
                    return rs.wasNull() ? null : Long.valueOf(id);
                }
            }
        }
        return null;
    }

    private List<Consultation> queryList(Connection connection, String sql, List<Object> params) throws SQLException {
        List<Consultation> items = new ArrayList<Consultation>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            JdbcDaoHelper.bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    private static void appendStaffFilters(StringBuilder sql,
                                           List<Object> params,
                                           String search,
                                           ConsultationStatus statusFilter,
                                           ConsultationMode modeFilter,
                                           LocalDate dateFrom,
                                           LocalDate dateTo) {
        if (statusFilter != null) {
            sql.append("AND c.status = ? ");
            params.add(statusFilter.name());
        }
        if (modeFilter != null) {
            sql.append("AND c.mode = ? ");
            params.add(modeFilter.name());
        }
        if (dateFrom != null) {
            sql.append("AND c.preferred_date >= ? ");
            params.add(dateFrom);
        }
        if (dateTo != null) {
            sql.append("AND c.preferred_date <= ? ");
            params.add(dateTo);
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (c.topic LIKE ? ESCAPE '\\\\' OR s.full_name LIKE ? ESCAPE '\\\\' OR s.email LIKE ? ESCAPE '\\\\' OR COALESCE(a.reference_number, '') LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static Consultation mapRow(ResultSet rs) throws SQLException {
        Consultation c = new Consultation();
        c.setId(Long.valueOf(rs.getLong("id")));
        c.setStudentId(Long.valueOf(rs.getLong("student_id")));
        c.setStudentName(rs.getString("student_name"));
        c.setStudentEmail(rs.getString("student_email"));
        c.setStudentPhoneNumber(rs.getString("student_phone"));
        long conId = rs.getLong("consultant_id");
        if (!rs.wasNull()) {
            c.setConsultantId(Long.valueOf(conId));
            c.setConsultantName(rs.getString("consultant_name"));
            c.setConsultantEmail(rs.getString("consultant_email"));
        }
        long appId = rs.getLong("application_id");
        if (!rs.wasNull()) {
            c.setApplicationId(Long.valueOf(appId));
            c.setApplicationReference(rs.getString("application_reference"));
        }
        c.setTopic(rs.getString("topic"));
        c.setPreferredDate(JdbcDaoHelper.toLocalDate(rs.getDate("preferred_date")));
        c.setPreferredTimeSlot(rs.getString("preferred_time_slot"));
        c.setMode(ConsultationMode.fromString(rs.getString("mode")));
        c.setStatus(ConsultationStatus.fromString(rs.getString("status")));
        c.setStudentNotes(rs.getString("student_notes"));
        c.setConsultantNotes(rs.getString("consultant_notes"));
        c.setMeetingLink(rs.getString("meeting_link"));
        c.setLocationDetails(rs.getString("location_details"));
        long updId = rs.getLong("updated_by_user_id");
        if (!rs.wasNull()) {
            c.setUpdatedByUserId(Long.valueOf(updId));
        }
        c.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        c.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return c;
    }
}
