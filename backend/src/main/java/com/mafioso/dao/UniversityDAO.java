package com.mafioso.dao;

import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.University;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access contract for UK universities.
 */
public interface UniversityDAO {

    University create(Connection connection, University university) throws SQLException;

    University update(Connection connection, University university) throws SQLException;

    boolean deleteById(Connection connection, long universityId) throws SQLException;

    University findById(Connection connection, long universityId) throws SQLException;

    University findByNameIgnoreCase(Connection connection, String name) throws SQLException;

    List<University> findAll(Connection connection,
                             String search,
                             String city,
                             DegreeLevel degreeLevelWithCourse,
                             PublishStatus statusFilter,
                             int offset,
                             int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  String city,
                  DegreeLevel degreeLevelWithCourse,
                  PublishStatus statusFilter) throws SQLException;

    List<String> listDistinctActiveCities(Connection connection) throws SQLException;
}
