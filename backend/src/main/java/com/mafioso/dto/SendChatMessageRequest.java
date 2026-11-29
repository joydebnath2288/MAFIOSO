package com.mafioso.dto;

/**
 * Request body for sending a text message into an authorized conversation.
 */
public class SendChatMessageRequest {

    private String body;
    private String clientMessageUid;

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
}
