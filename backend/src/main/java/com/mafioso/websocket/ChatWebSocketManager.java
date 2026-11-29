package com.mafioso.websocket;

import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Role;
import com.mafioso.service.ChatService;
import com.mafioso.util.JsonUtil;

import javax.websocket.CloseReason;
import javax.websocket.Session;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe registry of active chat WebSocket sessions, online presence state,
 * and authorized message/notification fan-out across user tabs.
 */
public final class ChatWebSocketManager {

    private static final Logger LOGGER = Logger.getLogger(ChatWebSocketManager.class.getName());
    private static final ChatWebSocketManager INSTANCE = new ChatWebSocketManager();

    private final ConcurrentHashMap<Long, Set<Session>> userSessions = new ConcurrentHashMap<Long, Set<Session>>();
    private final ConcurrentHashMap<String, SessionMetadata> sessionMetadata = new ConcurrentHashMap<String, SessionMetadata>();

    private ChatWebSocketManager() {
    }

    public static ChatWebSocketManager getInstance() {
        return INSTANCE;
    }

    public boolean registerSession(Session session, AuthenticatedUser user, String httpSessionId) {
        if (session == null || user == null) {
            return false;
        }
        Long userIdKey = Long.valueOf(user.getId());
        boolean wasOffline = !isUserOnline(user.getId());

        Set<Session> sessions = userSessions.computeIfAbsent(userIdKey,
                new java.util.function.Function<Long, Set<Session>>() {
                    @Override
                    public Set<Session> apply(Long key) {
                        return ConcurrentHashMap.newKeySet();
                    }
                });
        sessions.add(session);
        sessionMetadata.put(session.getId(), new SessionMetadata(user, httpSessionId));
        return wasOffline;
    }

    public SessionMetadata getMetadata(Session session) {
        return session == null ? null : sessionMetadata.get(session.getId());
    }

    public RemovalResult unregisterSession(Session session) {
        if (session == null) {
            return null;
        }
        SessionMetadata meta = sessionMetadata.remove(session.getId());
        if (meta == null) {
            return null;
        }
        Long userIdKey = Long.valueOf(meta.getUser().getId());
        Set<Session> sessions = userSessions.get(userIdKey);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                userSessions.remove(userIdKey, sessions);
            }
        }
        boolean nowOffline = !isUserOnline(meta.getUser().getId());
        return new RemovalResult(meta.getUser(), nowOffline);
    }

    public boolean isUserOnline(long userId) {
        Set<Session> sessions = userSessions.get(Long.valueOf(userId));
        if (sessions == null || sessions.isEmpty()) {
            return false;
        }
        for (Session session : sessions) {
            if (session != null && session.isOpen()) {
                return true;
            }
        }
        return false;
    }

    public List<Long> getAllOnlineUserIds() {
        List<Long> online = new ArrayList<Long>();
        for (Map.Entry<Long, Set<Session>> entry : userSessions.entrySet()) {
            if (isUserOnline(entry.getKey().longValue())) {
                online.add(entry.getKey());
            }
        }
        return online;
    }

    public List<Long> filterOnlineUserIds(List<Long> candidateIds) {
        if (candidateIds == null || candidateIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> online = new ArrayList<Long>();
        for (Long id : candidateIds) {
            if (id != null && isUserOnline(id.longValue())) {
                online.add(id);
            }
        }
        return online;
    }

    public void broadcastMessage(ChatService.ChatMessageSendResult result) {
        if (result == null || result.getMessage() == null) {
            return;
        }
        Map<String, Object> event = new LinkedHashMap<String, Object>();
        event.put("type", "chat:message");
        event.put("conversationId", Long.valueOf(result.getMessage().getConversationId()));
        event.put("message", result.getMessage());
        event.put("timestamp", Instant.now().toString());
        String json = JsonUtil.toJson(event);

        Set<Long> targets = new HashSet<Long>();
        targets.add(Long.valueOf(result.getStudentId()));
        targets.add(Long.valueOf(result.getConsultantId()));
        addOnlineAdminIds(targets);

        for (Long targetUserId : targets) {
            sendToUser(targetUserId.longValue(), json);
        }

        Map<String, Object> unreadEvent = new LinkedHashMap<String, Object>();
        unreadEvent.put("type", "chat:unread");
        unreadEvent.put("conversationId", Long.valueOf(result.getMessage().getConversationId()));
        unreadEvent.put("unreadCount", Long.valueOf(result.getRecipientConversationUnread()));
        unreadEvent.put("totalUnreadCount", Long.valueOf(result.getRecipientTotalUnread()));
        unreadEvent.put("timestamp", Instant.now().toString());
        sendToUser(result.getRecipientUserId(), JsonUtil.toJson(unreadEvent));
    }

    public void broadcastReadReceipt(ChatService.ChatReadResult result) {
        if (result == null) {
            return;
        }
        Map<String, Object> event = new LinkedHashMap<String, Object>();
        event.put("type", "chat:read");
        event.put("conversationId", Long.valueOf(result.getConversationId()));
        event.put("readerUserId", Long.valueOf(result.getReaderUserId()));
        event.put("readerRole", result.getReaderRole().name());
        event.put("lastReadMessageId", Long.valueOf(result.getLastReadMessageId()));
        event.put("readAt", result.getReadAt());
        event.put("timestamp", Instant.now().toString());
        String json = JsonUtil.toJson(event);

        Set<Long> targets = new HashSet<Long>();
        targets.add(Long.valueOf(result.getStudentId()));
        targets.add(Long.valueOf(result.getConsultantId()));
        addOnlineAdminIds(targets);

        for (Long targetUserId : targets) {
            sendToUser(targetUserId.longValue(), json);
        }

        Map<String, Object> unreadEvent = new LinkedHashMap<String, Object>();
        unreadEvent.put("type", "chat:unread");
        unreadEvent.put("conversationId", Long.valueOf(result.getConversationId()));
        unreadEvent.put("unreadCount", Long.valueOf(result.getConversationUnreadCount()));
        unreadEvent.put("totalUnreadCount", Long.valueOf(result.getTotalUnreadCount()));
        unreadEvent.put("timestamp", Instant.now().toString());
        sendToUser(result.getReaderUserId(), JsonUtil.toJson(unreadEvent));
    }

    public void broadcastTyping(long conversationId,
                                AuthenticatedUser sender,
                                long recipientUserId,
                                boolean isTyping) {
        Map<String, Object> event = new LinkedHashMap<String, Object>();
        event.put("type", "chat:typing");
        event.put("conversationId", Long.valueOf(conversationId));
        event.put("userId", Long.valueOf(sender.getId()));
        event.put("fullName", sender.getFullName());
        event.put("role", sender.getRole().name());
        event.put("isTyping", Boolean.valueOf(isTyping));
        event.put("timestamp", Instant.now().toString());
        sendToUser(recipientUserId, JsonUtil.toJson(event));
    }

    public void broadcastPresence(long userId,
                                  Role role,
                                  boolean online,
                                  List<Long> authorizedCounterpartIds) {
        if (role == null) {
            return;
        }
        Map<String, Object> event = new LinkedHashMap<String, Object>();
        event.put("type", "chat:presence");
        event.put("userId", Long.valueOf(userId));
        event.put("role", role.name());
        event.put("online", Boolean.valueOf(online));
        event.put("timestamp", Instant.now().toString());
        String json = JsonUtil.toJson(event);

        Set<Long> targets = new HashSet<Long>();
        if (authorizedCounterpartIds != null) {
            targets.addAll(authorizedCounterpartIds);
        }
        addOnlineAdminIds(targets);
        targets.remove(Long.valueOf(userId));

        for (Long targetUserId : targets) {
            sendToUser(targetUserId.longValue(), json);
        }
    }

    public void sendToUser(long userId, String jsonPayload) {
        Set<Session> sessions = userSessions.get(Long.valueOf(userId));
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        for (Session session : sessions) {
            sendToSession(session, jsonPayload);
        }
    }

    public void sendToSession(Session session, String jsonPayload) {
        if (session == null || !session.isOpen() || jsonPayload == null) {
            return;
        }
        synchronized (session) {
            if (!session.isOpen()) {
                return;
            }
            try {
                session.getBasicRemote().sendText(jsonPayload);
            } catch (IOException ex) {
                LOGGER.log(Level.FINE, "Failed to send WebSocket message to session " + session.getId(), ex);
            } catch (IllegalStateException ex) {
                LOGGER.log(Level.FINE, "WebSocket session closed before send: " + session.getId(), ex);
            }
        }
    }

    public void disconnectUser(long userId, String reasonText) {
        Set<Session> sessions = userSessions.get(Long.valueOf(userId));
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        List<Session> snapshot = new ArrayList<Session>(sessions);
        CloseReason reason = new CloseReason(
                CloseReason.CloseCodes.VIOLATED_POLICY,
                reasonText != null ? reasonText : "Session ended."
        );
        for (Session session : snapshot) {
            if (session != null && session.isOpen()) {
                try {
                    session.close(reason);
                } catch (IOException ignored) {
                    // Best-effort close
                }
            }
        }
    }

    private void addOnlineAdminIds(Set<Long> targets) {
        for (SessionMetadata meta : sessionMetadata.values()) {
            if (meta != null && meta.getUser() != null && meta.getUser().getRole() == Role.ADMIN) {
                targets.add(Long.valueOf(meta.getUser().getId()));
            }
        }
    }

    /**
     * Metadata associated with an authenticated WebSocket session.
     */
    public static final class SessionMetadata {
        private final AuthenticatedUser user;
        private final String httpSessionId;
        private long windowStartMillis = System.currentTimeMillis();
        private int messagesInWindow = 0;

        private SessionMetadata(AuthenticatedUser user, String httpSessionId) {
            this.user = user;
            this.httpSessionId = httpSessionId;
        }

        public AuthenticatedUser getUser() {
            return user;
        }

        public String getHttpSessionId() {
            return httpSessionId;
        }

        public synchronized boolean allowOutboundMessage(int maxPerTenSeconds) {
            long now = System.currentTimeMillis();
            if (now - windowStartMillis >= 10_000L) {
                windowStartMillis = now;
                messagesInWindow = 1;
                return true;
            }
            messagesInWindow++;
            return messagesInWindow <= maxPerTenSeconds;
        }
    }

    /**
     * Result returned when unregistering a closed WebSocket session.
     */
    public static final class RemovalResult {
        private final AuthenticatedUser user;
        private final boolean nowOffline;

        private RemovalResult(AuthenticatedUser user, boolean nowOffline) {
            this.user = user;
            this.nowOffline = nowOffline;
        }

        public AuthenticatedUser getUser() {
            return user;
        }

        public boolean isNowOffline() {
            return nowOffline;
        }
    }
}
