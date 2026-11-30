package com.mafioso.service;

import com.mafioso.dto.ApplicationVisaChecklistItemResponse;
import com.mafioso.dto.ApplicationVisaChecklistResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.dto.VisaChecklistTemplateRequest;
import com.mafioso.dto.VisaChecklistTemplateResponse;
import com.mafioso.model.AuthenticatedUser;

import java.sql.SQLException;

/**
 * Service contract for UK Student Visa checklist templates and application-linked tracking.
 */
public interface VisaChecklistService {

    PagedResponse<VisaChecklistTemplateResponse> listAdminTemplates(String search,
                                                                    String status,
                                                                    int page,
                                                                    int pageSize) throws SQLException;

    VisaChecklistTemplateResponse createTemplate(VisaChecklistTemplateRequest request) throws SQLException;

    VisaChecklistTemplateResponse updateTemplate(long templateId, VisaChecklistTemplateRequest request) throws SQLException;

    void deleteTemplate(long templateId) throws SQLException;

    ApplicationVisaChecklistResponse getStudentApplicationChecklist(long studentId, long applicationId) throws SQLException;

    ApplicationVisaChecklistItemResponse updateStudentChecklistItem(long studentId,
                                                                    long applicationId,
                                                                    long itemId,
                                                                    UpdateVisaChecklistItemRequest request) throws SQLException;

    ApplicationVisaChecklistResponse getStaffApplicationChecklist(AuthenticatedUser principal, long applicationId) throws SQLException;

    ApplicationVisaChecklistItemResponse updateStaffChecklistItem(AuthenticatedUser principal,
                                                                  long applicationId,
                                                                  long itemId,
                                                                  UpdateVisaChecklistItemRequest request) throws SQLException;
}
