package com.mafioso.dao;

import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.University;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link UniversityDAO}.
 */
public class UniversityDAOImpl implements UniversityDAO {

    private static final String BASE_SELECT =
            "SELECT u.id, u.name, u.city, u.region, u.country, u.official_source_url, "
                    + "u.overview, u.entry_requirements_summary, u.tuition_range_gbp, "
                    + "u.status, u.last_verified_at, u.created_at, u.updated_at, "
                    + "(SELECT COUNT(*) FROM courses c WHERE c.university_id = u.id AND c.status = 'ACTIVE') AS active_course_count, "
                    + "(SELECT COUNT(*) FROM courses c WHERE c.university_id = u.id) AS total_course_count "
                    + "FROM universities u ";

    @Override
    public University create(Connection connection, University university) throws SQLException {
        String sql = "INSERT INTO universities ("
                + "name, city, region, country, official_source_url, overview, "
                + "entry_requirements_summary, tuition_range_gbp, status, last_verified_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, university.getName());
            stmt.setString(2, university.getCity());
            JdbcDaoHelper.setNullableString(stmt, 3, university.getRegion());
            stmt.setString(4, university.getCountry() != null ? university.getCountry() : "UK");
            stmt.setString(5, university.getOfficialSourceUrl());
            JdbcDaoHelper.setNullableString(stmt, 6, university.getOverview());
            JdbcDaoHelper.setNullableString(stmt, 7, university.getEntryRequirementsSummary());
            JdbcDaoHelper.setNullableString(stmt, 8, university.getTuitionRangeGbp());
            stmt.setString(9, university.getStatus().name());
            stmt.setTimestamp(10, Timestamp.from(university.getLastVerifiedAt()));

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted university row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated university ID");
                }
                return findById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public University update(Connection connection, University university) throws SQLException {
        String sql = "UPDATE universities SET "
                + "name = ?, city = ?, region = ?, country = ?, official_source_url = ?, "
                + "overview = ?, entry_requirements_summary = ?, tuition_range_gbp = ?, "
                + "status = ?, last_verified_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, university.getName());
            stmt.setString(2, university.getCity());
            JdbcDaoHelper.setNullableString(stmt, 3, university.getRegion());
            stmt.setString(4, university.getCountry() != null ? university.getCountry() : "UK");
            stmt.setString(5, university.getOfficialSourceUrl());
            JdbcDaoHelper.setNullableString(stmt, 6, university.getOverview());
            JdbcDaoHelper.setNullableString(stmt, 7, university.getEntryRequirementsSummary());
            JdbcDaoHelper.setNullableString(stmt, 8, university.getTuitionRangeGbp());
            stmt.setString(9, university.getStatus().name());
            stmt.setTimestamp(10, Timestamp.from(university.getLastVerifiedAt()));
            stmt.setLong(11, university.getId().longValue());
            stmt.executeUpdate();
        }
        return findById(connection, university.getId().longValue());
    }

    @Override
    public boolean deleteById(Connection connection, long universityId) throws SQLException {
        String sql = "DELETE FROM universities WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, universityId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public University findById(Connection connection, long universityId) throws SQLException {
        String sql = BASE_SELECT + "WHERE u.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, universityId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public University findByNameIgnoreCase(Connection connection, String name) throws SQLException {
        String sql = BASE_SELECT + "WHERE LOWER(u.name) = LOWER(?) LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, name);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<University> findAll(Connection connection,
                                    String search,
                                    String city,
                                    DegreeLevel degreeLevelWithCourse,
                                    PublishStatus statusFilter,
                                    int offset,
                                    int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, city, degreeLevelWithCourse, statusFilter);
        sql.append("ORDER BY u.name ASC, u.id ASC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<University> items = new ArrayList<University>();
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
                         String city,
                         DegreeLevel degreeLevelWithCourse,
                         PublishStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM universities u WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, city, degreeLevelWithCourse, statusFilter);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<String> listDistinctActiveCities(Connection connection) throws SQLException {
        String sql = "SELECT DISTINCT city FROM universities WHERE status = 'ACTIVE' ORDER BY city ASC";
        List<String> cities = new ArrayList<String>();
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                cities.add(rs.getString("city"));
            }
        }
        return cities;
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String search,
                                      String city,
                                      DegreeLevel degreeLevelWithCourse,
                                      PublishStatus statusFilter) {
        if (statusFilter != null) {
            sql.append("AND u.status = ? ");
            params.add(statusFilter.name());
        }
        if (city != null && !city.trim().isEmpty()) {
            sql.append("AND LOWER(u.city) = LOWER(?) ");
            params.add(city.trim());
        }
        if (degreeLevelWithCourse != null) {
            sql.append("AND EXISTS (SELECT 1 FROM courses c WHERE c.university_id = u.id AND c.status = 'ACTIVE' AND c.degree_level = ?) ");
            params.add(degreeLevelWithCourse.name().toUpperCase());
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (u.name LIKE ? ESCAPE '\\\\' OR u.city LIKE ? ESCAPE '\\\\' OR COALESCE(u.region, '') LIKE ? ESCAPE '\\\\' OR COALESCE(u.overview, '') LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static University mapRow(ResultSet rs) throws SQLException {
        University u = new University();
        u.setId(Long.valueOf(rs.getLong("id")));
        u.setName(rs.getString("name"));
        u.setCity(rs.getString("city"));
        u.setRegion(rs.getString("region"));
        u.setCountry(rs.getString("country"));
        u.setOfficialSourceUrl(rs.getString("official_source_url"));
        u.setOverview(rs.getString("overview"));
        u.setEntryRequirementsSummary(rs.getString("entry_requirements_summary"));
        u.setTuitionRangeGbp(rs.getString("tuition_range_gbp"));
        u.setStatus(PublishStatus.fromString(rs.getString("status")));
        u.setLastVerifiedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("last_verified_at")));
        u.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        u.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        u.setActiveCourseCount(rs.getLong("active_course_count"));
        u.setTotalCourseCount(rs.getLong("total_course_count"));
        return u;
    }
}
