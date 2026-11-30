package com.mafioso.service;

import com.mafioso.dao.CourseDAO;
import com.mafioso.dao.CourseDAOImpl;
import com.mafioso.dao.ScholarshipDAO;
import com.mafioso.dao.ScholarshipDAOImpl;
import com.mafioso.dao.UniversityDAO;
import com.mafioso.dao.UniversityDAOImpl;
import com.mafioso.dto.CourseRequest;
import com.mafioso.dto.CourseResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.ScholarshipRequest;
import com.mafioso.dto.ScholarshipResponse;
import com.mafioso.dto.UniversityRequest;
import com.mafioso.dto.UniversityResponse;
import com.mafioso.model.Course;
import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.Scholarship;
import com.mafioso.model.ScholarshipDegreeLevel;
import com.mafioso.model.University;
import com.mafioso.util.ConsultancyValidationUtil;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.UkServicesValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic for admin-managed UK universities, courses, and scholarships
 * along with public read-only search and pagination.
 */
public class UkDirectoryServiceImpl implements UkDirectoryService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final UniversityDAO universityDao;
    private final CourseDAO courseDao;
    private final ScholarshipDAO scholarshipDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public UkDirectoryServiceImpl() {
        this(new UniversityDAOImpl(), new CourseDAOImpl(), new ScholarshipDAOImpl(), DatabaseUtil::getConnection);
    }

    public UkDirectoryServiceImpl(UniversityDAO universityDao,
                                  CourseDAO courseDao,
                                  ScholarshipDAO scholarshipDao,
                                  AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.universityDao = universityDao;
        this.courseDao = courseDao;
        this.scholarshipDao = scholarshipDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public PagedResponse<UniversityResponse> listPublicUniversities(String search,
                                                                    String city,
                                                                    String degreeLevel,
                                                                    int page,
                                                                    int pageSize) throws SQLException {
        DegreeLevel degreeFilter = parseOptionalDegreeLevel(degreeLevel, "degreeLevel");
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = universityDao.countAll(connection, search, city, degreeFilter, PublishStatus.ACTIVE);
            List<University> rows = total == 0
                    ? Collections.<University>emptyList()
                    : universityDao.findAll(connection, search, city, degreeFilter, PublishStatus.ACTIVE, offset, safeSize);
            return new PagedResponse<UniversityResponse>(toUniversityResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public UniversityResponse getPublicUniversityDetail(long universityId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            University university = universityDao.findById(connection, universityId);
            if (university == null || university.getStatus() != PublishStatus.ACTIVE) {
                throw new ResourceNotFoundException("UK university listing not found.");
            }
            List<Course> activeCourses = courseDao.findByUniversityId(connection, universityId, true);
            UniversityResponse response = UniversityResponse.from(university);
            response.setCourses(toCourseResponses(activeCourses));
            return response;
        }
    }

    @Override
    public PagedResponse<CourseResponse> listPublicCourses(String search,
                                                           Long universityId,
                                                           String degreeLevel,
                                                           String subject,
                                                           int page,
                                                           int pageSize) throws SQLException {
        DegreeLevel degreeFilter = parseOptionalDegreeLevel(degreeLevel, "degreeLevel");
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = courseDao.countAll(
                    connection, search, universityId, degreeFilter, subject, PublishStatus.ACTIVE, true);
            List<Course> rows = total == 0
                    ? Collections.<Course>emptyList()
                    : courseDao.findAll(
                            connection, search, universityId, degreeFilter, subject, PublishStatus.ACTIVE, true, offset, safeSize);
            return new PagedResponse<CourseResponse>(toCourseResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public PagedResponse<ScholarshipResponse> listPublicScholarships(String search,
                                                                     Long universityId,
                                                                     String degreeLevel,
                                                                     boolean upcomingOnly,
                                                                     int page,
                                                                     int pageSize) throws SQLException {
        ScholarshipDegreeLevel degreeFilter = parseOptionalScholarshipDegree(degreeLevel);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = scholarshipDao.countAll(
                    connection, search, universityId, degreeFilter, upcomingOnly, PublishStatus.ACTIVE);
            List<Scholarship> rows = total == 0
                    ? Collections.<Scholarship>emptyList()
                    : scholarshipDao.findAll(
                            connection, search, universityId, degreeFilter, upcomingOnly, PublishStatus.ACTIVE, offset, safeSize);
            return new PagedResponse<ScholarshipResponse>(toScholarshipResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public Map<String, Object> getPublicDirectoryFilters() throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            List<String> cities = universityDao.listDistinctActiveCities(connection);
            List<String> subjects = courseDao.listDistinctActiveSubjects(connection);
            List<University> universities = universityDao.findAll(
                    connection, null, null, null, PublishStatus.ACTIVE, 0, 200);

            List<Map<String, Object>> universityOptions = new ArrayList<Map<String, Object>>(universities.size());
            for (University u : universities) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", u.getId());
                item.put("name", u.getName());
                item.put("city", u.getCity());
                universityOptions.add(item);
            }

            Map<String, Object> payload = new LinkedHashMap<String, Object>();
            payload.put("cities", cities);
            payload.put("subjects", subjects);
            payload.put("universities", universityOptions);
            return payload;
        }
    }

    @Override
    public PagedResponse<UniversityResponse> listAdminUniversities(String search,
                                                                   String city,
                                                                   String status,
                                                                   int page,
                                                                   int pageSize) throws SQLException {
        PublishStatus statusFilter = parseOptionalPublishStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = universityDao.countAll(connection, search, city, null, statusFilter);
            List<University> rows = total == 0
                    ? Collections.<University>emptyList()
                    : universityDao.findAll(connection, search, city, null, statusFilter, offset, safeSize);
            return new PagedResponse<UniversityResponse>(toUniversityResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public UniversityResponse createUniversity(UniversityRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateUniversity(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted university fields.", fieldErrors);
        }

        String name = UkServicesValidationUtil.normalizeText(request.getName());
        try (Connection connection = connectionSupplier.get()) {
            University existing = universityDao.findByNameIgnoreCase(connection, name);
            if (existing != null) {
                throw new ConflictException("A university with this name already exists.");
            }
            University university = buildUniversityEntity(new University(), request, fieldErrors);
            return UniversityResponse.from(universityDao.create(connection, university));
        }
    }

    @Override
    public UniversityResponse updateUniversity(long universityId, UniversityRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateUniversity(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted university fields.", fieldErrors);
        }

        String name = UkServicesValidationUtil.normalizeText(request.getName());
        try (Connection connection = connectionSupplier.get()) {
            University existing = universityDao.findById(connection, universityId);
            if (existing == null) {
                throw new ResourceNotFoundException("University not found.");
            }
            University duplicate = universityDao.findByNameIgnoreCase(connection, name);
            if (duplicate != null && duplicate.getId().longValue() != universityId) {
                throw new ConflictException("Another university with this name already exists.");
            }
            University updated = buildUniversityEntity(existing, request, fieldErrors);
            return UniversityResponse.from(universityDao.update(connection, updated));
        }
    }

    @Override
    public void deleteUniversity(long universityId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            University existing = universityDao.findById(connection, universityId);
            if (existing == null) {
                throw new ResourceNotFoundException("University not found.");
            }
            universityDao.deleteById(connection, universityId);
        }
    }

    @Override
    public PagedResponse<CourseResponse> listAdminCourses(String search,
                                                          Long universityId,
                                                          String degreeLevel,
                                                          String status,
                                                          int page,
                                                          int pageSize) throws SQLException {
        DegreeLevel degreeFilter = parseOptionalDegreeLevel(degreeLevel, "degreeLevel");
        PublishStatus statusFilter = parseOptionalPublishStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = courseDao.countAll(connection, search, universityId, degreeFilter, null, statusFilter, false);
            List<Course> rows = total == 0
                    ? Collections.<Course>emptyList()
                    : courseDao.findAll(
                            connection, search, universityId, degreeFilter, null, statusFilter, false, offset, safeSize);
            return new PagedResponse<CourseResponse>(toCourseResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public CourseResponse createCourse(CourseRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateCourse(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted course fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            University university = universityDao.findById(connection, request.getUniversityId().longValue());
            if (university == null) {
                throw new ResourceNotFoundException("Selected university does not exist.");
            }
            Course course = buildCourseEntity(new Course(), request);
            return CourseResponse.from(courseDao.create(connection, course));
        }
    }

    @Override
    public CourseResponse updateCourse(long courseId, CourseRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateCourse(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted course fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            Course existing = courseDao.findById(connection, courseId);
            if (existing == null) {
                throw new ResourceNotFoundException("Course not found.");
            }
            University university = universityDao.findById(connection, request.getUniversityId().longValue());
            if (university == null) {
                throw new ResourceNotFoundException("Selected university does not exist.");
            }
            Course updated = buildCourseEntity(existing, request);
            return CourseResponse.from(courseDao.update(connection, updated));
        }
    }

    @Override
    public void deleteCourse(long courseId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            if (!courseDao.deleteById(connection, courseId)) {
                throw new ResourceNotFoundException("Course not found.");
            }
        }
    }

    @Override
    public PagedResponse<ScholarshipResponse> listAdminScholarships(String search,
                                                                    Long universityId,
                                                                    String degreeLevel,
                                                                    String status,
                                                                    int page,
                                                                    int pageSize) throws SQLException {
        ScholarshipDegreeLevel degreeFilter = parseOptionalScholarshipDegree(degreeLevel);
        PublishStatus statusFilter = parseOptionalPublishStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = scholarshipDao.countAll(connection, search, universityId, degreeFilter, false, statusFilter);
            List<Scholarship> rows = total == 0
                    ? Collections.<Scholarship>emptyList()
                    : scholarshipDao.findAll(connection, search, universityId, degreeFilter, false, statusFilter, offset, safeSize);
            return new PagedResponse<ScholarshipResponse>(toScholarshipResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public ScholarshipResponse createScholarship(ScholarshipRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateScholarship(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted scholarship fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            if (request.getUniversityId() != null) {
                University university = universityDao.findById(connection, request.getUniversityId().longValue());
                if (university == null) {
                    throw new ResourceNotFoundException("Linked university not found.");
                }
            }
            Scholarship scholarship = buildScholarshipEntity(new Scholarship(), request);
            return ScholarshipResponse.from(scholarshipDao.create(connection, scholarship));
        }
    }

    @Override
    public ScholarshipResponse updateScholarship(long scholarshipId, ScholarshipRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateScholarship(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted scholarship fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            Scholarship existing = scholarshipDao.findById(connection, scholarshipId);
            if (existing == null) {
                throw new ResourceNotFoundException("Scholarship not found.");
            }
            if (request.getUniversityId() != null) {
                University university = universityDao.findById(connection, request.getUniversityId().longValue());
                if (university == null) {
                    throw new ResourceNotFoundException("Linked university not found.");
                }
            }
            Scholarship updated = buildScholarshipEntity(existing, request);
            return ScholarshipResponse.from(scholarshipDao.update(connection, updated));
        }
    }

    @Override
    public void deleteScholarship(long scholarshipId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            if (!scholarshipDao.deleteById(connection, scholarshipId)) {
                throw new ResourceNotFoundException("Scholarship not found.");
            }
        }
    }

    private static University buildUniversityEntity(University target,
                                                    UniversityRequest req,
                                                    Map<String, String> scratchErrors) {
        target.setName(UkServicesValidationUtil.normalizeText(req.getName()));
        target.setCity(UkServicesValidationUtil.normalizeText(req.getCity()));
        target.setRegion(UkServicesValidationUtil.normalizeText(req.getRegion()));
        String country = UkServicesValidationUtil.normalizeText(req.getCountry());
        target.setCountry(country == null ? "UK" : country);
        target.setOfficialSourceUrl(UkServicesValidationUtil.normalizeText(req.getOfficialSourceUrl()));
        target.setOverview(UkServicesValidationUtil.normalizeText(req.getOverview()));
        target.setEntryRequirementsSummary(UkServicesValidationUtil.normalizeText(req.getEntryRequirementsSummary()));
        target.setTuitionRangeGbp(UkServicesValidationUtil.normalizeText(req.getTuitionRangeGbp()));
        target.setStatus(UkServicesValidationUtil.parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, scratchErrors));
        target.setLastVerifiedAt(UkServicesValidationUtil.parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", scratchErrors));
        return target;
    }

    private static Course buildCourseEntity(Course target, CourseRequest req) {
        Map<String, String> scratch = new LinkedHashMap<String, String>();
        target.setUniversityId(req.getUniversityId());
        target.setCourseName(UkServicesValidationUtil.normalizeText(req.getCourseName()));
        target.setDegreeLevel(DegreeLevel.fromString(req.getDegreeLevel()));
        target.setSubjectArea(UkServicesValidationUtil.normalizeText(req.getSubjectArea()));
        target.setDuration(UkServicesValidationUtil.normalizeText(req.getDuration()));
        target.setIntakeMonths(UkServicesValidationUtil.normalizeText(req.getIntakeMonths()));
        String feeRaw = UkServicesValidationUtil.normalizeText(req.getTuitionFeeGbp());
        target.setTuitionFeeGbp(feeRaw == null ? null : new BigDecimal(feeRaw.replace(",", "")));
        target.setIeltsRequirement(UkServicesValidationUtil.normalizeText(req.getIeltsRequirement()));
        target.setAcademicRequirement(UkServicesValidationUtil.normalizeText(req.getAcademicRequirement()));
        target.setOfficialSourceUrl(UkServicesValidationUtil.normalizeText(req.getOfficialSourceUrl()));
        target.setStatus(UkServicesValidationUtil.parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, scratch));
        target.setLastVerifiedAt(UkServicesValidationUtil.parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", scratch));
        return target;
    }

    private static Scholarship buildScholarshipEntity(Scholarship target, ScholarshipRequest req) {
        Map<String, String> scratch = new LinkedHashMap<String, String>();
        target.setUniversityId(req.getUniversityId());
        target.setTitle(UkServicesValidationUtil.normalizeText(req.getTitle()));
        target.setProvider(UkServicesValidationUtil.normalizeText(req.getProvider()));
        target.setDegreeLevel(ScholarshipDegreeLevel.fromString(req.getDegreeLevel()));
        target.setFundingType(UkServicesValidationUtil.normalizeText(req.getFundingType()));
        target.setAmountSummary(UkServicesValidationUtil.normalizeText(req.getAmountSummary()));
        target.setEligibilitySummary(UkServicesValidationUtil.normalizeText(req.getEligibilitySummary()));
        target.setApplicationDeadline(ConsultancyValidationUtil.parseOptionalDate(req.getApplicationDeadline(), "applicationDeadline", scratch));
        target.setOfficialSourceUrl(UkServicesValidationUtil.normalizeText(req.getOfficialSourceUrl()));
        target.setStatus(UkServicesValidationUtil.parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, scratch));
        target.setLastVerifiedAt(UkServicesValidationUtil.parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", scratch));
        return target;
    }

    private static DegreeLevel parseOptionalDegreeLevel(String raw, String field) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return DegreeLevel.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid degree level filter.",
                    Collections.singletonMap(field, "Degree level must be BSC or MSC."));
        }
    }

    private static ScholarshipDegreeLevel parseOptionalScholarshipDegree(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return ScholarshipDegreeLevel.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid scholarship degree level filter.",
                    Collections.singletonMap("degreeLevel", ex.getMessage()));
        }
    }

    private static PublishStatus parseOptionalPublishStatus(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return PublishStatus.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid status filter.",
                    Collections.singletonMap("status", ex.getMessage()));
        }
    }

    private static int normalizePageSize(int requested) {
        if (requested <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(requested, MAX_PAGE_SIZE);
    }

    private static List<UniversityResponse> toUniversityResponses(List<University> rows) {
        List<UniversityResponse> list = new ArrayList<UniversityResponse>(rows.size());
        for (University row : rows) {
            list.add(UniversityResponse.from(row));
        }
        return list;
    }

    private static List<CourseResponse> toCourseResponses(List<Course> rows) {
        List<CourseResponse> list = new ArrayList<CourseResponse>(rows.size());
        for (Course row : rows) {
            list.add(CourseResponse.from(row));
        }
        return list;
    }

    private static List<ScholarshipResponse> toScholarshipResponses(List<Scholarship> rows) {
        List<ScholarshipResponse> list = new ArrayList<ScholarshipResponse>(rows.size());
        for (Scholarship row : rows) {
            list.add(ScholarshipResponse.from(row));
        }
        return list;
    }
}
