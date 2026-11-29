package com.mafioso.filter;

import com.mafioso.dao.UserDAO;
import com.mafioso.dao.UserDAOImpl;
import com.mafioso.dto.ApiResponse;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.User;
import com.mafioso.util.JsonUtil;
import com.mafioso.util.SessionUtil;
import com.mafioso.util.WebSocketOriginUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authenticates WebSocket handshake requests to {@code /ws/chat} before Tomcat performs the
 * HTTP 101 protocol upgrade, enforcing origin validation, HttpSession authentication,
 * and active account status in MySQL.
 */
public class WebSocketAuthFilter implements Filter {

    private static final Logger LOGGER = Logger.getLogger(WebSocketAuthFilter.class.getName());
    private final UserDAO userDao;

    public WebSocketAuthFilter() {
        this(new UserDAOImpl());
    }

    public WebSocketAuthFilter(UserDAO userDao) {
        this.userDao = userDao;
    }

    @Override
    public void init(FilterConfig filterConfig) {
        // No initialization parameters required
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        String origin = httpReq.getHeader("Origin");
        String forwardedHost = httpReq.getHeader("X-Forwarded-Host");
        String host = httpReq.getHeader("Host");

        if (!WebSocketOriginUtil.isOriginAllowed(origin, host, forwardedHost)) {
            JsonUtil.writeJson(
                    httpResp,
                    HttpServletResponse.SC_FORBIDDEN,
                    ApiResponse.error("ORIGIN_FORBIDDEN", "WebSocket origin is not permitted.")
            );
            return;
        }

        AuthenticatedUser sessionUser = SessionUtil.getAuthenticatedUser(httpReq);
        if (sessionUser == null) {
            JsonUtil.writeJson(
                    httpResp,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    ApiResponse.error("UNAUTHORIZED", "Authentication required for WebSocket connection.")
            );
            return;
        }

        try {
            User persistedUser = userDao.findById(sessionUser.getId());
            if (persistedUser == null || persistedUser.getStatus() == null || !persistedUser.getStatus().isActive()) {
                SessionUtil.invalidateSession(httpReq, httpResp);
                JsonUtil.writeJson(
                        httpResp,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        ApiResponse.error("UNAUTHORIZED", "Authenticated session is no longer active.")
                );
                return;
            }
            SessionUtil.refreshSessionPrincipal(httpReq, persistedUser);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error verifying WebSocket handshake session", ex);
            JsonUtil.writeJson(
                    httpResp,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    ApiResponse.error("SERVICE_UNAVAILABLE", "Unable to verify session state at this time.")
            );
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // No resources to release
    }
}
