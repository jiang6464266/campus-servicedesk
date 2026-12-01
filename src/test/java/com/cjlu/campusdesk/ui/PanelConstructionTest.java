package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.service.TicketService;
import org.junit.Before;
import org.junit.Test;

import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Regression tests for two real GUI defects.
 *
 * <p>1) BasePanel used to call buildActions() from its own constructor, before
 * Java had initialised subclass fields, so constructing a StudentPanel or
 * StaffPanel threw NullPointerException.
 *
 * <p>2) Every action button used to stay enabled all the time; the state
 * machine only complained after the click. The buttons must now follow the
 * selected ticket's status (e.g. Close is unreachable until RESOLVED).
 */
public class PanelConstructionTest {

    private TicketService service;
    private Student alice;
    private MaintenanceStaff bob;
    private Administrator carol;

    @Before
    public void setUp() {
        service = TestSupport.fresh().service;
        alice = new Student("U-STU-1", "Alice", "1", "20240001", "CS");
        bob = new MaintenanceStaff("U-STF-1", "Bob", "2", "STF-1", "Facilities");
        carol = new Administrator("U-ADM-1", "Carol", "3", 1);
    }

    @Test
    public void studentPanel_constructsWithoutNpe() {
        newTicket();
        StudentPanel panel = new StudentPanel(service, alice);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);

        // Nothing selected yet: ticket actions are switched off.
        assertFalse(button(panel, "Add extra info").isEnabled());
        assertFalse(button(panel, "Reopen").isEnabled());

        panel.table.setRowSelectionInterval(0, 0);
        // The seeded ticket is NEW, so it can still be commented on but not reopened.
        assertTrue(button(panel, "Add extra info").isEnabled());
        assertFalse(button(panel, "Reopen").isEnabled());
        assertTrue(button(panel, "Work log").isEnabled());

        panel.detach();
    }

    @Test
    public void staffPanel_constructsWithoutNpe() {
        newTicket();
        StaffPanel panel = new StaffPanel(service, bob);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);

        assertFalse(button(panel, "Claim").isEnabled());
        assertFalse(button(panel, "Start work").isEnabled());
        assertFalse(button(panel, "Resolve").isEnabled());

        panel.table.setRowSelectionInterval(0, 0);   // open queue holds the NEW ticket
        assertTrue(button(panel, "Claim").isEnabled());
        assertFalse(button(panel, "Start work").isEnabled());

        panel.detach();
    }

    @Test
    public void adminPanel_constructsWithoutNpe() {
        newTicket();
        AdminPanel panel = new AdminPanel(service, carol);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);

        assertFalse(button(panel, "Assign to staff").isEnabled());
        assertFalse(button(panel, "Close").isEnabled());

        panel.table.setRowSelectionInterval(0, 0);
        assertTrue(button(panel, "Assign to staff").isEnabled());
        assertFalse(button(panel, "Close").isEnabled());
        assertFalse(button(panel, "Reassign").isEnabled());

        // Drive the ticket to RESOLVED outside the GUI, then refresh: the same
        // row stays selected and Close becomes reachable.
        Ticket t = service.findById(panel.table.getModel().getValueAt(0, 0).toString());
        service.claimTicket(bob, t);
        service.startProgress(bob, t);
        service.resolveTicket(bob, t);
        panel.refresh();
        assertEquals(0, panel.table.getSelectedRow());
        assertTrue(button(panel, "Close").isEnabled());
        assertFalse(button(panel, "Assign to staff").isEnabled());

        panel.detach();
    }

    // --- helpers ---

    private Ticket newTicket() {
        Category dorm = service.findCategory("CAT-DORM");
        return service.createTicket(alice, "Wifi down in Lab 3", "No signal",
                dorm, Priority.HIGH, "Lab Building", "Room 305");
    }

    /** Finds a button by its label anywhere inside the panel. */
    private static JButton button(Container root, String text) {
        JButton found = findButton(root, text);
        if (found == null) {
            throw new AssertionError("Button not found: " + text);
        }
        return found;
    }

    private static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) {
                return b;
            }
            if (c instanceof Container nested) {
                JButton found = findButton(nested, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
