package com.cjlu.campusdesk.persistence;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.SlaPolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** DAO for repair categories and their per-category SLA policy. */
public final class CategoryDao implements Dao<Category, String> {

    private final DatabaseManager db;

    public CategoryDao(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public void save(Category c) {
        SlaPolicy p = c.getPolicies().isEmpty() ? null : c.getPolicies().get(0);
        long resp = p == null ? 0 : p.getMaxResponseTime().toHours();
        long resolve = p == null ? 0 : p.getMaxResolveTime().toHours();
        try (Connection c2 = db.getConnection()) {
            // Portable upsert: Derby 10.15's MERGE variant is version-sensitive,
            // so update first and insert only when no row was changed.
            try (PreparedStatement ps = c2.prepareStatement(
                    "UPDATE CATEGORIES SET NAME=?, DESCRIPTION=?, RESPONSE_HOURS=?, RESOLVE_HOURS=? "
                            + "WHERE CATEGORY_ID=?")) {
                ps.setString(1, c.getName());
                ps.setString(2, c.getDesc());
                ps.setLong(3, resp);
                ps.setLong(4, resolve);
                ps.setString(5, c.getCategoryId());
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ps = c2.prepareStatement(
                    "INSERT INTO CATEGORIES (CATEGORY_ID, NAME, DESCRIPTION, RESPONSE_HOURS, RESOLVE_HOURS) "
                            + "VALUES (?,?,?,?,?)")) {
                ps.setString(1, c.getCategoryId());
                ps.setString(2, c.getName());
                ps.setString(3, c.getDesc());
                ps.setLong(4, resp);
                ps.setLong(5, resolve);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save category " + c.getCategoryId(), e);
        }
    }

    @Override
    public Category findById(String id) {
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM CATEGORIES WHERE CATEGORY_ID = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find category " + id, e);
        }
    }

    @Override
    public List<Category> findAll() {
        List<Category> out = new ArrayList<>();
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM CATEGORIES ORDER BY CATEGORY_ID")) {
            while (rs.next()) {
                out.add(map(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list categories", e);
        }
    }

    private static Category map(ResultSet rs) throws SQLException {
        Category c = new Category(rs.getString("CATEGORY_ID"),
                rs.getString("NAME"), rs.getString("DESCRIPTION"));
        c.addPolicy(new SlaPolicy("SLA-" + rs.getString("CATEGORY_ID"),
                Duration.ofHours(rs.getLong("RESPONSE_HOURS")),
                Duration.ofHours(rs.getLong("RESOLVE_HOURS"))));
        return c;
    }

    @Override
    public boolean delete(String id) {
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM CATEGORIES WHERE CATEGORY_ID = ?")) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete category " + id, e);
        }
    }

    @Override
    public boolean isEmpty() {
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM CATEGORIES")) {
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count categories", e);
        }
    }
}
