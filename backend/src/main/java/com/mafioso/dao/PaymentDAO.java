package com.mafioso.dao;

import com.mafioso.model.ConsultancyFeeType;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;
import com.mafioso.model.PaymentTransactionEvent;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * JDBC persistence contract for {@code payments}, {@code payment_transactions},
 * and {@code payment_receipt_sequences}.
 */
public interface PaymentDAO {

    Payment create(Connection connection, Payment payment) throws SQLException;

    Payment findById(Connection connection, long paymentId) throws SQLException;

    Payment findByTransactionId(Connection connection, String transactionId) throws SQLException;

    Payment findByTransactionIdForUpdate(Connection connection, String transactionId) throws SQLException;

    boolean hasBlockingPayment(Connection connection, long applicationId, ConsultancyFeeType feeType) throws SQLException;

    List<Payment> findByApplicationId(Connection connection, long applicationId) throws SQLException;

    List<Payment> findByStudentId(Connection connection,
                                  long studentId,
                                  Long applicationId,
                                  PaymentStatus statusFilter,
                                  int offset,
                                  int limit) throws SQLException;

    long countByStudentId(Connection connection,
                          long studentId,
                          Long applicationId,
                          PaymentStatus statusFilter) throws SQLException;

    List<Payment> findAll(Connection connection,
                          String search,
                          PaymentStatus statusFilter,
                          LocalDate dateFrom,
                          LocalDate dateTo,
                          Long studentId,
                          Long applicationId,
                          Long assignedConsultantId,
                          int offset,
                          int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  PaymentStatus statusFilter,
                  LocalDate dateFrom,
                  LocalDate dateTo,
                  Long studentId,
                  Long applicationId,
                  Long assignedConsultantId) throws SQLException;

    Map<String, Object> getPaymentMetrics(Connection connection, Long assignedConsultantId) throws SQLException;

    boolean updateGatewaySession(Connection connection,
                                 long paymentId,
                                 String sessionKey,
                                 String gatewayUrl) throws SQLException;

    boolean updateVerificationOutcome(Connection connection, Payment payment) throws SQLException;

    String nextReceiptNumber(Connection connection, int year) throws SQLException;

    void addTransactionEvent(Connection connection, PaymentTransactionEvent event) throws SQLException;

    List<PaymentTransactionEvent> findEventsByPaymentId(Connection connection, long paymentId) throws SQLException;
}
