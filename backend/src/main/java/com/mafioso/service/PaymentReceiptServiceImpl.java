package com.mafioso.service;

import com.mafioso.dao.PaymentDAO;
import com.mafioso.dao.PaymentDAOImpl;
import com.mafioso.dto.PaymentReceiptResponse;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;
import com.mafioso.model.Role;
import com.mafioso.util.DatabaseUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collections;

/**
 * Receipt generation and strict authorization service.
 * Receipts are strictly denied unless the payment has been verified as {@code SUCCESS}
 * through the SSLCOMMERZ Order Validation API.
 */
public class PaymentReceiptServiceImpl implements PaymentReceiptService {

    private final PaymentDAO paymentDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public PaymentReceiptServiceImpl() {
        this(new PaymentDAOImpl(), DatabaseUtil::getConnection);
    }

    public PaymentReceiptServiceImpl(PaymentDAO paymentDao, AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.paymentDao = paymentDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public PaymentReceiptResponse getAuthorizedReceipt(AuthenticatedUser actor, long paymentId) throws SQLException {
        if (actor == null) {
            throw new AuthenticationException("Authentication required.");
        }

        Payment payment;
        try (Connection connection = connectionSupplier.get()) {
            payment = paymentDao.findById(connection, paymentId);
        }

        if (payment == null) {
            throw new ResourceNotFoundException("Payment record not found.");
        }

        enforceAccess(actor, payment);

        boolean verifiedSuccess = payment.getPaymentStatus() == PaymentStatus.SUCCESS
                && payment.getValidationStatus() != null
                && payment.getValidationStatus().isVerifiedSuccess()
                && payment.getReceiptNumber() != null;

        if (!verifiedSuccess) {
            throw new ValidationException(
                    "Receipt is unavailable because this payment has not been verified as SUCCESS.",
                    Collections.singletonMap("paymentStatus", "Receipts are issued only for verified successful payments.")
            );
        }

        PaymentReceiptResponse receipt = new PaymentReceiptResponse();
        receipt.setBrandName("MAFIOSO");
        receipt.setBrandSubtitle("Study Abroad Consultancy Platform • Bangladesh to UK");
        receipt.setReceiptNumber(payment.getReceiptNumber());
        receipt.setPaymentUid(payment.getPaymentUid());
        receipt.setTransactionId(payment.getTransactionId());
        receipt.setGatewayTransactionId(payment.getGatewayTransactionId());
        receipt.setBankTranId(payment.getBankTranId());
        receipt.setStudentId(payment.getStudentId());
        receipt.setStudentName(payment.getStudentName());
        receipt.setStudentEmail(payment.getStudentEmail());
        receipt.setStudentPhoneNumber(payment.getStudentPhoneNumber());
        receipt.setApplicationId(payment.getApplicationId());
        receipt.setApplicationReference(payment.getApplicationReference());
        receipt.setApplicationDegreeLevel(payment.getApplicationDegreeLevel());
        receipt.setApplicationSubject(payment.getApplicationSubject());
        receipt.setApplicationUniversity(payment.getApplicationUniversity());
        receipt.setApplicationIntake(payment.getApplicationIntake());
        receipt.setFeeType(payment.getFeeType() != null ? payment.getFeeType().name() : null);
        receipt.setFeeLabel(payment.getFeeLabel());
        receipt.setAmount(payment.getAmount());
        receipt.setCurrency(payment.getCurrency());
        receipt.setPaymentMethod(payment.getPaymentMethod());
        receipt.setCardBrand(payment.getCardBrand());
        receipt.setCardIssuer(payment.getCardIssuer());
        receipt.setPaymentStatus(payment.getPaymentStatus().name());
        receipt.setValidationStatus(payment.getValidationStatus().name());
        receipt.setGateway(payment.getGateway());
        receipt.setPaidAt(payment.getPaidAt() != null ? payment.getPaidAt().toString() : null);
        receipt.setValidatedAt(payment.getValidatedAt() != null ? payment.getValidatedAt().toString() : null);
        receipt.setIssuedAt(Instant.now().toString());
        return receipt;
    }

    @Override
    public String renderReceiptHtml(PaymentReceiptResponse r) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
                .append("<title>MAFIOSO Receipt ").append(escapeHtml(r.getReceiptNumber())).append("</title>")
                .append("<style>")
                .append("body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;background:#f7f4ee;color:#1f1b16;margin:0;padding:32px;}")
                .append(".sheet{max-width:740px;margin:0 auto;background:#fdfbf7;border:1px solid rgba(31,27,22,0.12);border-radius:14px;padding:36px;}")
                .append(".head{display:flex;justify-content:space-between;align-items:flex-start;border-bottom:1px solid rgba(31,27,22,0.1);padding-bottom:20px;margin-bottom:24px;}")
                .append(".brand{font-size:22px;font-weight:700;letter-spacing:0.04em;color:#1b4d3e;margin:0;}")
                .append(".sub{font-size:13px;color:#5e554a;margin-top:4px;}")
                .append(".badge{display:inline-block;padding:4px 10px;border-radius:999px;background:rgba(22,163,74,0.12);color:#15803d;font-size:12px;font-weight:600;}")
                .append(".mono{font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:13px;}")
                .append(".grid{display:grid;grid-template-columns:1fr 1fr;gap:20px;margin-bottom:24px;}")
                .append(".box{background:#f7f4ee;border:1px solid rgba(31,27,22,0.08);border-radius:10px;padding:16px;}")
                .append(".box h3{margin:0 0 10px;font-size:12px;text-transform:uppercase;letter-spacing:0.06em;color:#7b7266;}")
                .append("table{width:100%;border-collapse:collapse;margin-top:8px;}")
                .append("th,td{text-align:left;padding:10px 12px;border-bottom:1px solid rgba(31,27,22,0.09);font-size:14px;}")
                .append("th{color:#5e554a;font-weight:600;}")
                .append(".total-row td{font-weight:700;font-size:16px;border-bottom:none;color:#1b4d3e;}")
                .append(".foot{margin-top:28px;font-size:12px;color:#7b7266;border-top:1px solid rgba(31,27,22,0.08);padding-top:16px;}")
                .append("@media print{body{background:#fff;padding:0;}.sheet{border:none;}}")
                .append("</style></head><body><div class=\"sheet\">")
                .append("<div class=\"head\"><div>")
                .append("<div class=\"brand\">").append(escapeHtml(r.getBrandName())).append("</div>")
                .append("<div class=\"sub\">").append(escapeHtml(r.getBrandSubtitle())).append("</div>")
                .append("</div><div style=\"text-align:right;\">")
                .append("<div class=\"badge\">VERIFIED ").append(escapeHtml(r.getPaymentStatus())).append("</div>")
                .append("<div class=\"mono\" style=\"margin-top:8px;\">").append(escapeHtml(r.getReceiptNumber())).append("</div>")
                .append("</div></div>")
                .append("<div class=\"grid\">")
                .append("<div class=\"box\"><h3>Student Details</h3>")
                .append("<div><strong>").append(escapeHtml(r.getStudentName())).append("</strong></div>")
                .append("<div class=\"mono\">").append(escapeHtml(r.getStudentEmail())).append("</div>")
                .append("<div class=\"mono\">").append(escapeHtml(nonEmpty(r.getStudentPhoneNumber(), "—"))).append("</div>")
                .append("<div class=\"mono\">Student ID: #").append(r.getStudentId()).append("</div>")
                .append("</div>")
                .append("<div class=\"box\"><h3>Application & Gateway</h3>")
                .append("<div>Ref: <span class=\"mono\">").append(escapeHtml(r.getApplicationReference())).append("</span></div>")
                .append("<div>").append(escapeHtml(r.getApplicationDegreeLevel())).append(" — ").append(escapeHtml(r.getApplicationSubject())).append("</div>")
                .append("<div>").append(escapeHtml(r.getApplicationUniversity())).append("</div>")
                .append("<div class=\"mono\">Tx ID: ").append(escapeHtml(r.getTransactionId())).append("</div>")
                .append("</div></div>")
                .append("<table><thead><tr><th>Description</th><th>Method</th><th>Validation</th><th style=\"text-align:right;\">Amount</th></tr></thead><tbody>")
                .append("<tr><td>").append(escapeHtml(r.getFeeLabel())).append("</td>")
                .append("<td>").append(escapeHtml(nonEmpty(r.getPaymentMethod(), r.getGateway()))).append("</td>")
                .append("<td class=\"mono\">").append(escapeHtml(r.getValidationStatus())).append("</td>")
                .append("<td class=\"mono\" style=\"text-align:right;\">").append(escapeHtml(r.getCurrency())).append(" ").append(r.getAmount().toPlainString()).append("</td></tr>")
                .append("<tr class=\"total-row\"><td colspan=\"3\">Total Paid (Verified)</td>")
                .append("<td class=\"mono\" style=\"text-align:right;\">").append(escapeHtml(r.getCurrency())).append(" ").append(r.getAmount().toPlainString()).append("</td></tr>")
                .append("</tbody></table>")
                .append("<div class=\"foot\">")
                .append("<div>Payment Date: <span class=\"mono\">").append(escapeHtml(nonEmpty(r.getPaidAt(), r.getValidatedAt()))).append("</span></div>")
                .append("<div>Gateway Validation ID: <span class=\"mono\">").append(escapeHtml(nonEmpty(r.getGatewayTransactionId(), "—"))).append("</span></div>")
                .append("<div style=\"margin-top:8px;\">Official electronic receipt issued by MAFIOSO after SSLCOMMERZ Order Validation API verification.</div>")
                .append("</div></div></body></html>");
        return html.toString();
    }

    private static void enforceAccess(AuthenticatedUser actor, Payment payment) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.STUDENT) {
            if (payment.getStudentId() == null || payment.getStudentId().longValue() != actor.getId()) {
                throw new ForbiddenException("You do not have permission to access another student's receipt.");
            }
            return;
        }
        if (actor.getRole() == Role.CONSULTANT) {
            if (payment.getAssignedConsultantId() == null
                    || payment.getAssignedConsultantId().longValue() != actor.getId()) {
                throw new ForbiddenException("You do not have permission to access receipts for an unassigned application.");
            }
            return;
        }
        throw new ForbiddenException("Access denied.");
    }

    private static String nonEmpty(String val, String fallback) {
        return (val == null || val.trim().isEmpty()) ? fallback : val;
    }

    private static String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
}
