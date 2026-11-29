package com.mafioso.dto;

/**
 * Request body for marking messages in a conversation as read up to a message ID.
 */
public class MarkChatReadRequest {

    private Long lastReadMessageId;

    public Long getLastReadMessageId() {
        return lastReadMessageId;
    }

    public void setLastReadMessageId(Long lastReadMessageId) {
        this.lastReadMessageId = lastReadMessageId;
    }
}
