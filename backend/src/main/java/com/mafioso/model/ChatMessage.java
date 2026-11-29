package com.mafioso.model;

import java.time.Instant;

/**
 * Domain entity representing a persisted chat message inside a {@link ChatConversation}.
 */
public class ChatMessage {

    private long id;
    private long conversationId;
    private long senderId;
    private String senderName;
    private Role senderRole;
    private String body;
    private String clientMessageUid;
    private Instant createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getConversationId() {
        return conversationId;
    }

    public void setConversationId(long conversationId) {
        this.conversationId = conversationId;
    }

    public long getSenderId() {
        return senderId;
    }

    public void setSenderId(long senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public Role getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(Role senderRole) {
        this.senderRole = senderRole;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getClientMessageUid() {
        return clientMessageUid;
    }

    public void setClientMessageUid(String clientMessageUid) {
        this.clientMessageUid = clientMessageUid;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
