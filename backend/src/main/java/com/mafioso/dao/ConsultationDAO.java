package com.mafioso.dao;

import com.mafioso.model.Consultation;
import com.mafioso.model.ConsultationMode;
import com.mafioso.model.ConsultationStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Data access contract for student-consultant consultation scheduling.
 */
public interface ConsultationDAO {

    Consultation create(Connection connection, Consultation consultation) throws SQLException;

    Consultation update(Connection connection, Consultation consultation) throws SQLException;

    Consultation findById(Connection connection, long consultationId) throws SQLException;

    List<Consultation> findByStudentId(Connection connection,
                                       long studentId,
                                       ConsultationStatus statusFilter,
                                       int offset,
                                       int limit) throws SQLException;

    long countByStudentId(Connection connection, long studentId, ConsultationStatus statusFilter) throws SQLException;

    List<Consultation> findByConsultantId(Connection connection,
                                          long consultantId,
                                          String search,
                                          ConsultationStatus statusFilter,
                                          LocalDate dateFrom,
                                          LocalDate dateTo,
                                          int offset,
                                          int limit) throws SQLException;

    long countByConsultantId(Connection connection,
                             long consultantId,
                             String search,
                             ConsultationStatus statusFilter,
                             LocalDate dateFrom,
                             LocalDate dateTo) throws SQLException;

    List<Consultation> findAll(Connection connection,
                               String search,
                               ConsultationStatus statusFilter,
                               ConsultationMode modeFilter,
                               Long consultantId,
                               boolean unassignedOnly,
                               LocalDate dateFrom,
                               LocalDate dateTo,
                               int offset,
                               int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  ConsultationStatus statusFilter,
                  ConsultationMode modeFilter,
                  Long consultantId,
                  boolean unassignedOnly,
                  LocalDate dateFrom,
                  LocalDate dateTo) throws SQLException;

    Long findLatestActiveConsultantForStudent(Connection connection, long studentId) throws SQLException;
}
