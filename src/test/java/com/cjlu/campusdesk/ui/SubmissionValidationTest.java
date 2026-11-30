package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.TestSupport;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.service.TicketService;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Regression test for the empty-category guard in the student new-ticket form. */
public class SubmissionValidationTest {

    @Test
    public void emptyCategoryIsRejectedBeforeCreatingTicket() {
        TestSupport.Fixture fx = TestSupport.fresh();
        TicketService service = fx.service;
        Student reporter = (Student) service.getUsers().stream()
                .filter(u -> u instanceof Student).findFirst().orElseThrow();
        Category valid = service.getCategories().get(0);

        assertNotNull("blank title must be rejected",
                StudentPanel.validateSubmission("", "Building A", "101", valid));
        assertNotNull("blank building must be rejected",
                StudentPanel.validateSubmission("Leaky tap", "", "101", valid));
        assertNotNull("blank room must be rejected",
                StudentPanel.validateSubmission("Leaky tap", "Building A", "", valid));

        String problem = StudentPanel.validateSubmission("Leaky tap", "Building A", "101", null);
        assertNotNull("empty category must be rejected", problem);
        assertTrue("feedback must name the category", problem.toLowerCase().contains("category"));
        assertNull("a complete form must pass",
                StudentPanel.validateSubmission("Leaky tap", "Building A", "101", valid));

        // Demonstrate why the guard matters: without it the service persists a
        // ticket whose category is null, which renders as "-" and breaks priority suggestion.
        int before = service.queryByStudent(reporter).size();
        service.createTicket(reporter, "Bad ticket", "desc", null,
                Priority.MEDIUM, "Building A", "101");
        assertEquals("unguarded call would create a ticket",
                before + 1, service.queryByStudent(reporter).size());
        assertNull("unguarded call would persist a null category",
                service.queryByStudent(reporter).get(before).getCategory());
    }
}
