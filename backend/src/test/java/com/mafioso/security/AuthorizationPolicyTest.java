package com.mafioso.security;

import com.mafioso.model.Role;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for centralized {@link AuthorizationPolicy} rules.
 */
public class AuthorizationPolicyTest {

    @Test
    public void identifiesPublicEndpointsCorrectly() {
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/health", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/health/database", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/auth/csrf", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/auth/register", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/auth/login", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/auth/logout", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/payments/sslcommerz/success", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/payments/sslcommerz/fail", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/payments/sslcommerz/cancel", "POST"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/payments/sslcommerz/ipn", "POST"));

        assertTrue(AuthorizationPolicy.isCsrfExemptEndpoint("/api/v1/payments/sslcommerz/success", "POST"));
        assertTrue(AuthorizationPolicy.isCsrfExemptEndpoint("/api/v1/payments/sslcommerz/ipn", "POST"));
        assertFalse(AuthorizationPolicy.isCsrfExemptEndpoint("/api/v1/student/payments/initiate", "POST"));

        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/auth/me", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/student/dashboard", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/student/payments", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/consultant/dashboard", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/admin/dashboard", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/admin/payments", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/chat/conversations", "GET"));

        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/universities", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/universities/42", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/universities/filters", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/courses", "GET"));
        assertTrue(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/scholarships", "GET"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/universities", "POST"));
        assertFalse(AuthorizationPolicy.isPublicEndpoint("/api/v1/public/universities/42", "DELETE"));
    }

    @Test
    public void enforcesRoleHierarchyBoundaries() {
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/student/dashboard", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/student/payments", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/student/consultations", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/student/accommodation-guides", Role.STUDENT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/student/payments", Role.CONSULTANT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/student/dashboard", Role.CONSULTANT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/student/dashboard", Role.ADMIN));

        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/consultant/dashboard", Role.STUDENT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/consultant/payments", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/consultant/payments", Role.CONSULTANT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/consultant/consultations", Role.CONSULTANT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/consultant/dashboard", Role.CONSULTANT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/consultant/dashboard", Role.ADMIN));

        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/admin/dashboard", Role.STUDENT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/admin/payments", Role.CONSULTANT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/admin/universities", Role.CONSULTANT));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/admin/visa-checklist-templates", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/admin/universities", Role.ADMIN));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/admin/payments", Role.ADMIN));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/admin/dashboard", Role.ADMIN));

        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/documents/12/download", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/documents/12/download", Role.CONSULTANT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/documents/12/download", Role.ADMIN));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/documents/12/download", null));

        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/chat/conversations", Role.STUDENT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/chat/conversations", Role.CONSULTANT));
        assertTrue(AuthorizationPolicy.isAuthorized("/api/v1/chat/conversations", Role.ADMIN));
        assertFalse(AuthorizationPolicy.isAuthorized("/api/v1/chat/conversations", null));
    }
}
