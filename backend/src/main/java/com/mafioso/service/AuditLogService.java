package com.mafioso.service;

import com.mafioso.dto.AuditLogResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.model.AuthenticatedUser;

import java.sql.SQLException;
import java.util.Map;

/**
 * Service contract for recording and querying security and administrative audit logs.
 */
public interface AuditLogService {

    void record(AuthenticatedUser actor,
                String action,
                String entityType,
                String entityId,
                String outcome,
                String ipAddress,
                Map<String, Object> details);

    void recordSystem(Long actorUserId,
                      String actorRole,
                      String action,
                      String entityType,
                      String entityId,
                      String outcome,
                      String ipAddress,
                      Map<String, Object> details);

    PagedResponse<AuditLogResponse> listAuditLogs(String action,
                                                  String entityType,
                                                  String outcome,
                                                  int page,
                                                  int pageSize) throws SQLException;
}
