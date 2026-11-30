package com.cjlu.campusdesk.observer;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.service.TicketService;
import org.junit.Test;

import static org.junit.Assert.*;

/** Verifies Observer notifications happen and detached panels stop receiving them. */
public class ObserverTest {

    @Test
    public void listener_isNotifiedOnCreate_andStopsAfterRemoval() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService service = fx.service;
        Student alice = (Student) service.getUserDao().findById("U-STU-1");
        Category cat = service.findCategory("CAT-NET");

        final int[] calls = {0};
        TicketChangeListener listener = () -> calls[0]++;
        service.addListener(listener);

        service.createTicket(alice, "Obs 1", "x", cat, Priority.HIGH, "L", "1");
        assertEquals(1, calls[0]);

        service.removeListener(listener);
        service.createTicket(alice, "Obs 2", "x", cat, Priority.HIGH, "L", "2");
        assertEquals("detached listener must not be notified", 1, calls[0]);
    }

    @Test
    public void addListener_isIdempotent() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService service = fx.service;
        Student alice = (Student) service.getUserDao().findById("U-STU-1");
        Category cat = service.findCategory("CAT-NET");

        final int[] calls = {0};
        TicketChangeListener listener = () -> calls[0]++;
        service.addListener(listener);
        service.addListener(listener);

        service.createTicket(alice, "Obs 3", "x", cat, Priority.HIGH, "L", "3");
        assertEquals("same listener registered twice should fire once", 1, calls[0]);
    }
}
