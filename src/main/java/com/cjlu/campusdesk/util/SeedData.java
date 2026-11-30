package com.cjlu.campusdesk.util;

import com.cjlu.campusdesk.factory.UserFactory;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds reference data and a couple of sample tickets on first run.
 * Timestamps are generated relative to "now" so the demo always looks current.
 */
public final class SeedData {

    private SeedData() {
        // utility class
    }

    public static List<Category> buildCategories() {
        Category network = new Category("CAT-NET", "Network", "Network and connectivity faults");
        network.addPolicy(new SlaPolicy("SLA-NET", Duration.ofHours(1), Duration.ofHours(8)));

        Category dorm = new Category("CAT-DORM", "Dormitory", "Dormitory facility repairs");
        dorm.addPolicy(new SlaPolicy("SLA-DORM", Duration.ofHours(4), Duration.ofHours(24)));

        Category library = new Category("CAT-LIB", "Library / One-card", "Library and one-card services");
        library.addPolicy(new SlaPolicy("SLA-LIB", Duration.ofHours(2), Duration.ofHours(8)));

        Category other = new Category("CAT-OTHER", "Other", "Miscellaneous requests");
        other.addPolicy(new SlaPolicy("SLA-OTHER", Duration.ofHours(6), Duration.ofHours(48)));

        return List.of(network, dorm, library, other);
    }

    public static List<User> buildUsers() {
        List<User> users = new ArrayList<>();
        users.add(UserFactory.create("Student", "U-STU-1", "Alice Student",
                "13800000001", "20240001", "Computer Science"));
        users.add(UserFactory.create("MaintenanceStaff", "U-STF-1", "Bob Technician",
                "13800000002", "STF-001", "Facilities"));
        users.add(UserFactory.create("Administrator", "U-ADM-1", "Carol Admin",
                "13800000003", "1", ""));
        return users;
    }

    public static List<Ticket> buildSampleTickets(List<Category> categories, String reporterId) {
        Category network = categories.get(0);
        List<Ticket> list = new ArrayList<>();
        // createdAt is backdated 5 hours so it shows as an active, ageing ticket.
        Ticket t = new Ticket("T-1001", "Wifi down in Lab 3",
                "No wifi signal in the lab since this morning", network,
                com.cjlu.campusdesk.model.Priority.HIGH, "Lab Building", "Room 305",
                reporterId, LocalDateTime.now().minusHours(5));
        list.add(t);
        return list;
    }
}
