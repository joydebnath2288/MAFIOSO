package com.mafioso.service;

import com.mafioso.dto.AccommodationGuideRequest;
import com.mafioso.dto.AccommodationGuideResponse;
import com.mafioso.dto.PagedResponse;

import java.sql.SQLException;
import java.util.List;

/**
 * Service contract for admin-managed UK student accommodation guidance.
 */
public interface AccommodationGuideService {

    PagedResponse<AccommodationGuideResponse> listActiveGuides(String search,
                                                               String city,
                                                               String accommodationType,
                                                               int page,
                                                               int pageSize) throws SQLException;

    List<String> listActiveCities() throws SQLException;

    PagedResponse<AccommodationGuideResponse> listAdminGuides(String search,
                                                              String city,
                                                              String accommodationType,
                                                              String status,
                                                              int page,
                                                              int pageSize) throws SQLException;

    AccommodationGuideResponse createGuide(AccommodationGuideRequest request) throws SQLException;

    AccommodationGuideResponse updateGuide(long guideId, AccommodationGuideRequest request) throws SQLException;

    void deleteGuide(long guideId) throws SQLException;
}
