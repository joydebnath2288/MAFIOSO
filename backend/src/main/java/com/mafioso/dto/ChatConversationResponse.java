package com.mafioso.dto;

import com.mafioso.model.ChatConversation;
import com.mafioso.model.Role;

import java.util.Collections;
import java.util.List;

/**
 * API response DTO representing a student-consultant conversation summary.
 */
public class ChatConversationResponse {

    private long id;
    private ChatParticipantResponse student;
    private ChatParticipantResponse consultant;
    private ChatParticipantResponse counterpart;
    private boolean activeAssignment;
    private boolean canSend;
    private boolean readOnly;
    private Long lastMessageId;
    private String lastMessagePreview;
    private String lastMessageAt;
    private Long lastMessageSenderId;
    private long studentLastReadMessageId;
    private long consultantLastReadMessageId;
    private long unreadCount;
    private List<String> applicationReferences = Collections.emptyList();
    private String updatedAt;

    public static ChatConversationResponse from(ChatConversation conv,
                                                Role viewerRole,
                                                boolean studentOnline,
                                                boolean consultantOnline,
                                                List<String> applicationReferences) {
        ChatConversationResponse dto = new ChatConversationResponse();
        dto.setId(conv.getId());

        ChatParticipantResponse studentDto = new ChatParticipantResponse(
                conv.getStudentId(),
                conv.getStudentName(),
                conv.getStudentEmail(),
                Role.STUDENT.name(),
                conv.getStudentStatus() != null ? conv.getStudentStatus().name() : null,
                studentOnline
        );
        ChatParticipantResponse consultantDto = new ChatParticipantResponse(
                conv.getConsultantId(),
                conv.getConsultantName(),
                conv.getConsultantEmail(),
                Role.CONSULTANT.name(),
                conv.getConsultantStatus() != null ? conv.getConsultantStatus().name() : null,
                consultantOnline
        );

        dto.setStudent(studentDto);
        dto.setConsultant(consultantDto);

        boolean bothActive = conv.getStudentStatus() != null && conv.getStudentStatus().isActive()
                && conv.getConsultantStatus() != null && conv.getConsultantStatus().isActive();
        boolean canSend = viewerRole != Role.ADMIN && conv.isActiveAssignment() && bothActive;

        dto.setActiveAssignment(conv.isActiveAssignment());
        dto.setCanSend(canSend);
        dto.setReadOnly(viewerRole == Role.ADMIN || !canSend);

        if (viewerRole == Role.STUDENT) {
            dto.setCounterpart(consultantDto);
            dto.setUnreadCount(conv.getStudentUnreadCount());
        } else if (viewerRole == Role.CONSULTANT) {
            dto.setCounterpart(studentDto);
            dto.setUnreadCount(conv.getConsultantUnreadCount());
        } else {
            dto.setCounterpart(studentDto);
            dto.setUnreadCount(0L);
        }

        dto.setLastMessageId(conv.getLastMessageId());
        dto.setLastMessagePreview(conv.getLastMessagePreview());
        dto.setLastMessageAt(conv.getLastMessageAt() != null ? conv.getLastMessageAt().toString() : null);
        dto.setLastMessageSenderId(conv.getLastMessageSenderId());
        dto.setStudentLastReadMessageId(conv.getStudentLastReadMessageId());
        dto.setConsultantLastReadMessageId(conv.getConsultantLastReadMessageId());
        dto.setApplicationReferences(applicationReferences != null ? applicationReferences : Collections.<String>emptyList());
        dto.setUpdatedAt(conv.getUpdatedAt() != null ? conv.getUpdatedAt().toString() : null);
        return dto;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public ChatParticipantResponse getStudent() {
        return student;
    }

    public void setStudent(ChatParticipantResponse student) {
        this.student = student;
    }

    public ChatParticipantResponse getConsultant() {
        return consultant;
    }

    public void setConsultant(ChatParticipantResponse consultant) {
        this.consultant = consultant;
    }

    public ChatParticipantResponse getCounterpart() {
        return counterpart;
    }

    public void setCounterpart(ChatParticipantResponse counterpart) {
        this.counterpart = counterpart;
    }

    public boolean isActiveAssignment() {
        return activeAssignment;
    }

    public void setActiveAssignment(boolean activeAssignment) {
        this.activeAssignment = activeAssignment;
    }

    public boolean isCanSend() {
        return canSend;
    }

    public void setCanSend(boolean canSend) {
        this.canSend = canSend;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public Long getLastMessageId() {
        return lastMessageId;
    }

    public void setLastMessageId(Long lastMessageId) {
        this.lastMessageId = lastMessageId;
    }

    public String getLastMessagePreview() {
        return lastMessagePreview;
    }

    public void setLastMessagePreview(String lastMessagePreview) {
        this.lastMessagePreview = lastMessagePreview;
    }

    public String getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(String lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }

    public Long getLastMessageSenderId() {
        return lastMessageSenderId;
    }

    public void setLastMessageSenderId(Long lastMessageSenderId) {
        this.lastMessageSenderId = lastMessageSenderId;
    }

    public long getStudentLastReadMessageId() {
        return studentLastReadMessageId;
    }

    public void setStudentLastReadMessageId(long studentLastReadMessageId) {
        this.studentLastReadMessageId = studentLastReadMessageId;
    }

    public long getConsultantLastReadMessageId() {
        return consultantLastReadMessageId;
    }

    public void setConsultantLastReadMessageId(long consultantLastReadMessageId) {
        this.consultantLastReadMessageId = consultantLastReadMessageId;
    }

    public long getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(long unreadCount) {
        this.unreadCount = unreadCount;
    }

    public List<String> getApplicationReferences() {
        return applicationReferences;
    }

    public void setApplicationReferences(List<String> applicationReferences) {
        this.applicationReferences = applicationReferences;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
