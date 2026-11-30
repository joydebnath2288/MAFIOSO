package com.mafioso.dao;

import com.mafioso.model.PublishStatus;
import com.mafioso.model.Scholarship;
import com.mafioso.model.ScholarshipDegreeLevel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link ScholarshipDAO}.
 */
public class ScholarshipDAOImpl implements ScholarshipDAO {

    private static final String BASE_SELECT =
            "SELECT s.id, s.university_id, u.name AS university_name, u.city AS university_city, "
                    + "s.title, s.provider, s.degree_level, s.funding_type, s.amount_summary, "
                    + "s.eligibility_summary, s.application_deadline, s.official_source_url, "
                    + "s.status, s.last_verified_at, s.created_at, s.updated_at "
                    + "FROM scholarships s "
                    + "LEFT JOIN universities u ON u.id = s.university_id ";

    @Override
    public Scholarship create(Connection connection, Scholarship s) throws SQLException {
        String sql = "INSERT INTO scholarships ("
                + "university_id, title, provider, degree_level, funding_type, amount_summary, "
                + "eligibility_summary, application_deadline, official_source_url, status, last_verified_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcDaoHelper.setNullableLong(stmt, 1, s.getUniversityId());
            stmt.setString(2, s.getTitle());
            stmt.setString(3, s.getProvider());
            stmt.setString(4, s.getDegreeLevel().name());
            stmt.setString(5, s.getFundingType());
            stmt.setString(6, s.getAmountSummary());
            JdbcDaoHelper.setNullableString(stmt, 7, s.getEligibilitySummary());
            JdbcDaoHelper.setNullableDate(stmt, 8, s.getApplicationDeadline());
            stmt.setString(9, s.getOfficialSourceUrl());
            stmt.setString(10, s.getStatus().name());
            stmt.setTimestamp(11, Timestamp.from(s.getLastVerifiedAt()));

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted scholarship row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated scholarship ID");
                }
                return findById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public Scholarship update(Connection connection, Scholarship s) throws SQLException {
        String sql = "UPDATE scholarships SET "
                + "university_id = ?, title = ?, provider = ?, degree_level = ?, funding_type = ?, "
                + "amount_summary = ?, eligibility_summary = ?, application_deadline = ?, "
                + "official_source_url = ?, status = ?, last_verified_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            JdbcDaoHelper.setNullableLong(stmt, 1, s.getUniversityId());
            stmt.setString(2, s.getTitle());
            stmt.setString(3, s.getProvider());
            stmt.setString(4, s.getDegreeLevel().name());
            stmt.setString(5, s.getFundingType());
            stmt.setString(6, s.getAmountSummary());
            JdbcDaoHelper.setNullableString(stmt, 7, s.getEligibilitySummary());
            JdbcDaoHelper.setNullableDate(stmt, 8, s.getApplicationDeadline());
            stmt.setString(9, s.getOfficialSourceUrl());
            stmt.setString(10, s.getStatus().name());
            stmt.setTimestamp(11, Timestamp.from(s.getLastVerifiedAt()));
            stmt.setLong(12, s.getId().longValue());
            stmt.executeUpdate();
        }
        return findById(connection, s.getId().longValue());
    }

    @Override
    public boolean deleteById(Connection connection, long scholarshipId) throws SQLException {
        String sql = "DELETE FROM scholarships WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, scholarshipId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public Scholarship findById(Connection connection, long scholarshipId) throws SQLException {
        String sql = BASE_SELECT + "WHERE s.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, scholarshipId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<Scholarship> findAll(Connection connection,
                                     String search,
                                     Long universityId,
                                     ScholarshipDegreeLevel degreeLevel,
                                     boolean upcomingOnly,
                                     PublishStatus statusFilter,
                                     int offset,
                                     int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, universityId, degreeLevel, upcomingOnly, statusFilter);
        sql.append("ORDER BY (s.application_deadline IS NULL) ASC, s.application_deadline ASC, s.title ASC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<Scholarship> items = new ArrayList<Scholarship>();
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
                         ScholarshipDegreeLevel degreeLevel,
                         boolean upcomingOnly,
                         PublishStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total FROM scholarships s LEFT JOIN universities u ON u.id = s.university_id WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, universityId, degreeLevel, upcomingOnly, statusFilter);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String search,
                                      Long universityId,
                                      ScholarshipDegreeLevel degreeLevel,
                                      boolean upcomingOnly,
                                      PublishStatus statusFilter) {
        if (statusFilter != null) {
            sql.append("AND s.status = ? ");
            params.add(statusFilter.name());
        }
        if (universityId != null) {
            sql.append("AND s.university_id = ? ");
            params.add(universityId);
        }
        if (degreeLevel != null) {
            if (degreeLevel == ScholarshipDegreeLevel.BOTH) {
                sql.append("AND s.degree_level = 'BOTH' ");
            } else {
                sql.append("AND (s.degree_level = ? OR s.degree_level = 'BOTH') ");
                params.add(degreeLevel.name());
            }
        }
        if (upcomingOnly) {
            sql.append("AND (s.application_deadline IS NULL OR s.application_deadline >= CURRENT_DATE()) ");
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (s.title LIKE ? ESCAPE '\\\\' OR s.provider LIKE ? ESCAPE '\\\\' OR s.funding_type LIKE ? ESCAPE '\\\\' OR COALESCE(u.name, '') LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static Scholarship mapRow(ResultSet rs) throws SQLException {
        Scholarship s = new Scholarship();
        s.setId(Long.valueOf(rs.getLong("id")));
        long univId = rs.getLong("university_id");
        if (!rs.wasNull()) {
            s.setUniversityId(Long.valueOf(univId));
            s.setUniversityName(rs.getString("university_name"));
            s.setUniversityCity(rs.getString("university_city"));
        }
        s.setTitle(rs.getString("title"));
        s.setProvider(rs.getString("provider"));
        s.setDegreeLevel(ScholarshipDegreeLevel.fromString(rs.getString("degree_level")));
        s.setFundingType(rs.getString("funding_type"));
        s.setAmountSummary(rs.getString("amount_summary"));
        s.setEligibilitySummary(rs.getString("eligibility_summary"));
        s.setApplicationDeadline(JdbcDaoHelper.toLocalDate(rs.getDate("application_deadline")));
        s.setOfficialSourceUrl(rs.getString("official_source_url"));
        s.setStatus(PublishStatus.fromString(rs.getString("status")));
        s.setLastVerifiedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("last_verified_at")));
        s.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        s.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return s;
    }
}
