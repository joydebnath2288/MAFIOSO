package com.mafioso.service;

import com.mafioso.dao.AuditLogDAO;
import com.mafioso.dao.AuditLogDAOImpl;
import com.mafioso.dto.AuditLogResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.model.AuditLog;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.JsonUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Fail-safe audit logging service that persists security and administrative events
 * into {@code audit_logs} while redacting any sensitive credential/token fields.
 */
public class AuditLogServiceImpl implements AuditLogService {

    private static final Logger LOGGER = Logger.getLogger(AuditLogServiceImpl.class.getName());
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_DETAILS_LENGTH = 2000;
    private static final List<String> REDACTED_KEY_FRAGMENTS = Arrays.asList(
            "password", "passwd", "secret", "token", "csrf", "cookie", "authorization"
    );

    private final AuditLogDAO auditLogDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public AuditLogServiceImpl() {
        this(new AuditLogDAOImpl(), DatabaseUtil::getConnection);
    }

    public AuditLogServiceImpl(AuditLogDAO auditLogDao,
                               AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.auditLogDao = auditLogDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public void record(AuthenticatedUser actor,
                       String action,
                       String entityType,
                       String entityId,
                       String outcome,
                       String ipAddress,
                       Map<String, Object> details) {
        Long actorId = actor != null ? Long.valueOf(actor.getId()) : null;
        String actorRole = (actor != null && actor.getRole() != null) ? actor.getRole().name() : null;
        recordSystem(actorId, actorRole, action, entityType, entityId, outcome, ipAddress, details);
    }

    @Override
    public void recordSystem(Long actorUserId,
                             String actorRole,
                             String action,
                             String entityType,
                             String entityId,
                             String outcome,
                             String ipAddress,
                             Map<String, Object> details) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setActorRole(truncate(trimToNull(actorRole), 20));
        entry.setAction(truncate(nonBlank(action, "UNKNOWN_ACTION"), 64));
        entry.setEntityType(truncate(nonBlank(entityType, "SYSTEM"), 64));
        entry.setEntityId(truncate(trimToNull(entityId), 64));
        entry.setOutcome(normalizeOutcome(outcome));
        entry.setIpAddress(truncate(trimToNull(ipAddress), 64));
        entry.setDetailsJson(serializeSafeDetails(details));

        try (Connection connection = connectionSupplier.get()) {
            auditLogDao.insert(connection, entry);
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Unable to persist audit log entry for action=" + entry.getAction(), ex);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Unexpected error persisting audit log entry for action=" + entry.getAction(), ex);
        }
    }

    @Override
    public PagedResponse<AuditLogResponse> listAuditLogs(String action,
                                                         String entityType,
                                                         String outcome,
                                                         int page,
                                                         int pageSize) throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePage - 1) * safeSize;

        String cleanOutcome = trimToNull(outcome);
        if (cleanOutcome != null && !"ALL".equalsIgnoreCase(cleanOutcome)) {
            String upper = cleanOutcome.toUpperCase(Locale.ROOT);
            if (!"SUCCESS".equals(upper) && !"FAILURE".equals(upper) && !"DENIED".equals(upper)) {
                throw new ValidationException("Invalid audit outcome filter.",
                        Collections.singletonMap("outcome", "Outcome must be SUCCESS, FAILURE, or DENIED."));
            }
            cleanOutcome = upper;
        } else {
            cleanOutcome = null;
        }

        try (Connection connection = connectionSupplier.get()) {
            long total = auditLogDao.countAll(connection, action, entityType, cleanOutcome);
            List<AuditLog> rows = total == 0
                    ? Collections.<AuditLog>emptyList()
                    : auditLogDao.findAll(connection, action, entityType, cleanOutcome, offset, safeSize);
            List<AuditLogResponse> dtos = new ArrayList<AuditLogResponse>(rows.size());
            for (AuditLog row : rows) {
                dtos.add(AuditLogResponse.from(row));
            }
            return new PagedResponse<AuditLogResponse>(dtos, safePage, safeSize, total);
        }
    }

    static String serializeSafeDetails(Map<String, Object> details) {
        if (details == null || details.isEmpty()) {
            return null;
        }
        Map<String, Object> sanitized = new LinkedHashMap<String, Object>();
        for (Map.Entry<String, Object> entry : details.entrySet()) {
            String key = entry.getKey();
            if (key == null) {
                continue;
            }
            if (isSensitiveKey(key)) {
                sanitized.put(key, "[REDACTED]");
            } else {
                sanitized.put(key, entry.getValue());
            }
        }
        if (sanitized.isEmpty()) {
            return null;
        }
        return truncate(JsonUtil.toJson(sanitized), MAX_DETAILS_LENGTH);
    }

    private static boolean isSensitiveKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        for (String fragment : REDACTED_KEY_FRAGMENTS) {
            if (lower.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeOutcome(String outcome) {
        if (outcome == null) {
            return "SUCCESS";
        }
        String upper = outcome.trim().toUpperCase(Locale.ROOT);
        if ("FAILURE".equals(upper) || "DENIED".equals(upper)) {
            return upper;
        }
        return "SUCCESS";
    }

    private static String trimToNull(String val) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nonBlank(String val, String fallback) {
        String clean = trimToNull(val);
        return clean != null ? clean : fallback;
    }

    private static String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) {
            return val;
        }
        return val.substring(0, maxLen);
    }
}
