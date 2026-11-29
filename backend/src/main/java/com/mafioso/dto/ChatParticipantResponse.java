package com.mafioso.dto;

/**
 * Participant summary with live WebSocket online status for chat conversations.
 */
public class ChatParticipantResponse {

    private long id;
    private String fullName;
    private String email;
    private String role;
    private String status;
    private boolean online;

    public ChatParticipantResponse() {
    }

    public ChatParticipantResponse(long id,
                                   String fullName,
                                   String email,
                                   String role,
                                   String status,
                                   boolean online) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.status = status;
        this.online = online;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }
}
