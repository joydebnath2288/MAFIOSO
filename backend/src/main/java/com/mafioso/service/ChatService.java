package com.mafioso.service;

import com.mafioso.dto.ChatConversationResponse;
import com.mafioso.dto.ChatMessageResponse;
import com.mafioso.dto.OpenConversationRequest;
import com.mafioso.dto.SendChatMessageRequest;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.Role;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Business logic and strict participant authorization contract for real-time chat.
 */
public interface ChatService {

    Map<String, Object> listConversations(AuthenticatedUser principal, String search) throws SQLException;

    ChatConversationResponse openOrGetConversation(AuthenticatedUser principal,
                                                   OpenConversationRequest request) throws SQLException;

    Map<String, Object> getConversationMessages(AuthenticatedUser principal,
                                                long conversationId,
                                                Long beforeId,
                                                Long afterId,
                                                int limit) throws SQLException;

    ChatMessageSendResult sendMessage(AuthenticatedUser principal,
                                      long conversationId,
                                      SendChatMessageRequest request) throws SQLException;

    ChatReadResult markConversationRead(AuthenticatedUser principal,
                                        long conversationId,
                                        Long lastReadMessageId) throws SQLException;

    long verifyTypingAuthorized(AuthenticatedUser principal, long conversationId) throws SQLException;

    Map<String, Object> getUnreadSummary(AuthenticatedUser principal) throws SQLException;

    List<Long> getAuthorizedCounterpartIds(long userId, Role role) throws SQLException;

    /**
     * Immutable result produced when persisting a chat message.
     */
    final class ChatMessageSendResult {
        private final ChatMessageResponse message;
        private final long studentId;
        private final long consultantId;
        private final long recipientUserId;
        private final long recipientConversationUnread;
        private final long recipientTotalUnread;

        public ChatMessageSendResult(ChatMessageResponse message,
                                     long studentId,
                                     long consultantId,
                                     long recipientUserId,
                                     long recipientConversationUnread,
                                     long recipientTotalUnread) {
            this.message = message;
            this.studentId = studentId;
            this.consultantId = consultantId;
            this.recipientUserId = recipientUserId;
            this.recipientConversationUnread = recipientConversationUnread;
            this.recipientTotalUnread = recipientTotalUnread;
        }

        public ChatMessageResponse getMessage() {
            return message;
        }

        public long getStudentId() {
            return studentId;
        }

        public long getConsultantId() {
            return consultantId;
        }

        public long getRecipientUserId() {
            return recipientUserId;
        }

        public long getRecipientConversationUnread() {
            return recipientConversationUnread;
        }

        public long getRecipientTotalUnread() {
            return recipientTotalUnread;
        }
    }

    /**
     * Immutable result produced when updating read markers on a conversation.
     */
    final class ChatReadResult {
        private final long conversationId;
        private final long studentId;
        private final long consultantId;
        private final long readerUserId;
        private final Role readerRole;
        private final long lastReadMessageId;
        private final long conversationUnreadCount;
        private final long totalUnreadCount;
        private final String readAt;

        public ChatReadResult(long conversationId,
                              long studentId,
                              long consultantId,
                              long readerUserId,
                              Role readerRole,
                              long lastReadMessageId,
                              long conversationUnreadCount,
                              long totalUnreadCount,
                              String readAt) {
            this.conversationId = conversationId;
            this.studentId = studentId;
            this.consultantId = consultantId;
            this.readerUserId = readerUserId;
            this.readerRole = readerRole;
            this.lastReadMessageId = lastReadMessageId;
            this.conversationUnreadCount = conversationUnreadCount;
            this.totalUnreadCount = totalUnreadCount;
            this.readAt = readAt;
        }

        public long getConversationId() {
            return conversationId;
        }

        public long getStudentId() {
            return studentId;
        }

        public long getConsultantId() {
            return consultantId;
        }

        public long getReaderUserId() {
            return readerUserId;
        }

        public Role getReaderRole() {
            return readerRole;
        }

        public long getLastReadMessageId() {
            return lastReadMessageId;
        }

        public long getConversationUnreadCount() {
            return conversationUnreadCount;
        }

        public long getTotalUnreadCount() {
            return totalUnreadCount;
        }

        public String getReadAt() {
            return readAt;
        }
    }
}
