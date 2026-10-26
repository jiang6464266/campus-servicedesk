package com.cjlu.campusdesk.persistence;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.WorkLog;
import com.cjlu.campusdesk.state.TicketStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for tickets and their attached work logs. This is the single class that
 * knows how a {@link Ticket} is stored in the TICKETS / WORKLOGS tables. The
 * service layer calls only this DAO; no JDBC leaks into business logic or GUI.
 */
public final class TicketDao implements Dao<Ticket, String> {

    private final DatabaseManager db;
    private final CategoryDao categoryDao;

    public TicketDao(DatabaseManager db, CategoryDao categoryDao) {
        this.db = db;
        this.categoryDao = categoryDao;
    }

    @Override
    public void save(Ticket t) {
        try (Connection c = db.getConnection()) {
            String catId = t.getCategory() == null ? null : t.getCategory().getCategoryId();
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE TICKETS SET TITLE=?, DESCRIPTION=?, CATEGORY_ID=?, PRIORITY=?, "
                            + "STATUS=?, BUILDING=?, ROOM=?, REPORTER_ID=?, ASSIGNEE_ID=?, "
                            + "CREATED_AT=?, IS_DUPLICATE=? WHERE TICKET_ID=?")) {
                ps.setString(1, t.getTitle());
                ps.setString(2, t.getDescription());
                ps.setString(3, catId);
                ps.setString(4, t.getPriority().name());
                ps.setString(5, t.getStatus().name());
                ps.setString(6, t.getBuilding());
                ps.setString(7, t.getRoom());
                ps.setString(8, t.getReporterId());
                ps.setString(9, t.getAssigneeId());
                ps.setTimestamp(10, Timestamp.valueOf(t.getCreatedAt()));
                ps.setBoolean(11, t.isDuplicate());
                ps.setString(12, t.getTicketId());
                if (ps.executeUpdate() > 0) {
                    saveWorkLogs(c, t);
                    return;
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO TICKETS (TICKET_ID, TITLE, DESCRIPTION, CATEGORY_ID, PRIORITY, "
                            + "STATUS, BUILDING, ROOM, REPORTER_ID, ASSIGNEE_ID, CREATED_AT, IS_DUPLICATE) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setString(1, t.getTicketId());
                ps.setString(2, t.getTitle());
                ps.setString(3, t.getDescription());
                ps.setString(4, catId);
                ps.setString(5, t.getPriority().name());
                ps.setString(6, t.getStatus().name());
                ps.setString(7, t.getBuilding());
                ps.setString(8, t.getRoom());
                ps.setString(9, t.getReporterId());
                ps.setString(10, t.getAssigneeId());
                ps.setTimestamp(11, Timestamp.valueOf(t.getCreatedAt()));
                ps.setBoolean(12, t.isDuplicate());
                ps.executeUpdate();
            }
            saveWorkLogs(c, t);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save ticket " + t.getTicketId(), e);
        }
    }

    /** Replaces the audit log of a ticket, so every state change is persisted. */
    private void saveWorkLogs(Connection c, Ticket t) throws SQLException {
        try (PreparedStatement del = c.prepareStatement("DELETE FROM WORKLOGS WHERE TICKET_ID = ?")) {
            del.setString(1, t.getTicketId());
            del.executeUpdate();
        }
        String sql = "INSERT INTO WORKLOGS (LOG_ID, TICKET_ID, CONTENT, ACTION, AUTHOR_ID, LOGGED_AT) "
                + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (WorkLog w : t.getWorkLogs()) {
                ps.setString(1, w.getLogId());
                ps.setString(2, t.getTicketId());
                ps.setString(3, w.getContent());
                ps.setString(4, w.getAction());
                ps.setString(5, w.getAuthorId());
                ps.setTimestamp(6, Timestamp.valueOf(w.getTimestamp()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public Ticket findById(String id) {
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM TICKETS WHERE TICKET_ID = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Ticket t = map(rs);
                loadWorkLogs(c, t);
                return t;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find ticket " + id, e);
        }
    }

    @Override
    public List<Ticket> findAll() {
        List<Ticket> out = new ArrayList<>();
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM TICKETS ORDER BY TICKET_ID")) {
            while (rs.next()) {
                out.add(map(rs));
            }
            for (Ticket t : out) {
                loadWorkLogs(c, t);
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list tickets", e);
        }
    }

    /** Distinct read operation: tickets filtered by lifecycle status. */
    public List<Ticket> findByStatus(TicketStatus status) {
        List<Ticket> out = new ArrayList<>();
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM TICKETS WHERE STATUS = ? ORDER BY TICKET_ID")) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(map(rs));
                }
            }
            for (Ticket t : out) {
                loadWorkLogs(c, t);
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find tickets by status", e);
        }
    }

    /** Distinct read operation: tickets raised by one reporter. */
    public List<Ticket> findByReporter(String reporterId) {
        List<Ticket> out = new ArrayList<>();
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM TICKETS WHERE REPORTER_ID = ? ORDER BY TICKET_ID")) {
            ps.setString(1, reporterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(map(rs));
                }
            }
            for (Ticket t : out) {
                loadWorkLogs(c, t);
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find tickets by reporter", e);
        }
    }

    private Ticket map(ResultSet rs) throws SQLException {
        Category cat = categoryDao.findById(rs.getString("CATEGORY_ID"));
        Ticket t = new Ticket(
                rs.getString("TICKET_ID"), rs.getString("TITLE"), rs.getString("DESCRIPTION"),
                cat, Priority.valueOf(rs.getString("PRIORITY")),
                rs.getString("BUILDING"), rs.getString("ROOM"), rs.getString("REPORTER_ID"),
                rs.getTimestamp("CREATED_AT").toLocalDateTime());
        t.setStatus(TicketStatus.valueOf(rs.getString("STATUS")));
        t.setAssigneeId(rs.getString("ASSIGNEE_ID"));
        t.setDuplicate(rs.getBoolean("IS_DUPLICATE"));
        return t;
    }

    private void loadWorkLogs(Connection c, Ticket t) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM WORKLOGS WHERE TICKET_ID = ? ORDER BY LOGGED_AT")) {
            ps.setString(1, t.getTicketId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    t.addWorkLog(new WorkLog(
                            rs.getString("LOG_ID"), rs.getString("CONTENT"),
                            rs.getTimestamp("LOGGED_AT").toLocalDateTime(),
                            rs.getString("ACTION"), rs.getString("AUTHOR_ID")));
                }
            }
        }
    }

    @Override
    public boolean delete(String id) {
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM WORKLOGS WHERE TICKET_ID = ?")) {
                ps.setString(1, id);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM TICKETS WHERE TICKET_ID = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete ticket " + id, e);
        }
    }

    @Override
    public boolean isEmpty() {
        try (Connection c = db.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM TICKETS")) {
            rs.next();
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count tickets", e);
        }
    }

    /** Distinct write operation: append a single audit entry (used by tests). */
    public void appendWorkLog(String ticketId, WorkLog w) {
        String sql = "INSERT INTO WORKLOGS (LOG_ID, TICKET_ID, CONTENT, ACTION, AUTHOR_ID, LOGGED_AT) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, w.getLogId());
            ps.setString(2, ticketId);
            ps.setString(3, w.getContent());
            ps.setString(4, w.getAction());
            ps.setString(5, w.getAuthorId());
            ps.setTimestamp(6, Timestamp.valueOf(w.getTimestamp()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to append work log for " + ticketId, e);
        }
    }
}
