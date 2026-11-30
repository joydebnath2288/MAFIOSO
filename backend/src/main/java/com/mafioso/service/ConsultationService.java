package com.mafioso.service;

import com.mafioso.dto.ConsultationResponse;
import com.mafioso.dto.CreateConsultationRequest;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.UpdateConsultationRequest;
import com.mafioso.model.AuthenticatedUser;

import java.sql.SQLException;

/**
 * Service contract for student-consultant consultation booking and management.
 */
public interface ConsultationService {

    PagedResponse<ConsultationResponse> listStudentConsultations(long studentId,
                                                                 String status,
                                                                 int page,
                                                                 int pageSize) throws SQLException;

    ConsultationResponse bookStudentConsultation(long studentId, CreateConsultationRequest request) throws SQLException;

    ConsultationResponse cancelStudentConsultation(long studentId, long consultationId) throws SQLException;

    PagedResponse<ConsultationResponse> listConsultantConsultations(long consultantId,
                                                                    String search,
                                                                    String status,
                                                                    String dateFrom,
                                                                    String dateTo,
                                                                    int page,
                                                                    int pageSize) throws SQLException;

    ConsultationResponse updateConsultantConsultation(AuthenticatedUser principal,
                                                      long consultationId,
                                                      UpdateConsultationRequest request) throws SQLException;

    PagedResponse<ConsultationResponse> listAdminConsultations(String search,
                                                               String status,
                                                               String mode,
                                                               Long consultantId,
                                                               boolean unassignedOnly,
                                                               String dateFrom,
                                                               String dateTo,
                                                               int page,
                                                               int pageSize) throws SQLException;

    ConsultationResponse updateAdminConsultation(long adminId,
                                                 long consultationId,
                                                 UpdateConsultationRequest request) throws SQLException;
}
