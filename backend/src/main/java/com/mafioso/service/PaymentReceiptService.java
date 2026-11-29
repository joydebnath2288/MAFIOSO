package com.mafioso.service;

import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.model.AuthenticatedUser;

import java.sql.SQLException;

/**
 * Generates verified payment receipts strictly for authorized users and verified SUCCESS payments.
 */
public interface PaymentReceiptService {

    PaymentReceiptResponse getAuthorizedReceipt(AuthenticatedUser actor, long paymentId) throws SQLException;

    String renderReceiptHtml(PaymentReceiptResponse receipt);
}
