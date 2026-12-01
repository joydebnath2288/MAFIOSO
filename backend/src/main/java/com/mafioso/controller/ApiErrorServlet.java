package com.mafioso.controller;

import com.mafioso.dto.ApiResponse;
import com.mafioso.util.JsonUtil;

import javax.servlet.RequestDispatcher;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Fallback servlet-container error handler ensuring unhandled errors and HTTP status pages
 * under {@code /api/*} return clean, generic JSON without leaking stack traces or Tomcat version details.
 */
@WebServlet(name = "ApiErrorServlet", urlPatterns = {"/api-error"})
public class ApiErrorServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ApiErrorServlet.class.getName());

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (resp.isCommitted()) {
            return;
        }
        Object statusAttr = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statusCode = statusAttr instanceof Integer
                ? ((Integer) statusAttr).intValue()
                : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;

        Object uriAttr = req.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String originalUri = uriAttr != null ? String.valueOf(uriAttr) : req.getRequestURI();

        Object exAttr = req.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        if (exAttr instanceof Throwable) {
            LOGGER.log(Level.SEVERE, "Unhandled servlet error on " + originalUri + " (status=" + statusCode + ")",
                    (Throwable) exAttr);
        }

        String code;
        String message;
        switch (statusCode) {
            case HttpServletResponse.SC_BAD_REQUEST:
                code = "BAD_REQUEST";
                message = "The request could not be processed.";
                break;
            case HttpServletResponse.SC_UNAUTHORIZED:
                code = "UNAUTHORIZED";
                message = "Authentication required.";
                break;
            case HttpServletResponse.SC_FORBIDDEN:
                code = "FORBIDDEN";
                message = "Access denied.";
                break;
            case HttpServletResponse.SC_NOT_FOUND:
                code = "NOT_FOUND";
                message = "Requested resource was not found.";
                break;
            case HttpServletResponse.SC_METHOD_NOT_ALLOWED:
                code = "METHOD_NOT_ALLOWED";
                message = "HTTP method is not allowed for this endpoint.";
                break;
            case HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE:
                code = "PAYLOAD_TOO_LARGE";
                message = "Uploaded payload exceeds maximum allowed size.";
                break;
            default:
                statusCode = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
                code = "INTERNAL_ERROR";
                message = "An unexpected server error occurred.";
                break;
        }

        JsonUtil.writeJson(resp, statusCode, ApiResponse.error(code, message));
    }
}
