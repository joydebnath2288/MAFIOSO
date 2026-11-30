package com.mafioso.util;

import com.mafioso.dto.AccommodationGuideRequest;
import com.mafioso.dto.CourseRequest;
import com.mafioso.dto.CreateConsultationRequest;
import com.mafioso.dto.ScholarshipRequest;
import com.mafioso.dto.UniversityRequest;
import com.mafioso.dto.UpdateConsultationRequest;
import com.mafioso.dto.UpdateVisaChecklistItemRequest;
import com.mafioso.dto.VisaChecklistTemplateRequest;
import com.mafioso.model.AccommodationType;
import com.mafioso.model.ConsultationMode;
import com.mafioso.model.ConsultationStatus;
import com.mafioso.model.DegreeLevel;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.Role;
import com.mafioso.model.ScholarshipDegreeLevel;
import com.mafioso.model.VisaChecklistStatus;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Server-side input normalization and validation for Milestone 7 UK Study Services.
 */
public final class UkServicesValidationUtil {

    private static final Pattern ITEM_KEY_PATTERN = Pattern.compile("^[A-Z0-9_]{3,64}$");

    private UkServicesValidationUtil() {
    }

    public static String normalizeText(String raw) {
        return ConsultancyValidationUtil.normalizeText(raw);
    }

    public static boolean isValidHttpUrl(String raw) {
        String clean = normalizeText(raw);
        if (clean == null || clean.length() > 500 || ConsultancyValidationUtil.hasUnsafeContent(clean)) {
            return false;
        }
        try {
            URI uri = new URI(clean);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            return scheme != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && host != null
                    && !host.trim().isEmpty();
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    public static Instant parseVerifiedTimestamp(String raw, String field, Map<String, String> errors) {
        String clean = normalizeText(raw);
        if (clean == null) {
            return Instant.now();
        }
        try {
            return Instant.parse(clean);
        } catch (DateTimeParseException ex) {
            try {
                LocalDate date = LocalDate.parse(clean);
                return date.atStartOfDay(ZoneOffset.UTC).toInstant();
            } catch (DateTimeParseException ignored) {
                errors.put(field, "Enter a valid ISO date or timestamp (e.g. YYYY-MM-DD).");
                return null;
            }
        }
    }

    public static PublishStatus parsePublishStatus(String raw, PublishStatus defaultStatus, Map<String, String> errors) {
        String clean = normalizeText(raw);
        if (clean == null) {
            return defaultStatus;
        }
        try {
            return PublishStatus.fromString(clean);
        } catch (IllegalArgumentException ex) {
            errors.put("status", ex.getMessage());
            return null;
        }
    }

    public static Map<String, String> validateUniversity(UniversityRequest req) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "University payload is required.");
            return errors;
        }
        validateRequiredText(req.getName(), "name", "University name", 2, 180, errors);
        validateRequiredText(req.getCity(), "city", "City", 2, 100, errors);
        validateOptionalText(req.getRegion(), "region", 100, errors);
        validateOptionalText(req.getCountry(), "country", 60, errors);
        validateRequiredUrl(req.getOfficialSourceUrl(), "officialSourceUrl", "Official source URL", errors);
        validateOptionalText(req.getOverview(), "overview", 4000, errors);
        validateOptionalText(req.getEntryRequirementsSummary(), "entryRequirementsSummary", 2000, errors);
        validateOptionalText(req.getTuitionRangeGbp(), "tuitionRangeGbp", 120, errors);
        parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, errors);
        parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", errors);
        return errors;
    }

    public static Map<String, String> validateCourse(CourseRequest req) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Course payload is required.");
            return errors;
        }
        if (req.getUniversityId() == null || req.getUniversityId().longValue() <= 0L) {
            errors.put("universityId", "Select a valid UK university.");
        }
        validateRequiredText(req.getCourseName(), "courseName", "Course name", 2, 200, errors);
        String degreeRaw = normalizeText(req.getDegreeLevel());
        if (degreeRaw == null) {
            errors.put("degreeLevel", "Degree level (BSC or MSC) is required.");
        } else {
            try {
                DegreeLevel.fromString(degreeRaw);
            } catch (IllegalArgumentException ex) {
                errors.put("degreeLevel", "Degree level must be BSC or MSC.");
            }
        }
        validateRequiredText(req.getSubjectArea(), "subjectArea", "Subject area", 2, 120, errors);
        validateRequiredText(req.getDuration(), "duration", "Duration", 2, 60, errors);
        validateRequiredText(req.getIntakeMonths(), "intakeMonths", "Intake months", 2, 120, errors);

        String feeRaw = normalizeText(req.getTuitionFeeGbp());
        if (feeRaw != null) {
            try {
                BigDecimal fee = new BigDecimal(feeRaw.replace(",", ""));
                if (fee.compareTo(BigDecimal.ZERO) < 0 || fee.compareTo(new BigDecimal("1000000")) > 0) {
                    errors.put("tuitionFeeGbp", "Tuition fee must be between 0 and 1,000,000 GBP.");
                }
            } catch (NumberFormatException ex) {
                errors.put("tuitionFeeGbp", "Tuition fee must be a valid numeric amount in GBP.");
            }
        }

        validateOptionalText(req.getIeltsRequirement(), "ieltsRequirement", 80, errors);
        validateOptionalText(req.getAcademicRequirement(), "academicRequirement", 2000, errors);
        validateRequiredUrl(req.getOfficialSourceUrl(), "officialSourceUrl", "Official source URL", errors);
        parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, errors);
        parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", errors);
        return errors;
    }

    public static Map<String, String> validateScholarship(ScholarshipRequest req) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Scholarship payload is required.");
            return errors;
        }
        if (req.getUniversityId() != null && req.getUniversityId().longValue() <= 0L) {
            errors.put("universityId", "Invalid university reference.");
        }
        validateRequiredText(req.getTitle(), "title", "Scholarship title", 2, 200, errors);
        validateRequiredText(req.getProvider(), "provider", "Provider", 2, 160, errors);

        String degreeRaw = normalizeText(req.getDegreeLevel());
        if (degreeRaw == null) {
            errors.put("degreeLevel", "Degree level (BSC, MSC, or BOTH) is required.");
        } else {
            try {
                ScholarshipDegreeLevel.fromString(degreeRaw);
            } catch (IllegalArgumentException ex) {
                errors.put("degreeLevel", ex.getMessage());
            }
        }

        validateRequiredText(req.getFundingType(), "fundingType", "Funding type", 2, 120, errors);
        validateRequiredText(req.getAmountSummary(), "amountSummary", "Amount summary", 2, 180, errors);
        validateOptionalText(req.getEligibilitySummary(), "eligibilitySummary", 3000, errors);
        ConsultancyValidationUtil.parseOptionalDate(req.getApplicationDeadline(), "applicationDeadline", errors);
        validateRequiredUrl(req.getOfficialSourceUrl(), "officialSourceUrl", "Official source URL", errors);
        parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, errors);
        parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", errors);
        return errors;
    }

    public static Map<String, String> validateVisaTemplate(VisaChecklistTemplateRequest req, boolean requireKey) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Visa checklist template payload is required.");
            return errors;
        }
        String cleanKey = normalizeText(req.getItemKey());
        if (requireKey && cleanKey == null) {
            errors.put("itemKey", "Template key is required (uppercase letters, digits, underscores).");
        } else if (cleanKey != null && !ITEM_KEY_PATTERN.matcher(cleanKey.toUpperCase(Locale.ROOT)).matches()) {
            errors.put("itemKey", "Template key must be 3 to 64 uppercase letters, numbers, or underscores.");
        }
        validateRequiredText(req.getItemTitle(), "itemTitle", "Item title", 3, 180, errors);
        validateRequiredText(req.getCategory(), "category", "Category", 2, 64, errors);
        validateOptionalText(req.getDescription(), "description", 2000, errors);
        validateRequiredUrl(req.getOfficialGuidanceUrl(), "officialGuidanceUrl", "Official GOV.UK guidance URL", errors);
        if (req.getDisplayOrder() != null && (req.getDisplayOrder().intValue() < 1 || req.getDisplayOrder().intValue() > 999)) {
            errors.put("displayOrder", "Display order must be between 1 and 999.");
        }
        parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, errors);
        return errors;
    }

    public static Map<String, String> validateVisaChecklistItemUpdate(UpdateVisaChecklistItemRequest req, Role actorRole) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Checklist update payload is required.");
            return errors;
        }
        String rawStatus = normalizeText(req.getStatus());
        if (rawStatus == null) {
            errors.put("status", "Status is required.");
        } else {
            try {
                VisaChecklistStatus parsed = VisaChecklistStatus.fromString(rawStatus);
                if (actorRole == Role.STUDENT && !parsed.isStudentAllowedTarget()) {
                    errors.put("status", "Students can set status to PENDING, IN_PROGRESS, or SUBMITTED.");
                }
            } catch (IllegalArgumentException ex) {
                errors.put("status", ex.getMessage());
            }
        }
        validateOptionalText(req.getStudentNotes(), "studentNotes", 1000, errors);
        validateOptionalText(req.getConsultantNotes(), "consultantNotes", 1000, errors);
        return errors;
    }

    public static Map<String, String> validateAccommodationGuide(AccommodationGuideRequest req) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Accommodation guide payload is required.");
            return errors;
        }
        validateRequiredText(req.getTitle(), "title", "Title", 3, 180, errors);
        validateRequiredText(req.getCityOrRegion(), "cityOrRegion", "City or region", 2, 100, errors);
        String typeRaw = normalizeText(req.getAccommodationType());
        if (typeRaw == null) {
            errors.put("accommodationType", "Accommodation type is required.");
        } else {
            try {
                AccommodationType.fromString(typeRaw);
            } catch (IllegalArgumentException ex) {
                errors.put("accommodationType", ex.getMessage());
            }
        }
        validateRequiredText(req.getSummary(), "summary", "Summary", 5, 500, errors);
        validateRequiredText(req.getGuidanceContent(), "guidanceContent", "Guidance content", 10, 6000, errors);
        validateOptionalText(req.getEstimatedWeeklyCostGbp(), "estimatedWeeklyCostGbp", 100, errors);
        validateRequiredUrl(req.getOfficialSourceUrl(), "officialSourceUrl", "Official source URL", errors);
        parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, errors);
        parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", errors);
        return errors;
    }

    public static Map<String, String> validateCreateConsultation(CreateConsultationRequest req) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Consultation request payload is required.");
            return errors;
        }
        if (req.getApplicationId() != null && req.getApplicationId().longValue() <= 0L) {
            errors.put("applicationId", "Invalid application reference.");
        }
        validateRequiredText(req.getTopic(), "topic", "Consultation topic", 3, 200, errors);
        String rawDate = normalizeText(req.getPreferredDate());
        if (rawDate == null) {
            errors.put("preferredDate", "Preferred date is required.");
        } else {
            LocalDate date = ConsultancyValidationUtil.parseOptionalDate(rawDate, "preferredDate", errors);
            if (date != null && date.isBefore(LocalDate.now())) {
                errors.put("preferredDate", "Preferred date must be today or a future date.");
            }
        }
        validateRequiredText(req.getPreferredTimeSlot(), "preferredTimeSlot", "Preferred time slot", 3, 40, errors);

        String modeRaw = normalizeText(req.getMode());
        if (modeRaw == null) {
            errors.put("mode", "Consultation mode (ONLINE or IN_PERSON) is required.");
        } else {
            try {
                ConsultationMode.fromString(modeRaw);
            } catch (IllegalArgumentException ex) {
                errors.put("mode", ex.getMessage());
            }
        }
        validateOptionalText(req.getStudentNotes(), "studentNotes", 1000, errors);
        return errors;
    }

    public static Map<String, String> validateUpdateConsultation(UpdateConsultationRequest req, Role actorRole) {
        Map<String, String> errors = new LinkedHashMap<String, String>();
        if (req == null) {
            errors.put("request", "Consultation update payload is required.");
            return errors;
        }
        if (req.getConsultantId() != null && req.getConsultantId().longValue() <= 0L) {
            errors.put("consultantId", "Select a valid consultant.");
        }
        String statusRaw = normalizeText(req.getStatus());
        if (statusRaw != null) {
            try {
                ConsultationStatus status = ConsultationStatus.fromString(statusRaw);
                if (actorRole == Role.CONSULTANT && status == ConsultationStatus.REQUESTED) {
                    errors.put("status", "Consultants can set status to CONFIRMED, RESCHEDULED, COMPLETED, or CANCELLED.");
                }
            } catch (IllegalArgumentException ex) {
                errors.put("status", ex.getMessage());
            }
        } else if (actorRole != Role.ADMIN || req.getConsultantId() == null) {
            errors.put("status", "Consultation status is required.");
        }

        if (normalizeText(req.getPreferredDate()) != null) {
            ConsultancyValidationUtil.parseOptionalDate(req.getPreferredDate(), "preferredDate", errors);
        }
        validateOptionalText(req.getPreferredTimeSlot(), "preferredTimeSlot", 40, errors);

        String modeRaw = normalizeText(req.getMode());
        if (modeRaw != null) {
            try {
                ConsultationMode.fromString(modeRaw);
            } catch (IllegalArgumentException ex) {
                errors.put("mode", ex.getMessage());
            }
        }

        String meetingLink = normalizeText(req.getMeetingLink());
        if (meetingLink != null && !isValidHttpUrl(meetingLink)) {
            errors.put("meetingLink", "Meeting link must be a valid http:// or https:// URL.");
        }
        validateOptionalText(req.getLocationDetails(), "locationDetails", 240, errors);
        validateOptionalText(req.getConsultantNotes(), "consultantNotes", 1000, errors);
        return errors;
    }

    private static void validateRequiredUrl(String raw, String field, String label, Map<String, String> errors) {
        String clean = normalizeText(raw);
        if (clean == null) {
            errors.put(field, label + " is required.");
            return;
        }
        if (!isValidHttpUrl(clean)) {
            errors.put(field, label + " must be a valid http:// or https:// URL.");
        }
    }

    private static void validateRequiredText(String raw,
                                             String field,
                                             String label,
                                             int minLen,
                                             int maxLen,
                                             Map<String, String> errors) {
        String clean = normalizeText(raw);
        if (clean == null) {
            errors.put(field, label + " is required.");
            return;
        }
        if (clean.length() < minLen || clean.length() > maxLen) {
            errors.put(field, label + " must be between " + minLen + " and " + maxLen + " characters.");
            return;
        }
        if (ConsultancyValidationUtil.hasUnsafeContent(clean)) {
            errors.put(field, label + " contains invalid characters.");
        }
    }

    private static void validateOptionalText(String raw, String field, int maxLen, Map<String, String> errors) {
        String clean = normalizeText(raw);
        if (clean == null) {
            return;
        }
        if (clean.length() > maxLen) {
            errors.put(field, "Must not exceed " + maxLen + " characters.");
            return;
        }
        if (ConsultancyValidationUtil.hasUnsafeContent(clean)) {
            errors.put(field, "Contains invalid characters.");
        }
    }
}
