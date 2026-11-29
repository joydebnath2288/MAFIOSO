package com.mafioso.dao;

import com.mafioso.model.AccountStatus;
import com.mafioso.model.ChatConversation;
import com.mafioso.model.ChatMessage;
import com.mafioso.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parameterized JDBC implementation of {@link ChatDAO} for MySQL 8.
 */
public class ChatDAOImpl implements ChatDAO {

    private static final String CONVERSATION_SELECT =
            "SELECT cc.id, cc.student_id, s.full_name AS student_name, s.email AS student_email, s.status AS student_status, "
                    + "cc.consultant_id, c.full_name AS consultant_name, c.email AS consultant_email, c.status AS consultant_status, "
                    + "EXISTS(SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id) AS has_active_assignment, "
                    + "cc.last_message_id, cc.last_message_preview, cc.last_message_at, cc.last_message_sender_id, "
                    + "cc.student_last_read_message_id, cc.student_last_read_at, "
                    + "cc.consultant_last_read_message_id, cc.consultant_last_read_at, "
                    + "(SELECT COUNT(*) FROM chat_messages m WHERE m.conversation_id = cc.id AND m.sender_role = 'CONSULTANT' AND m.id > cc.student_last_read_message_id) AS student_unread_count, "
                    + "(SELECT COUNT(*) FROM chat_messages m WHERE m.conversation_id = cc.id AND m.sender_role = 'STUDENT' AND m.id > cc.consultant_last_read_message_id) AS consultant_unread_count, "
                    + "cc.created_at, cc.updated_at "
                    + "FROM chat_conversations cc "
                    + "INNER JOIN users s ON s.id = cc.student_id "
                    + "INNER JOIN users c ON c.id = cc.consultant_id ";

    private static final String MESSAGE_SELECT =
            "SELECT m.id, m.conversation_id, m.sender_id, u.full_name AS sender_name, m.sender_role, "
                    + "m.body, m.client_message_uid, m.created_at "
                    + "FROM chat_messages m "
                    + "INNER JOIN users u ON u.id = m.sender_id ";

    @Override
    public void syncConversationsForUser(Connection connection, long userId, Role role) throws SQLException {
        if (role == Role.STUDENT) {
            String sql = "INSERT IGNORE INTO chat_conversations (student_id, consultant_id) "
                    + "SELECT DISTINCT a.student_id, a.assigned_consultant_id "
                    + "FROM applications a "
                    + "INNER JOIN users c ON c.id = a.assigned_consultant_id "
                    + "WHERE a.student_id = ? AND a.assigned_consultant_id IS NOT NULL AND c.role = 'CONSULTANT'";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setLong(1, userId);
                stmt.executeUpdate();
            }
        } else if (role == Role.CONSULTANT) {
            String sql = "INSERT IGNORE INTO chat_conversations (student_id, consultant_id) "
                    + "SELECT DISTINCT a.student_id, a.assigned_consultant_id "
                    + "FROM applications a "
                    + "INNER JOIN users s ON s.id = a.student_id "
                    + "WHERE a.assigned_consultant_id = ? AND s.role = 'STUDENT'";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setLong(1, userId);
                stmt.executeUpdate();
            }
        } else if (role == Role.ADMIN) {
            String sql = "INSERT IGNORE INTO chat_conversations (student_id, consultant_id) "
                    + "SELECT DISTINCT a.student_id, a.assigned_consultant_id "
                    + "FROM applications a "
                    + "INNER JOIN users s ON s.id = a.student_id "
                    + "INNER JOIN users c ON c.id = a.assigned_consultant_id "
                    + "WHERE a.assigned_consultant_id IS NOT NULL AND s.role = 'STUDENT' AND c.role = 'CONSULTANT'";
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public ChatConversation findOrCreateConversation(Connection connection, long studentId, long consultantId) throws SQLException {
        String insertSql = "INSERT IGNORE INTO chat_conversations (student_id, consultant_id) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(insertSql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, consultantId);
            stmt.executeUpdate();
        }
        return findConversationByPair(connection, studentId, consultantId);
    }

    @Override
    public ChatConversation findConversationById(Connection connection, long conversationId) throws SQLException {
        String sql = CONVERSATION_SELECT + "WHERE cc.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, conversationId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapConversationRow(rs) : null;
            }
        }
    }

    @Override
    public ChatConversation findConversationByPair(Connection connection, long studentId, long consultantId) throws SQLException {
        String sql = CONVERSATION_SELECT + "WHERE cc.student_id = ? AND cc.consultant_id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, studentId);
            stmt.setLong(2, consultantId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapConversationRow(rs) : null;
            }
        }
    }

    @Override
    public List<ChatConversation> findConversationsForStudent(Connection connection, long studentId, String search) throws SQLException {
        StringBuilder sql = new StringBuilder(CONVERSATION_SELECT)
                .append("WHERE cc.student_id = ? ")
                .append("AND EXISTS (SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id) ");

        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(studentId));

        appendSearchFilter(sql, params, search, true);
        sql.append("ORDER BY COALESCE(cc.last_message_at, cc.created_at) DESC, cc.id DESC");
        return executeConversationQuery(connection, sql.toString(), params);
    }

    @Override
    public List<ChatConversation> findConversationsForConsultant(Connection connection, long consultantId, String search) throws SQLException {
        StringBuilder sql = new StringBuilder(CONVERSATION_SELECT)
                .append("WHERE cc.consultant_id = ? ")
                .append("AND EXISTS (SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id) ");

        List<Object> params = new ArrayList<Object>();
        params.add(Long.valueOf(consultantId));

        appendSearchFilter(sql, params, search, false);
        sql.append("ORDER BY COALESCE(cc.last_message_at, cc.created_at) DESC, cc.id DESC");
        return executeConversationQuery(connection, sql.toString(), params);
    }

    @Override
    public List<ChatConversation> findAllConversationsForAdmin(Connection connection, String search) throws SQLException {
        StringBuilder sql = new StringBuilder(CONVERSATION_SELECT)
                .append("WHERE (cc.last_message_id IS NOT NULL ")
                .append("OR EXISTS (SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id)) ");

        List<Object> params = new ArrayList<Object>();
        if (search != null && !search.trim().isEmpty()) {
            String like = "%" + escapeLikePattern(search.trim().toLowerCase(Locale.ROOT)) + "%";
            sql.append("AND (LOWER(s.full_name) LIKE ? ESCAPE '\\\\' OR LOWER(s.email) LIKE ? ESCAPE '\\\\' ")
                    .append("OR LOWER(c.full_name) LIKE ? ESCAPE '\\\\' OR LOWER(c.email) LIKE ? ESCAPE '\\\\' ")
                    .append("OR EXISTS (SELECT 1 FROM applications a2 WHERE a2.student_id = cc.student_id AND a2.assigned_consultant_id = cc.consultant_id AND LOWER(a2.reference_number) LIKE ? ESCAPE '\\\\')) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        sql.append("ORDER BY COALESCE(cc.last_message_at, cc.created_at) DESC, cc.id DESC");
        return executeConversationQuery(connection, sql.toString(), params);
    }

    @Override
    public Map<Long, List<String>> findActiveApplicationSummariesByConversationIds(Connection connection,
                                                                                  List<Long> conversationIds) throws SQLException {
        if (conversationIds == null || conversationIds.isEmpty()) {
            return Collections.emptyMap();
        }
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < conversationIds.size(); i++) {
            if (i > 0) {
                placeholders.append(", ");
            }
            placeholders.append("?");
        }
        String sql = "SELECT cc.id AS conversation_id, a.reference_number, a.degree_level, a.preferred_subject "
                + "FROM chat_conversations cc "
                + "INNER JOIN applications a ON a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id "
                + "WHERE cc.id IN (" + placeholders + ") "
                + "ORDER BY a.updated_at DESC, a.id DESC";

        Map<Long, List<String>> result = new LinkedHashMap<Long, List<String>>();
        for (Long id : conversationIds) {
            result.put(id, new ArrayList<String>());
        }
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            for (int i = 0; i < conversationIds.size(); i++) {
                stmt.setLong(i + 1, conversationIds.get(i).longValue());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Long convId = Long.valueOf(rs.getLong("conversation_id"));
                    String ref = rs.getString("reference_number");
                    String degree = rs.getString("degree_level");
                    String subject = rs.getString("preferred_subject");
                    List<String> list = result.get(convId);
                    if (list != null) {
                        list.add(ref + " (" + degree + " " + subject + ")");
                    }
                }
            }
        }
        return result;
    }

    @Override
    public List<ChatMessage> findMessages(Connection connection,
                                          long conversationId,
                                          Long beforeId,
                                          Long afterId,
                                          int limit) throws SQLException {
        String sql;
        List<Object> params = new ArrayList<Object>();
        if (afterId != null) {
            sql = MESSAGE_SELECT
                    + "WHERE m.conversation_id = ? AND m.id > ? "
                    + "ORDER BY m.id ASC LIMIT ?";
            params.add(Long.valueOf(conversationId));
            params.add(afterId);
            params.add(Integer.valueOf(limit));
        } else if (beforeId != null) {
            sql = "SELECT * FROM ("
                    + MESSAGE_SELECT
                    + "WHERE m.conversation_id = ? AND m.id < ? "
                    + "ORDER BY m.id DESC LIMIT ?"
                    + ") sub ORDER BY sub.id ASC";
            params.add(Long.valueOf(conversationId));
            params.add(beforeId);
            params.add(Integer.valueOf(limit));
        } else {
            sql = "SELECT * FROM ("
                    + MESSAGE_SELECT
                    + "WHERE m.conversation_id = ? "
                    + "ORDER BY m.id DESC LIMIT ?"
                    + ") sub ORDER BY sub.id ASC";
            params.add(Long.valueOf(conversationId));
            params.add(Integer.valueOf(limit));
        }

        List<ChatMessage> messages = new ArrayList<ChatMessage>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapMessageRow(rs));
                }
            }
        }
        return messages;
    }

    @Override
    public ChatMessage insertMessage(Connection connection, ChatMessage message) throws SQLException {
        if (message.getClientMessageUid() != null) {
            ChatMessage existing = findByClientUid(
                    connection,
                    message.getConversationId(),
                    message.getSenderId(),
                    message.getClientMessageUid()
            );
            if (existing != null) {
                return existing;
            }
        }

        Instant createdAt = message.getCreatedAt() != null ? message.getCreatedAt() : Instant.now();
        String insertSql = "INSERT INTO chat_messages (conversation_id, sender_id, sender_role, body, client_message_uid, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        long generatedId;
        try (PreparedStatement stmt = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, message.getConversationId());
            stmt.setLong(2, message.getSenderId());
            stmt.setString(3, message.getSenderRole().name());
            stmt.setString(4, message.getBody());
            if (message.getClientMessageUid() == null) {
                stmt.setNull(5, Types.VARCHAR);
            } else {
                stmt.setString(5, message.getClientMessageUid());
            }
            stmt.setTimestamp(6, Timestamp.from(createdAt));
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated chat message ID");
                }
                generatedId = keys.getLong(1);
            }
        }

        String preview = buildPreview(message.getBody());
        String roleStr = message.getSenderRole().name();
        String updateConvSql = "UPDATE chat_conversations SET "
                + "last_message_id = ?, "
                + "last_message_preview = ?, "
                + "last_message_at = ?, "
                + "last_message_sender_id = ?, "
                + "student_last_read_message_id = CASE WHEN ? = 'STUDENT' THEN GREATEST(student_last_read_message_id, ?) ELSE student_last_read_message_id END, "
                + "student_last_read_at = CASE WHEN ? = 'STUDENT' THEN ? ELSE student_last_read_at END, "
                + "consultant_last_read_message_id = CASE WHEN ? = 'CONSULTANT' THEN GREATEST(consultant_last_read_message_id, ?) ELSE consultant_last_read_message_id END, "
                + "consultant_last_read_at = CASE WHEN ? = 'CONSULTANT' THEN ? ELSE consultant_last_read_at END "
                + "WHERE id = ?";
        Timestamp ts = Timestamp.from(createdAt);
        try (PreparedStatement stmt = connection.prepareStatement(updateConvSql)) {
            stmt.setLong(1, generatedId);
            stmt.setString(2, preview);
            stmt.setTimestamp(3, ts);
            stmt.setLong(4, message.getSenderId());
            stmt.setString(5, roleStr);
            stmt.setLong(6, generatedId);
            stmt.setString(7, roleStr);
            stmt.setTimestamp(8, ts);
            stmt.setString(9, roleStr);
            stmt.setLong(10, generatedId);
            stmt.setString(11, roleStr);
            stmt.setTimestamp(12, ts);
            stmt.setLong(13, message.getConversationId());
            stmt.executeUpdate();
        }

        return findMessageById(connection, generatedId);
    }

    @Override
    public long markConversationRead(Connection connection,
                                     long conversationId,
                                     Role readerRole,
                                     Long requestedLastReadId) throws SQLException {
        long maxMessageId = 0L;
        String maxSql = "SELECT COALESCE(MAX(id), 0) AS max_id FROM chat_messages WHERE conversation_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(maxSql)) {
            stmt.setLong(1, conversationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    maxMessageId = rs.getLong("max_id");
                }
            }
        }

        long targetId = maxMessageId;
        if (requestedLastReadId != null && requestedLastReadId.longValue() > 0L) {
            targetId = Math.min(requestedLastReadId.longValue(), maxMessageId);
        }

        if (targetId <= 0L) {
            return 0L;
        }

        String columnId = readerRole == Role.STUDENT ? "student_last_read_message_id" : "consultant_last_read_message_id";
        String columnAt = readerRole == Role.STUDENT ? "student_last_read_at" : "consultant_last_read_at";

        String updateSql = "UPDATE chat_conversations SET "
                + columnId + " = GREATEST(" + columnId + ", ?), "
                + columnAt + " = CURRENT_TIMESTAMP(3) "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(updateSql)) {
            stmt.setLong(1, targetId);
            stmt.setLong(2, conversationId);
            stmt.executeUpdate();
        }

        String readBackSql = "SELECT " + columnId + " AS read_id FROM chat_conversations WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(readBackSql)) {
            stmt.setLong(1, conversationId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong("read_id") : targetId;
            }
        }
    }

    @Override
    public List<Long> findActiveAssignedCounterpartIds(Connection connection, long userId, Role role) throws SQLException {
        String sql;
        if (role == Role.STUDENT) {
            sql = "SELECT DISTINCT a.assigned_consultant_id AS counterpart_id "
                    + "FROM applications a "
                    + "INNER JOIN users u ON u.id = a.assigned_consultant_id "
                    + "WHERE a.student_id = ? AND a.assigned_consultant_id IS NOT NULL AND u.status = 'ACTIVE'";
        } else if (role == Role.CONSULTANT) {
            sql = "SELECT DISTINCT a.student_id AS counterpart_id "
                    + "FROM applications a "
                    + "INNER JOIN users u ON u.id = a.student_id "
                    + "WHERE a.assigned_consultant_id = ? AND u.status = 'ACTIVE'";
        } else {
            return Collections.emptyList();
        }

        List<Long> ids = new ArrayList<Long>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(Long.valueOf(rs.getLong("counterpart_id")));
                }
            }
        }
        return ids;
    }

    @Override
    public Map<Long, Long> findUnreadCountsForUser(Connection connection, long userId, Role role) throws SQLException {
        if (role != Role.STUDENT && role != Role.CONSULTANT) {
            return Collections.emptyMap();
        }
        String sql;
        if (role == Role.STUDENT) {
            sql = "SELECT cc.id AS conversation_id, "
                    + "(SELECT COUNT(*) FROM chat_messages m WHERE m.conversation_id = cc.id AND m.sender_role = 'CONSULTANT' AND m.id > cc.student_last_read_message_id) AS unread_count "
                    + "FROM chat_conversations cc "
                    + "WHERE cc.student_id = ? "
                    + "AND EXISTS (SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id)";
        } else {
            sql = "SELECT cc.id AS conversation_id, "
                    + "(SELECT COUNT(*) FROM chat_messages m WHERE m.conversation_id = cc.id AND m.sender_role = 'STUDENT' AND m.id > cc.consultant_last_read_message_id) AS unread_count "
                    + "FROM chat_conversations cc "
                    + "WHERE cc.consultant_id = ? "
                    + "AND EXISTS (SELECT 1 FROM applications a WHERE a.student_id = cc.student_id AND a.assigned_consultant_id = cc.consultant_id)";
        }

        Map<Long, Long> counts = new LinkedHashMap<Long, Long>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    counts.put(Long.valueOf(rs.getLong("conversation_id")), Long.valueOf(rs.getLong("unread_count")));
                }
            }
        }
        return counts;
    }

    private ChatMessage findByClientUid(Connection connection,
                                        long conversationId,
                                        long senderId,
                                        String clientMessageUid) throws SQLException {
        String sql = MESSAGE_SELECT
                + "WHERE m.conversation_id = ? AND m.sender_id = ? AND m.client_message_uid = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, conversationId);
            stmt.setLong(2, senderId);
            stmt.setString(3, clientMessageUid);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapMessageRow(rs) : null;
            }
        }
    }

    private ChatMessage findMessageById(Connection connection, long messageId) throws SQLException {
        String sql = MESSAGE_SELECT + "WHERE m.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, messageId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapMessageRow(rs) : null;
            }
        }
    }

    private List<ChatConversation> executeConversationQuery(Connection connection,
                                                            String sql,
                                                            List<Object> params) throws SQLException {
        List<ChatConversation> items = new ArrayList<ChatConversation>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapConversationRow(rs));
                }
            }
        }
        return items;
    }

    private static void appendSearchFilter(StringBuilder sql, List<Object> params, String search, boolean studentViewing) {
        if (search == null || search.trim().isEmpty()) {
            return;
        }
        String like = "%" + escapeLikePattern(search.trim().toLowerCase(Locale.ROOT)) + "%";
        if (studentViewing) {
            sql.append("AND (LOWER(c.full_name) LIKE ? ESCAPE '\\\\' OR LOWER(c.email) LIKE ? ESCAPE '\\\\' ");
        } else {
            sql.append("AND (LOWER(s.full_name) LIKE ? ESCAPE '\\\\' OR LOWER(s.email) LIKE ? ESCAPE '\\\\' ");
        }
        sql.append("OR EXISTS (SELECT 1 FROM applications a2 WHERE a2.student_id = cc.student_id AND a2.assigned_consultant_id = cc.consultant_id AND LOWER(a2.reference_number) LIKE ? ESCAPE '\\\\')) ");
        params.add(like);
        params.add(like);
        params.add(like);
    }

    private static void bindParameters(PreparedStatement stmt, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Long) {
                stmt.setLong(i + 1, ((Long) val).longValue());
            } else if (val instanceof Integer) {
                stmt.setInt(i + 1, ((Integer) val).intValue());
            } else {
                stmt.setString(i + 1, String.valueOf(val));
            }
        }
    }

    private static String escapeLikePattern(String raw) {
        return raw.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static String buildPreview(String body) {
        if (body == null) {
            return "";
        }
        String singleLine = body.replace('\r', ' ').replace('\n', ' ').trim();
        if (singleLine.length() <= 180) {
            return singleLine;
        }
        return singleLine.substring(0, 177) + "...";
    }

    private static ChatConversation mapConversationRow(ResultSet rs) throws SQLException {
        ChatConversation conv = new ChatConversation();
        conv.setId(rs.getLong("id"));
        conv.setStudentId(rs.getLong("student_id"));
        conv.setStudentName(rs.getString("student_name"));
        conv.setStudentEmail(rs.getString("student_email"));
        conv.setStudentStatus(AccountStatus.fromString(rs.getString("student_status")));
        conv.setConsultantId(rs.getLong("consultant_id"));
        conv.setConsultantName(rs.getString("consultant_name"));
        conv.setConsultantEmail(rs.getString("consultant_email"));
        conv.setConsultantStatus(AccountStatus.fromString(rs.getString("consultant_status")));
        conv.setActiveAssignment(rs.getInt("has_active_assignment") == 1);

        long lastMsgId = rs.getLong("last_message_id");
        if (!rs.wasNull()) {
            conv.setLastMessageId(Long.valueOf(lastMsgId));
        }
        conv.setLastMessagePreview(rs.getString("last_message_preview"));
        Timestamp lastMsgTs = rs.getTimestamp("last_message_at");
        if (lastMsgTs != null) {
            conv.setLastMessageAt(lastMsgTs.toInstant());
        }
        long lastSenderId = rs.getLong("last_message_sender_id");
        if (!rs.wasNull()) {
            conv.setLastMessageSenderId(Long.valueOf(lastSenderId));
        }

        conv.setStudentLastReadMessageId(rs.getLong("student_last_read_message_id"));
        Timestamp studentReadTs = rs.getTimestamp("student_last_read_at");
        if (studentReadTs != null) {
            conv.setStudentLastReadAt(studentReadTs.toInstant());
        }
        conv.setConsultantLastReadMessageId(rs.getLong("consultant_last_read_message_id"));
        Timestamp consultantReadTs = rs.getTimestamp("consultant_last_read_at");
        if (consultantReadTs != null) {
            conv.setConsultantLastReadAt(consultantReadTs.toInstant());
        }

        conv.setStudentUnreadCount(rs.getLong("student_unread_count"));
        conv.setConsultantUnreadCount(rs.getLong("consultant_unread_count"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            conv.setCreatedAt(createdTs.toInstant());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            conv.setUpdatedAt(updatedTs.toInstant());
        }
        return conv;
    }

    private static ChatMessage mapMessageRow(ResultSet rs) throws SQLException {
        ChatMessage msg = new ChatMessage();
        msg.setId(rs.getLong("id"));
        msg.setConversationId(rs.getLong("conversation_id"));
        msg.setSenderId(rs.getLong("sender_id"));
        msg.setSenderName(rs.getString("sender_name"));
        msg.setSenderRole(Role.fromString(rs.getString("sender_role")));
        msg.setBody(rs.getString("body"));
        msg.setClientMessageUid(rs.getString("client_message_uid"));
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            msg.setCreatedAt(createdTs.toInstant());
        }
        return msg;
    }
}
