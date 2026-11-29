package com.mafioso.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.mafioso.dao.UserDAO;
import com.mafioso.dao.UserDAOImpl;
import com.mafioso.dto.SendChatMessageRequest;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Role;
import com.mafioso.model.User;
import com.mafioso.service.AuthenticationException;
import com.mafioso.service.ChatService;
import com.mafioso.service.ChatServiceImpl;
import com.mafioso.service.ForbiddenException;
import com.mafioso.service.ResourceNotFoundException;
import com.mafioso.service.ValidationException;
import com.mafioso.util.JsonUtil;

import javax.websocket.CloseReason;
import javax.websocket.EndpointConfig;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Authenticated JSR-356 WebSocket endpoint for real-time student-consultant chat,
 * online presence tracking, read receipts, and unread notification updates.
 */
@ServerEndpoint(value = "/ws/chat", configurator = ChatWebSocketConfigurator.class)
public class ChatWebSocketEndpoint {

    private static final Logger LOGGER = Logger.getLogger(ChatWebSocketEndpoint.class.getName());
    private static final int MAX_TEXT_BUFFER_BYTES = 16 * 1024;
    private static final int MAX_INCOMING_CHARS = 8192;
    private static final long MAX_IDLE_TIMEOUT_MS = 300_000L;
    private static final int MAX_MESSAGES_PER_10_SECONDS = 30;

    private final ChatWebSocketManager manager;
    private final ChatService chatService;
    private final UserDAO userDao;

    public ChatWebSocketEndpoint() {
        this(ChatWebSocketManager.getInstance(), new ChatServiceImpl(), new UserDAOImpl());
    }

    public ChatWebSocketEndpoint(ChatWebSocketManager manager,
                                 ChatService chatService,
                                 UserDAO userDao) {
        this.manager = manager;
        this.chatService = chatService;
        this.userDao = userDao;
    }

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        session.setMaxTextMessageBufferSize(MAX_TEXT_BUFFER_BYTES);
        session.setMaxBinaryMessageBufferSize(1024);
        session.setMaxIdleTimeout(MAX_IDLE_TIMEOUT_MS);

        Map<String, Object> props = config != null ? config.getUserProperties() : null;
        boolean originAllowed = props != null && Boolean.TRUE.equals(props.get(ChatWebSocketConfigurator.PROP_ORIGIN_ALLOWED));
        if (!originAllowed) {
            closeWithPolicy(session, "WebSocket origin is not permitted.");
            return;
        }

        Object authObj = props.get(ChatWebSocketConfigurator.PROP_AUTH_USER);
        if (!(authObj instanceof AuthenticatedUser)) {
            closeWithPolicy(session, "Authentication required.");
            return;
        }
        AuthenticatedUser sessionUser = (AuthenticatedUser) authObj;
        String httpSessionId = props.get(ChatWebSocketConfigurator.PROP_HTTP_SESSION_ID) instanceof String
                ? (String) props.get(ChatWebSocketConfigurator.PROP_HTTP_SESSION_ID)
                : null;

        try {
            User activeUser = userDao.findById(sessionUser.getId());
            if (activeUser == null || activeUser.getStatus() == null || !activeUser.getStatus().isActive()) {
                closeWithPolicy(session, "Authenticated account is not active.");
                return;
            }
            AuthenticatedUser verifiedUser = AuthenticatedUser.fromUser(activeUser);

            boolean wasOffline = manager.registerSession(session, verifiedUser, httpSessionId);

            Map<String, Object> unreadSummary = chatService.getUnreadSummary(verifiedUser);
            List<Long> onlineIds;
            List<Long> authorizedCounterparts = null;
            if (verifiedUser.getRole() == Role.ADMIN) {
                onlineIds = manager.getAllOnlineUserIds();
            } else {
                authorizedCounterparts = chatService.getAuthorizedCounterpartIds(
                        verifiedUser.getId(),
                        verifiedUser.getRole()
                );
                onlineIds = manager.filterOnlineUserIds(authorizedCounterparts);
            }

            Map<String, Object> welcome = new LinkedHashMap<String, Object>();
            welcome.put("type", "chat:connected");
            welcome.put("userId", Long.valueOf(verifiedUser.getId()));
            welcome.put("role", verifiedUser.getRole().name());
            welcome.put("totalUnreadCount", unreadSummary.get("totalUnreadCount"));
            welcome.put("unreadByConversation", unreadSummary.get("unreadByConversation"));
            welcome.put("onlineUserIds", onlineIds);
            welcome.put("timestamp", Instant.now().toString());
            manager.sendToSession(session, JsonUtil.toJson(welcome));

            if (wasOffline) {
                manager.broadcastPresence(
                        verifiedUser.getId(),
                        verifiedUser.getRole(),
                        true,
                        authorizedCounterparts
                );
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error during WebSocket chat onOpen", ex);
            closeWithError(session, "Unable to initialize chat session.");
        }
    }

    @OnMessage
    public void onMessage(String rawMessage, Session session) {
        ChatWebSocketManager.SessionMetadata meta = manager.getMetadata(session);
        if (meta == null || meta.getUser() == null) {
            closeWithPolicy(session, "Unauthenticated WebSocket session.");
            return;
        }
        if (rawMessage == null || rawMessage.length() > MAX_INCOMING_CHARS) {
            sendError(session, "MESSAGE_TOO_LARGE", "WebSocket payload exceeds maximum allowed size.", null);
            return;
        }

        JsonNode root;
        try {
            root = JsonUtil.getObjectMapper().readTree(rawMessage);
        } catch (IOException ex) {
            sendError(session, "INVALID_JSON", "Malformed JSON message payload.", null);
            return;
        }

        if (root == null || !root.isObject()) {
            sendError(session, "INVALID_JSON", "Message payload must be a JSON object.", null);
            return;
        }

        String type = root.path("type").asText("").trim();
        String clientMessageUid = root.hasNonNull("clientMessageUid")
                ? root.get("clientMessageUid").asText()
                : null;

        if ("ping".equals(type)) {
            Map<String, Object> pong = new LinkedHashMap<String, Object>();
            pong.put("type", "pong");
            pong.put("timestamp", Instant.now().toString());
            manager.sendToSession(session, JsonUtil.toJson(pong));
            return;
        }

        AuthenticatedUser principal = meta.getUser();
        try {
            User persisted = userDao.findById(principal.getId());
            if (persisted == null || persisted.getStatus() == null || !persisted.getStatus().isActive()) {
                closeWithPolicy(session, "Authenticated account is no longer active.");
                return;
            }
            AuthenticatedUser verifiedPrincipal = AuthenticatedUser.fromUser(persisted);

            if ("send_message".equals(type)) {
                if (!meta.allowOutboundMessage(MAX_MESSAGES_PER_10_SECONDS)) {
                    sendError(session, "RATE_LIMITED", "Too many messages sent in a short window. Please wait a moment.", clientMessageUid);
                    return;
                }
                long conversationId = parseRequiredConversationId(root);
                SendChatMessageRequest req = new SendChatMessageRequest();
                req.setBody(root.hasNonNull("body") ? root.get("body").asText() : null);
                req.setClientMessageUid(clientMessageUid);

                ChatService.ChatMessageSendResult result =
                        chatService.sendMessage(verifiedPrincipal, conversationId, req);
                manager.broadcastMessage(result);
                return;
            }

            if ("mark_read".equals(type)) {
                long conversationId = parseRequiredConversationId(root);
                Long lastReadId = root.hasNonNull("lastReadMessageId") && root.get("lastReadMessageId").canConvertToLong()
                        ? Long.valueOf(root.get("lastReadMessageId").asLong())
                        : null;
                ChatService.ChatReadResult result =
                        chatService.markConversationRead(verifiedPrincipal, conversationId, lastReadId);
                manager.broadcastReadReceipt(result);
                return;
            }

            if ("typing".equals(type)) {
                long conversationId = parseRequiredConversationId(root);
                boolean isTyping = root.path("isTyping").asBoolean(false);
                long recipientUserId = chatService.verifyTypingAuthorized(verifiedPrincipal, conversationId);
                manager.broadcastTyping(conversationId, verifiedPrincipal, recipientUserId, isTyping);
                return;
            }

            sendError(session, "UNKNOWN_EVENT", "Unsupported WebSocket message type.", clientMessageUid);
        } catch (AuthenticationException ex) {
            closeWithPolicy(session, ex.getMessage());
        } catch (ForbiddenException ex) {
            sendError(session, "FORBIDDEN", ex.getMessage(), clientMessageUid);
        } catch (ResourceNotFoundException ex) {
            sendError(session, "NOT_FOUND", ex.getMessage(), clientMessageUid);
        } catch (ValidationException ex) {
            sendError(session, "VALIDATION_ERROR", ex.getMessage(), clientMessageUid);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error processing WebSocket chat message", ex);
            sendError(session, "INTERNAL_ERROR", "Unable to process chat action right now.", clientMessageUid);
        }
    }

    @OnMessage
    public void onBinaryMessage(java.nio.ByteBuffer data, Session session) {
        sendError(session, "UNSUPPORTED_FORMAT", "Binary WebSocket frames are not supported.", null);
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        ChatWebSocketManager.RemovalResult removed = manager.unregisterSession(session);
        if (removed != null && removed.isNowOffline() && removed.getUser() != null) {
            AuthenticatedUser user = removed.getUser();
            try {
                List<Long> counterparts = user.getRole() == Role.ADMIN
                        ? null
                        : chatService.getAuthorizedCounterpartIds(user.getId(), user.getRole());
                manager.broadcastPresence(user.getId(), user.getRole(), false, counterparts);
            } catch (SQLException ex) {
                LOGGER.log(Level.WARNING, "Failed to broadcast offline presence for user " + user.getId(), ex);
            }
        }
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        LOGGER.log(Level.WARNING, "WebSocket chat session error", throwable);
    }

    private static long parseRequiredConversationId(JsonNode root) {
        JsonNode convNode = root.get("conversationId");
        if (convNode == null || convNode.isNull() || !convNode.canConvertToLong()) {
            throw new ValidationException("A valid conversationId is required.",
                    java.util.Collections.singletonMap("conversationId", "Valid conversationId is required."));
        }
        long id = convNode.asLong();
        if (id <= 0L) {
            throw new ValidationException("A valid conversationId is required.",
                    java.util.Collections.singletonMap("conversationId", "Valid conversationId is required."));
        }
        return id;
    }

    private void sendError(Session session, String code, String message, String clientMessageUid) {
        Map<String, Object> err = new LinkedHashMap<String, Object>();
        err.put("type", "chat:error");
        err.put("code", code);
        err.put("message", message);
        if (clientMessageUid != null) {
            err.put("clientMessageUid", clientMessageUid);
        }
        err.put("timestamp", Instant.now().toString());
        manager.sendToSession(session, JsonUtil.toJson(err));
    }

    private static void closeWithPolicy(Session session, String reasonText) {
        closeQuietly(session, new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, reasonText));
    }

    private static void closeWithError(Session session, String reasonText) {
        closeQuietly(session, new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, reasonText));
    }

    private static void closeQuietly(Session session, CloseReason reason) {
        if (session != null && session.isOpen()) {
            try {
                session.close(reason);
            } catch (IOException ignored) {
                // Best-effort close
            }
        }
    }
}
