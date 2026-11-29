package com.mafioso.service;

import com.mafioso.dto.FeeScheduleItemResponse;
import com.mafioso.dto.InitiatePaymentRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.PaymentDetailResponse;
import com.mafioso.dto.PaymentInitiationResponse;
import com.mafioso.dto.PaymentResponse;
import com.mafioso.model.AuthenticatedUser;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Business service for consultancy fee calculation, SSLCOMMERZ payment initiation,
 * server-side gateway verification, idempotent IPN handling, and authorized payment queries.
 */
public interface PaymentService {

    List<FeeScheduleItemResponse> getApplicableFeesForStudent(long studentId, Long applicationId) throws SQLException;

    PaymentInitiationResponse initiateStudentPayment(long studentId,
                                                     InitiatePaymentRequest request,
                                                     String fallbackBaseUrl) throws SQLException;

    GatewayCallbackOutcome handleSuccessCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException;

    GatewayCallbackOutcome handleFailCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException;

    GatewayCallbackOutcome handleCancelCallback(Map<String, String> params, String fallbackBaseUrl) throws SQLException;

    IpnOutcome handleIpnNotification(Map<String, String> params) throws SQLException;

    PaymentDetailResponse verifyPendingPayment(AuthenticatedUser actor, long paymentId) throws SQLException;

    PagedResponse<PaymentResponse> listStudentPayments(long studentId,
                                                       Long applicationId,
                                                       String status,
                                                       int page,
                                                       int pageSize) throws SQLException;

    PaymentDetailResponse getStudentPaymentDetail(long studentId, long paymentId) throws SQLException;

    PaymentDetailResponse getStudentPaymentByTransactionId(long studentId, String transactionId) throws SQLException;

    Map<String, Object> listStaffPayments(AuthenticatedUser staff,
                                          String search,
                                          String status,
                                          String dateFrom,
                                          String dateTo,
                                          Long studentId,
                                          Long applicationId,
                                          int page,
                                          int pageSize) throws SQLException;

    PaymentDetailResponse getStaffPaymentDetail(AuthenticatedUser staff, long paymentId) throws SQLException;

    final class GatewayCallbackOutcome {
        private final String outcome;
        private final String transactionId;
        private final String redirectUrl;
        private final String message;

        public GatewayCallbackOutcome(String outcome, String transactionId, String redirectUrl, String message) {
            this.outcome = outcome;
            this.transactionId = transactionId;
            this.redirectUrl = redirectUrl;
            this.message = message;
        }

        public String getOutcome() {
            return outcome;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public String getRedirectUrl() {
            return redirectUrl;
        }

        public String getMessage() {
            return message;
        }
    }

    final class IpnOutcome {
        private final boolean accepted;
        private final boolean duplicate;
        private final String status;
        private final String transactionId;
        private final String message;

        public IpnOutcome(boolean accepted, boolean duplicate, String status, String transactionId, String message) {
            this.accepted = accepted;
            this.duplicate = duplicate;
            this.status = status;
            this.transactionId = transactionId;
            this.message = message;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public boolean isDuplicate() {
            return duplicate;
        }

        public String getStatus() {
            return status;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public String getMessage() {
            return message;
        }
    }
}
