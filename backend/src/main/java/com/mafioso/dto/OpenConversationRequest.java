package com.mafioso.dto;

/**
 * Request body for opening or retrieving an authorized conversation with an assigned counterpart.
 */
public class OpenConversationRequest {

    private Long studentId;
    private Long consultantId;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getConsultantId() {
        return consultantId;
    }

    public void setConsultantId(Long consultantId) {
        this.consultantId = consultantId;
    }
}
