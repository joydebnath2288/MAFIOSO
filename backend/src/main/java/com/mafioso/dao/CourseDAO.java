package com.mafioso.dao;

import com.mafioso.model.Course;
import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access contract for UK university courses.
 */
public interface CourseDAO {

    Course create(Connection connection, Course course) throws SQLException;

    Course update(Connection connection, Course course) throws SQLException;

    boolean deleteById(Connection connection, long courseId) throws SQLException;

    Course findById(Connection connection, long courseId) throws SQLException;

    List<Course> findByUniversityId(Connection connection, long universityId, boolean activeOnly) throws SQLException;

    List<Course> findAll(Connection connection,
                         String search,
                         Long universityId,
                         DegreeLevel degreeLevel,
                         String subjectArea,
                         PublishStatus statusFilter,
                         boolean activeUniversityOnly,
                         int offset,
                         int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  Long universityId,
                  DegreeLevel degreeLevel,
                  String subjectArea,
                  PublishStatus statusFilter,
                  boolean activeUniversityOnly) throws SQLException;

    List<String> listDistinctActiveSubjects(Connection connection) throws SQLException;
}
