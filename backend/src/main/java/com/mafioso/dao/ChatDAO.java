package com.mafioso.dao;

import com.mafioso.model.ChatConversation;
import com.mafioso.model.ChatMessage;
import com.mafioso.model.Role;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * JDBC persistence contract for real-time chat conversations, messages, and read tracking.
 */
public interface ChatDAO {

    void syncConversationsForUser(Connection connection, long userId, Role role) throws SQLException;

    ChatConversation findOrCreateConversation(Connection connection, long studentId, long consultantId) throws SQLException;

    ChatConversation findConversationById(Connection connection, long conversationId) throws SQLException;

    ChatConversation findConversationByPair(Connection connection, long studentId, long consultantId) throws SQLException;

    List<ChatConversation> findConversationsForStudent(Connection connection, long studentId, String search) throws SQLException;

    List<ChatConversation> findConversationsForConsultant(Connection connection, long consultantId, String search) throws SQLException;

    List<ChatConversation> findAllConversationsForAdmin(Connection connection, String search) throws SQLException;

    Map<Long, List<String>> findActiveApplicationSummariesByConversationIds(Connection connection,
                                                                           List<Long> conversationIds) throws SQLException;

    List<ChatMessage> findMessages(Connection connection,
                                   long conversationId,
                                   Long beforeId,
                                   Long afterId,
                                   int limit) throws SQLException;

    ChatMessage insertMessage(Connection connection, ChatMessage message) throws SQLException;

    long markConversationRead(Connection connection,
                              long conversationId,
                              Role readerRole,
                              Long requestedLastReadId) throws SQLException;

    List<Long> findActiveAssignedCounterpartIds(Connection connection, long userId, Role role) throws SQLException;

    Map<Long, Long> findUnreadCountsForUser(Connection connection, long userId, Role role) throws SQLException;
}
