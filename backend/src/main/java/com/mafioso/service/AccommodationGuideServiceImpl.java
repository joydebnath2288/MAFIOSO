package com.mafioso.service;

import com.mafioso.dao.AccommodationGuideDAO;
import com.mafioso.dao.AccommodationGuideDAOImpl;
import com.mafioso.dto.AccommodationGuideRequest;
import com.mafioso.dto.AccommodationGuideResponse;
import com.mafioso.dto.PagedResponse;
import com.mafioso.model.AccommodationGuide;
import com.mafioso.model.AccommodationType;
import com.mafioso.model.PublishStatus;
import com.mafioso.util.DatabaseUtil;
import com.mafioso.util.UkServicesValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic for admin-managed UK student accommodation guidance.
 */
public class AccommodationGuideServiceImpl implements AccommodationGuideService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final AccommodationGuideDAO guideDao;
    private final AuthServiceImpl.ConnectionSupplier connectionSupplier;

    public AccommodationGuideServiceImpl() {
        this(new AccommodationGuideDAOImpl(), DatabaseUtil::getConnection);
    }

    public AccommodationGuideServiceImpl(AccommodationGuideDAO guideDao,
                                         AuthServiceImpl.ConnectionSupplier connectionSupplier) {
        this.guideDao = guideDao;
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public PagedResponse<AccommodationGuideResponse> listActiveGuides(String search,
                                                                      String city,
                                                                      String accommodationType,
                                                                      int page,
                                                                      int pageSize) throws SQLException {
        AccommodationType typeFilter = parseOptionalType(accommodationType);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = guideDao.countAll(connection, search, city, typeFilter, PublishStatus.ACTIVE);
            List<AccommodationGuide> rows = total == 0
                    ? Collections.<AccommodationGuide>emptyList()
                    : guideDao.findAll(connection, search, city, typeFilter, PublishStatus.ACTIVE, offset, safeSize);
            return new PagedResponse<AccommodationGuideResponse>(toResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public List<String> listActiveCities() throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            return guideDao.listDistinctActiveCities(connection);
        }
    }

    @Override
    public PagedResponse<AccommodationGuideResponse> listAdminGuides(String search,
                                                                     String city,
                                                                     String accommodationType,
                                                                     String status,
                                                                     int page,
                                                                     int pageSize) throws SQLException {
        AccommodationType typeFilter = parseOptionalType(accommodationType);
        PublishStatus statusFilter = parseOptionalStatus(status);
        int safePage = Math.max(1, page);
        int safeSize = normalizePageSize(pageSize);
        int offset = (safePage - 1) * safeSize;

        try (Connection connection = connectionSupplier.get()) {
            long total = guideDao.countAll(connection, search, city, typeFilter, statusFilter);
            List<AccommodationGuide> rows = total == 0
                    ? Collections.<AccommodationGuide>emptyList()
                    : guideDao.findAll(connection, search, city, typeFilter, statusFilter, offset, safeSize);
            return new PagedResponse<AccommodationGuideResponse>(toResponses(rows), safePage, safeSize, total);
        }
    }

    @Override
    public AccommodationGuideResponse createGuide(AccommodationGuideRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateAccommodationGuide(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted accommodation guide fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            AccommodationGuide entity = buildEntity(new AccommodationGuide(), request);
            return AccommodationGuideResponse.from(guideDao.create(connection, entity));
        }
    }

    @Override
    public AccommodationGuideResponse updateGuide(long guideId, AccommodationGuideRequest request) throws SQLException {
        Map<String, String> fieldErrors = UkServicesValidationUtil.validateAccommodationGuide(request);
        if (!fieldErrors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted accommodation guide fields.", fieldErrors);
        }

        try (Connection connection = connectionSupplier.get()) {
            AccommodationGuide existing = guideDao.findById(connection, guideId);
            if (existing == null) {
                throw new ResourceNotFoundException("Accommodation guide not found.");
            }
            AccommodationGuide updated = buildEntity(existing, request);
            return AccommodationGuideResponse.from(guideDao.update(connection, updated));
        }
    }

    @Override
    public void deleteGuide(long guideId) throws SQLException {
        try (Connection connection = connectionSupplier.get()) {
            if (!guideDao.deleteById(connection, guideId)) {
                throw new ResourceNotFoundException("Accommodation guide not found.");
            }
        }
    }

    private static AccommodationGuide buildEntity(AccommodationGuide target, AccommodationGuideRequest req) {
        Map<String, String> scratch = new LinkedHashMap<String, String>();
        target.setTitle(UkServicesValidationUtil.normalizeText(req.getTitle()));
        target.setCityOrRegion(UkServicesValidationUtil.normalizeText(req.getCityOrRegion()));
        target.setAccommodationType(AccommodationType.fromString(req.getAccommodationType()));
        target.setSummary(UkServicesValidationUtil.normalizeText(req.getSummary()));
        target.setGuidanceContent(UkServicesValidationUtil.normalizeText(req.getGuidanceContent()));
        target.setEstimatedWeeklyCostGbp(UkServicesValidationUtil.normalizeText(req.getEstimatedWeeklyCostGbp()));
        target.setOfficialSourceUrl(UkServicesValidationUtil.normalizeText(req.getOfficialSourceUrl()));
        target.setStatus(UkServicesValidationUtil.parsePublishStatus(req.getStatus(), PublishStatus.ACTIVE, scratch));
        target.setLastVerifiedAt(UkServicesValidationUtil.parseVerifiedTimestamp(req.getLastVerifiedAt(), "lastVerifiedAt", scratch));
        return target;
    }

    private static AccommodationType parseOptionalType(String raw) {
        String clean = UkServicesValidationUtil.normalizeText(raw);
        if (clean == null || "ALL".equalsIgnoreCase(clean)) {
            return null;
        }
        try {
            return AccommodationType.fromString(clean);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid accommodation type filter.",
                    Collections.singletonMap("type", ex.getMessage()));
        }
    }

    private static PublishStatus parseOptionalStatus(String raw) {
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

    private static List<AccommodationGuideResponse> toResponses(List<AccommodationGuide> rows) {
        List<AccommodationGuideResponse> list = new ArrayList<AccommodationGuideResponse>(rows.size());
        for (AccommodationGuide row : rows) {
            list.add(AccommodationGuideResponse.from(row));
        }
        return list;
    }
}
