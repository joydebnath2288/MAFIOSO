package com.mafioso.dao;

import com.mafioso.model.AccommodationGuide;
import com.mafioso.model.AccommodationType;
import com.mafioso.model.PublishStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access contract for UK accommodation guidance entries.
 */
public interface AccommodationGuideDAO {

    AccommodationGuide create(Connection connection, AccommodationGuide guide) throws SQLException;

    AccommodationGuide update(Connection connection, AccommodationGuide guide) throws SQLException;

    boolean deleteById(Connection connection, long guideId) throws SQLException;

    AccommodationGuide findById(Connection connection, long guideId) throws SQLException;

    List<AccommodationGuide> findAll(Connection connection,
                                     String search,
                                     String city,
                                     AccommodationType typeFilter,
                                     PublishStatus statusFilter,
                                     int offset,
                                     int limit) throws SQLException;

    long countAll(Connection connection,
                  String search,
                  String city,
                  AccommodationType typeFilter,
                  PublishStatus statusFilter) throws SQLException;

    List<String> listDistinctActiveCities(Connection connection) throws SQLException;
}
