package com.mafioso.dao;

import com.mafioso.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation for {@code audit_logs}.
 */
public class AuditLogDAOImpl implements AuditLogDAO {

    private static final String COLUMNS =
            "id, actor_user_id, actor_role, action, entity_type, entity_id, outcome, ip_address, details_json, created_at";

    @Override
    public AuditLog insert(Connection connection, AuditLog entry) throws SQLException {
        String sql = "INSERT INTO audit_logs "
                + "(actor_user_id, actor_role, action, entity_type, entity_id, outcome, ip_address, details_json) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcDaoHelper.setNullableLong(stmt, 1, entry.getActorUserId());
            JdbcDaoHelper.setNullableString(stmt, 2, entry.getActorRole());
            stmt.setString(3, entry.getAction());
            stmt.setString(4, entry.getEntityType());
            JdbcDaoHelper.setNullableString(stmt, 5, entry.getEntityId());
            stmt.setString(6, entry.getOutcome());
            JdbcDaoHelper.setNullableString(stmt, 7, entry.getIpAddress());
            JdbcDaoHelper.setNullableString(stmt, 8, entry.getDetailsJson());
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    entry.setId(Long.valueOf(keys.getLong(1)));
                }
            }
        }
        return entry;
    }

    @Override
    public long countAll(Connection connection, String action, String entityType, String outcome) throws SQLException {
        List<Object> params = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM audit_logs WHERE 1=1");
        appendFilters(sql, params, action, entityType, outcome);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<AuditLog> findAll(Connection connection,
                                  String action,
                                  String entityType,
                                  String outcome,
                                  int offset,
                                  int limit) throws SQLException {
        List<Object> params = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNS).append(" FROM audit_logs WHERE 1=1");
        appendFilters(sql, params, action, entityType, outcome);
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<AuditLog> rows = new ArrayList<AuditLog>();
        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            JdbcDaoHelper.bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
            }
        }
        return rows;
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String action,
                                      String entityType,
                                      String outcome) {
        if (action != null && !action.trim().isEmpty()) {
            sql.append(" AND action = ?");
            params.add(action.trim());
        }
        if (entityType != null && !entityType.trim().isEmpty()) {
            sql.append(" AND entity_type = ?");
            params.add(entityType.trim());
        }
        if (outcome != null && !outcome.trim().isEmpty()) {
            sql.append(" AND outcome = ?");
            params.add(outcome.trim());
        }
    }

    private static AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(Long.valueOf(rs.getLong("id")));
        long actorId = rs.getLong("actor_user_id");
        log.setActorUserId(rs.wasNull() ? null : Long.valueOf(actorId));
        log.setActorRole(rs.getString("actor_role"));
        log.setAction(rs.getString("action"));
        log.setEntityType(rs.getString("entity_type"));
        log.setEntityId(rs.getString("entity_id"));
        log.setOutcome(rs.getString("outcome"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setDetailsJson(rs.getString("details_json"));
        log.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        return log;
    }
}
