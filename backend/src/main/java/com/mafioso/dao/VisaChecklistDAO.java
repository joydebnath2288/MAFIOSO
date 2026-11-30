package com.mafioso.dao;

import com.mafioso.model.ApplicationVisaChecklistItem;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.VisaChecklistTemplate;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Data access contract for reusable visa checklist templates and application-linked checklist items.
 */
public interface VisaChecklistDAO {

    VisaChecklistTemplate createTemplate(Connection connection, VisaChecklistTemplate template) throws SQLException;

    VisaChecklistTemplate updateTemplate(Connection connection, VisaChecklistTemplate template) throws SQLException;

    boolean deleteTemplateById(Connection connection, long templateId) throws SQLException;

    VisaChecklistTemplate findTemplateById(Connection connection, long templateId) throws SQLException;

    VisaChecklistTemplate findTemplateByKey(Connection connection, String itemKey) throws SQLException;

    List<VisaChecklistTemplate> findAllTemplates(Connection connection,
                                                 String search,
                                                 PublishStatus statusFilter,
                                                 int offset,
                                                 int limit) throws SQLException;

    long countTemplates(Connection connection, String search, PublishStatus statusFilter) throws SQLException;

    void initializeApplicationChecklistFromActiveTemplates(Connection connection, long applicationId) throws SQLException;

    List<ApplicationVisaChecklistItem> findItemsByApplicationId(Connection connection, long applicationId) throws SQLException;

    ApplicationVisaChecklistItem findItemById(Connection connection, long itemId) throws SQLException;

    ApplicationVisaChecklistItem updateItem(Connection connection, ApplicationVisaChecklistItem item) throws SQLException;
}
