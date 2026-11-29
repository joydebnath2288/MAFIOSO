package com.mafioso.dto;

import com.mafioso.model.ChatMessage;

/**
 * API and WebSocket payload DTO for a persisted chat message.
 */
public class ChatMessageResponse {

    private long id;
    private long conversationId;
    private long senderId;
    private String senderName;
    private String senderRole;
    private String body;
    private String clientMessageUid;
    private String createdAt;

    public static ChatMessageResponse from(ChatMessage msg) {
        ChatMessageResponse dto = new ChatMessageResponse();
        dto.setId(msg.getId());
        dto.setConversationId(msg.getConversationId());
        dto.setSenderId(msg.getSenderId());
        dto.setSenderName(msg.getSenderName());
        dto.setSenderRole(msg.getSenderRole() != null ? msg.getSenderRole().name() : null);
        dto.setBody(msg.getBody());
        dto.setClientMessageUid(msg.getClientMessageUid());
        dto.setCreatedAt(msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : null);
        return dto;
    }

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

    public String getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(String senderRole) {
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

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
