package com.mafioso.dao;

import com.mafioso.model.AuditLog;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * JDBC persistence interface for {@code audit_logs}.
 */
public interface AuditLogDAO {

    AuditLog insert(Connection connection, AuditLog entry) throws SQLException;

    long countAll(Connection connection, String action, String entityType, String outcome) throws SQLException;

    List<AuditLog> findAll(Connection connection,
                           String action,
                           String entityType,
                           String outcome,
                           int offset,
                           int limit) throws SQLException;
}
