package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.service.TicketService;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Regression test for a real defect: BasePanel used to call buildActions()
 * from its own constructor, before Java had initialised subclass fields, so
 * constructing a StudentPanel or StaffPanel threw NullPointerException.
 * Building all three panels here proves the super-constructor trap is gone.
 */
public class PanelConstructionTest {

    private TicketService service;

    @Before
    public void setUp() {
        service = TestSupport.fresh().service;
    }

    @Test
    public void studentPanel_constructsWithoutNpe() {
        Student s = new Student("U-STU-1", "Alice", "1", "20240001", "CS");
        StudentPanel panel = new StudentPanel(service, s);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);
        panel.detach();
    }

    @Test
    public void staffPanel_constructsWithoutNpe() {
        MaintenanceStaff st = new MaintenanceStaff("U-STF-1", "Bob", "2", "STF-1", "Facilities");
        StaffPanel panel = new StaffPanel(service, st);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);
        panel.detach();
    }

    @Test
    public void adminPanel_constructsWithoutNpe() {
        Administrator a = new Administrator("U-ADM-1", "Carol", "3", 1);
        AdminPanel panel = new AdminPanel(service, a);
        assertNotNull(panel);
        assertTrue(panel.getComponentCount() > 0);
        panel.detach();
    }
}
