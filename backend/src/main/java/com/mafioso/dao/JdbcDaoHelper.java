package com.mafioso.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Shared parameterized JDBC helpers for Milestone 7 DAOs.
 */
final class JdbcDaoHelper {

    private JdbcDaoHelper() {
    }

    static void bindParameters(PreparedStatement stmt, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            int idx = i + 1;
            if (val == null) {
                stmt.setNull(idx, Types.VARCHAR);
            } else if (val instanceof Long) {
                stmt.setLong(idx, ((Long) val).longValue());
            } else if (val instanceof Integer) {
                stmt.setInt(idx, ((Integer) val).intValue());
            } else if (val instanceof Boolean) {
                stmt.setBoolean(idx, ((Boolean) val).booleanValue());
            } else if (val instanceof LocalDate) {
                stmt.setDate(idx, Date.valueOf((LocalDate) val));
            } else if (val instanceof Instant) {
                stmt.setTimestamp(idx, Timestamp.from((Instant) val));
            } else {
                stmt.setString(idx, String.valueOf(val));
            }
        }
    }

    static void setNullableString(PreparedStatement stmt, int idx, String value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.VARCHAR);
        } else {
            stmt.setString(idx, value);
        }
    }

    static void setNullableLong(PreparedStatement stmt, int idx, Long value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.BIGINT);
        } else {
            stmt.setLong(idx, value.longValue());
        }
    }

    static void setNullableDate(PreparedStatement stmt, int idx, LocalDate value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.DATE);
        } else {
            stmt.setDate(idx, Date.valueOf(value));
        }
    }

    static String escapeLikePattern(String raw) {
        return raw.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    static String toContainsLikePattern(String search) {
        return "%" + escapeLikePattern(search.trim()) + "%";
    }

    static long queryCount(java.sql.Connection connection, String sql, List<Object> params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong("total") : 0L;
            }
        }
    }

    static Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }

    static LocalDate toLocalDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }
}
