package com.mafioso.dao;

import com.mafioso.model.ApplicationVisaChecklistItem;
import com.mafioso.model.PublishStatus;
import com.mafioso.model.VisaChecklistStatus;
import com.mafioso.model.VisaChecklistTemplate;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Parameterized JDBC implementation of {@link VisaChecklistDAO}.
 */
public class VisaChecklistDAOImpl implements VisaChecklistDAO {

    private static final String TEMPLATE_SELECT =
            "SELECT id, item_key, item_title, category, description, official_guidance_url, "
                    + "is_required, display_order, status, created_at, updated_at "
                    + "FROM visa_checklist_templates ";

    private static final String ITEM_SELECT =
            "SELECT c.id, c.application_id, c.template_id, c.item_title, c.category, c.description, "
                    + "c.official_guidance_url, c.is_required, c.display_order, c.status, "
                    + "c.student_notes, c.consultant_notes, c.updated_by_user_id, "
                    + "ub.full_name AS updated_by_name, c.verified_by_user_id, "
                    + "vb.full_name AS verified_by_name, c.verified_at, c.created_at, c.updated_at "
                    + "FROM application_visa_checklists c "
                    + "LEFT JOIN users ub ON ub.id = c.updated_by_user_id "
                    + "LEFT JOIN users vb ON vb.id = c.verified_by_user_id ";

    @Override
    public VisaChecklistTemplate createTemplate(Connection connection, VisaChecklistTemplate t) throws SQLException {
        String sql = "INSERT INTO visa_checklist_templates ("
                + "item_key, item_title, category, description, official_guidance_url, is_required, display_order, status"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, t.getItemKey());
            stmt.setString(2, t.getItemTitle());
            stmt.setString(3, t.getCategory());
            JdbcDaoHelper.setNullableString(stmt, 4, t.getDescription());
            stmt.setString(5, t.getOfficialGuidanceUrl());
            stmt.setBoolean(6, t.isRequired());
            stmt.setInt(7, t.getDisplayOrder());
            stmt.setString(8, t.getStatus().name());

            int affected = stmt.executeUpdate();
            if (affected != 1) {
                throw new SQLException("Expected 1 inserted template row, got " + affected);
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Failed to retrieve generated template ID");
                }
                return findTemplateById(connection, keys.getLong(1));
            }
        }
    }

    @Override
    public VisaChecklistTemplate updateTemplate(Connection connection, VisaChecklistTemplate t) throws SQLException {
        String sql = "UPDATE visa_checklist_templates SET "
                + "item_key = ?, item_title = ?, category = ?, description = ?, "
                + "official_guidance_url = ?, is_required = ?, display_order = ?, status = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, t.getItemKey());
            stmt.setString(2, t.getItemTitle());
            stmt.setString(3, t.getCategory());
            JdbcDaoHelper.setNullableString(stmt, 4, t.getDescription());
            stmt.setString(5, t.getOfficialGuidanceUrl());
            stmt.setBoolean(6, t.isRequired());
            stmt.setInt(7, t.getDisplayOrder());
            stmt.setString(8, t.getStatus().name());
            stmt.setLong(9, t.getId().longValue());
            stmt.executeUpdate();
        }
        return findTemplateById(connection, t.getId().longValue());
    }

    @Override
    public boolean deleteTemplateById(Connection connection, long templateId) throws SQLException {
        String sql = "DELETE FROM visa_checklist_templates WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, templateId);
            return stmt.executeUpdate() > 0;
        }
    }

    @Override
    public VisaChecklistTemplate findTemplateById(Connection connection, long templateId) throws SQLException {
        String sql = TEMPLATE_SELECT + "WHERE id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, templateId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapTemplate(rs) : null;
            }
        }
    }

    @Override
    public VisaChecklistTemplate findTemplateByKey(Connection connection, String itemKey) throws SQLException {
        String sql = TEMPLATE_SELECT + "WHERE UPPER(item_key) = UPPER(?) LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, itemKey);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapTemplate(rs) : null;
            }
        }
    }

    @Override
    public List<VisaChecklistTemplate> findAllTemplates(Connection connection,
                                                        String search,
                                                        PublishStatus statusFilter,
                                                        int offset,
                                                        int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(TEMPLATE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendTemplateFilters(sql, params, search, statusFilter);
        sql.append("ORDER BY display_order ASC, id ASC LIMIT ? OFFSET ?");
        params.add(Integer.valueOf(limit));
        params.add(Integer.valueOf(offset));

        List<VisaChecklistTemplate> items = new ArrayList<VisaChecklistTemplate>();
        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            JdbcDaoHelper.bindParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapTemplate(rs));
                }
            }
        }
        return items;
    }

    @Override
    public long countTemplates(Connection connection, String search, PublishStatus statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total FROM visa_checklist_templates WHERE 1=1 ");
        List<Object> params = new ArrayList<Object>();
        appendTemplateFilters(sql, params, search, statusFilter);
        return JdbcDaoHelper.queryCount(connection, sql.toString(), params);
    }

    @Override
    public void initializeApplicationChecklistFromActiveTemplates(Connection connection, long applicationId) throws SQLException {
        String sql = "INSERT IGNORE INTO application_visa_checklists ("
                + "application_id, template_id, item_title, category, description, "
                + "official_guidance_url, is_required, display_order, status"
                + ") SELECT ?, t.id, t.item_title, t.category, t.description, "
                + "t.official_guidance_url, t.is_required, t.display_order, 'PENDING' "
                + "FROM visa_checklist_templates t "
                + "WHERE t.status = 'ACTIVE' "
                + "ORDER BY t.display_order ASC, t.id ASC";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, applicationId);
            stmt.executeUpdate();
        }
    }

    @Override
    public List<ApplicationVisaChecklistItem> findItemsByApplicationId(Connection connection, long applicationId) throws SQLException {
        String sql = ITEM_SELECT + "WHERE c.application_id = ? ORDER BY c.display_order ASC, c.id ASC";
        List<ApplicationVisaChecklistItem> items = new ArrayList<ApplicationVisaChecklistItem>();
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, applicationId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        }
        return items;
    }

    @Override
    public ApplicationVisaChecklistItem findItemById(Connection connection, long itemId) throws SQLException {
        String sql = ITEM_SELECT + "WHERE c.id = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, itemId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapItem(rs) : null;
            }
        }
    }

    @Override
    public ApplicationVisaChecklistItem updateItem(Connection connection, ApplicationVisaChecklistItem item) throws SQLException {
        String sql = "UPDATE application_visa_checklists SET "
                + "status = ?, student_notes = ?, consultant_notes = ?, "
                + "updated_by_user_id = ?, verified_by_user_id = ?, verified_at = ? "
                + "WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, item.getStatus().name());
            JdbcDaoHelper.setNullableString(stmt, 2, item.getStudentNotes());
            JdbcDaoHelper.setNullableString(stmt, 3, item.getConsultantNotes());
            JdbcDaoHelper.setNullableLong(stmt, 4, item.getUpdatedByUserId());
            JdbcDaoHelper.setNullableLong(stmt, 5, item.getVerifiedByUserId());
            if (item.getVerifiedAt() == null) {
                stmt.setNull(6, Types.TIMESTAMP);
            } else {
                stmt.setTimestamp(6, Timestamp.from(item.getVerifiedAt()));
            }
            stmt.setLong(7, item.getId().longValue());
            stmt.executeUpdate();
        }
        return findItemById(connection, item.getId().longValue());
    }

    private static void appendTemplateFilters(StringBuilder sql,
                                              List<Object> params,
                                              String search,
                                              PublishStatus statusFilter) {
        if (statusFilter != null) {
            sql.append("AND status = ? ");
            params.add(statusFilter.name());
        }
        if (search != null && !search.trim().isEmpty()) {
            String like = JdbcDaoHelper.toContainsLikePattern(search);
            sql.append("AND (item_title LIKE ? ESCAPE '\\\\' OR category LIKE ? ESCAPE '\\\\' OR item_key LIKE ? ESCAPE '\\\\') ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    private static VisaChecklistTemplate mapTemplate(ResultSet rs) throws SQLException {
        VisaChecklistTemplate t = new VisaChecklistTemplate();
        t.setId(Long.valueOf(rs.getLong("id")));
        t.setItemKey(rs.getString("item_key"));
        t.setItemTitle(rs.getString("item_title"));
        t.setCategory(rs.getString("category"));
        t.setDescription(rs.getString("description"));
        t.setOfficialGuidanceUrl(rs.getString("official_guidance_url"));
        t.setRequired(rs.getBoolean("is_required"));
        t.setDisplayOrder(rs.getInt("display_order"));
        t.setStatus(PublishStatus.fromString(rs.getString("status")));
        t.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        t.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return t;
    }

    private static ApplicationVisaChecklistItem mapItem(ResultSet rs) throws SQLException {
        ApplicationVisaChecklistItem item = new ApplicationVisaChecklistItem();
        item.setId(Long.valueOf(rs.getLong("id")));
        item.setApplicationId(Long.valueOf(rs.getLong("application_id")));
        long tplId = rs.getLong("template_id");
        if (!rs.wasNull()) {
            item.setTemplateId(Long.valueOf(tplId));
        }
        item.setItemTitle(rs.getString("item_title"));
        item.setCategory(rs.getString("category"));
        item.setDescription(rs.getString("description"));
        item.setOfficialGuidanceUrl(rs.getString("official_guidance_url"));
        item.setRequired(rs.getBoolean("is_required"));
        item.setDisplayOrder(rs.getInt("display_order"));
        item.setStatus(VisaChecklistStatus.fromString(rs.getString("status")));
        item.setStudentNotes(rs.getString("student_notes"));
        item.setConsultantNotes(rs.getString("consultant_notes"));
        long updId = rs.getLong("updated_by_user_id");
        if (!rs.wasNull()) {
            item.setUpdatedByUserId(Long.valueOf(updId));
            item.setUpdatedByName(rs.getString("updated_by_name"));
        }
        long verId = rs.getLong("verified_by_user_id");
        if (!rs.wasNull()) {
            item.setVerifiedByUserId(Long.valueOf(verId));
            item.setVerifiedByName(rs.getString("verified_by_name"));
        }
        item.setVerifiedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("verified_at")));
        item.setCreatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("created_at")));
        item.setUpdatedAt(JdbcDaoHelper.toInstant(rs.getTimestamp("updated_at")));
        return item;
    }
}
