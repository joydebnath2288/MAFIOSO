package com.mafioso.service;

import com.mafioso.dao.ChatDAO;
import com.mafioso.dao.ChatDAOImpl;
import com.mafioso.dao.ConsultantAssignmentDAO;
import com.mafioso.dao.ConsultantAssignmentDAOImpl;
import com.mafioso.dao.UserDAO;
import com.mafioso.dao.UserDAOImpl;
import com.mafioso.dto.ChatConversationResponse;
import com.mafioso.dto.ChatMessageResponse;
import com.mafioso.dto.OpenConversationRequest;
import com.mafioso.dto.SendChatMessageRequest;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.ChatConversation;
import com.mafioso.model.ChatMessage;
import com.mafioso.model.Role;
import com.mafioso.model.User;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.websocket.ChatWebSocketManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Enforces assignment-scoped chat authorization, input validation, and transactional
 * MySQL persistence for real-time student-consultant conversations.
 */
public class ChatServiceImpl implements ChatService {

    public static final int MAX_MESSAGE_LENGTH = 2000;
    private static final int DEFAULT_PAGE_LIMIT = 50;
    private static final int MAX_PAGE_LIMIT = 100;
    private static final Pattern CLIENT_UID_PATTERN = Pattern.compile("^[A-Za-z0-9\\-_.]{1,64}$");

    @FunctionalInterface
    public interface PresenceLookup {
        boolean isOnline(long userId);
    }

    private final ChatDAO chatDao;
    private final ConsultantAssignmentDAO assignmentDao;
    private final UserDAO userDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;
    private final PresenceLookup presenceLookup;

    public ChatServiceImpl() {
        this(
                new ChatDAOImpl(),
                new ConsultantAssignmentDAOImpl(),
                new UserDAOImpl(),
                DatabaseUtil::getConnection,
                new PresenceLookup() {
                    @Override
                    public boolean isOnline(long userId) {
                        return ChatWebSocketManager.getInstance().isUserOnline(userId);
                    }
                }
        );
    }

    public ChatServiceImpl(ChatDAO chatDao,
                           ConsultantAssignmentDAO assignmentDao,
                           UserDAO userDao,
                           AuthServiceImpl.ConnectionSupplier connectionSupplier,
                           PresenceLookup presenceLookup) {
        this.chatDao = chatDao;
        this.assignmentDao = assignmentDao;
        this.userDao = userDao;
        this.connectionSupplier = connectionSupplier;
        this.presenceLookup = presenceLookup != null ? presenceLookup : new PresenceLookup() {
            @Override
            public boolean isOnline(long userId) {
                return false;
            }
        };
    }

    @Override
    public Map<String, Object> listConversations(AuthenticatedUser principal, String search) throws SQLException {
        requireActivePrincipal(principal);

        try (Connection connection = connectionSupplier.get()) {
            chatDao.syncConversationsForUser(connection, principal.getId(), principal.getRole());

            List<ChatConversation> conversations;
            if (principal.getRole() == Role.STUDENT) {
                conversations = chatDao.findConversationsForStudent(connection, principal.getId(), search);
            } else if (principal.getRole() == Role.CONSULTANT) {
                conversations = chatDao.findConversationsForConsultant(connection, principal.getId(), search);
            } else if (principal.getRole() == Role.ADMIN) {
                conversations = chatDao.findAllConversationsForAdmin(connection, search);
            } else {
                throw new ForbiddenException("Unsupported role for chat access.");
            }

            List<Long> convIds = new ArrayList<Long>(conversations.size());
            for (ChatConversation conv : conversations) {
                convIds.add(Long.valueOf(conv.getId()));
            }
            Map<Long, List<String>> appRefs =
                    chatDao.findActiveApplicationSummariesByConversationIds(connection, convIds);

            List<ChatConversationResponse> items = new ArrayList<ChatConversationResponse>(conversations.size());
            long totalUnread = 0L;
            for (ChatConversation conv : conversations) {
                ChatConversationResponse dto = toResponse(conv, principal.getRole(), appRefs.get(Long.valueOf(conv.getId())));
                items.add(dto);
                totalUnread += dto.getUnreadCount();
            }

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("conversations", items);
            payload.put("totalUnreadCount", Long.valueOf(totalUnread));
            payload.put("role", principal.getRole().name());
            payload.put("canSend", Boolean.valueOf(principal.getRole() != Role.ADMIN));
            return payload;
        }
    }

    @Override
    public ChatConversationResponse openOrGetConversation(AuthenticatedUser principal,
                                                          OpenConversationRequest request) throws SQLException {
        requireActivePrincipal(principal);
        if (principal.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Administrators have read-only oversight and cannot initiate participant chats.");
        }

        try (Connection connection = connectionSupplier.get()) {
            long studentId;
            long consultantId;

            if (principal.getRole() == Role.STUDENT) {
                if (request == null || request.getConsultantId() == null || request.getConsultantId().longValue() <= 0L) {
                    throw new ValidationException("Consultant ID is required.",
                            Collections.singletonMap("consultantId", "Please select an assigned consultant."));
                }
                studentId = principal.getId();
                consultantId = request.getConsultantId().longValue();

                if (!assignmentDao.isConsultantAssignedToStudent(connection, consultantId, studentId)) {
                    throw new ForbiddenException("You can only chat with consultants assigned to your applications.");
                }
                User consultant = userDao.findByIdAndRole(connection, consultantId, Role.CONSULTANT);
                if (consultant == null || consultant.getStatus() == null || !consultant.getStatus().isActive()) {
                    throw new ForbiddenException("Selected consultant account is not active.");
                }
            } else if (principal.getRole() == Role.CONSULTANT) {
                if (request == null || request.getStudentId() == null || request.getStudentId().longValue() <= 0L) {
                    throw new ValidationException("Student ID is required.",
                            Collections.singletonMap("studentId", "Please select an assigned student."));
                }
                consultantId = principal.getId();
                studentId = request.getStudentId().longValue();

                if (!assignmentDao.isConsultantAssignedToStudent(connection, consultantId, studentId)) {
                    throw new ForbiddenException("You can only chat with students assigned to you.");
                }
                User student = userDao.findByIdAndRole(connection, studentId, Role.STUDENT);
                if (student == null || student.getStatus() == null || !student.getStatus().isActive()) {
                    throw new ForbiddenException("Selected student account is not active.");
                }
            } else {
                throw new ForbiddenException("Unsupported role for chat access.");
            }

            ChatConversation conv = chatDao.findOrCreateConversation(connection, studentId, consultantId);
            Map<Long, List<String>> appRefs = chatDao.findActiveApplicationSummariesByConversationIds(
                    connection,
                    Collections.singletonList(Long.valueOf(conv.getId()))
            );
            return toResponse(conv, principal.getRole(), appRefs.get(Long.valueOf(conv.getId())));
        }
    }

    @Override
    public Map<String, Object> getConversationMessages(AuthenticatedUser principal,
                                                       long conversationId,
                                                       Long beforeId,
                                                       Long afterId,
                                                       int limit) throws SQLException {
        requireActivePrincipal(principal);
        int safeLimit = limit <= 0 ? DEFAULT_PAGE_LIMIT : Math.min(limit, MAX_PAGE_LIMIT);

        try (Connection connection = connectionSupplier.get()) {
            ChatConversation conv = chatDao.findConversationById(connection, conversationId);
            if (conv == null) {
                throw new ResourceNotFoundException("Conversation not found.");
            }
            assertCanViewConversation(connection, principal, conv);

            List<ChatMessage> fetched = chatDao.findMessages(connection, conversationId, beforeId, afterId, safeLimit + 1);
            boolean hasMore = fetched.size() > safeLimit;
            List<ChatMessage> trimmed;
            if (hasMore) {
                if (afterId != null) {
                    trimmed = fetched.subList(0, safeLimit);
                } else {
                    trimmed = fetched.subList(fetched.size() - safeLimit, fetched.size());
                }
            } else {
                trimmed = fetched;
            }

            List<ChatMessageResponse> messageDtos = new ArrayList<ChatMessageResponse>(trimmed.size());
            for (ChatMessage msg : trimmed) {
                messageDtos.add(ChatMessageResponse.from(msg));
            }

            Map<Long, List<String>> appRefs = chatDao.findActiveApplicationSummariesByConversationIds(
                    connection,
                    Collections.singletonList(Long.valueOf(conv.getId()))
            );

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("conversation", toResponse(conv, principal.getRole(), appRefs.get(Long.valueOf(conv.getId()))));
            payload.put("messages", messageDtos);
            payload.put("hasMore", Boolean.valueOf(hasMore));
            return payload;
        }
    }

    @Override
    public ChatMessageSendResult sendMessage(AuthenticatedUser principal,
                                             long conversationId,
                                             SendChatMessageRequest request) throws SQLException {
        requireActivePrincipal(principal);
        if (principal.getRole() != Role.STUDENT && principal.getRole() != Role.CONSULTANT) {
            throw new ForbiddenException("Only assigned students and consultants can send chat messages.");
        }

        String sanitizedBody = validateAndSanitizeMessageBody(request != null ? request.getBody() : null);
        String clientUid = validateClientMessageUid(request != null ? request.getClientMessageUid() : null);

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                User sender = userDao.findById(connection, principal.getId());
                if (sender == null || sender.getStatus() == null || !sender.getStatus().isActive()) {
                    throw new AuthenticationException("Authenticated account is no longer active.");
                }

                ChatConversation conv = chatDao.findConversationById(connection, conversationId);
                if (conv == null) {
                    throw new ResourceNotFoundException("Conversation not found.");
                }
                assertCanParticipateInConversation(connection, principal, conv);

                ChatMessage toInsert = new ChatMessage();
                toInsert.setConversationId(conversationId);
                toInsert.setSenderId(principal.getId());
                toInsert.setSenderRole(principal.getRole());
                toInsert.setBody(sanitizedBody);
                toInsert.setClientMessageUid(clientUid);
                toInsert.setCreatedAt(Instant.now());

                ChatMessage persisted = chatDao.insertMessage(connection, toInsert);

                long recipientId = principal.getRole() == Role.STUDENT
                        ? conv.getConsultantId()
                        : conv.getStudentId();
                Role recipientRole = principal.getRole() == Role.STUDENT
                        ? Role.CONSULTANT
                        : Role.STUDENT;

                Map<Long, Long> recipientUnreadMap = chatDao.findUnreadCountsForUser(connection, recipientId, recipientRole);
                long recipientConvUnread = 0L;
                long recipientTotalUnread = 0L;
                for (Map.Entry<Long, Long> entry : recipientUnreadMap.entrySet()) {
                    long count = entry.getValue() != null ? entry.getValue().longValue() : 0L;
                    recipientTotalUnread += count;
                    if (entry.getKey() != null && entry.getKey().longValue() == conversationId) {
                        recipientConvUnread = count;
                    }
                }

                connection.commit();
                return new ChatMessageSendResult(
                        ChatMessageResponse.from(persisted),
                        conv.getStudentId(),
                        conv.getConsultantId(),
                        recipientId,
                        recipientConvUnread,
                        recipientTotalUnread
                );
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } catch (RuntimeException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }
    }

    @Override
    public ChatReadResult markConversationRead(AuthenticatedUser principal,
                                               long conversationId,
                                               Long lastReadMessageId) throws SQLException {
        requireActivePrincipal(principal);
        if (principal.getRole() != Role.STUDENT && principal.getRole() != Role.CONSULTANT) {
            throw new ForbiddenException("Only conversation participants can update read markers.");
        }

        try (Connection connection = connectionSupplier.get()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                ChatConversation conv = chatDao.findConversationById(connection, conversationId);
                if (conv == null) {
                    throw new ResourceNotFoundException("Conversation not found.");
                }
                assertCanViewConversation(connection, principal, conv);

                long updatedReadId = chatDao.markConversationRead(
                        connection,
                        conversationId,
                        principal.getRole(),
                        lastReadMessageId
                );

                Map<Long, Long> readerUnreadMap = chatDao.findUnreadCountsForUser(
                        connection,
                        principal.getId(),
                        principal.getRole()
                );
                long convUnread = 0L;
                long totalUnread = 0L;
                for (Map.Entry<Long, Long> entry : readerUnreadMap.entrySet()) {
                    long count = entry.getValue() != null ? entry.getValue().longValue() : 0L;
                    totalUnread += count;
                    if (entry.getKey() != null && entry.getKey().longValue() == conversationId) {
                        convUnread = count;
                    }
                }

                connection.commit();
                return new ChatReadResult(
                        conversationId,
                        conv.getStudentId(),
                        conv.getConsultantId(),
                        principal.getId(),
                        principal.getRole(),
                        updatedReadId,
                        convUnread,
                        totalUnread,
                        Instant.now().toString()
                );
            } catch (SQLException ex) {
                rollbackQuietly(connection);
                throw ex;
            } catch (RuntimeException ex) {
                rollbackQuietly(connection);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(connection, originalAutoCommit);
            }
        }
    }

    @Override
    public long verifyTypingAuthorized(AuthenticatedUser principal, long conversationId) throws SQLException {
        requireActivePrincipal(principal);
        if (principal.getRole() != Role.STUDENT && principal.getRole() != Role.CONSULTANT) {
            throw new ForbiddenException("Only conversation participants can send typing indicators.");
        }

        try (Connection connection = connectionSupplier.get()) {
            ChatConversation conv = chatDao.findConversationById(connection, conversationId);
            if (conv == null) {
                throw new ResourceNotFoundException("Conversation not found.");
            }
            assertCanParticipateInConversation(connection, principal, conv);
            return principal.getRole() == Role.STUDENT ? conv.getConsultantId() : conv.getStudentId();
        }
    }

    @Override
    public Map<String, Object> getUnreadSummary(AuthenticatedUser principal) throws SQLException {
        requireActivePrincipal(principal);

        try (Connection connection = connectionSupplier.get()) {
            Map<Long, Long> byConversation = chatDao.findUnreadCountsForUser(
                    connection,
                    principal.getId(),
                    principal.getRole()
            );
            long total = 0L;
            for (Long count : byConversation.values()) {
                if (count != null) {
                    total += count.longValue();
                }
            }
            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("totalUnreadCount", Long.valueOf(total));
            payload.put("unreadByConversation", byConversation);
            return payload;
        }
    }

    @Override
    public List<Long> getAuthorizedCounterpartIds(long userId, Role role) throws SQLException {
        if (role != Role.STUDENT && role != Role.CONSULTANT) {
            return Collections.emptyList();
        }
        try (Connection connection = connectionSupplier.get()) {
            return chatDao.findActiveAssignedCounterpartIds(connection, userId, role);
        }
    }

    private ChatConversationResponse toResponse(ChatConversation conv,
                                                Role viewerRole,
                                                List<String> appRefs) {
        return ChatConversationResponse.from(
                conv,
                viewerRole,
                presenceLookup.isOnline(conv.getStudentId()),
                presenceLookup.isOnline(conv.getConsultantId()),
                appRefs
        );
    }

    private void assertCanViewConversation(Connection connection,
                                           AuthenticatedUser principal,
                                           ChatConversation conv) throws SQLException {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.STUDENT) {
            if (conv.getStudentId() != principal.getId()) {
                throw new ForbiddenException("You do not have permission to access another student's conversation.");
            }
            if (!assignmentDao.isConsultantAssignedToStudent(connection, conv.getConsultantId(), principal.getId())) {
                throw new ForbiddenException("This consultant is no longer assigned to your applications.");
            }
            return;
        }
        if (principal.getRole() == Role.CONSULTANT) {
            if (conv.getConsultantId() != principal.getId()) {
                throw new ForbiddenException("You do not have permission to access another consultant's conversation.");
            }
            if (!assignmentDao.isConsultantAssignedToStudent(connection, principal.getId(), conv.getStudentId())) {
                throw new ForbiddenException("You are not assigned to this student.");
            }
            return;
        }
        throw new ForbiddenException("Unsupported role for conversation access.");
    }

    private void assertCanParticipateInConversation(Connection connection,
                                                  AuthenticatedUser principal,
                                                  ChatConversation conv) throws SQLException {
        assertCanViewConversation(connection, principal, conv);
        if (conv.getStudentStatus() == null || !conv.getStudentStatus().isActive()) {
            throw new ForbiddenException("Student account is not active for messaging.");
        }
        if (conv.getConsultantStatus() == null || !conv.getConsultantStatus().isActive()) {
            throw new ForbiddenException("Consultant account is not active for messaging.");
        }
    }

    public static String validateAndSanitizeMessageBody(String rawBody) {
        if (rawBody == null) {
            throw new ValidationException("Message body cannot be empty.",
                    Collections.singletonMap("body", "Please enter a message before sending."));
        }
        String normalized = rawBody.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (normalized.isEmpty()) {
            throw new ValidationException("Message body cannot be empty.",
                    Collections.singletonMap("body", "Please enter a message before sending."));
        }
        if (normalized.length() > MAX_MESSAGE_LENGTH) {
            throw new ValidationException("Message exceeds maximum length of " + MAX_MESSAGE_LENGTH + " characters.",
                    Collections.singletonMap("body", "Message cannot exceed " + MAX_MESSAGE_LENGTH + " characters."));
        }
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch < 0x20 && ch != '\n' && ch != '\t') {
                throw new ValidationException("Message contains invalid control characters.",
                        Collections.singletonMap("body", "Message contains unsupported control characters."));
            }
            if (ch == 0x7F) {
                throw new ValidationException("Message contains invalid control characters.",
                        Collections.singletonMap("body", "Message contains unsupported control characters."));
            }
        }
        return normalized;
    }

    public static String validateClientMessageUid(String rawUid) {
        if (rawUid == null) {
            return null;
        }
        String trimmed = rawUid.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (!CLIENT_UID_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid clientMessageUid format.",
                    Collections.singletonMap("clientMessageUid", "Invalid message correlation identifier."));
        }
        return trimmed;
    }

    private static void requireActivePrincipal(AuthenticatedUser principal) {
        if (principal == null || principal.getRole() == null) {
            throw new AuthenticationException("Authentication required.");
        }
    }

    private static void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // Suppressed during rollback
            }
        }
    }

    private static void restoreAutoCommitQuietly(Connection connection, boolean originalAutoCommit) {
        if (connection != null) {
            try {
                connection.setAutoCommit(originalAutoCommit);
            } catch (SQLException ignored) {
                // Suppressed during cleanup
            }
        }
    }
}
