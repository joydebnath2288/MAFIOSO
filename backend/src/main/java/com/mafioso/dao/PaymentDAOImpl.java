package com.mafioso.dao;

import com.mafioso.model.ConsultancyFeeType;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;
import com.mafioso.model.PaymentTransactionEvent;
import com.mafioso.model.PaymentValidationStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parameterized JDBC implementation of {@link PaymentDAO}.
 */
public class PaymentDAOImpl implements PaymentDAO {

    private static final String BASE_SELECT =
            "SELECT p.id, p.payment_uid, p.transaction_id, p.student_id, p.application_id, "
                    + "p.fee_type, p.fee_label, p.amount, p.currency, p.payment_status, p.gateway, "
                    + "p.gateway_session_key, p.gateway_url, p.gateway_transaction_id, p.bank_tran_id, "
                    + "p.validation_status, p.payment_method, p.card_brand, p.card_issuer, p.store_amount, "
                    + "p.receipt_number, p.failure_reason, p.validated_at, p.paid_at, p.created_at, p.updated_at, "
                    + "s.full_name AS student_name, s.email AS student_email, s.phone_number AS student_phone, "
                    + "a.reference_number AS application_reference, a.degree_level AS application_degree_level, "
                    + "a.preferred_subject AS application_subject, a.preferred_university AS application_university, "
                    + "a.intended_intake AS application_intake, a.assigned_consultant_id, "
                    + "c.full_name AS consultant_name "
                    + "FROM payments p "
                    + "INNER JOIN users s ON s.id = p.student_id "
                    + "INNER JOIN applications a ON a.id = p.application_id "
                    + "LEFT JOIN users c ON c.id = a.assigned_consultant_id ";

    @Override
    public Payment create(Connection connection, Payment p) throws SQLException {
        String sql = "INSERT INTO payments ("
                + "payment_uid, transaction_id, student_id, application_id, fee_type, fee_label, "
                + "amount, currency, payment_status, gateway, validation_status"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, p.getPaymentUid());
            stmt.setString(2, p.getTransactionId());
            stmt.setLong(3, p.getStudentId());
            stmt.setLong(4, p.getApplicationId());
            stmt.setString(5, p.getFeeType().name());
            stmt.setString(6, p.getFeeLabel());
            stmt.setBigDecimal(7, p.getAmount());
            stmt.setString(8, p.getCurrency());
            stmt.setString(9, p.getPaymentStatus().name());
            stmt.setString(10, p.getGateway());
            stmt.setString(11, p.getValidationStatus().name());

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted payment row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated payment ID");
                }
                long id = keys.getLong(1);
                return findById(connection, id);
            }
        }
    }

    @Override
    public Payment findById(Connection connection, long paymentId) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, paymentId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapPayment(rs) : null;
            }
        }
    }

    @Override
    public Payment findByTransactionId(Connection connection, String transactionId) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.transaction_id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, transactionId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapPayment(rs) : null;
            }
        }
    }

    @Override
    public Payment findByTransactionIdForUpdate(Connection connection, String transactionId) throws SQLException {
        String lockSql = "SELECT id FROM payments WHERE transaction_id = ? FOR UPDATE";
        Long id = null;
        try (PreparedStatement stmt = connection.prepareStatement(lockSql)) {
            stmt.setString(1, transactionId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    id = Long.valueOf(rs.getLong("id"));
                }
            }
        }
        return id == null ? null : findById(connection, id.longValue());
    }

    @Override
    public boolean hasBlockingPayment(Connection connection, long applicationId, ConsultancyFeeType feeType) throws SQLException {
        String sql = "SELECT 1 FROM payments WHERE application_id = ? AND fee_type = ? "
                + "AND payment_status IN ('PENDING', 'SUCCESS') LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, applicationId);
            stmt.setString(2, feeType.name());
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<Payment> findByApplicationId(Connection connection, long applicationId) throws SQLException {
        String sql = BASE_SELECT + "WHERE p.application_id = ? ORDER BY p.created_at DESC, p.id DESC";
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(applicationId));
        return queryList(connection, sql, params);
    }

    @Override
    public List<Payment> findByStudentId(Connection connection,
                                         long studentId,
                                         Long applicationId,
                                         PaymentStatus statusFilter,
                                         int offset,
                                         int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE p.student_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(studentId));
        if (applicationId != null) {
            sql.append("AND p.application_id = ? ");
            params.add(applicationId);
        }
        if (statusFilter != null) {
            sql.append("AND p.payment_status = ? ");
            params.add(statusFilter.name());
        }
        sql.append("ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));
        return queryList(connection, sql.toString(), params);
    }

    @Override
    public long countByStudentId(Connection connection,
                                 long studentId,
                                 Long applicationId,
                                 PaymentStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM payments p WHERE p.student_id = ? ");
        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(studentId));
        if (applicationId != null) {
            sql.append("AND p.application_id = ? ");
            params.add(applicationId);
        }
        if (statusFilter != null) {
            sql.append("AND p.payment_status = ? ");
            params.add(statusFilter.name());
        }
        return queryCount(connection, sql.toString(), params);
    }

    @Override
    public List<Payment> findAll(Connection connection,
                                 String search,
                                 PaymentStatus statusFilter,
                                 LocalDate dateFrom,
                                 LocalDate dateTo,
                                 Long studentId,
                                 Long applicationId,
                                 Long assignedConsultantId,
                                 int offset,
                                 int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, statusFilter, dateFrom, dateTo, studentId, applicationId, assignedConsultantId);
        sql.append("ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));
        return queryList(connection, sql.toString(), params);
    }

    @Override
    public long countAll(Connection connection,
                         String search,
                         PaymentStatus statusFilter,
                         LocalDate dateFrom,
                         LocalDate dateTo,
                         Long studentId,
                         Long applicationId,
                         Long assignedConsultantId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total FROM payments p "
                        + "INNER JOIN users s ON s.id = p.student_id "
                        + "INNER JOIN applications a ON a.id = p.application_id "
                        + "WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendFilters(sql, params, search, statusFilter, dateFrom, dateTo, studentId, applicationId, assignedConsultantId);
        return queryCount(connection, sql.toString(), params);
    }

    @Override
    public Map<String, Object> getPaymentMetrics(Connection connection, Long assignedConsultantId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total_count, "
                        + "SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN 1 ELSE 0 END) AS success_count, "
                        + "SUM(CASE WHEN p.payment_status = 'PENDING' THEN 1 ELSE 0 END) AS pending_count, "
                        + "SUM(CASE WHEN p.payment_status IN ('FAILED', 'CANCELLED', 'INVALID') THEN 1 ELSE 0 END) AS failed_count, "
                        + "COALESCE(SUM(CASE WHEN p.payment_status = 'SUCCESS' THEN p.amount ELSE 0 END), 0) AS total_collected "
                        + "FROM payments p INNER JOIN applications a ON a.id = p.application_id ");
        List<Object> params = new ArrayList<Object>();
        if (assignedConsultantId != null) {
            sql.append("WHERE a.assigned_consultant_id = ? ");
            params.add(assignedConsultantId);
        }

        Map<String, Object> metrics = new LinkedHashMap<String, Object>();
        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    metrics.put("totalPayments", Long.valueOf(rs.getLong("total_count")));
                    metrics.put("successfulPayments", Long.valueOf(rs.getLong("success_count")));
                    metrics.put("pendingPayments", Long.valueOf(rs.getLong("pending_count")));
                    metrics.put("failedOrCancelledPayments", Long.valueOf(rs.getLong("failed_count")));
                    BigDecimal totalCollected = rs.getBigDecimal("total_collected");
                    metrics.put("totalCollectedAmount", totalCollected != null ? totalCollected : BigDecimal.ZERO);
                }
            }
        }
        return metrics;
    }

    @Override
    public boolean updateGatewaySession(Connection connection,
                                        long paymentId,
                                        String sessionKey,
                                        String gatewayUrl) throws SQLException {
        String sql = "UPDATE payments SET gateway_session_key = ?, gateway_url = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            setNullableString(stmt, 1, sessionKey);
            setNullableString(stmt, 2, gatewayUrl);
            stmt.setLong(3, paymentId);
            return stmt.executeUpdate() == 1;
        }
    }

    @Override
    public boolean updateVerificationOutcome(Connection connection, Payment p) throws SQLException {
        String sql = "UPDATE payments SET "
                + "payment_status = ?, "
                + "validation_status = ?, "
                + "gateway_transaction_id = ?, "
                + "bank_tran_id = ?, "
                + "payment_method = ?, "
                + "card_brand = ?, "
                + "card_issuer = ?, "
                + "store_amount = ?, "
                + "receipt_number = ?, "
                + "failure_reason = ?, "
                + "validated_at = ?, "
                + "paid_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, p.getPaymentStatus().name());
            stmt.setString(2, p.getValidationStatus().name());
            setNullableString(stmt, 3, p.getGatewayTransactionId());
            setNullableString(stmt, 4, p.getBankTranId());
            setNullableString(stmt, 5, p.getPaymentMethod());
            setNullableString(stmt, 6, p.getCardBrand());
            setNullableString(stmt, 7, p.getCardIssuer());
            if (p.getStoreAmount() == null) {
                stmt.setNull(8, Types.DECIMAL);
            } else {
                stmt.setBigDecimal(8, p.getStoreAmount());
            }
            setNullableString(stmt, 9, p.getReceiptNumber());
            setNullableString(stmt, 10, p.getFailureReason());
            setNullableTimestamp(stmt, 11, p.getValidatedAt());
            setNullableTimestamp(stmt, 12, p.getPaidAt());
            stmt.setLong(13, p.getId());
            return stmt.executeUpdate() == 1;
        }
    }

    @Override
    public String nextReceiptNumber(Connection connection, int year) throws SQLException {
        String initSql = "INSERT INTO payment_receipt_sequences (ref_year, last_seq) VALUES (?, 0) "
                + "ON DUPLICATE KEY UPDATE ref_year = ref_year";
        try (PreparedStatement stmt = connection.prepareStatement(initSql)) {
            stmt.setInt(1, year);
            stmt.executeUpdate();
        }

        long nextSeq;
        String lockSql = "SELECT last_seq FROM payment_receipt_sequences WHERE ref_year = ? FOR UPDATE";
        try (PreparedStatement stmt = connection.prepareStatement(lockSql)) {
            stmt.setInt(1, year);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Failed to lock receipt sequence row for year " + year);
                }
                nextSeq = rs.getLong("last_seq") + 1L;
            }
        }

        String updateSql = "UPDATE payment_receipt_sequences SET last_seq = ? WHERE ref_year = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateSql)) {
            stmt.setLong(1, nextSeq);
            stmt.setInt(2, year);
            stmt.executeUpdate();
        }

        return String.format(Locale.ROOT, "RCP-%04d-%06d", year, nextSeq);
    }

    @Override
    public void addTransactionEvent(Connection connection, PaymentTransactionEvent event) throws SQLException {
        String sql = "INSERT INTO payment_transactions ("
                + "payment_id, event_type, event_source, gateway_status, val_id, bank_tran_id, "
                + "reported_amount, reported_currency, validation_result, is_duplicate, note, raw_payload"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, event.getPaymentId());
            stmt.setString(2, event.getEventType());
            stmt.setString(3, event.getEventSource());
            setNullableString(stmt, 4, event.getGatewayStatus());
            setNullableString(stmt, 5, event.getValId());
            setNullableString(stmt, 6, event.getBankTranId());
            if (event.getReportedAmount() == null) {
                stmt.setNull(7, Types.DECIMAL);
            } else {
                stmt.setBigDecimal(7, event.getReportedAmount());
            }
            setNullableString(stmt, 8, event.getReportedCurrency());
            setNullableString(stmt, 9, event.getValidationResult());
            stmt.setBoolean(10, event.isDuplicate());
            setNullableString(stmt, 11, event.getNote());
            setNullableString(stmt, 12, event.getRawPayload());
            stmt.executeUpdate();
        }
    }

    @Override
    public List<PaymentTransactionEvent> findEventsByPaymentId(Connection connection, long paymentId) throws SQLException {
        String sql = "SELECT id, payment_id, event_type, event_source, gateway_status, val_id, bank_tran_id, "
                + "reported_amount, reported_currency, validation_result, is_duplicate, note, raw_payload, created_at "
                + "FROM payment_transactions WHERE payment_id = ? ORDER BY created_at ASC, id ASC";
        List<PaymentTransactionEvent> items = new ArrayList<PaymentTransactionEvent>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, paymentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PaymentTransactionEvent ev = new PaymentTransactionEvent();
                    ev.setId(Long.valueOf(rs.getLong("id")));
                    ev.setPaymentId(Long.valueOf(rs.getLong("payment_id")));
                    ev.setEventType(rs.getString("event_type"));
                    ev.setEventSource(rs.getString("event_source"));
                    ev.setGatewayStatus(rs.getString("gateway_status"));
                    ev.setValId(rs.getString("val_id"));
                    ev.setBankTranId(rs.getString("bank_tran_id"));
                    ev.setReportedAmount(rs.getBigDecimal("reported_amount"));
                    ev.setReportedCurrency(rs.getString("reported_currency"));
                    ev.setValidationResult(rs.getString("validation_result"));
                    ev.setDuplicate(rs.getBoolean("is_duplicate"));
                    ev.setNote(rs.getString("note"));
                    ev.setRawPayload(rs.getString("raw_payload"));
                    Timestamp created = rs.getTimestamp("created_at");
                    if (created != null) {
                        ev.setCreatedAt(created.toInstant());
                    }
                    items.add(ev);
                }
            }
        }
        return items;
    }

    private static void appendFilters(StringBuilder sql,
                                      List<Object> params,
                                      String search,
                                      PaymentStatus statusFilter,
                                      LocalDate dateFrom,
                                      LocalDate dateTo,
                                      Long studentId,
                                      Long applicationId,
                                      Long assignedConsultantId) {
        if (statusFilter != null) {
            sql.append("AND p.payment_status = ? ");
            params.add(statusFilter.name());
        }
        if (studentId != null) {
            sql.append("AND p.student_id = ? ");
            params.add(studentId);
        }
        if (applicationId != null) {
            sql.append("AND p.application_id = ? ");
            params.add(applicationId);
        }
        if (assignedConsultantId != null) {
            sql.append("AND a.assigned_consultant_id = ? ");
            params.add(assignedConsultantId);
        }
        if (dateFrom != null) {
            Instant start = dateFrom.atStartOfDay(ZoneOffset.UTC).toInstant();
            sql.append("AND p.created_at >= ? ");
            params.add(Timestamp.from(start));
        }
        if (dateTo != null) {
            Instant endExclusive = dateTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            sql.append("AND p.created_at < ? ");
            params.add(Timestamp.from(endExclusive));
        }
        if (search != null && !search.trim().isEmpty()) {
            String escaped = escapeLikePattern(search.trim().toLowerCase(Locale.ROOT));
            String like = "%" + escaped + "%";
            sql.append("AND (LOWER(p.transaction_id) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(p.payment_uid) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(COALESCE(p.receipt_number, '')) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(COALESCE(p.gateway_transaction_id, '')) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(a.reference_number) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(s.full_name) LIKE ? ESCAPE '\\\\' "
                    + "OR LOWER(s.email) LIKE ? ESCAPE '\\\\') ");
            for (int i = 0; i < 7; i++) {
                params.add(like);
            }
        }
    }

    private List<Payment> queryList(Connection connection, String sql, List<Object> params) throws SQLException {
        List<Payment> list = new ArrayList<Payment>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPayment(rs));
                }
            }
        }
        return list;
    }

    private long queryCount(Connection connection, String sql, List<Object> params) throws SQLException {
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong("total") : 0L;
            }
        }
    }

    private static void bindParameters(PreparedStatement stmt, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Long) {
                stmt.setLong(i + 1, ((Long) val).longValue());
            } else if (val instanceof Integer) {
                stmt.setInt(i + 1, ((Integer) val).intValue());
            } else if (val instanceof Timestamp) {
                stmt.setTimestamp(i + 1, (Timestamp) val);
            } else {
                stmt.setString(i + 1, String.valueOf(val));
            }
        }
    }

    private static String escapeLikePattern(String raw) {
        return raw.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static void setNullableString(PreparedStatement stmt, int idx, String value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.VARCHAR);
        } else {
            stmt.setString(idx, value);
        }
    }

    private static void setNullableTimestamp(PreparedStatement stmt, int idx, Instant value) throws SQLException {
        if (value == null) {
            stmt.setNull(idx, Types.TIMESTAMP);
        } else {
            stmt.setTimestamp(idx, Timestamp.from(value));
        }
    }

    private static Payment mapPayment(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(Long.valueOf(rs.getLong("id")));
        p.setPaymentUid(rs.getString("payment_uid"));
        p.setTransactionId(rs.getString("transaction_id"));
        p.setStudentId(Long.valueOf(rs.getLong("student_id")));
        p.setApplicationId(Long.valueOf(rs.getLong("application_id")));
        p.setFeeType(ConsultancyFeeType.fromString(rs.getString("fee_type")));
        p.setFeeLabel(rs.getString("fee_label"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setCurrency(rs.getString("currency"));
        p.setPaymentStatus(PaymentStatus.fromString(rs.getString("payment_status")));
        p.setGateway(rs.getString("gateway"));
        p.setGatewaySessionKey(rs.getString("gateway_session_key"));
        p.setGatewayUrl(rs.getString("gateway_url"));
        p.setGatewayTransactionId(rs.getString("gateway_transaction_id"));
        p.setBankTranId(rs.getString("bank_tran_id"));
        p.setValidationStatus(PaymentValidationStatus.fromString(rs.getString("validation_status")));
        p.setPaymentMethod(rs.getString("payment_method"));
        p.setCardBrand(rs.getString("card_brand"));
        p.setCardIssuer(rs.getString("card_issuer"));
        p.setStoreAmount(rs.getBigDecimal("store_amount"));
        p.setReceiptNumber(rs.getString("receipt_number"));
        p.setFailureReason(rs.getString("failure_reason"));

        Timestamp validatedTs = rs.getTimestamp("validated_at");
        if (validatedTs != null) p.setValidatedAt(validatedTs.toInstant());
        Timestamp paidTs = rs.getTimestamp("paid_at");
        if (paidTs != null) p.setPaidAt(paidTs.toInstant());
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) p.setCreatedAt(createdTs.toInstant());
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) p.setUpdatedAt(updatedTs.toInstant());

        p.setStudentName(rs.getString("student_name"));
        p.setStudentEmail(rs.getString("student_email"));
        p.setStudentPhoneNumber(rs.getString("student_phone"));
        p.setApplicationReference(rs.getString("application_reference"));
        p.setApplicationDegreeLevel(rs.getString("application_degree_level"));
        p.setApplicationSubject(rs.getString("application_subject"));
        p.setApplicationUniversity(rs.getString("application_university"));
        p.setApplicationIntake(rs.getString("application_intake"));

        long consultantId = rs.getLong("assigned_consultant_id");
        if (!rs.wasNull()) {
            p.setAssignedConsultantId(Long.valueOf(consultantId));
            p.setAssignedConsultantName(rs.getString("consultant_name"));
        }
        return p;
    }
}
