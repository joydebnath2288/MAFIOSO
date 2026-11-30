package com.mafioso.service;

import com.mafioso.dto.CourseRequest;
import com.mafioso.dto.CourseResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.ScholarshipRequest;
import com.mafioso.dto.ScholarshipResponse;
import com.mafioso.dto.UniversityRequest;
import com.mafioso.dto.UniversityResponse;

import java.sql.SQLException;
import java.util.Map;

/**
 * Service contract for UK universities, courses, and scholarships management and public search.
 */
public interface UkDirectoryService {

    PagedResponse<UniversityResponse> listPublicUniversities(String search,
                                                             String city,
                                                             String degreeLevel,
                                                             int page,
                                                             int pageSize) throws SQLException;

    UniversityResponse getPublicUniversityDetail(long universityId) throws SQLException;

    PagedResponse<CourseResponse> listPublicCourses(String search,
                                                    Long universityId,
                                                    String degreeLevel,
                                                    String subject,
                                                    int page,
                                                    int pageSize) throws SQLException;

    PagedResponse<ScholarshipResponse> listPublicScholarships(String search,
                                                              Long universityId,
                                                              String degreeLevel,
                                                              boolean upcomingOnly,
                                                              int page,
                                                              int pageSize) throws SQLException;

    Map<String, Object> getPublicDirectoryFilters() throws SQLException;

    PagedResponse<UniversityResponse> listAdminUniversities(String search,
                                                            String city,
                                                            String status,
                                                            int page,
                                                            int pageSize) throws SQLException;

    UniversityResponse createUniversity(UniversityRequest request) throws SQLException;

    UniversityResponse updateUniversity(long universityId, UniversityRequest request) throws SQLException;

    void deleteUniversity(long universityId) throws SQLException;

    PagedResponse<CourseResponse> listAdminCourses(String search,
                                                   Long universityId,
                                                   String degreeLevel,
                                                   String status,
                                                   int page,
                                                   int pageSize) throws SQLException;

    CourseResponse createCourse(CourseRequest request) throws SQLException;

    CourseResponse updateCourse(long courseId, CourseRequest request) throws SQLException;

    void deleteCourse(long courseId) throws SQLException;

    PagedResponse<ScholarshipResponse> listAdminScholarships(String search,
                                                             Long universityId,
                                                             String degreeLevel,
                                                             String status,
                                                             int page,
                                                             int pageSize) throws SQLException;

    ScholarshipResponse createScholarship(ScholarshipRequest request) throws SQLException;

    ScholarshipResponse updateScholarship(long scholarshipId, ScholarshipRequest request) throws SQLException;

    void deleteScholarship(long scholarshipId) throws SQLException;
}
