package com.mafioso.util;

import com.mafioso.config.AppConfig;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Validates WebSocket {@code Origin} headers against the request host, reverse-proxy
 * forwarded host, and configured public origin to prevent Cross-Site WebSocket Hijacking.
 */
public final class WebSocketOriginUtil {

    private WebSocketOriginUtil() {
    }

    public static boolean isOriginAllowed(String originHeader, String hostHeader, String forwardedHostHeader) {
        return isOriginAllowed(originHeader, hostHeader, forwardedHostHeader, !AppConfig.isProduction());
    }

    public static boolean isOriginAllowed(String originHeader,
                                          String hostHeader,
                                          String forwardedHostHeader,
                                          boolean allowMissingOrigin) {
        if (originHeader == null || originHeader.trim().isEmpty()) {
            // Non-browser clients (e.g. CLI/integration tests) may omit Origin outside production; authentication still applies.
            return allowMissingOrigin;
        }

        URI originUri;
        try {
            originUri = new URI(originHeader.trim());
        } catch (URISyntaxException ex) {
            return false;
        }

        String scheme = originUri.getScheme();
        if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            return false;
        }
        String originHost = originUri.getHost();
        if (originHost == null || originHost.trim().isEmpty()) {
            return false;
        }

        String originAuthority = normalizeAuthority(originHost, originUri.getPort(), scheme);

        String configuredAllowed = System.getenv("WS_ALLOWED_ORIGINS");
        if (configuredAllowed != null && !configuredAllowed.trim().isEmpty()) {
            String[] allowedEntries = configuredAllowed.split(",");
            for (String entry : allowedEntries) {
                if (matchesOriginEntry(originAuthority, entry)) {
                    return true;
                }
            }
        }

        String publicBaseUrl = System.getenv("APP_PUBLIC_BASE_URL");
        if (publicBaseUrl != null && !publicBaseUrl.trim().isEmpty()
                && matchesOriginEntry(originAuthority, publicBaseUrl)) {
            return true;
        }

        String candidateHostHeader = (forwardedHostHeader != null && !forwardedHostHeader.trim().isEmpty())
                ? forwardedHostHeader.split(",")[0].trim()
                : hostHeader;

        if (candidateHostHeader != null && !candidateHostHeader.trim().isEmpty()) {
            String requestAuthority = normalizeAuthorityFromHostHeader(candidateHostHeader.trim(), scheme);
            if (originAuthority.equalsIgnoreCase(requestAuthority)) {
                return true;
            }
        }

        return false;
    }

    private static boolean matchesOriginEntry(String originAuthority, String rawEntry) {
        if (rawEntry == null || rawEntry.trim().isEmpty()) {
            return false;
        }
        try {
            URI allowedUri = new URI(rawEntry.trim());
            if (allowedUri.getHost() == null) {
                return false;
            }
            String allowedAuthority = normalizeAuthority(
                    allowedUri.getHost(),
                    allowedUri.getPort(),
                    allowedUri.getScheme() != null ? allowedUri.getScheme() : "http"
            );
            return originAuthority.equalsIgnoreCase(allowedAuthority);
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    private static String normalizeAuthorityFromHostHeader(String hostHeader, String fallbackScheme) {
        String trimmed = hostHeader.trim().toLowerCase(Locale.ROOT);
        int colonIdx = trimmed.lastIndexOf(':');
        if (colonIdx > 0 && !trimmed.endsWith("]")) {
            String host = trimmed.substring(0, colonIdx);
            try {
                int port = Integer.parseInt(trimmed.substring(colonIdx + 1));
                return normalizeAuthority(host, port, fallbackScheme);
            } catch (NumberFormatException ignored) {
                return trimmed;
            }
        }
        return trimmed;
    }

    private static String normalizeAuthority(String host, int port, String scheme) {
        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (port <= 0) {
            return lowerHost;
        }
        if (("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443)) {
            return lowerHost;
        }
        return lowerHost + ":" + port;
    }
}
