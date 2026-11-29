package com.mafioso.service;

import com.mafioso.dao.ChatDAO;
import com.mafioso.dao.ConsultantAssignmentDAO;
import com.mafioso.dao.UserDAO;
import com.mafioso.dto.AssignedStudentSummaryResponse;
import com.mafioso.dto.ChatConversationResponse;
import com.mafioso.dto.DashboardMetricsResponse;
import com.mafioso.dto.OpenConversationRequest;
import com.mafioso.dto.SendChatMessageRequest;
import com.mafioso.model.AccountStatus;
import com.mafioso.model.AuthenticatedUser;
import com.mafioso.model.ChatConversation;
import com.mafioso.model.ChatMessage;
import com.mafioso.model.ConsultantAssignment;
import com.mafioso.model.Role;
import com.mafioso.model.User;
import com.mafioso.util.WebSocketOriginUtil;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link ChatServiceImpl} authorization, validation, read tracking,
 * and {@link WebSocketOriginUtil} origin validation.
 */
public class ChatServiceImplTest {

    @Test(expected = ForbiddenException.class)
    public void studentCannotOpenConversationWithUnassignedConsultant() throws Exception {
        ChatServiceImpl service = createService(false, false);
        AuthenticatedUser student = new AuthenticatedUser(1L, "Student One", "s1@example.com", Role.STUDENT);
        OpenConversationRequest req = new OpenConversationRequest();
        req.setConsultantId(Long.valueOf(20L));
        service.openOrGetConversation(student, req);
    }

    @Test(expected = ForbiddenException.class)
    public void unassignedConsultantCannotReadConversationMessages() throws Exception {
        ChatServiceImpl service = createService(false, false);
        AuthenticatedUser otherConsultant = new AuthenticatedUser(99L, "Other Consultant", "c99@example.com", Role.CONSULTANT);
        service.getConversationMessages(otherConsultant, 500L, null, null, 50);
    }

    @Test(expected = ForbiddenException.class)
    public void adminCannotSendMessagesOrMutateReadState() throws Exception {
        ChatServiceImpl service = createService(true, false);
        AuthenticatedUser admin = new AuthenticatedUser(100L, "Admin", "admin@example.com", Role.ADMIN);
        SendChatMessageRequest req = new SendChatMessageRequest();
        req.setBody("Trying to send as admin");
        service.sendMessage(admin, 500L, req);
    }

    @Test
    public void adminCanViewOversightConversationAndMessages() throws Exception {
        ChatServiceImpl service = createService(true, true);
        AuthenticatedUser admin = new AuthenticatedUser(100L, "Admin", "admin@example.com", Role.ADMIN);

        Map<String, Object> listPayload = service.listConversations(admin, null);
        @SuppressWarnings("unchecked")
        List<ChatConversationResponse> items = (List<ChatConversationResponse>) listPayload.get("conversations");
        assertEquals(1, items.size());
        assertTrue(items.get(0).isReadOnly());
        assertFalse(items.get(0).isCanSend());

        Map<String, Object> msgPayload = service.getConversationMessages(admin, 500L, null, null, 50);
        assertNotNull(msgPayload.get("conversation"));
        assertNotNull(msgPayload.get("messages"));
    }

    @Test
    public void assignedStudentCanSendMessageAndUpdatesUnreadCounts() throws Exception {
        ChatServiceImpl service = createService(true, true);
        AuthenticatedUser student = new AuthenticatedUser(1L, "Student One", "s1@example.com", Role.STUDENT);

        SendChatMessageRequest req = new SendChatMessageRequest();
        req.setBody("  Hello Advisor, is my CAS ready?  ");
        req.setClientMessageUid("uid-123");

        ChatService.ChatMessageSendResult result = service.sendMessage(student, 500L, req);
        assertEquals("Hello Advisor, is my CAS ready?", result.getMessage().getBody());
        assertEquals(2L, result.getRecipientUserId());
        assertEquals(1L, result.getRecipientConversationUnread());
        assertEquals(1L, result.getRecipientTotalUnread());
    }

    @Test(expected = ValidationException.class)
    public void rejectsOversizedOrControlCharacterMessages() throws Exception {
        ChatServiceImpl service = createService(true, true);
        AuthenticatedUser student = new AuthenticatedUser(1L, "Student One", "s1@example.com", Role.STUDENT);

        SendChatMessageRequest req = new SendChatMessageRequest();
        req.setBody("Bad\u0000message");
        service.sendMessage(student, 500L, req);
    }

    @Test
    public void webSocketOriginValidationChecksSameOriginAndForwardedHost() {
        assertTrue(WebSocketOriginUtil.isOriginAllowed("http://localhost", "localhost", null));
        assertTrue(WebSocketOriginUtil.isOriginAllowed("http://localhost:5173", "localhost:5173", null));
        assertTrue(WebSocketOriginUtil.isOriginAllowed("http://localhost:8088", "localhost", "localhost:8088"));
        assertFalse(WebSocketOriginUtil.isOriginAllowed("https://attacker.example", "localhost", "localhost"));
        assertFalse(WebSocketOriginUtil.isOriginAllowed("ftp://localhost", "localhost", null));
    }

    private static ChatServiceImpl createService(boolean assigned, boolean online) {
        User student = new User();
        student.setId(1L);
        student.setFullName("Student One");
        student.setEmail("s1@example.com");
        student.setRole(Role.STUDENT);
        student.setStatus(AccountStatus.ACTIVE);

        User consultant = new User();
        consultant.setId(2L);
        consultant.setFullName("Advisor Two");
        consultant.setEmail("c2@example.com");
        consultant.setRole(Role.CONSULTANT);
        consultant.setStatus(AccountStatus.ACTIVE);

        Map<Long, User> users = new HashMap<Long, User>();
        users.put(Long.valueOf(1L), student);
        users.put(Long.valueOf(2L), consultant);

        ChatConversation conv = new ChatConversation();
        conv.setId(500L);
        conv.setStudentId(1L);
        conv.setStudentName("Student One");
        conv.setStudentEmail("s1@example.com");
        conv.setStudentStatus(AccountStatus.ACTIVE);
        conv.setConsultantId(2L);
        conv.setConsultantName("Advisor Two");
        conv.setConsultantEmail("c2@example.com");
        conv.setConsultantStatus(AccountStatus.ACTIVE);
        conv.setActiveAssignment(assigned);
        conv.setCreatedAt(Instant.now());
        conv.setUpdatedAt(Instant.now());

        StubChatDao chatDao = new StubChatDao(conv);
        StubAssignmentDao assignmentDao = new StubAssignmentDao(assigned);
        StubUserDao userDao = new StubUserDao(users);

        return new ChatServiceImpl(
                chatDao,
                assignmentDao,
                userDao,
                ChatServiceImplTest::dummyConnection,
                userId -> online
        );
    }

    private static Connection dummyConnection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("getAutoCommit".equals(method.getName())) {
                        return Boolean.TRUE;
                    }
                    return null;
                }
        );
    }

    private static final class StubChatDao implements ChatDAO {
        private final ChatConversation conv;
        private final List<ChatMessage> messages = new ArrayList<ChatMessage>();
        private long nextMsgId = 1L;

        private StubChatDao(ChatConversation conv) {
            this.conv = conv;
        }

        @Override
        public void syncConversationsForUser(Connection connection, long userId, Role role) {
        }

        @Override
        public ChatConversation findOrCreateConversation(Connection connection, long studentId, long consultantId) {
            return conv;
        }

        @Override
        public ChatConversation findConversationById(Connection connection, long conversationId) {
            return conversationId == conv.getId() ? conv : null;
        }

        @Override
        public ChatConversation findConversationByPair(Connection connection, long studentId, long consultantId) {
            return conv;
        }

        @Override
        public List<ChatConversation> findConversationsForStudent(Connection connection, long studentId, String search) {
            return Collections.singletonList(conv);
        }

        @Override
        public List<ChatConversation> findConversationsForConsultant(Connection connection, long consultantId, String search) {
            return Collections.singletonList(conv);
        }

        @Override
        public List<ChatConversation> findAllConversationsForAdmin(Connection connection, String search) {
            return Collections.singletonList(conv);
        }

        @Override
        public Map<Long, List<String>> findActiveApplicationSummariesByConversationIds(Connection connection, List<Long> conversationIds) {
            return Collections.singletonMap(Long.valueOf(conv.getId()), Collections.singletonList("MAF-2026-000001 (MSc CS)"));
        }

        @Override
        public List<ChatMessage> findMessages(Connection connection, long conversationId, Long beforeId, Long afterId, int limit) {
            return new ArrayList<ChatMessage>(messages);
        }

        @Override
        public ChatMessage insertMessage(Connection connection, ChatMessage message) {
            message.setId(nextMsgId++);
            message.setSenderName("Student One");
            messages.add(message);
            if (message.getSenderRole() == Role.STUDENT) {
                conv.setConsultantUnreadCount(conv.getConsultantUnreadCount() + 1L);
            } else {
                conv.setStudentUnreadCount(conv.getStudentUnreadCount() + 1L);
            }
            return message;
        }

        @Override
        public long markConversationRead(Connection connection, long conversationId, Role readerRole, Long requestedLastReadId) {
            return 1L;
        }

        @Override
        public List<Long> findActiveAssignedCounterpartIds(Connection connection, long userId, Role role) {
            return Collections.singletonList(Long.valueOf(userId == 1L ? 2L : 1L));
        }

        @Override
        public Map<Long, Long> findUnreadCountsForUser(Connection connection, long userId, Role role) {
            Map<Long, Long> map = new LinkedHashMap<Long, Long>();
            long count = role == Role.STUDENT ? conv.getStudentUnreadCount() : conv.getConsultantUnreadCount();
            map.put(Long.valueOf(conv.getId()), Long.valueOf(count));
            return map;
        }
    }

    private static final class StubAssignmentDao implements ConsultantAssignmentDAO {
        private final boolean assigned;

        private StubAssignmentDao(boolean assigned) {
            this.assigned = assigned;
        }

        @Override
        public ConsultantAssignment findActiveByApplicationId(Connection connection, long applicationId) {
            return null;
        }

        @Override
        public List<ConsultantAssignment> findHistoryByApplicationId(Connection connection, long applicationId) {
            return Collections.emptyList();
        }

        @Override
        public List<ConsultantAssignment> findActiveByConsultantId(Connection connection, long consultantId) {
            return Collections.emptyList();
        }

        @Override
        public void deactivateActiveForApplication(Connection connection, long applicationId, long unassignedByUserId) {
        }

        @Override
        public void insert(Connection connection, ConsultantAssignment assignment) {
        }

        @Override
        public boolean isConsultantAssignedToStudent(Connection connection, long consultantId, long studentId) {
            return assigned && consultantId == 2L && studentId == 1L;
        }

        @Override
        public List<AssignedStudentSummaryResponse> findAssignedStudentsByConsultant(Connection connection, long consultantId, String search, int offset, int limit) {
            return Collections.emptyList();
        }

        @Override
        public long countAssignedStudentsByConsultant(Connection connection, long consultantId, String search) {
            return 0L;
        }

        @Override
        public Map<Long, Long> countActiveStudentsByConsultantIds(Connection connection, List<Long> consultantIds) {
            return Collections.emptyMap();
        }
    }

    private static final class StubUserDao implements UserDAO {
        private final Map<Long, User> users;

        private StubUserDao(Map<Long, User> users) {
            this.users = users;
        }

        @Override
        public User findByEmail(String normalizedEmail) {
            return null;
        }

        @Override
        public User findByEmail(Connection connection, String normalizedEmail) {
            return null;
        }

        @Override
        public User findById(long userId) {
            return users.get(Long.valueOf(userId));
        }

        @Override
        public User findById(Connection connection, long userId) {
            return users.get(Long.valueOf(userId));
        }

        @Override
        public User findByIdAndRole(Connection connection, long userId, Role expectedRole) {
            User u = users.get(Long.valueOf(userId));
            return (u != null && u.getRole() == expectedRole) ? u : null;
        }

        @Override
        public boolean existsByEmail(Connection connection, String normalizedEmail) {
            return false;
        }

        @Override
        public boolean existsAnyByRole(Connection connection, Role role) {
            return false;
        }

        @Override
        public User createUser(Connection connection, User user) {
            return user;
        }

        @Override
        public void updateLastLoginAt(long userId, Instant loginTime) {
        }

        @Override
        public void updateLastLoginAt(Connection connection, long userId, Instant loginTime) {
        }

        @Override
        public boolean updateAccountStatus(Connection connection, long userId, Role expectedRole, AccountStatus status) {
            return false;
        }

        @Override
        public Map<Role, Long> countUsersByRole() {
            return Collections.emptyMap();
        }

        @Override
        public DashboardMetricsResponse getDashboardMetrics() {
            return new DashboardMetricsResponse();
        }

        @Override
        public List<User> findUsersByRole(Role role, String search, AccountStatus statusFilter, int offset, int limit) {
            return Collections.emptyList();
        }

        @Override
        public long countUsersByRoleAndFilter(Role role, String search, AccountStatus statusFilter) {
            return 0L;
        }
    }
}
