package com.mafioso.util;

import com.mafioso.dto.AccommodationGuideRequest;
import com.mafioso.dto.CourseRequest;
import com.mafioso.dto.CreateConsultationRequest;
import com.mafioso.dto.ScholarshipRequest;
import com.mafioso.dto.UniversityRequest;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.model.Role;
import org.junit.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for Milestone 7 UK Study Services validation helpers.
 */
public class UkServicesValidationUtilTest {

    @Test
    public void validatesHttpAndHttpsUrlsStrictly() {
        assertTrue(UkServicesValidationUtil.isValidHttpUrl("https://www.gov.uk/student-visa"));
        assertTrue(UkServicesValidationUtil.isValidHttpUrl("http://www.manchester.ac.uk/study"));
        assertFalse(UkServicesValidationUtil.isValidHttpUrl("javascript:alert(1)"));
        assertFalse(UkServicesValidationUtil.isValidHttpUrl("ftp://example.com/file"));
        assertFalse(UkServicesValidationUtil.isValidHttpUrl("not-a-url"));
    }

    @Test
    public void validatesUniversityCourseAndScholarshipPayloads() {
        UniversityRequest uni = new UniversityRequest();
        uni.setName("University of Manchester");
        uni.setCity("Manchester");
        uni.setOfficialSourceUrl("https://www.manchester.ac.uk");
        assertTrue(UkServicesValidationUtil.validateUniversity(uni).isEmpty());

        CourseRequest course = new CourseRequest();
        course.setUniversityId(Long.valueOf(1L));
        course.setCourseName("MSc Data Science");
        course.setDegreeLevel("MSC");
        course.setSubjectArea("Computer Science");
        course.setDuration("1 Year");
        course.setIntakeMonths("September");
        course.setTuitionFeeGbp("31000");
        course.setOfficialSourceUrl("https://www.manchester.ac.uk/study/masters");
        assertTrue(UkServicesValidationUtil.validateCourse(course).isEmpty());

        ScholarshipRequest sch = new ScholarshipRequest();
        sch.setTitle("Chevening Scholarships");
        sch.setProvider("UK FCDO");
        sch.setDegreeLevel("MSC");
        sch.setFundingType("Full Fellowship");
        sch.setAmountSummary("Full tuition and living stipend");
        sch.setOfficialSourceUrl("https://www.chevening.org/");
        assertTrue(UkServicesValidationUtil.validateScholarship(sch).isEmpty());
    }

    @Test
    public void rejectsStudentSettingVerifiedOnVisaChecklist() {
        UpdateVisaChecklistItemRequest req = new UpdateVisaChecklistItemRequest();
        req.setStatus("VERIFIED");
        Map<String, String> studentErrors =
                UkServicesValidationUtil.validateVisaChecklistItemUpdate(req, Role.STUDENT);
        assertTrue(studentErrors.containsKey("status"));

        Map<String, String> consultantErrors =
                UkServicesValidationUtil.validateVisaChecklistItemUpdate(req, Role.CONSULTANT);
        assertTrue(consultantErrors.isEmpty());
    }

    @Test
    public void validatesAccommodationAndConsultationRequests() {
        AccommodationGuideRequest guide = new AccommodationGuideRequest();
        guide.setTitle("Manchester Student Halls Overview");
        guide.setCityOrRegion("Manchester");
        guide.setAccommodationType("UNIVERSITY_HALLS");
        guide.setSummary("Overview of university-managed halls near Oxford Road.");
        guide.setGuidanceContent("Apply early through the university accommodation portal after receiving an offer.");
        guide.setEstimatedWeeklyCostGbp("150 - 220 GBP/week");
        guide.setOfficialSourceUrl("https://www.accommodation.manchester.ac.uk/");
        assertTrue(UkServicesValidationUtil.validateAccommodationGuide(guide).isEmpty());

        CreateConsultationRequest consult = new CreateConsultationRequest();
        consult.setTopic("MSc Shortlist & CAS Financial Check");
        consult.setPreferredDate(LocalDate.now().plusDays(3).toString());
        consult.setPreferredTimeSlot("15:00 - 15:30 BST");
        consult.setMode("ONLINE");
        assertTrue(UkServicesValidationUtil.validateCreateConsultation(consult).isEmpty());
    }
}
