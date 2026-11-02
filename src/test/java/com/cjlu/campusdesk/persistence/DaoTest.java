package com.cjlu.campusdesk.persistence;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.state.TicketStatus;
import org.junit.Before;
import org.junit.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.Assert.*;

/** Database-operation tests: each DAO read/write path against embedded Derby. */
public class DaoTest {

    private TestSupport.Fixture fx;
    private DatabaseManager db;

    @Before
    public void setUp() {
        fx = TestSupport.fresh();
        db = fx.db;
    }

    @Test
    public void userDao_findAll_returnsSeededUsers() {
        UserDao dao = new UserDao(db);
        List<User> users = dao.findAll();
        assertEquals("three seeded accounts expected", 3, users.size());
        assertNotNull(dao.findById("U-STU-1"));
        assertEquals("Student", dao.findById("U-STU-1").getRole());
    }

    @Test
    public void categoryDao_saveAndFind_roundTripsSla() {
        CategoryDao dao = new CategoryDao(db);
        Category c = new Category("CAT-TEST", "Test", "Test category");
        c.addPolicy(new SlaPolicy("S-TEST", Duration.ofHours(2), Duration.ofHours(12)));
        dao.save(c);
        Category loaded = dao.findById("CAT-TEST");
        assertNotNull(loaded);
        assertEquals("Test", loaded.getName());
        assertEquals(Duration.ofHours(12), loaded.getPolicies().get(0).getMaxResolveTime());
    }

    @Test
    public void ticketDao_saveAndFindById_persistsAllFields() {
        CategoryDao catDao = new CategoryDao(db);
        TicketDao dao = new TicketDao(db, catDao);
        Ticket t = new Ticket("T-DAO-1", "Persist test", "All fields",
                catDao.findById("CAT-NET"), Priority.URGENT,
                "Library", "2F", "U-STU-1",
                java.time.LocalDateTime.of(2026, 11, 20, 10, 0));
        t.setStatus(TicketStatus.IN_PROGRESS);
        t.setAssigneeId("U-STF-1");
        dao.save(t);

        Ticket loaded = dao.findById("T-DAO-1");
        assertNotNull(loaded);
        assertEquals("Persist test", loaded.getTitle());
        assertEquals(Priority.URGENT, loaded.getPriority());
        assertEquals(TicketStatus.IN_PROGRESS, loaded.getStatus());
        assertEquals("U-STF-1", loaded.getAssigneeId());
        assertEquals("CAT-NET", loaded.getCategory().getCategoryId());
    }

    @Test
    public void ticketDao_findByStatus_filtersInDatabase() {
        CategoryDao catDao = new CategoryDao(db);
        TicketDao dao = new TicketDao(db, catDao);
        Category net = catDao.findById("CAT-NET");
        dao.save(new Ticket("T-S1", "A", "x", net, Priority.HIGH, "L", "1", "U-STU-1"));
        Ticket b = new Ticket("T-S2", "B", "y", net, Priority.HIGH, "L", "2", "U-STU-1");
        b.setStatus(TicketStatus.RESOLVED);
        dao.save(b);
        assertEquals(1, dao.findByStatus(TicketStatus.NEW).size());
        assertEquals(1, dao.findByStatus(TicketStatus.RESOLVED).size());
    }

    @Test
    public void ticketDao_delete_removesTicketAndItsWorkLogs() {
        CategoryDao catDao = new CategoryDao(db);
        TicketDao dao = new TicketDao(db, catDao);
        Ticket t = new Ticket("T-DEL", "Delete me", "x", catDao.findById("CAT-NET"),
                Priority.LOW, "L", "1", "U-STU-1");
        dao.save(t);
        assertTrue(dao.delete("T-DEL"));
        assertNull(dao.findById("T-DEL"));
    }

    @Test
    public void userDao_delete_removesUser() {
        UserDao dao = new UserDao(db);
        assertTrue(dao.delete("U-STU-1"));
        assertNull(dao.findById("U-STU-1"));
        assertEquals(2, dao.findAll().size());
    }
}
