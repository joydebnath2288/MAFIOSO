package com.mafioso.payment;

import java.math.BigDecimal;

/**
 * Contract for server-side communication with the SSLCOMMERZ payment gateway.
 */
public interface SslCommerzClient {

    SessionInitResult initiateSession(SessionInitRequest request);

    OrderValidationResult validateOrder(String valId);

    OrderValidationResult queryByTransactionId(String transactionId);

    final class SessionInitRequest {
        private final String transactionId;
        private final BigDecimal totalAmount;
        private final String currency;
        private final String successUrl;
        private final String failUrl;
        private final String cancelUrl;
        private final String ipnUrl;
        private final String productName;
        private final String productCategory;
        private final String customerName;
        private final String customerEmail;
        private final String customerPhone;
        private final String customerAddress;
        private final String paymentUid;
        private final String applicationReference;

        public SessionInitRequest(String transactionId,
                                  BigDecimal totalAmount,
                                  String currency,
                                  String successUrl,
                                  String failUrl,
                                  String cancelUrl,
                                  String ipnUrl,
                                  String productName,
                                  String productCategory,
                                  String customerName,
                                  String customerEmail,
                                  String customerPhone,
                                  String customerAddress,
                                  String paymentUid,
                                  String applicationReference) {
            this.transactionId = transactionId;
            this.totalAmount = totalAmount;
            this.currency = currency;
            this.successUrl = successUrl;
            this.failUrl = failUrl;
            this.cancelUrl = cancelUrl;
            this.ipnUrl = ipnUrl;
            this.productName = productName;
            this.productCategory = productCategory;
            this.customerName = customerName;
            this.customerEmail = customerEmail;
            this.customerPhone = customerPhone;
            this.customerAddress = customerAddress;
            this.paymentUid = paymentUid;
            this.applicationReference = applicationReference;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public BigDecimal getTotalAmount() {
            return totalAmount;
        }

        public String getCurrency() {
            return currency;
        }

        public String getSuccessUrl() {
            return successUrl;
        }

        public String getFailUrl() {
            return failUrl;
        }

        public String getCancelUrl() {
            return cancelUrl;
        }

        public String getIpnUrl() {
            return ipnUrl;
        }

        public String getProductName() {
            return productName;
        }

        public String getProductCategory() {
            return productCategory;
        }

        public String getCustomerName() {
            return customerName;
        }

        public String getCustomerEmail() {
            return customerEmail;
        }

        public String getCustomerPhone() {
            return customerPhone;
        }

        public String getCustomerAddress() {
            return customerAddress;
        }

        public String getPaymentUid() {
            return paymentUid;
        }

        public String getApplicationReference() {
            return applicationReference;
        }
    }

    final class SessionInitResult {
        private final boolean success;
        private final String status;
        private final String sessionKey;
        private final String gatewayPageUrl;
        private final String failedReason;

        public SessionInitResult(boolean success,
                                 String status,
                                 String sessionKey,
                                 String gatewayPageUrl,
                                 String failedReason) {
            this.success = success;
            this.status = status;
            this.sessionKey = sessionKey;
            this.gatewayPageUrl = gatewayPageUrl;
            this.failedReason = failedReason;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getStatus() {
            return status;
        }

        public String getSessionKey() {
            return sessionKey;
        }

        public String getGatewayPageUrl() {
            return gatewayPageUrl;
        }

        public String getFailedReason() {
            return failedReason;
        }
    }

    final class OrderValidationResult {
        private final boolean reachable;
        private final String status;
        private final String transactionId;
        private final String valId;
        private final BigDecimal amount;
        private final BigDecimal storeAmount;
        private final String currency;
        private final String currencyType;
        private final String bankTranId;
        private final String cardType;
        private final String cardBrand;
        private final String cardIssuer;
        private final String tranDate;
        private final String error;
        private final String rawJson;

        public OrderValidationResult(boolean reachable,
                                     String status,
                                     String transactionId,
                                     String valId,
                                     BigDecimal amount,
                                     BigDecimal storeAmount,
                                     String currency,
                                     String currencyType,
                                     String bankTranId,
                                     String cardType,
                                     String cardBrand,
                                     String cardIssuer,
                                     String tranDate,
                                     String error,
                                     String rawJson) {
            this.reachable = reachable;
            this.status = status;
            this.transactionId = transactionId;
            this.valId = valId;
            this.amount = amount;
            this.storeAmount = storeAmount;
            this.currency = currency;
            this.currencyType = currencyType;
            this.bankTranId = bankTranId;
            this.cardType = cardType;
            this.cardBrand = cardBrand;
            this.cardIssuer = cardIssuer;
            this.tranDate = tranDate;
            this.error = error;
            this.rawJson = rawJson;
        }

        public boolean isReachable() {
            return reachable;
        }

        public String getStatus() {
            return status;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public String getValId() {
            return valId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public BigDecimal getStoreAmount() {
            return storeAmount;
        }

        public String getCurrency() {
            return currency;
        }

        public String getCurrencyType() {
            return currencyType;
        }

        public String getBankTranId() {
            return bankTranId;
        }

        public String getCardType() {
            return cardType;
        }

        public String getCardBrand() {
            return cardBrand;
        }

        public String getCardIssuer() {
            return cardIssuer;
        }

        public String getTranDate() {
            return tranDate;
        }

        public String getError() {
            return error;
        }

        public String getRawJson() {
            return rawJson;
        }
    }
}
