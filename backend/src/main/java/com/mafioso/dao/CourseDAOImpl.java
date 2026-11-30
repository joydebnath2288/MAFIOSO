package com.mafioso.dao;

import com.mafioso.model.Course;
import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link CourseDAO}.
 */
public class CourseDAOImpl implements CourseDAO {

    private static final String BASE_SELECT =
            "SELECT c.id, c.university_id, u.name AS university_name, u.city AS university_city, "
                    + "u.status AS university_status, c.course_name, c.degree_level, c.subject_area, "
                    + "c.duration, c.intake_months, c.tuition_fee_gbp, c.ielts_requirement, "
                    + "c.academic_requirement, c.official_source_url, c.status, c.last_verified_at, "
                    + "c.created_at, c.updated_at "
                    + "FROM courses c "
                    + "INNER JOIN universities u ON u.id = c.university_id ";

    @Override
    public Course create(Connection connection, Course course) throws SQLException {
        String sql = "INSERT INTO courses ("
                + "university_id, course_name, degree_level, subject_area, duration, intake_months, "
                + "tuition_fee_gbp, ielts_requirement, academic_requirement, official_source_url, status, last_verified_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, course.getUniversityId().longValue());
            stmt.setString(2, course.getCourseName());
            stmt.setString(3, course.getDegreeLevel().name().toUpperCase());
            stmt.setString(4, course.getSubjectArea());
            stmt.setString(5, course.getDuration());
            stmt.setString(6, course.getIntakeMonths());
            setNullableDecimal(stmt, 7, course.getTuitionFeeGbp());
            JdbcDaoHelper.setNullableString(stmt, 8, course.getIeltsRequirement());
            JdbcDaoHelper.setNullableString(stmt, 9, course.getAcademicRequirement());
            stmt.setString(10, course.getOfficialSourceUrl());
            stmt.setString(11, course.getStatus().name());
            stmt.setTimestamp(12, Timestamp.from(course.getLastVerifiedAt()));

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted course row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated course ID");
                }
                return findById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public Course update(Connection connection, Course course) throws SQLException {
        String sql = "UPDATE courses SET "
                + "university_id = ?, course_name = ?, degree_level = ?, subject_area = ?, "
                + "duration = ?, intake_months = ?, tuition_fee_gbp = ?, ielts_requirement = ?, "
                + "academic_requirement = ?, official_source_url = ?, status = ?, last_verified_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, course.getUniversityId().longValue());
            stmt.setString(2, course.getCourseName());
            stmt.setString(3, course.getDegreeLevel().name().toUpperCase());
            stmt.setString(4, course.getSubjectArea());
            stmt.setString(5, course.getDuration());
            stmt.setString(6, course.getIntakeMonths());
            setNullableDecimal(stmt, 7, course.getTuitionFeeGbp());
            JdbcDaoHelper.setNullableString(stmt, 8, course.getIeltsRequirement());
            JdbcDaoHelper.setNullableString(stmt, 9, course.getAcademicRequirement());
            stmt.setString(10, course.getOfficialSourceUrl());
            stmt.setString(11, course.getStatus().name());
            stmt.setTimestamp(12, Timestamp.from(course.getLastVerifiedAt()));
            stmt.setLong(13, course.getId().longValue());
            stmt.executeUpdate();
        }
        return findById(connection, course.getId().longValue());
    }

    @Override
    public boolean deleteById(Connection connection, long courseId) throws SQLException {
        String sql = "DELETE FROM courses WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, courseId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public Course findById(Connection connection, long courseId) throws SQLException {
        String sql = BASE_SELECT + "WHERE c.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, courseId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<Course> findByUniversityId(Connection connection, long universityId, boolean activeOnly) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE c.university_id = ? ");
        if (activeOnly) {
            sql.append("AND c.status = 'ACTIVE' ");
        }
        sql.append("ORDER BY c.degree_level ASC, c.course_name ASC");
        List<Course> items = new ArrayList<Course>();
        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            stmt.setLong(1, universityId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    @Override
    public List<Course> findAll(Connection connection,
                                String search,
                                Long universityId,
                                DegreeLevel degreeLevel,
                                String subjectArea,
                                PublishStatus statusFilter,
                                boolean activeUniversityOnly,
                                int offset,
                                int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, universityId, degreeLevel, subjectArea, statusFilter, activeUniversityOnly);
        sql.append("ORDER BY c.course_name ASC, c.id ASC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<Course> items = new ArrayList<Course>();
        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            JdbcDaoHelper.bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        }
        return items;
    }

    @Override
    public long countAll(Connection connection,
                         String search,
                         Long universityId,
                         DegreeLevel degreeLevel,
                         String subjectArea,
                         PublishStatus statusFilter,
                         boolean activeUniversityOnly) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total FROM courses c INNER JOIN universities u ON u.id = c.university_id WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, universityId, degreeLevel, subjectArea, statusFilter, activeUniversityOnly);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<String> listDistinctActiveSubjects(Connection connection) throws SQLException {
        String sql = "SELECT DISTINCT c.subject_area FROM courses c "
                + "INNER JOIN universities u ON u.id = c.university_id "
                + "WHERE c.status = 'ACTIVE' AND u.status = 'ACTIVE' ORDER BY c.subject_area ASC";
        List<String> subjects = new ArrayList<String>();
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                subjects.add(rs.getString("subject_area"));
            }
        }
        return subjects;
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String search,
                                      Long universityId,
                                      DegreeLevel degreeLevel,
                                      String subjectArea,
                                      PublishStatus statusFilter,
                                      boolean activeUniversityOnly) {
        if (statusFilter != null) {
            sql.append("AND c.status = ? ");
            params.add(statusFilter.name());
        }
        if (activeUniversityOnly) {
            sql.append("AND u.status = 'ACTIVE' ");
        }
        if (universityId != null) {
            sql.append("AND c.university_id = ? ");
            params.add(universityId);
        }
        if (degreeLevel != null) {
            sql.append("AND c.degree_level = ? ");
            params.add(degreeLevel.name().toUpperCase());
        }
        if (subjectArea != null && !subjectArea.trim().isEmpty()) {
            sql.append("AND LOWER(c.subject_area) = LOWER(?) ");
            params.add(subjectArea.trim());
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (c.course_name LIKE ? ESCAPE '\\\\' OR c.subject_area LIKE ? ESCAPE '\\\\' OR u.name LIKE ? ESCAPE '\\\\' OR u.city LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static void setNullableDecimal(PreparedStatement stmt, int idx, BigDecimal value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.DECIMAL);
        } else {
            stmt.setBigDecimal(idx, value);
        }
    }

    private static Course mapRow(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setId(Long.valueOf(rs.getLong("id")));
        c.setUniversityId(Long.valueOf(rs.getLong("university_id")));
        c.setUniversityName(rs.getString("university_name"));
        c.setUniversityCity(rs.getString("university_city"));
        c.setUniversityStatus(rs.getString("university_status"));
        c.setCourseName(rs.getString("course_name"));
        c.setDegreeLevel(DegreeLevel.fromString(rs.getString("degree_level")));
        c.setSubjectArea(rs.getString("subject_area"));
        c.setDuration(rs.getString("duration"));
        c.setIntakeMonths(rs.getString("intake_months"));
        c.setTuitionFeeGbp(rs.getBigDecimal("tuition_fee_gbp"));
        c.setIeltsRequirement(rs.getString("ielts_requirement"));
        c.setAcademicRequirement(rs.getString("academic_requirement"));
        c.setOfficialSourceUrl(rs.getString("official_source_url"));
        c.setStatus(PublishStatus.fromString(rs.getString("status")));
        c.setLastVerifiedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("last_verified_at")));
        c.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        c.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return c;
    }
}
