package com.mafioso.payment;

import com.mafioso.model.ConsultancyFeeType;
import com.mafioso.model.DegreeLevel;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Properties;

/**
 * Backend-only SSLCOMMERZ gateway configuration and authoritative consultancy fee schedule.
 * Credentials are read exclusively from environment variables and must never be serialized to clients.
 */
public final class SslCommerzConfig {

    private static final String PROPERTIES_RESOURCE = "/application.properties";
    private static final Properties PROPERTIES = loadProperties();

    private static final String SANDBOX_SESSION_URL = "https://sandbox.sslcommerz.com/gwprocess/v4/api.php";
    private static final String LIVE_SESSION_URL = "https://securepay.sslcommerz.com/gwprocess/v4/api.php";
    private static final String SANDBOX_VALIDATION_URL = "https://sandbox.sslcommerz.com/validator/api/validationserverAPI.php";
    private static final String LIVE_VALIDATION_URL = "https://securepay.sslcommerz.com/validator/api/validationserverAPI.php";
    private static final String SANDBOX_TX_QUERY_URL = "https://sandbox.sslcommerz.com/validator/api/merchantTransIDvalidationAPI.php";
    private static final String LIVE_TX_QUERY_URL = "https://securepay.sslcommerz.com/validator/api/merchantTransIDvalidationAPI.php";

    private SslCommerzConfig() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = SslCommerzConfig.class.getResourceAsStream(PROPERTIES_RESOURCE)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load " + PROPERTIES_RESOURCE, ex);
        }
        return props;
    }

    public static String getStoreId() {
        return trimToNull(System.getenv("SSLCOMMERZ_STORE_ID"));
    }

    public static String getStorePassword() {
        return trimToNull(System.getenv("SSLCOMMERZ_STORE_PASSWORD"));
    }

    public static boolean isSandbox() {
        String env = trimToNull(System.getenv("SSLCOMMERZ_SANDBOX"));
        if (env != null) {
            return Boolean.parseBoolean(env);
        }
        return Boolean.parseBoolean(PROPERTIES.getProperty("payment.sslcommerz.sandbox", "true"));
    }

    public static boolean isConfigured() {
        return getStoreId() != null && getStorePassword() != null;
    }

    public static String getSessionUrl() {
        String override = trimToNull(System.getenv("SSLCOMMERZ_SESSION_URL"));
        if (override != null) {
            return override;
        }
        return isSandbox() ? SANDBOX_SESSION_URL : LIVE_SESSION_URL;
    }

    public static String getValidationUrl() {
        String override = trimToNull(System.getenv("SSLCOMMERZ_VALIDATION_URL"));
        if (override != null) {
            return override;
        }
        return isSandbox() ? SANDBOX_VALIDATION_URL : LIVE_VALIDATION_URL;
    }

    public static String getTransactionQueryUrl() {
        String override = trimToNull(System.getenv("SSLCOMMERZ_TX_QUERY_URL"));
        if (override != null) {
            return override;
        }
        return isSandbox() ? SANDBOX_TX_QUERY_URL : LIVE_TX_QUERY_URL;
    }

    public static int getConnectTimeoutMs() {
        return parseIntSetting("SSLCOMMERZ_CONNECT_TIMEOUT_MS", "payment.sslcommerz.connect.timeout.ms", 10000, 1000, 60000);
    }

    public static int getReadTimeoutMs() {
        return parseIntSetting("SSLCOMMERZ_READ_TIMEOUT_MS", "payment.sslcommerz.read.timeout.ms", 15000, 1000, 60000);
    }

    public static String getDefaultCurrency() {
        String env = trimToNull(System.getenv("PAYMENT_CURRENCY"));
        if (env != null) {
            return env.toUpperCase(java.util.Locale.ROOT);
        }
        return PROPERTIES.getProperty("payment.currency", "BDT").trim().toUpperCase(java.util.Locale.ROOT);
    }

    public static String resolveSuccessUrl(String fallbackBaseUrl) {
        return resolveCallbackUrl("SSLCOMMERZ_SUCCESS_URL", "/api/v1/payments/sslcommerz/success", fallbackBaseUrl);
    }

    public static String resolveFailUrl(String fallbackBaseUrl) {
        return resolveCallbackUrl("SSLCOMMERZ_FAIL_URL", "/api/v1/payments/sslcommerz/fail", fallbackBaseUrl);
    }

    public static String resolveCancelUrl(String fallbackBaseUrl) {
        return resolveCallbackUrl("SSLCOMMERZ_CANCEL_URL", "/api/v1/payments/sslcommerz/cancel", fallbackBaseUrl);
    }

    public static String resolveIpnUrl(String fallbackBaseUrl) {
        return resolveCallbackUrl("SSLCOMMERZ_IPN_URL", "/api/v1/payments/sslcommerz/ipn", fallbackBaseUrl);
    }

    public static String resolveFrontendReturnUrl(String fallbackBaseUrl) {
        String explicit = trimToNull(System.getenv("PAYMENT_FRONTEND_RETURN_URL"));
        if (explicit != null) {
            return stripTrailingSlash(explicit);
        }
        String base = resolvePublicBaseUrl(fallbackBaseUrl);
        return base + "/student/payments";
    }

    public static String resolvePublicBaseUrl(String fallbackBaseUrl) {
        String envBase = trimToNull(System.getenv("APP_PUBLIC_BASE_URL"));
        if (envBase != null) {
            return stripTrailingSlash(envBase);
        }
        String fallback = trimToNull(fallbackBaseUrl);
        if (fallback != null) {
            return stripTrailingSlash(fallback);
        }
        return "http://localhost";
    }

    /**
     * Authoritative server-side fee calculation based on fee type and application degree level.
     */
    public static BigDecimal resolveFeeAmount(ConsultancyFeeType feeType, DegreeLevel degreeLevel) {
        boolean isMsc = degreeLevel == DegreeLevel.MSc;
        switch (feeType) {
            case APPLICATION_PROCESSING:
                return parseAmountSetting(
                        isMsc ? "PAYMENT_FEE_APPLICATION_MSC_BDT" : "PAYMENT_FEE_APPLICATION_BSC_BDT",
                        isMsc ? "payment.fee.application.msc" : "payment.fee.application.bsc",
                        isMsc ? new BigDecimal("7500.00") : new BigDecimal("5000.00")
                );
            case CONSULTANCY_FEE:
                return parseAmountSetting(
                        isMsc ? "PAYMENT_FEE_CONSULTANCY_MSC_BDT" : "PAYMENT_FEE_CONSULTANCY_BSC_BDT",
                        isMsc ? "payment.fee.consultancy.msc" : "payment.fee.consultancy.bsc",
                        isMsc ? new BigDecimal("20000.00") : new BigDecimal("15000.00")
                );
            case VISA_GUIDANCE:
                return parseAmountSetting(
                        isMsc ? "PAYMENT_FEE_VISA_MSC_BDT" : "PAYMENT_FEE_VISA_BSC_BDT",
                        isMsc ? "payment.fee.visa.msc" : "payment.fee.visa.bsc",
                        isMsc ? new BigDecimal("12000.00") : new BigDecimal("10000.00")
                );
            default:
                throw new IllegalArgumentException("Unsupported consultancy fee type: " + feeType);
        }
    }

    private static String resolveCallbackUrl(String envVar, String defaultPath, String fallbackBaseUrl) {
        String explicit = trimToNull(System.getenv(envVar));
        if (explicit != null) {
            return explicit;
        }
        return resolvePublicBaseUrl(fallbackBaseUrl) + defaultPath;
    }

    private static BigDecimal parseAmountSetting(String envKey, String propKey, BigDecimal fallback) {
        String raw = trimToNull(System.getenv(envKey));
        if (raw == null) {
            raw = trimToNull(PROPERTIES.getProperty(propKey));
        }
        if (raw == null) {
            return fallback.setScale(2, RoundingMode.HALF_UP);
        }
        try {
            BigDecimal val = new BigDecimal(raw);
            if (val.compareTo(BigDecimal.ZERO) <= 0) {
                return fallback.setScale(2, RoundingMode.HALF_UP);
            }
            return val.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            return fallback.setScale(2, RoundingMode.HALF_UP);
        }
    }

    private static int parseIntSetting(String envKey, String propKey, int defaultValue, int min, int max) {
        String raw = trimToNull(System.getenv(envKey));
        if (raw == null) {
            raw = trimToNull(PROPERTIES.getProperty(propKey));
        }
        if (raw == null) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(raw);
            return Math.max(min, Math.min(max, parsed));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private static String stripTrailingSlash(String url) {
        String result = url.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
