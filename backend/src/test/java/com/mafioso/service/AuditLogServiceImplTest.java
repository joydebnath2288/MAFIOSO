package com.mafioso.service;

import com.mafioso.dao.AuditLogDAO;
import com.mafioso.dto.AuditLogResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.model.AuditLog;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Role;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link AuditLogServiceImpl} covering secret redaction,
 * fail-safe persistence, and outcome filtering.
 */
public class AuditLogServiceImplTest {

    private static Connection dummyConnection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> null
        );
    }

    @Test
    public void recordsAuditEventAndRedactsSensitiveKeys() throws Exception {
        List<AuditLog> stored = new ArrayList<AuditLog>();
        AuditLogDAO dao = new AuditLogDAO() {
            @Override
            public AuditLog insert(Connection connection, AuditLog entry) {
                entry.setId(Long.valueOf(stored.size() + 1L));
                entry.setCreatedAt(Instant.now());
                stored.add(entry);
                return entry;
            }

            @Override
            public long countAll(Connection connection, String action, String entityType, String outcome) {
                return stored.size();
            }

            @Override
            public List<AuditLog> findAll(Connection connection, String action, String entityType,
                                          String outcome, int offset, int limit) {
                return stored;
            }
        };

        AuditLogServiceImpl service = new AuditLogServiceImpl(dao, AuditLogServiceImplTest::dummyConnection);
        AuthenticatedUser admin = new AuthenticatedUser(1L, "Admin", "admin@mafioso.test", Role.ADMIN);

        Map<String, Object> details = new LinkedHashMap<String, Object>();
        details.put("email", "consultant@mafioso.test");
        details.put("password", "PlainSecret123!");
        details.put("store_passwd", "GatewaySecret");
        details.put("csrfToken", "abc-token");

        service.record(admin, "CONSULTANT_CREATED", "USER", "42", "SUCCESS", "203.0.113.5", details);

        assertEquals(1, stored.size());
        AuditLog entry = stored.get(0);
        assertEquals(Long.valueOf(1L), entry.getActorUserId());
        assertEquals("ADMIN", entry.getActorRole());
        assertEquals("CONSULTANT_CREATED", entry.getAction());
        assertEquals("SUCCESS", entry.getOutcome());
        assertNotNull(entry.getDetailsJson());
        assertTrue(entry.getDetailsJson().contains("consultant@mafioso.test"));
        assertFalse(entry.getDetailsJson().contains("PlainSecret123!"));
        assertFalse(entry.getDetailsJson().contains("GatewaySecret"));
        assertFalse(entry.getDetailsJson().contains("abc-token"));
        assertTrue(entry.getDetailsJson().contains("[REDACTED]"));

        PagedResponse<AuditLogResponse> page = service.listAuditLogs(null, null, "SUCCESS", 1, 10);
        assertEquals(1L, page.getTotalItems());
        assertEquals("CONSULTANT_CREATED", page.getItems().get(0).getAction());
    }

    @Test
    public void failsSafelyWithoutThrowingWhenDatabaseInsertErrors() {
        AuditLogDAO failingDao = new AuditLogDAO() {
            @Override
            public AuditLog insert(Connection connection, AuditLog entry) throws SQLException {
                throw new SQLException("Simulated connection timeout");
            }

            @Override
            public long countAll(Connection connection, String action, String entityType, String outcome) {
                return 0;
            }

            @Override
            public List<AuditLog> findAll(Connection connection, String action, String entityType,
                                          String outcome, int offset, int limit) {
                return new ArrayList<AuditLog>();
            }
        };

        AuditLogServiceImpl service = new AuditLogServiceImpl(failingDao, AuditLogServiceImplTest::dummyConnection);
        service.recordSystem(null, null, "AUTH_LOGIN_FAILED", "USER", null, "FAILURE", "198.51.100.1", null);
    }

    @Test(expected = ValidationException.class)
    public void rejectsInvalidOutcomeFilter() throws Exception {
        AuditLogServiceImpl service = new AuditLogServiceImpl(new AuditLogDAO() {
            @Override
            public AuditLog insert(Connection connection, AuditLog entry) {
                return entry;
            }

            @Override
            public long countAll(Connection connection, String action, String entityType, String outcome) {
                return 0;
            }

            @Override
            public List<AuditLog> findAll(Connection connection, String action, String entityType,
                                          String outcome, int offset, int limit) {
                return new ArrayList<AuditLog>();
            }
        }, AuditLogServiceImplTest::dummyConnection);

        service.listAuditLogs(null, null, "BOGUS", 1, 20);
    }
}
