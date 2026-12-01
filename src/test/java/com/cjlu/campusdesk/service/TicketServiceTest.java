package com.cjlu.campusdesk.service;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.state.TicketStatus;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/** Key business-logic tests: state machine, SLA, duplicate warning, audit. */
public class TicketServiceTest {

    private TestSupport.Fixture fx;
    private TicketService service;
    private Student student;
    private MaintenanceStaff staff;
    private Category network;

    @Before
    public void setUp() {
        fx = TestSupport.fresh();
        service = fx.service;
        student = (Student) service.getUserDao().findById("U-STU-1");
        staff = (MaintenanceStaff) service.getUserDao().findById("U-STF-1");
        network = service.findCategory("CAT-NET");
    }

    @Test
    public void createTicket_setsNewStatusAndPersistsIt() {
        Ticket t = service.createTicket(student, "Broken projector", "Room 305 projector dead",
                network, Priority.HIGH, "Lab Building", "305");
        assertNotNull(t.getTicketId());
        assertTrue(t.getTicketId().startsWith("T-"));
        assertEquals(TicketStatus.NEW, t.getStatus());
        assertEquals(1, service.queryByStudent(student).size());
        // Read it back from Derby through the DAO, not from the local object.
        assertEquals("Broken projector", service.findById(t.getTicketId()).getTitle());
    }

    @Test
    public void lifecycle_newToAssignedToInProgressToResolvedToClosed() {
        Ticket t = service.createTicket(student, "Network issue", "No wifi",
                network, Priority.HIGH, "Lab Building", "305");
        service.claimTicket(staff, t);
        assertEquals(TicketStatus.ASSIGNED, t.getStatus());
        assertEquals(staff.getUserId(), t.getAssigneeId());
        service.startProgress(staff, t);
        assertEquals(TicketStatus.IN_PROGRESS, t.getStatus());
        service.resolveTicket(staff, t);
        assertEquals(TicketStatus.RESOLVED, t.getStatus());
        User admin = service.getUserDao().findById("U-ADM-1");
        service.closeTicket(admin, t);
        assertEquals(TicketStatus.CLOSED, t.getStatus());
    }

    @Test(expected = IllegalStateException.class)
    public void startProgress_rejectsTicketStillNew() {
        Ticket t = service.createTicket(student, "Invalid transition", "Must be ASSIGNED first",
                network, Priority.HIGH, "Lab Building", "305");
        service.startProgress(staff, t); // NEW -> IN_PROGRESS is illegal
    }

    @Test
    public void duplicateWarning_flagsOpenTicketWithSameCategoryBuildingRoom() {
        Ticket first = service.createTicket(student, "Leak", "Water leak",
                network, Priority.HIGH, "Dorm A", "101");
        assertFalse(first.isDuplicate());
        Ticket second = service.createTicket(student, "Leak again", "Same location",
                network, Priority.HIGH, "Dorm A", "101");
        assertTrue("second ticket should be flagged as a possible duplicate", second.isDuplicate());
        // Boundary: a different room must not be flagged.
        Ticket third = service.createTicket(student, "Leak elsewhere", "Different room",
                network, Priority.HIGH, "Dorm A", "102");
        assertFalse(third.isDuplicate());
    }

    @Test
    public void workLog_isPersistedForEveryStateChange() {
        Ticket t = service.createTicket(student, "Audit test", "Check audit log",
                network, Priority.HIGH, "Lab Building", "305");
        service.claimTicket(staff, t);
        service.startProgress(staff, t);
        service.resolveTicket(staff, t);
        Ticket reloaded = service.findById(t.getTicketId());
        assertEquals("expected 3 audit entries after claim/start/resolve",
                3, reloaded.getWorkLogs().size());
        assertTrue(reloaded.getWorkLogs().stream()
                .anyMatch(w -> "CLAIM".equals(w.getAction())));
    }

    @Test
    public void reopen_thenReassign_allowedForResolvedTicket() {
        Ticket t = service.createTicket(student, "Reopen test", "Not fixed yet",
                network, Priority.HIGH, "Lab Building", "305");
        service.claimTicket(staff, t);
        service.startProgress(staff, t);
        service.resolveTicket(staff, t);
        service.reopenTicket(student, t);
        assertEquals(TicketStatus.REOPENED, t.getStatus());
        service.assignTicket(service.getUserDao().findById("U-ADM-1"), t, staff);
        assertEquals(TicketStatus.ASSIGNED, t.getStatus());
    }

    @Test
    public void suggestPriority_isCategoryDriven() {
        assertEquals(Priority.HIGH, service.suggestPriority(service.findCategory("CAT-NET")));
        assertEquals(Priority.LOW, service.suggestPriority(service.findCategory("CAT-OTHER")));
    }

    @Test
    public void isResolveBreached_trueForOldTicket() {
        // Build a ticket whose creation time is far in the past via seed timestamp.
        Ticket old = new Ticket("T-OLD", "Old ticket", "Backdated", network, Priority.HIGH,
                "Lab", "1", student.getUserId(), java.time.LocalDateTime.now().minusHours(100));
        service.getTicketDao().save(old);
        assertTrue(service.isResolveBreached(old));
    }

    @Test
    public void findByStatus_returnsOnlyMatchingTickets() {
        Ticket t1 = service.createTicket(student, "One", "a", network, Priority.HIGH, "L", "1");
        Ticket t2 = service.createTicket(student, "Two", "b", network, Priority.HIGH, "L", "2");
        service.claimTicket(staff, t2);
        List<Ticket> news = service.findByStatus(TicketStatus.NEW);
        assertEquals(1, news.size());
        assertEquals(t1.getTicketId(), news.get(0).getTicketId());
        assertEquals(1, service.findByStatus(TicketStatus.ASSIGNED).size());
    }

    @Test
    public void addRepairNote_appendsNoteToAuditTrail() {
        Ticket t = service.createTicket(student, "Printer jam", "Paper stuck",
                network, Priority.HIGH, "Library", "204");
        service.claimTicket(staff, t);
        service.startProgress(staff, t);
        service.addRepairNote(staff, t, "Cleared paper path, replaced the pickup roller.");
        // The note is an audit entry, not a transition: status must not move.
        assertEquals(TicketStatus.IN_PROGRESS, t.getStatus());
        Ticket reloaded = service.findById(t.getTicketId());
        assertEquals("claim + start + note = 3 entries", 3, reloaded.getWorkLogs().size());
        assertTrue("the note must survive a round trip to Derby",
                reloaded.getWorkLogs().stream()
                        .anyMatch(w -> "NOTE".equals(w.getAction())
                                && w.getContent().contains("pickup roller")));
    }

    @Test(expected = IllegalStateException.class)
    public void addRepairNote_rejectedForOtherTechnician() {
        Ticket t = service.createTicket(student, "Printer jam", "Paper stuck",
                network, Priority.HIGH, "Library", "204");
        service.claimTicket(staff, t);
        MaintenanceStaff other = new MaintenanceStaff("U-STF-9", "Other Tech", "555",
                "S9", "Repairs");
        service.addRepairNote(other, t, "I did this job instead."); // not the assignee
    }

    @Test(expected = IllegalStateException.class)
    public void addRepairNote_rejectedOnceResolved() {
        Ticket t = service.createTicket(student, "Printer jam", "Paper stuck",
                network, Priority.HIGH, "Library", "204");
        service.claimTicket(staff, t);
        service.startProgress(staff, t);
        service.resolveTicket(staff, t);
        service.addRepairNote(staff, t, "Too late to note anything."); // work already finished
    }
}
