package com.mafioso.controller;

import com.mafioso.dto.ApiResponse;
import com.mafioso.dto.ChatConversationResponse;
import com.mafioso.dto.MarkChatReadRequest;
import com.mafioso.dto.OpenConversationRequest;
import com.mafioso.dto.SendChatMessageRequest;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.service.AuthenticationException;
import com.mafioso.service.ChatService;
import com.mafioso.service.ChatServiceImpl;
import com.mafioso.service.ForbiddenException;
import com.mafioso.service.ResourceNotFoundException;
import com.mafioso.service.ValidationException;
import com.mafioso.util.JsonUtil;
import com.mafioso.websocket.ChatWebSocketManager;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Protected real-time chat REST endpoints under {@code /api/v1/chat/*}.
 * Access is restricted to authenticated {@code STUDENT}, {@code CONSULTANT}, and {@code ADMIN} users
 * with strict server-side assignment scoping.
 */
@WebServlet(name = "ChatController", urlPatterns = {"/api/v1/chat/*"})
public class ChatController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ChatController.class.getName());

    private static final Pattern CONVERSATION_MESSAGES_PATTERN = Pattern.compile("^/conversations/(\\d+)/messages$");
    private static final Pattern CONVERSATION_READ_PATTERN = Pattern.compile("^/conversations/(\\d+)/read$");

    private final transient ChatService chatService;
    private final transient ChatWebSocketManager webSocketManager;

    public ChatController() {
        this(new ChatServiceImpl(), ChatWebSocketManager.getInstance());
    }

    public ChatController(ChatService chatService, ChatWebSocketManager webSocketManager) {
        this.chatService = chatService;
        this.webSocketManager = webSocketManager;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            ControllerSupport.writeMethodNotAllowed(resp);
            return;
        }
        super.service(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if ("/conversations".equals(subPath)) {
                String search = req.getParameter("search");
                Map<String, Object> result = chatService.listConversations(principal, search);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/unread-count".equals(subPath)) {
                Map<String, Object> summary = chatService.getUnreadSummary(principal);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(summary));
                return;
            }

            Matcher messagesMatcher = CONVERSATION_MESSAGES_PATTERN.matcher(subPath);
            if (messagesMatcher.matches()) {
                long conversationId = ControllerSupport.parsePathId(messagesMatcher.group(1));
                int limit = ControllerSupport.parsePositiveInt(req.getParameter("limit"), 50, "limit");
                Long beforeId = ControllerSupport.parseOptionalLongParam(req.getParameter("beforeId"), "beforeId");
                Long afterId = ControllerSupport.parseOptionalLongParam(req.getParameter("afterId"), "afterId");

                Map<String, Object> payload = chatService.getConversationMessages(
                        principal, conversationId, beforeId, afterId, limit);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payload));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Chat endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling chat GET request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to load chat data."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        AuthenticatedUser principal = ControllerSupport.requirePrincipal(req, resp);
        if (principal == null) {
            return;
        }

        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if ("/conversations".equals(subPath)) {
                OpenConversationRequest body;
                try {
                    body = JsonUtil.readJsonBody(req, OpenConversationRequest.class);
                } catch (IllegalArgumentException ex) {
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                            ApiResponse.error("INVALID_JSON", ex.getMessage()));
                    return;
                }
                ChatConversationResponse conversation = chatService.openOrGetConversation(principal, body);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(conversation));
                return;
            }

            Matcher messagesMatcher = CONVERSATION_MESSAGES_PATTERN.matcher(subPath);
            if (messagesMatcher.matches()) {
                long conversationId = ControllerSupport.parsePathId(messagesMatcher.group(1));
                SendChatMessageRequest body;
                try {
                    body = JsonUtil.readJsonBody(req, SendChatMessageRequest.class);
                } catch (IllegalArgumentException ex) {
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                            ApiResponse.error("INVALID_JSON", ex.getMessage()));
                    return;
                }

                ChatService.ChatMessageSendResult result = chatService.sendMessage(principal, conversationId, body);
                if (webSocketManager != null) {
                    webSocketManager.broadcastMessage(result);
                }
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                        ApiResponse.ok("Message sent.", result.getMessage()));
                return;
            }

            Matcher readMatcher = CONVERSATION_READ_PATTERN.matcher(subPath);
            if (readMatcher.matches()) {
                long conversationId = ControllerSupport.parsePathId(readMatcher.group(1));
                Long lastReadId = null;
                if (req.getContentLengthLong() > 0L) {
                    try {
                        MarkChatReadRequest body = JsonUtil.readJsonBody(req, MarkChatReadRequest.class);
                        lastReadId = body != null ? body.getLastReadMessageId() : null;
                    } catch (IllegalArgumentException ex) {
                        JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST,
                                ApiResponse.error("INVALID_JSON", ex.getMessage()));
                        return;
                    }
                }

                ChatService.ChatReadResult result =
                        chatService.markConversationRead(principal, conversationId, lastReadId);
                if (webSocketManager != null) {
                    webSocketManager.broadcastReadReceipt(result);
                }

                Map<String, Object> payload = new LinkedHashMap<String, Object>();
                payload.put("conversationId", Long.valueOf(result.getConversationId()));
                payload.put("lastReadMessageId", Long.valueOf(result.getLastReadMessageId()));
                payload.put("conversationUnreadCount", Long.valueOf(result.getConversationUnreadCount()));
                payload.put("totalUnreadCount", Long.valueOf(result.getTotalUnreadCount()));
                payload.put("readAt", result.getReadAt());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(payload));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Chat endpoint not found."));
        } catch (ValidationException | ForbiddenException | ResourceNotFoundException | AuthenticationException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling chat POST request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to complete chat request."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ControllerSupport.writeMethodNotAllowed(resp);
    }
}
