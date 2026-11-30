package com.mafioso.dao;

import com.mafioso.model.PublishStatus;
import com.mafioso.model.Scholarship;
import com.mafioso.model.ScholarshipDegreeLevel;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access contract for UK scholarships.
 */
public interface ScholarshipDAO {

    Scholarship create(Connection connection, Scholarship scholarship) throws SQLException;

    Scholarship update(Connection connection, Scholarship scholarship) throws SQLException;

    boolean deleteById(Connection connection, long scholarshipId) throws SQLException;

    Scholarship findById(Connection connection, long scholarshipId) throws SQLException;

    List<Scholarship> findAll(Connection connection,
                              String search,
                              Long universityId,
                              ScholarshipDegreeLevel degreeLevel,
                              boolean upcomingOnly,
                              PublishStatus statusFilter,
                              int offset,
                              int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  Long universityId,
                  ScholarshipDegreeLevel degreeLevel,
                  boolean upcomingOnly,
                  PublishStatus statusFilter) throws SQLException;
}
