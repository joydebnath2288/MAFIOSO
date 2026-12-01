package com.mafioso.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.mafioso.service.PaymentGatewayException;
import com.mafioso.util.JsonUtil;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pure Java 8 {@link HttpURLConnection} client for SSLCOMMERZ v4 Hosted Checkout
 * Session API and Order Validation API with explicit TLS 1.2+ enforcement.
 */
public class SslCommerzHttpClient implements SslCommerzClient {

    private static final Logger LOGGER = Logger.getLogger(SslCommerzHttpClient.class.getName());
    private static final int MAX_RESPONSE_BYTES = 262144;
    private static final SSLSocketFactory TLS_12_PLUS_FACTORY = createTls12PlusSocketFactory();

    @Override
    public SessionInitResult initiateSession(SessionInitRequest req) {
        String storeId = SslCommerzConfig.getStoreId();
        String storePassword = SslCommerzConfig.getStorePassword();
        if (storeId == null || storePassword == null) {
            throw new PaymentGatewayException(
                    "SSLCOMMERZ gateway credentials are not configured on the server. Set SSLCOMMERZ_STORE_ID and SSLCOMMERZ_STORE_PASSWORD."
            );
        }

        Map<String, String> form = new LinkedHashMap<String, String>();
        form.put("store_id", storeId);
        form.put("store_passwd", storePassword);
        form.put("total_amount", req.getTotalAmount().toPlainString());
        form.put("currency", req.getCurrency());
        form.put("tran_id", req.getTransactionId());
        form.put("success_url", req.getSuccessUrl());
        form.put("fail_url", req.getFailUrl());
        form.put("cancel_url", req.getCancelUrl());
        form.put("ipn_url", req.getIpnUrl());
        form.put("shipping_method", "NO");
        form.put("num_of_item", "1");
        form.put("product_name", nonEmptyOrDefault(req.getProductName(), "MAFIOSO Consultancy Fee"));
        form.put("product_category", nonEmptyOrDefault(req.getProductCategory(), "Education Consultancy"));
        form.put("product_profile", "non-physical-goods");
        form.put("cus_name", nonEmptyOrDefault(req.getCustomerName(), "MAFIOSO Student"));
        form.put("cus_email", nonEmptyOrDefault(req.getCustomerEmail(), "student@mafioso.local"));
        form.put("cus_add1", nonEmptyOrDefault(req.getCustomerAddress(), "Dhaka, Bangladesh"));
        form.put("cus_city", "Dhaka");
        form.put("cus_postcode", "1000");
        form.put("cus_country", "Bangladesh");
        form.put("cus_phone", nonEmptyOrDefault(req.getCustomerPhone(), "+8801700000000"));
        if (req.getPaymentUid() != null) {
            form.put("value_a", req.getPaymentUid());
        }
        if (req.getApplicationReference() != null) {
            form.put("value_b", req.getApplicationReference());
        }

        String sessionUrl = SslCommerzConfig.getSessionUrl();
        try {
            String body = postForm(sessionUrl, form);
            JsonNode root = JsonUtil.getObjectMapper().readTree(body);
            String status = textOrNull(root, "status");
            String sessionKey = textOrNull(root, "sessionkey");
            String gatewayPageUrl = textOrNull(root, "GatewayPageURL");
            String failedReason = textOrNull(root, "failedreason");

            boolean ok = "SUCCESS".equalsIgnoreCase(status)
                    && gatewayPageUrl != null
                    && !gatewayPageUrl.isEmpty();

            return new SessionInitResult(ok, status, sessionKey, gatewayPageUrl, failedReason);
        } catch (IOException ex) {
            LOGGER.log(Level.WARNING, "Failed communicating with SSLCOMMERZ session API", ex);
            throw new PaymentGatewayException("Unable to connect to SSLCOMMERZ payment gateway. Please try again.");
        }
    }

    @Override
    public OrderValidationResult validateOrder(String valId) {
        String storeId = SslCommerzConfig.getStoreId();
        String storePassword = SslCommerzConfig.getStorePassword();
        if (storeId == null || storePassword == null) {
            throw new PaymentGatewayException("SSLCOMMERZ gateway credentials are not configured on the server.");
        }
        if (valId == null || valId.trim().isEmpty()) {
            return unreachableResult("Missing SSLCOMMERZ val_id parameter.");
        }

        String url = SslCommerzConfig.getValidationUrl()
                + "?val_id=" + urlEncode(valId.trim())
                + "&store_id=" + urlEncode(storeId)
                + "&store_passwd=" + urlEncode(storePassword)
                + "&format=json";

        return executeValidationGet(url);
    }

    @Override
    public OrderValidationResult queryByTransactionId(String transactionId) {
        String storeId = SslCommerzConfig.getStoreId();
        String storePassword = SslCommerzConfig.getStorePassword();
        if (storeId == null || storePassword == null) {
            throw new PaymentGatewayException("SSLCOMMERZ gateway credentials are not configured on the server.");
        }
        if (transactionId == null || transactionId.trim().isEmpty()) {
            return unreachableResult("Missing transaction ID.");
        }

        String url = SslCommerzConfig.getTransactionQueryUrl()
                + "?tran_id=" + urlEncode(transactionId.trim())
                + "&store_id=" + urlEncode(storeId)
                + "&store_passwd=" + urlEncode(storePassword)
                + "&format=json";

        return executeValidationGet(url);
    }

    private OrderValidationResult executeValidationGet(String fullUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(fullUrl);
            conn = openConfiguredConnection(url);
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(SslCommerzConfig.getConnectTimeoutMs());
            conn.setReadTimeout(SslCommerzConfig.getReadTimeoutMs());
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            String rawJson = readStream(code >= 400 ? conn.getErrorStream() : conn.getInputStream());
            if (code < 200 || code >= 300 || rawJson == null || rawJson.trim().isEmpty()) {
                return unreachableResult("Gateway validation HTTP " + code);
            }

            JsonNode root = JsonUtil.getObjectMapper().readTree(rawJson);
            JsonNode target = root;
            // merchantTransIDvalidationAPI may return { "element": [ { ... } ] }
            if (root.has("element") && root.get("element").isArray() && root.get("element").size() > 0) {
                target = root.get("element").get(0);
            }

            return new OrderValidationResult(
                    true,
                    textOrNull(target, "status"),
                    textOrNull(target, "tran_id"),
                    textOrNull(target, "val_id"),
                    parseDecimal(textOrNull(target, "amount")),
                    parseDecimal(textOrNull(target, "store_amount")),
                    textOrNull(target, "currency"),
                    textOrNull(target, "currency_type"),
                    textOrNull(target, "bank_tran_id"),
                    textOrNull(target, "card_type"),
                    textOrNull(target, "card_brand"),
                    textOrNull(target, "card_issuer"),
                    textOrNull(target, "tran_date"),
                    textOrNull(target, "error"),
                    rawJson
            );
        } catch (IOException ex) {
            // Never log raw exception message/stack if it could contain query string credentials
            LOGGER.log(Level.WARNING, "Failed querying SSLCOMMERZ Order Validation API ({0})",
                    ex.getClass().getSimpleName());
            return unreachableResult("SSLCOMMERZ Order Validation API unreachable.");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String postForm(String targetUrl, Map<String, String> params) throws IOException {
        String encoded = encodeForm(params);
        byte[] payloadBytes = encoded.getBytes(StandardCharsets.UTF_8);

        HttpURLConnection conn = null;
        try {
            URL url = new URL(targetUrl);
            conn = openConfiguredConnection(url);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(SslCommerzConfig.getConnectTimeoutMs());
            conn.setReadTimeout(SslCommerzConfig.getReadTimeoutMs());
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setFixedLengthStreamingMode(payloadBytes.length);

            try (OutputStream out = conn.getOutputStream()) {
                out.write(payloadBytes);
                out.flush();
            }

            int status = conn.getResponseCode();
            String responseBody = readStream(status >= 400 ? conn.getErrorStream() : conn.getInputStream());
            if (status < 200 || status >= 300) {
                throw new PaymentGatewayException("SSLCOMMERZ gateway returned HTTP " + status);
            }
            return responseBody;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String encodeForm(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
        }
        return sb.toString();
    }

    private static String urlEncode(String val) {
        try {
            return URLEncoder.encode(val, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException ex) {
            throw new IllegalStateException("UTF-8 encoding unsupported", ex);
        }
    }

    private static String readStream(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        try {
            int n;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new IOException("SSLCOMMERZ response exceeded maximum size");
                }
                out.write(buffer, 0, n);
            }
        } finally {
            in.close();
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String textOrNull(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        String text = node.get(field).asText();
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static BigDecimal parseDecimal(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String nonEmptyOrDefault(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    private static OrderValidationResult unreachableResult(String error) {
        return new OrderValidationResult(
                false, null, null, null, null, null, null, null,
                null, null, null, null, null, error, null
        );
    }

    private static HttpURLConnection openConfiguredConnection(URL url) throws IOException {
        String protocol = url.getProtocol() == null ? "" : url.getProtocol().toLowerCase(Locale.ROOT);
        if (!SslCommerzConfig.isSandbox() && !"https".equals(protocol)) {
            throw new PaymentGatewayException("Live SSLCOMMERZ communication requires HTTPS.");
        }
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(false);
        if (conn instanceof HttpsURLConnection && TLS_12_PLUS_FACTORY != null) {
            ((HttpsURLConnection) conn).setSSLSocketFactory(TLS_12_PLUS_FACTORY);
        }
        return conn;
    }

    private static SSLSocketFactory createTls12PlusSocketFactory() {
        try {
            SSLContext context = SSLContext.getInstance("TLSv1.2");
            context.init(null, null, null);
            return new Tls12PlusSocketFactory(context.getSocketFactory());
        } catch (GeneralSecurityException ex) {
            LOGGER.log(Level.WARNING, "Unable to initialize TLS 1.2+ socket factory; falling back to JVM default", ex);
            return null;
        }
    }

    private static final class Tls12PlusSocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;

        private Tls12PlusSocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            return enforceProtocols(delegate.createSocket(s, host, port, autoClose));
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return enforceProtocols(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return enforceProtocols(delegate.createSocket(host, port, localHost, localPort));
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return enforceProtocols(delegate.createSocket(host, port));
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort)
                throws IOException {
            return enforceProtocols(delegate.createSocket(address, port, localAddress, localPort));
        }

        private static Socket enforceProtocols(Socket socket) {
            if (socket instanceof SSLSocket) {
                SSLSocket sslSocket = (SSLSocket) socket;
                String[] supported = sslSocket.getSupportedProtocols();
                if (supported != null) {
                    List<String> allowed = new ArrayList<String>();
                    for (String p : supported) {
                        if ("TLSv1.2".equals(p) || "TLSv1.3".equals(p)) {
                            allowed.add(p);
                        }
                    }
                    if (!allowed.isEmpty()) {
                        sslSocket.setEnabledProtocols(allowed.toArray(new String[allowed.size()]));
                    }
                }
            }
            return socket;
        }
    }
}
