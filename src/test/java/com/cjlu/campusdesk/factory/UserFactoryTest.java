package com.cjlu.campusdesk.factory;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.persistence.UserDao;
import org.junit.Test;

import static org.junit.Assert.*;

/** Verifies the Factory is genuinely used and round-trips all three roles. */
public class UserFactoryTest {

    @Test
    public void create_returnsCorrectSubclassForEachRole() {
        User s = UserFactory.create("Student", "U1", "Ann", "111", "20240001", "CS");
        User t = UserFactory.create("MaintenanceStaff", "U2", "Ben", "222", "STF-9", "Facilities");
        User a = UserFactory.create("Administrator", "U3", "Cy", "333", "2", "");

        assertTrue(s instanceof Student);
        assertTrue(t instanceof MaintenanceStaff);
        assertTrue(a instanceof Administrator);
        assertEquals("Student", s.getRole());
        assertEquals("MaintenanceStaff", t.getRole());
        assertEquals("Administrator", a.getRole());
        assertEquals(2, ((Administrator) a).getAdminLevel());
    }

    @Test(expected = IllegalArgumentException.class)
    public void create_rejectsUnknownRole() {
        UserFactory.create("Guest", "U4", "XX", "000", "", "");
    }

    @Test
    public void daoFindById_usesFactoryToRebuildEachSeededRole() {
        TestSupport.Fixture fx = TestSupport.fresh();
        UserDao dao = new UserDao(fx.db);

        assertTrue(dao.findById("U-STU-1") instanceof Student);
        assertTrue(dao.findById("U-STF-1") instanceof MaintenanceStaff);
        assertTrue(dao.findById("U-ADM-1") instanceof Administrator);
        assertEquals("Alice Student", dao.findById("U-STU-1").getName());
    }
}
