package com.mafioso.model;

import java.time.Instant;

/**
 * Domain entity representing a persistent 1-to-1 consultancy conversation
 * between a student and an assigned consultant.
 */
public class ChatConversation {

    private long id;
    private long studentId;
    private String studentName;
    private String studentEmail;
    private AccountStatus studentStatus;

    private long consultantId;
    private String consultantName;
    private String consultantEmail;
    private AccountStatus consultantStatus;

    private boolean activeAssignment;

    private Long lastMessageId;
    private String lastMessagePreview;
    private Instant lastMessageAt;
    private Long lastMessageSenderId;

    private long studentLastReadMessageId;
    private Instant studentLastReadAt;
    private long consultantLastReadMessageId;
    private Instant consultantLastReadAt;

    private long studentUnreadCount;
    private long consultantUnreadCount;

    private Instant createdAt;
    private Instant updatedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public AccountStatus getStudentStatus() {
        return studentStatus;
    }

    public void setStudentStatus(AccountStatus studentStatus) {
        this.studentStatus = studentStatus;
    }

    public long getConsultantId() {
        return consultantId;
    }

    public void setConsultantId(long consultantId) {
        this.consultantId = consultantId;
    }

    public String getConsultantName() {
        return consultantName;
    }

    public void setConsultantName(String consultantName) {
        this.consultantName = consultantName;
    }

    public String getConsultantEmail() {
        return consultantEmail;
    }

    public void setConsultantEmail(String consultantEmail) {
        this.consultantEmail = consultantEmail;
    }

    public AccountStatus getConsultantStatus() {
        return consultantStatus;
    }

    public void setConsultantStatus(AccountStatus consultantStatus) {
        this.consultantStatus = consultantStatus;
    }

    public boolean isActiveAssignment() {
        return activeAssignment;
    }

    public void setActiveAssignment(boolean activeAssignment) {
        this.activeAssignment = activeAssignment;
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

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(Instant lastMessageAt) {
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

    public Instant getStudentLastReadAt() {
        return studentLastReadAt;
    }

    public void setStudentLastReadAt(Instant studentLastReadAt) {
        this.studentLastReadAt = studentLastReadAt;
    }

    public long getConsultantLastReadMessageId() {
        return consultantLastReadMessageId;
    }

    public void setConsultantLastReadMessageId(long consultantLastReadMessageId) {
        this.consultantLastReadMessageId = consultantLastReadMessageId;
    }

    public Instant getConsultantLastReadAt() {
        return consultantLastReadAt;
    }

    public void setConsultantLastReadAt(Instant consultantLastReadAt) {
        this.consultantLastReadAt = consultantLastReadAt;
    }

    public long getStudentUnreadCount() {
        return studentUnreadCount;
    }

    public void setStudentUnreadCount(long studentUnreadCount) {
        this.studentUnreadCount = studentUnreadCount;
    }

    public long getConsultantUnreadCount() {
        return consultantUnreadCount;
    }

    public void setConsultantUnreadCount(long consultantUnreadCount) {
        this.consultantUnreadCount = consultantUnreadCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
