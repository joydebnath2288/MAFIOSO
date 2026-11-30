package com.mafioso.dto;

/**
 * Request payload for updating an application-linked visa checklist item.
 */
public class UpdateVisaChecklistItemRequest {

    private String status;
    private String studentNotes;
    private String consultantNotes;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStudentNotes() {
        return studentNotes;
    }

    public void setStudentNotes(String studentNotes) {
        this.studentNotes = studentNotes;
    }

    public String getConsultantNotes() {
        return consultantNotes;
    }

    public void setConsultantNotes(String consultantNotes) {
        this.consultantNotes = consultantNotes;
    }
}
