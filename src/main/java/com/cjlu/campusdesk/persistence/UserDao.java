package com.cjlu.campusdesk.persistence;

import com.cjlu.campusdesk.factory.UserFactory;
import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for users. All JDBC code stays in this class; services and the GUI never
 * touch SQL. The three role subclasses are rebuilt from a single wide USERS
 * table using the role discriminator column.
 */
public final class UserDao implements Dao<User, String> {

    private final DatabaseManager db;

    public UserDao(DatabaseManager db) {
        this.db = db;
    }

    @Override
    public void save(User u) {
        String studentId = "", major = "", staffId = "", department = "";
        Integer adminLevel = null;
        if (u instanceof Student s) {
            studentId = s.getStudentId();
            major = s.getMajor();
        } else if (u instanceof MaintenanceStaff st) {
            staffId = st.getStaffId();
            department = st.getDepartment();
        } else if (u instanceof Administrator a) {
            adminLevel = a.getAdminLevel();
        }
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE USERS SET ROLE=?, NAME=?, PHONE=?, STUDENT_ID=?, MAJOR=?, "
                            + "STAFF_ID=?, DEPARTMENT=?, ADMIN_LEVEL=? WHERE USER_ID=?")) {
                ps.setString(1, u.getRole());
                ps.setString(2, u.getName());
                ps.setString(3, u.getPhone());
                ps.setString(4, studentId);
                ps.setString(5, major);
                ps.setString(6, staffId);
                ps.setString(7, department);
                if (adminLevel == null) {
                    ps.setNull(8, java.sql.Types.INTEGER);
                } else {
                    ps.setInt(8, adminLevel);
                }
                ps.setString(9, u.getUserId());
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO USERS (USER_ID, ROLE, NAME, PHONE, STUDENT_ID, MAJOR, "
                            + "STAFF_ID, DEPARTMENT, ADMIN_LEVEL) VALUES (?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, u.getUserId());
                ps.setString(2, u.getRole());
                ps.setString(3, u.getName());
                ps.setString(4, u.getPhone());
                ps.setString(5, studentId);
                ps.setString(6, major);
                ps.setString(7, staffId);
                ps.setString(8, department);
                if (adminLevel == null) {
                    ps.setNull(9, java.sql.Types.INTEGER);
                } else {
                    ps.setInt(9, adminLevel);
                }
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save user " + u.getUserId(), e);
        }
    }

    @Override
    public User findById(String userId) {
        String sql = "SELECT * FROM USERS WHERE USER_ID = ?";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user " + userId, e);
        }
    }

    @Override
    public List<User> findAll() {
        List<User> out = new ArrayList<>();
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM USERS ORDER BY USER_ID")) {
            while (rs.next()) {
                out.add(map(rs));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list users", e);
        }
    }

    /**
     * Reads a user row into the correct subclass. The role-to-class decision is
     * delegated to {@link UserFactory}, so the DAO stores no construction rules.
     */
    private static User map(ResultSet rs) throws SQLException {
        return UserFactory.fromDbRow(
                rs.getString("ROLE"),
                rs.getString("USER_ID"),
                rs.getString("NAME"),
                rs.getString("PHONE"),
                nvl(rs.getString("STUDENT_ID")),
                nvl(rs.getString("MAJOR")),
                nvl(rs.getString("STAFF_ID")),
                nvl(rs.getString("DEPARTMENT")),
                rs.getInt("ADMIN_LEVEL"));
    }

    @Override
    public boolean delete(String userId) {
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM USERS WHERE USER_ID = ?")) {
            ps.setString(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete user " + userId, e);
        }
    }

    @Override
    public boolean isEmpty() {
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM USERS")) {
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count users", e);
        }
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
