package com.cjlu.campusdesk;

import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.persistence.CategoryDao;
import com.cjlu.campusdesk.persistence.DatabaseManager;
import com.cjlu.campusdesk.persistence.TicketDao;
import com.cjlu.campusdesk.persistence.UserDao;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;
import com.cjlu.campusdesk.util.SeedData;
import org.junit.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Exhaustive edge-case suite added during the "fail-safe" audit.
 * Covers illegal state transitions, null/empty inputs, persistence reloads,
 * partial-schema recovery, ID generation and data-integrity boundaries.
 */
public class EdgeCaseTest {

    // ---------- state machine: every illegal transition must be rejected ----------

    @Test
    public void stateMachine_rejectsEveryIllegalTransition() {
        assertFalse(TicketStatus.NEW.canTransitionTo(TicketStatus.NEW));
        assertFalse(TicketStatus.NEW.canTransitionTo(TicketStatus.IN_PROGRESS));
        assertFalse(TicketStatus.NEW.canTransitionTo(TicketStatus.RESOLVED));
        assertFalse(TicketStatus.NEW.canTransitionTo(TicketStatus.CLOSED));
        assertTrue(TicketStatus.NEW.canTransitionTo(TicketStatus.ASSIGNED));

        assertFalse(TicketStatus.ASSIGNED.canTransitionTo(TicketStatus.ASSIGNED));
        assertFalse(TicketStatus.ASSIGNED.canTransitionTo(TicketStatus.RESOLVED));
        assertFalse(TicketStatus.ASSIGNED.canTransitionTo(TicketStatus.CLOSED));
        assertTrue(TicketStatus.ASSIGNED.canTransitionTo(TicketStatus.IN_PROGRESS));

        assertFalse(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.NEW));
        assertFalse(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.CLOSED));
        assertTrue(TicketStatus.IN_PROGRESS.canTransitionTo(TicketStatus.RESOLVED));

        assertFalse(TicketStatus.RESOLVED.canTransitionTo(TicketStatus.NEW));
        assertFalse(TicketStatus.RESOLVED.canTransitionTo(TicketStatus.IN_PROGRESS));
        assertTrue(TicketStatus.RESOLVED.canTransitionTo(TicketStatus.CLOSED));
        assertTrue(TicketStatus.RESOLVED.canTransitionTo(TicketStatus.REOPENED));

        assertFalse(TicketStatus.CLOSED.canTransitionTo(TicketStatus.NEW));
        assertFalse(TicketStatus.CLOSED.canTransitionTo(TicketStatus.ASSIGNED));
        assertTrue(TicketStatus.CLOSED.canTransitionTo(TicketStatus.REOPENED));

        assertFalse(TicketStatus.REOPENED.canTransitionTo(TicketStatus.RESOLVED));
        assertFalse(TicketStatus.REOPENED.canTransitionTo(TicketStatus.CLOSED));
        assertTrue(TicketStatus.REOPENED.canTransitionTo(TicketStatus.ASSIGNED));
    }

    @Test(expected = IllegalStateException.class)
    public void resolve_rejectsAssignedTicket() {
        Ticket t = new Ticket("T-X", "x", "x", null, Priority.LOW, "L", "1", "U1");
        t.assignTo("U2");
        t.resolve(); // ASSIGNED -> RESOLVED is illegal
    }

    @Test(expected = IllegalStateException.class)
    public void close_rejectsInProgressTicket() {
        Ticket t = new Ticket("T-X", "x", "x", null, Priority.LOW, "L", "1", "U1");
        t.assignTo("U2");
        t.startProgress();
        t.close(); // IN_PROGRESS -> CLOSED is illegal
    }

    @Test(expected = IllegalStateException.class)
    public void assign_rejectsClosedTicket() {
        Ticket t = new Ticket("T-X", "x", "x", null, Priority.LOW, "L", "1", "U1");
        t.setStatus(TicketStatus.CLOSED);
        t.assignTo("U2");
    }

    @Test(expected = IllegalStateException.class)
    public void reopen_rejectsNewTicket() {
        Ticket t = new Ticket("T-X", "x", "x", null, Priority.LOW, "L", "1", "U1");
        t.reopen(); // NEW cannot be reopened
    }

    // ---------- service-level business rules ----------

    @Test(expected = IllegalStateException.class)
    public void reassign_rejectsNewTicket() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        MaintenanceStaff bob = (MaintenanceStaff) svc.getUserDao().findById("U-STF-1");
        User carol = svc.getUserDao().findById("U-ADM-1");
        Ticket t = svc.createTicket(alice, "r", "d", svc.findCategory("CAT-NET"),
                Priority.HIGH, "L", "1");
        svc.reassignTicket(carol, t, bob); // NEW is not reassignable
    }

    @Test(expected = IllegalStateException.class)
    public void addExtraInfo_rejectsNonReporter() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Student other = new Student("U-STU-2", "Other", "9", "20240002", "Math");
        Ticket t = svc.createTicket(alice, "x", "d", svc.findCategory("CAT-NET"),
                Priority.HIGH, "L", "1");
        svc.addExtraInfo(other, t, "sneaky note");
    }

    @Test(expected = IllegalStateException.class)
    public void addExtraInfo_rejectsClosedTicket() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        MaintenanceStaff bob = (MaintenanceStaff) svc.getUserDao().findById("U-STF-1");
        User carol = svc.getUserDao().findById("U-ADM-1");
        Ticket t = svc.createTicket(alice, "x", "d", svc.findCategory("CAT-NET"),
                Priority.HIGH, "L", "1");
        svc.claimTicket(bob, t);
        svc.startProgress(bob, t);
        svc.resolveTicket(bob, t);
        svc.closeTicket(carol, t);
        svc.addExtraInfo(alice, t, "too late");
    }

    @Test
    public void duplicate_closedTicketIsNotConsideredDuplicate() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        MaintenanceStaff bob = (MaintenanceStaff) svc.getUserDao().findById("U-STF-1");
        User carol = svc.getUserDao().findById("U-ADM-1");
        Category cat = svc.findCategory("CAT-NET");
        Ticket t = svc.createTicket(alice, "first", "d", cat, Priority.HIGH, "L", "1");
        svc.claimTicket(bob, t);
        svc.startProgress(bob, t);
        svc.resolveTicket(bob, t);
        svc.closeTicket(carol, t); // now CLOSED -> not open
        assertFalse("closed ticket must not trigger BR-7",
                svc.wouldDuplicate(cat, "L", "1"));
    }

    @Test
    public void duplicate_differentCategoryOrBuildingIsNotDuplicate() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Category net = svc.findCategory("CAT-NET");
        Category dorm = svc.findCategory("CAT-DORM");
        svc.createTicket(alice, "first", "d", net, Priority.HIGH, "Lab", "1");
        assertFalse(svc.wouldDuplicate(dorm, "Lab", "1")); // different category
        assertFalse(svc.wouldDuplicate(net, "Dorm", "1")); // different building
        assertFalse(svc.wouldDuplicate(net, "Lab", "2"));  // different room
        assertTrue(svc.wouldDuplicate(net, "Lab", "1"));   // exact match
    }

    @Test
    public void nullCategory_createTicketStillPersistsAndSlaIsNull() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Ticket t = svc.createTicket(alice, "no category", "d", null, Priority.LOW, "L", "1");
        Ticket reloaded = svc.findById(t.getTicketId());
        assertNotNull(reloaded);
        assertNull(reloaded.getCategory());
        assertNull(svc.applySla(reloaded));
        assertFalse(svc.isResolveBreached(reloaded));
    }

    @Test
    public void sla_freshTicketIsNotBreached() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Ticket t = svc.createTicket(alice, "fresh", "d", svc.findCategory("CAT-NET"),
                Priority.HIGH, "L", "1");
        assertFalse("a just-created NET ticket (8h SLA) must not be breached",
                svc.isResolveBreached(t));
    }

    // ---------- ID generation ----------

    @Test
    public void ids_generatedSequentiallyWithoutCollision() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Category cat = svc.findCategory("CAT-NET");
        Ticket a = svc.createTicket(alice, "a", "d", cat, Priority.HIGH, "L", "1");
        Ticket b = svc.createTicket(alice, "b", "d", cat, Priority.HIGH, "L", "2");
        assertNotEquals(a.getTicketId(), b.getTicketId());
        assertTrue(a.getTicketId().startsWith("T-"));
        assertTrue(b.getTicketId().startsWith("T-"));
        assertEquals(2, svc.findAllTickets().size());
    }

    @Test
    public void nextCategoryId_incrementsFromExistingCustomCategories() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Category c = new Category("CAT-U-5", "Custom", "d");
        c.addPolicy(new SlaPolicy("S", Duration.ofHours(1), Duration.ofHours(2)));
        svc.addCategory(c);
        assertEquals("CAT-U-6", svc.nextCategoryId());
    }

    // ---------- persistence: reload from a separate DAO instance ----------

    @Test
    public void persistence_fullLifecycleSurvivesDaoReload() {
        TestSupport.Fixture fx = TestSupport.fresh();
        DatabaseManager db = fx.db;
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        MaintenanceStaff bob = (MaintenanceStaff) svc.getUserDao().findById("U-STF-1");
        User carol = svc.getUserDao().findById("U-ADM-1");
        Ticket t = svc.createTicket(alice, "persist me", "d", svc.findCategory("CAT-DORM"),
                Priority.MEDIUM, "Hall", "7");
        svc.claimTicket(bob, t);
        svc.startProgress(bob, t);
        svc.resolveTicket(bob, t);
        svc.closeTicket(carol, t);

        // brand-new DAO stack over the same database
        CategoryDao catDao = new CategoryDao(db);
        TicketDao ticketDao = new TicketDao(db, catDao);
        Ticket reloaded = ticketDao.findById(t.getTicketId());
        assertNotNull(reloaded);
        assertEquals(TicketStatus.CLOSED, reloaded.getStatus());
        assertEquals("U-STF-1", reloaded.getAssigneeId());
        assertEquals(4, reloaded.getWorkLogs().size()); // CLAIM/START/RESOLVE/CLOSE
        assertEquals("CAT-DORM", reloaded.getCategory().getCategoryId());
    }

    @Test
    public void persistence_deleteCategoryLeavesTicketButKeepsAppStable() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        svc.createTicket(alice, "orphan", "d", svc.findCategory("CAT-OTHER"),
                Priority.LOW, "L", "1");
        assertTrue(svc.deleteCategory("CAT-OTHER"));
        // reading all tickets must not throw even though the category is gone
        List<Ticket> all = svc.findAllTickets();
        assertFalse(all.isEmpty());
        assertNull(all.get(0).getCategory());
        assertNull(svc.applySla(all.get(0)));
    }

    // ---------- partial-schema recovery (robustness of Singleton init) ----------

    @Test
    public void initialiseSchema_recoversFromPartiallyCreatedSchema() throws Exception {
        String url = "jdbc:derby:memory:p2partial;create=true";
        DatabaseManager.configure(url, "app", "app");
        DatabaseManager db = DatabaseManager.getInstance();
        // Simulate a crashed first run: CATEGORIES exists but the other tables do not.
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE CATEGORIES (CATEGORY_ID VARCHAR(32) PRIMARY KEY, "
                    + "NAME VARCHAR(80) NOT NULL, DESCRIPTION VARCHAR(200), "
                    + "RESPONSE_HOURS INTEGER NOT NULL, RESOLVE_HOURS INTEGER NOT NULL)");
        }
        db.initialiseSchema(); // should create the missing tables, not bail out

        String[] required = {"USERS", "TICKETS", "WORKLOGS"};
        for (String table : required) {
            try (Connection c = db.getConnection(); Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery(
                         "SELECT COUNT(*) FROM SYS.SYSTABLES WHERE TABLENAME = '" + table + "'")) {
                assertTrue("missing table after partial-schema recovery: " + table,
                        rs.next() && rs.getInt(1) > 0);
            }
        }
    }

    @Test
    public void initialiseSchema_isIdempotentAcrossRepeatedCalls() throws Exception {
        TestSupport.Fixture fx = TestSupport.fresh();
        fx.db.initialiseSchema();
        fx.db.initialiseSchema();
        assertEquals(4, fx.service.getCategories().size());
        assertEquals(3, fx.service.getUsers().size());
    }

    // ---------- long / unicode text ----------

    @Test
    public void longTitleIsTruncatedSafelyOrPersisted() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        String longTitle = "X".repeat(500); // exceeds VARCHAR(200)
        try {
            svc.createTicket(alice, longTitle, "d", svc.findCategory("CAT-NET"),
                    Priority.HIGH, "L", "1");
            // if it persisted, reading back must succeed
            assertFalse(svc.findAllTickets().isEmpty());
        } catch (RuntimeException expected) {
            // a guarded error is acceptable; an uncaught crash would fail the test
            assertNotNull(expected.getMessage());
        }
    }

    @Test
    public void unicodeContentRoundTrips() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService svc = fx.service;
        Student alice = (Student) svc.getUserDao().findById("U-STU-1");
        Ticket t = svc.createTicket(alice, "宿舍漏水 😀", "中文描述 é ü",
                svc.findCategory("CAT-DORM"), Priority.MEDIUM, "宿舍A", "301");
        Ticket reloaded = svc.findById(t.getTicketId());
        assertEquals("宿舍漏水 😀", reloaded.getTitle());
        assertEquals("中文描述 é ü", reloaded.getDescription());
    }
}
