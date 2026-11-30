package com.mafioso.dao;

import com.mafioso.model.AccommodationGuide;
import com.mafioso.model.AccommodationType;
import com.mafioso.model.PublishStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link AccommodationGuideDAO}.
 */
public class AccommodationGuideDAOImpl implements AccommodationGuideDAO {

    private static final String BASE_SELECT =
            "SELECT id, title, city_or_region, accommodation_type, summary, guidance_content, "
                    + "estimated_weekly_cost_gbp, official_source_url, status, last_verified_at, "
                    + "created_at, updated_at "
                    + "FROM accommodation_guides ";

    @Override
    public AccommodationGuide create(Connection connection, AccommodationGuide g) throws SQLException {
        String sql = "INSERT INTO accommodation_guides ("
                + "title, city_or_region, accommodation_type, summary, guidance_content, "
                + "estimated_weekly_cost_gbp, official_source_url, status, last_verified_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, g.getTitle());
            stmt.setString(2, g.getCityOrRegion());
            stmt.setString(3, g.getAccommodationType().name());
            stmt.setString(4, g.getSummary());
            stmt.setString(5, g.getGuidanceContent());
            JdbcDaoHelper.setNullableString(stmt, 6, g.getEstimatedWeeklyCostGbp());
            stmt.setString(7, g.getOfficialSourceUrl());
            stmt.setString(8, g.getStatus().name());
            stmt.setTimestamp(9, Timestamp.from(g.getLastVerifiedAt()));

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted accommodation guide row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated accommodation guide ID");
                }
                return findById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public AccommodationGuide update(Connection connection, AccommodationGuide g) throws SQLException {
        String sql = "UPDATE accommodation_guides SET "
                + "title = ?, city_or_region = ?, accommodation_type = ?, summary = ?, "
                + "guidance_content = ?, estimated_weekly_cost_gbp = ?, official_source_url = ?, "
                + "status = ?, last_verified_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, g.getTitle());
            stmt.setString(2, g.getCityOrRegion());
            stmt.setString(3, g.getAccommodationType().name());
            stmt.setString(4, g.getSummary());
            stmt.setString(5, g.getGuidanceContent());
            JdbcDaoHelper.setNullableString(stmt, 6, g.getEstimatedWeeklyCostGbp());
            stmt.setString(7, g.getOfficialSourceUrl());
            stmt.setString(8, g.getStatus().name());
            stmt.setTimestamp(9, Timestamp.from(g.getLastVerifiedAt()));
            stmt.setLong(10, g.getId().longValue());
            stmt.executeUpdate();
        }
        return findById(connection, g.getId().longValue());
    }

    @Override
    public boolean deleteById(Connection connection, long guideId) throws SQLException {
        String sql = "DELETE FROM accommodation_guides WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, guideId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public AccommodationGuide findById(Connection connection, long guideId) throws SQLException {
        String sql = BASE_SELECT + "WHERE id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, guideId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    @Override
    public List<AccommodationGuide> findAll(Connection connection,
                                            String search,
                                            String city,
                                            AccommodationType typeFilter,
                                            PublishStatus statusFilter,
                                            int offset,
                                            int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, city, typeFilter, statusFilter);
        sql.append("ORDER BY city_or_region ASC, title ASC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<AccommodationGuide> items = new ArrayList<AccommodationGuide>();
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
                         AccommodationType typeFilter,
                         PublishStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM accommodation_guides WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, city, typeFilter, statusFilter);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<String> listDistinctActiveCities(Connection connection) throws SQLException {
        String sql = "SELECT DISTINCT city_or_region FROM accommodation_guides WHERE status = 'ACTIVE' ORDER BY city_or_region ASC";
        List<String> cities = new ArrayList<String>();
        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                cities.add(rs.getString("city_or_region"));
            }
        }
        return cities;
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String search,
                                      String city,
                                      AccommodationType typeFilter,
                                      PublishStatus statusFilter) {
        if (statusFilter != null) {
            sql.append("AND status = ? ");
            params.add(statusFilter.name());
        }
        if (city != null && !city.trim().isEmpty()) {
            sql.append("AND LOWER(city_or_region) = LOWER(?) ");
            params.add(city.trim());
        }
        if (typeFilter != null) {
            sql.append("AND accommodation_type = ? ");
            params.add(typeFilter.name());
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (title LIKE ? ESCAPE '\\\\' OR city_or_region LIKE ? ESCAPE '\\\\' OR summary LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static AccommodationGuide mapRow(ResultSet rs) throws SQLException {
        AccommodationGuide g = new AccommodationGuide();
        g.setId(Long.valueOf(rs.getLong("id")));
        g.setTitle(rs.getString("title"));
        g.setCityOrRegion(rs.getString("city_or_region"));
        g.setAccommodationType(AccommodationType.fromString(rs.getString("accommodation_type")));
        g.setSummary(rs.getString("summary"));
        g.setGuidanceContent(rs.getString("guidance_content"));
        g.setEstimatedWeeklyCostGbp(rs.getString("estimated_weekly_cost_gbp"));
        g.setOfficialSourceUrl(rs.getString("official_source_url"));
        g.setStatus(PublishStatus.fromString(rs.getString("status")));
        g.setLastVerifiedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("last_verified_at")));
        g.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        g.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return g;
    }
}
