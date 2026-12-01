package com.mafioso.controller;

import com.mafioso.dto.ApiResponse;
import com.mafioso.service.AuditLogService;
import com.mafioso.service.AuditLogServiceImpl;
import com.mafioso.service.PaymentService;
import com.mafioso.service.PaymentServiceImpl;
import com.mafioso.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Public SSLCOMMERZ gateway callback and IPN webhook endpoints under
 * {@code /api/v1/payments/sslcommerz/*}.
 * All state transitions are strictly verified server-side via SSLCOMMERZ Order Validation API.
 */
@WebServlet(name = "PaymentGatewayCallbackController", urlPatterns = {"/api/v1/payments/sslcommerz/*"})
public class PaymentGatewayCallbackController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(PaymentGatewayCallbackController.class.getName());

    private final transient PaymentService paymentService;
    private final transient AuditLogService auditLogService;

    public PaymentGatewayCallbackController() {
        this(new PaymentServiceImpl(), new AuditLogServiceImpl());
    }

    public PaymentGatewayCallbackController(PaymentService paymentService) {
        this(paymentService, new AuditLogServiceImpl());
    }

    public PaymentGatewayCallbackController(PaymentService paymentService, AuditLogService auditLogService) {
        this.paymentService = paymentService;
        this.auditLogService = auditLogService;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            ControllerSupport.writeMethodNotAllowed(resp);
            return;
        }
        super.service(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        if ("/ipn".equals(subPath)) {
            ControllerSupport.writeMethodNotAllowed(resp);
            return;
        }
        handleBrowserCallback(req, resp, subPath);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        if ("/ipn".equals(subPath)) {
            handleIpn(req, resp);
            return;
        }
        handleBrowserCallback(req, resp, subPath);
    }

    private void handleBrowserCallback(HttpServletRequest req,
                                       HttpServletResponse resp,
                                       String subPath) throws IOException {
        Map<String, String> params = extractParams(req);
        String fallbackBaseUrl = ControllerSupport.resolveFallbackBaseUrl(req);

        try {
            PaymentService.GatewayCallbackOutcome outcome;
            if ("/success".equals(subPath)) {
                outcome = paymentService.handleSuccessCallback(params, fallbackBaseUrl);
                auditLogService.recordSystem(null, "GATEWAY", "PAYMENT_SUCCESS_CALLBACK", "PAYMENT",
                        outcome.getTransactionId(), "SUCCESS", req.getRemoteAddr(),
                        java.util.Collections.<String, Object>singletonMap("outcome", outcome.getOutcome()));
            } else if ("/fail".equals(subPath)) {
                outcome = paymentService.handleFailCallback(params, fallbackBaseUrl);
                auditLogService.recordSystem(null, "GATEWAY", "PAYMENT_FAIL_CALLBACK", "PAYMENT",
                        outcome.getTransactionId(), "FAILURE", req.getRemoteAddr(),
                        java.util.Collections.<String, Object>singletonMap("outcome", outcome.getOutcome()));
            } else if ("/cancel".equals(subPath)) {
                outcome = paymentService.handleCancelCallback(params, fallbackBaseUrl);
                auditLogService.recordSystem(null, "GATEWAY", "PAYMENT_CANCEL_CALLBACK", "PAYMENT",
                        outcome.getTransactionId(), "FAILURE", req.getRemoteAddr(),
                        java.util.Collections.<String, Object>singletonMap("outcome", outcome.getOutcome()));
            } else {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                        ApiResponse.error("NOT_FOUND", "Payment callback endpoint not found."));
                return;
            }

            resp.setHeader("Cache-Control", "no-store");
            resp.sendRedirect(outcome.getRedirectUrl());
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error processing SSLCOMMERZ browser callback", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to process payment callback."));
        }
    }

    private void handleIpn(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> params = extractParams(req);
        try {
            PaymentService.IpnOutcome outcome = paymentService.handleIpnNotification(params);
            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("transactionId", outcome.getTransactionId());
            payload.put("status", outcome.getStatus());
            payload.put("duplicate", Boolean.valueOf(outcome.isDuplicate()));

            if (!outcome.isAccepted()) {
                auditLogService.recordSystem(null, "GATEWAY", "PAYMENT_IPN_REJECTED", "PAYMENT",
                        outcome.getTransactionId(), "FAILURE", req.getRemoteAddr(),
                        java.util.Collections.<String, Object>singletonMap("status", outcome.getStatus()));
                int code = "NOT_FOUND".equals(outcome.getStatus())
                        ? HttpServletResponse.SC_NOT_FOUND
                        : HttpServletResponse.SC_BAD_REQUEST;
                JsonUtil.writeJson(resp, code,
                        ApiResponse.error(outcome.getStatus(), outcome.getMessage()));
                return;
            }

            auditLogService.recordSystem(null, "GATEWAY", "PAYMENT_IPN_PROCESSED", "PAYMENT",
                    outcome.getTransactionId(), "SUCCESS", req.getRemoteAddr(), payload);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.ok(outcome.getMessage(), payload));
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error processing SSLCOMMERZ IPN", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to process IPN notification."));
        }
    }

    private static Map<String, String> extractParams(HttpServletRequest req) {
        Map<String, String> params = new LinkedHashMap<String, String>();
        Enumeration<String> names = req.getParameterNames();
        if (names != null) {
            while (names.hasMoreElements()) {
                String name = names.nextElement();
                String value = req.getParameter(name);
                if (value != null) {
                    params.put(name, value);
                }
            }
        }
        return params;
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }
}
