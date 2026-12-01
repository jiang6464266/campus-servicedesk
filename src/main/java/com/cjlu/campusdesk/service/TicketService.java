package com.cjlu.campusdesk.service;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.model.WorkLog;
import com.cjlu.campusdesk.observer.TicketChangeListener;
import com.cjlu.campusdesk.persistence.CategoryDao;
import com.cjlu.campusdesk.persistence.TicketDao;
import com.cjlu.campusdesk.persistence.UserDao;
import com.cjlu.campusdesk.state.TicketStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Business-logic layer (the Controller in the MVC-style architecture).
 *
 * <p>It sits between the Swing views and the DAO layer: the GUI calls these
 * methods and never touches JDBC; the DAOs handle persistence only. Business
 * rules (BR-2 assignment, BR-4 close, BR-6 audit, BR-7 duplicate warning) are
 * enforced here, and the state machine itself lives in {@link Ticket}.
 *
 * <p>Observer pattern: GUI panels register as {@link TicketChangeListener}s and
 * are notified after every mutating operation so all views stay in sync.
 */
public class TicketService {

    private final TicketDao ticketDao;
    private final CategoryDao categoryDao;
    private final UserDao userDao;
    private final List<TicketChangeListener> listeners = new ArrayList<>();
    private int seq = 9000;

    public TicketService(TicketDao ticketDao, CategoryDao categoryDao, UserDao userDao) {
        this.ticketDao = ticketDao;
        this.categoryDao = categoryDao;
        this.userDao = userDao;
    }

    public TicketDao getTicketDao() {
        return ticketDao;
    }

    public CategoryDao getCategoryDao() {
        return categoryDao;
    }

    public UserDao getUserDao() {
        return userDao;
    }

    // --- Observer support ---

    public void addListener(TicketChangeListener l) {
        if (l != null && !listeners.contains(l)) {
            listeners.add(l);
        }
    }

    /** Panels unregister when their window closes, so repeated logins do not leak listeners. */
    public void removeListener(TicketChangeListener l) {
        listeners.remove(l);
    }

    private void fireChanged() {
        for (TicketChangeListener l : new ArrayList<>(listeners)) {
            l.ticketsChanged();
        }
    }

    // --- Categories (FR-9) ---

    public List<Category> getCategories() {
        return categoryDao.findAll();
    }

    public Category findCategory(String id) {
        return categoryDao.findById(id);
    }

    public Priority suggestPriority(Category category) {
        if (category == null) {
            return Priority.MEDIUM;
        }
        return switch (category.getCategoryId()) {
            case "CAT-NET" -> Priority.HIGH;
            case "CAT-DORM", "CAT-LIB" -> Priority.MEDIUM;
            case "CAT-OTHER" -> Priority.LOW;
            default -> Priority.MEDIUM;
        };
    }

    public void addCategory(Category category) {
        categoryDao.save(category);
        fireChanged();
    }

    public void updateCategory(Category updated) {
        categoryDao.save(updated);
        fireChanged();
    }

    public boolean deleteCategory(String categoryId) {
        boolean removed = categoryDao.delete(categoryId);
        if (removed) {
            fireChanged();
        }
        return removed;
    }

    public String nextCategoryId() {
        int max = 0;
        for (Category c : getCategories()) {
            String id = c.getCategoryId();
            if (id.startsWith("CAT-U-")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(6)));
                } catch (NumberFormatException ignore) {
                    // non-numeric suffix, ignore
                }
            }
        }
        return "CAT-U-" + (max + 1);
    }

    public boolean isCategoryInUse(String categoryId) {
        for (Ticket t : ticketDao.findAll()) {
            if (t.getCategory() != null
                    && categoryId.equals(t.getCategory().getCategoryId())) {
                return true;
            }
        }
        return false;
    }

    // --- User management (FR-9 / admin) ---

    public List<User> getUsers() {
        return userDao.findAll();
    }

    public String nextUserId(String role) {
        String prefix = switch (role) {
            case "Student" -> "U-STU-";
            case "MaintenanceStaff" -> "U-STF-";
            case "Administrator" -> "U-ADM-";
            default -> "U-";
        };
        int max = 0;
        for (User u : getUsers()) {
            String id = u.getUserId();
            if (id.startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException ignore) {
                    // ignore
                }
            }
        }
        return prefix + (max + 1);
    }

    public void saveUser(User u) {
        userDao.save(u);
        fireChanged();
    }

    public boolean deleteUser(String userId) {
        boolean removed = userDao.delete(userId);
        if (removed) {
            fireChanged();
        }
        return removed;
    }

    // --- Creation ---

    public Ticket createTicket(Student reporter, String title, String description,
                               Category category, Priority priority, String building, String room) {
        Ticket t = new Ticket(nextId(), title, description, category, priority,
                building, room, reporter.getUserId());
        t.setDuplicate(wouldDuplicate(category, building, room));
        ticketDao.save(t);
        fireChanged();
        return t;
    }

    /** BR-7: warns when an open ticket shares category + building + room. */
    public boolean wouldDuplicate(Category category, String building, String room) {
        if (category == null) {
            return false;
        }
        for (Ticket t : ticketDao.findAll()) {
            if (t.isOpen() && t.getCategory() != null
                    && category.getCategoryId().equals(t.getCategory().getCategoryId())
                    && Objects.equals(t.getBuilding(), building)
                    && Objects.equals(t.getRoom(), room)) {
                return true;
            }
        }
        return false;
    }

    // --- Lifecycle (state machine enforced inside Ticket) ---

    public void claimTicket(MaintenanceStaff staff, Ticket ticket) {
        ticket.assignTo(staff.getUserId());
        addLog(ticket, "CLAIM", staff.getUserId(), "Claimed by " + staff.getName());
        persist(ticket);
        fireChanged();
    }

    public void assignTicket(User admin, Ticket ticket, MaintenanceStaff staff) {
        ticket.assignTo(staff.getUserId());
        addLog(ticket, "ASSIGN", admin.getUserId(), "Assigned to " + staff.getName());
        persist(ticket);
        fireChanged();
    }

    public void startProgress(User user, Ticket ticket) {
        ticket.startProgress();
        addLog(ticket, "START", user.getUserId(), "Work started");
        persist(ticket);
        fireChanged();
    }

    public void resolveTicket(MaintenanceStaff staff, Ticket ticket) {
        ticket.resolve();
        addLog(ticket, "RESOLVE", staff.getUserId(), "Resolved by " + staff.getName());
        persist(ticket);
        fireChanged();
    }

    public void closeTicket(User admin, Ticket ticket) {
        ticket.close();
        addLog(ticket, "CLOSE", admin.getUserId(), "Closed by " + admin.getName());
        persist(ticket);
        fireChanged();
    }

    public void reopenTicket(User user, Ticket ticket) {
        ticket.reopen();
        addLog(ticket, "REOPEN", user.getUserId(), "Reopened by " + user.getName());
        persist(ticket);
        fireChanged();
    }

    public void reassignTicket(User admin, Ticket ticket, MaintenanceStaff staff) {
        TicketStatus st = ticket.getStatus();
        if (st != TicketStatus.ASSIGNED && st != TicketStatus.IN_PROGRESS) {
            throw new IllegalStateException("Can only reassign an ASSIGNED or IN_PROGRESS ticket, current=" + st);
        }
        ticket.setAssigneeId(staff.getUserId());
        addLog(ticket, "REASSIGN", admin.getUserId(), "Reassigned to " + staff.getName());
        persist(ticket);
        fireChanged();
    }

    public void addExtraInfo(Student reporter, Ticket ticket, String info) {
        if (!ticket.getReporterId().equals(reporter.getUserId())) {
            throw new IllegalStateException("Only the reporter can add extra information to a ticket.");
        }
        if (!ticket.isOpen()) {
            throw new IllegalStateException("Cannot add information to a closed ticket.");
        }
        ticket.setDescription(ticket.getDescription() + System.lineSeparator() + "[extra info] " + info);
        addLog(ticket, "NOTE", reporter.getUserId(), "Extra information added: " + info);
        persist(ticket);
        fireChanged();
    }

    /**
     * FR-11: the technician doing the repair records what was actually done.
     *
     * <p>This is an audit entry, not a transition, so the state machine is untouched:
     * the note only becomes legal once the ticket is somebody's work, which is why
     * NEW (nobody owns it yet) and RESOLVED / CLOSED (work already finished) are
     * rejected. Only the assignee may write it, matching BR-2.
     */
    public void addRepairNote(MaintenanceStaff staff, Ticket ticket, String note) {
        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException("A repair note cannot be empty.");
        }
        if (!staff.getUserId().equals(ticket.getAssigneeId())) {
            throw new IllegalStateException(
                    "Only the assigned technician can add a repair note to " + ticket.getTicketId() + ".");
        }
        TicketStatus st = ticket.getStatus();
        if (st != TicketStatus.ASSIGNED && st != TicketStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "A repair note can only be added while the ticket is ASSIGNED or IN_PROGRESS, current=" + st);
        }
        addLog(ticket, "NOTE", staff.getUserId(), note.trim());
        persist(ticket);
        fireChanged();
    }

    // --- Queries ---

    public List<Ticket> queryByStudent(Student student) {
        return ticketDao.findByReporter(student.getUserId());
    }

    public List<Ticket> findByStatus(TicketStatus status) {
        return ticketDao.findByStatus(status);
    }

    public Ticket findById(String id) {
        return ticketDao.findById(id);
    }

    public List<Ticket> findAllTickets() {
        return ticketDao.findAll();
    }

    // --- SLA (FR-12) ---

    public SlaPolicy applySla(Ticket ticket) {
        if (ticket.getCategory() == null) {
            return null;
        }
        Category current = findCategory(ticket.getCategory().getCategoryId());
        Category category = current != null ? current : ticket.getCategory();
        List<SlaPolicy> policies = category.getPolicies();
        return policies.isEmpty() ? null : policies.get(0);
    }

    public boolean isResolveBreached(Ticket ticket) {
        SlaPolicy policy = applySla(ticket);
        return policy != null && policy.isResolveBreached(ticket.getCreatedAt());
    }

    // --- helpers ---

    private void persist(Ticket t) {
        ticketDao.save(t);
    }

    private void addLog(Ticket ticket, String action, String authorId, String content) {
        ticket.addWorkLog(new WorkLog("WL-" + System.nanoTime(), content,
                LocalDateTime.now(), action, authorId));
    }

    private String nextId() {
        int max = 0;
        for (Ticket t : ticketDao.findAll()) {
            String id = t.getTicketId();
            if (id.startsWith("T-")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(2)));
                } catch (NumberFormatException ignore) {
                    // ignore
                }
            }
        }
        seq = Math.max(seq, max);
        return "T-" + (++seq);
    }
}
