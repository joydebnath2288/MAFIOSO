package com.mafioso.websocket;

import com.mafioso.model.AuthenticatedUser;
import com.mafioso.util.SessionUtil;
import com.mafioso.util.WebSocketOriginUtil;

import javax.servlet.http.HttpSession;
import javax.websocket.HandshakeResponse;
import javax.websocket.server.HandshakeRequest;
import javax.websocket.server.ServerEndpointConfig;
import java.util.List;
import java.util.Map;

/**
 * JSR-356 handshake configurator binding the authenticated {@link HttpSession}
 * principal and verifying WebSocket origin headers on {@code /ws/chat}.
 */
public class ChatWebSocketConfigurator extends ServerEndpointConfig.Configurator {

    public static final String PROP_AUTH_USER = "MAFIOSO_WS_AUTH_USER";
    public static final String PROP_HTTP_SESSION_ID = "MAFIOSO_WS_HTTP_SESSION_ID";
    public static final String PROP_ORIGIN_ALLOWED = "MAFIOSO_WS_ORIGIN_ALLOWED";

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        if (originHeaderValue == null || originHeaderValue.trim().isEmpty()) {
            return true;
        }
        String lower = originHeaderValue.trim().toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    @Override
    public void modifyHandshake(ServerEndpointConfig sec,
                                HandshakeRequest request,
                                HandshakeResponse response) {
        Map<String, List<String>> headers = request.getHeaders();
        String origin = firstHeader(headers, "origin");
        String host = firstHeader(headers, "host");
        String forwardedHost = firstHeader(headers, "x-forwarded-host");

        boolean originAllowed = WebSocketOriginUtil.isOriginAllowed(origin, host, forwardedHost);
        sec.getUserProperties().put(PROP_ORIGIN_ALLOWED, Boolean.valueOf(originAllowed));

        Object httpSessionObj = request.getHttpSession();
        if (httpSessionObj instanceof HttpSession) {
            HttpSession httpSession = (HttpSession) httpSessionObj;
            sec.getUserProperties().put(PROP_HTTP_SESSION_ID, httpSession.getId());
            Object userAttr = httpSession.getAttribute(SessionUtil.SESSION_USER_ATTR);
            if (userAttr instanceof AuthenticatedUser) {
                sec.getUserProperties().put(PROP_AUTH_USER, userAttr);
            }
        }
    }

    private static String firstHeader(Map<String, List<String>> headers, String targetKey) {
        if (headers == null) {
            return null;
        }
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(targetKey)) {
                List<String> values = entry.getValue();
                if (values != null && !values.isEmpty()) {
                    return values.get(0);
                }
            }
        }
        return null;
    }
}
