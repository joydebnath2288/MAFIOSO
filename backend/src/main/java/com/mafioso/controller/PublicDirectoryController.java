package com.mafioso.controller;

import com.mafioso.dto.ApiResponse;
import com.mafioso.dto.CourseResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.dto.ScholarshipResponse;
import com.mafioso.dto.UniversityResponse;
import com.mafioso.service.ConflictException;
import com.mafioso.service.ResourceNotFoundException;
import com.mafioso.service.UkDirectoryService;
import com.mafioso.service.UkDirectoryServiceImpl;
import com.mafioso.service.ValidationException;
import com.mafioso.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Public read-only UK universities, courses, and scholarships endpoints under {@code /api/v1/public/*}.
 * Only returns ACTIVE records.
 */
@WebServlet(name = "PublicDirectoryController", urlPatterns = {"/api/v1/public/*"})
public class PublicDirectoryController extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(PublicDirectoryController.class.getName());

    private static final Pattern UNIVERSITY_ID_PATTERN = Pattern.compile("^/universities/(\\d+)$");

    private final transient UkDirectoryService directoryService;

    public PublicDirectoryController() {
        this(new UkDirectoryServiceImpl());
    }

    public PublicDirectoryController(UkDirectoryService directoryService) {
        this.directoryService = directoryService;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"GET".equalsIgnoreCase(req.getMethod()) && !"HEAD".equalsIgnoreCase(req.getMethod())) {
            ControllerSupport.writeMethodNotAllowed(resp);
            return;
        }
        super.service(req, resp);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String subPath = ControllerSupport.normalizeSubPath(req.getPathInfo());
        try {
            if ("/universities/filters".equals(subPath)) {
                Map<String, Object> filters = directoryService.getPublicDirectoryFilters();
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(filters));
                return;
            }

            if ("/universities".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                String city = req.getParameter("city");
                String degreeLevel = req.getParameter("degreeLevel");
                PagedResponse<UniversityResponse> result =
                        directoryService.listPublicUniversities(search, city, degreeLevel, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            Matcher univMatcher = UNIVERSITY_ID_PATTERN.matcher(subPath);
            if (univMatcher.matches()) {
                long universityId = ControllerSupport.parsePathId(univMatcher.group(1));
                UniversityResponse detail = directoryService.getPublicUniversityDetail(universityId);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(detail));
                return;
            }

            if ("/courses".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                Long universityId = ControllerSupport.parseOptionalLongParam(req.getParameter("universityId"), "universityId");
                String degreeLevel = req.getParameter("degreeLevel");
                String subject = req.getParameter("subject");
                PagedResponse<CourseResponse> result =
                        directoryService.listPublicCourses(search, universityId, degreeLevel, subject, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            if ("/scholarships".equals(subPath)) {
                int page = ControllerSupport.parsePositiveInt(req.getParameter("page"), 1, "page");
                int size = ControllerSupport.parsePageSizeParam(req, 12);
                String search = req.getParameter("search");
                Long universityId = ControllerSupport.parseOptionalLongParam(req.getParameter("universityId"), "universityId");
                String degreeLevel = req.getParameter("degreeLevel");
                boolean upcomingOnly = "true".equalsIgnoreCase(req.getParameter("upcomingOnly"));
                PagedResponse<ScholarshipResponse> result =
                        directoryService.listPublicScholarships(search, universityId, degreeLevel, upcomingOnly, page, size);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(result));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                    ApiResponse.error("NOT_FOUND", "Public directory endpoint not found."));
        } catch (ValidationException | ResourceNotFoundException | ConflictException ex) {
            ControllerSupport.writeDomainError(resp, ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error handling public directory request", ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiResponse.error("INTERNAL_ERROR", "Unable to load UK directory data."));
        }
    }
}
