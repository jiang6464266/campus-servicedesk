package com.cjlu.campusdesk.util;

import com.cjlu.campusdesk.factory.UserFactory;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.model.WorkLog;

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

    public static List<Ticket> buildSampleTickets(List<Category> categories, String reporterId,
                                                  String staffId, String adminId) {
        Category network = find(categories, "CAT-NET");
        Category dorm = find(categories, "CAT-DORM");
        Category library = find(categories, "CAT-LIB");
        Category other = find(categories, "CAT-OTHER");
        LocalDateTime now = LocalDateTime.now();
        List<Ticket> list = new ArrayList<>();

        // 1. NEW: just raised, nothing has happened yet.
        Ticket wifi = new Ticket("T-1001", "Wifi down in Lab 3",
                "No wifi signal in the lab since this morning", network,
                com.cjlu.campusdesk.model.Priority.HIGH, "Engineering Building", "305",
                reporterId, now.minusHours(5));
        wifi.addWorkLog(new WorkLog("WL-1001-1", "Ticket raised by the student.",
                now.minusHours(5), "CREATED", reporterId));
        list.add(wifi);

        // 2. IN_PROGRESS: assigned and started, and already past its 24h resolve
        //    deadline so the table shows an SLA breach.
        Ticket light = new Ticket("T-1002", "Corridor light flickering on level 4",
                "The corridor light flickers after 19:00", dorm,
                com.cjlu.campusdesk.model.Priority.MEDIUM, "Dormitory 4", "412",
                reporterId, now.minusHours(30));
        light.addWorkLog(new WorkLog("WL-1002-1", "Ticket raised by the student.",
                now.minusHours(30), "CREATED", reporterId));
        light.assignTo(staffId);
        light.addWorkLog(new WorkLog("WL-1002-2", "Assigned to Bob Technician.",
                now.minusHours(26), "ASSIGNED", adminId));
        light.startProgress();
        light.addWorkLog(new WorkLog("WL-1002-3", "Work started: driver for the ballast ordered.",
                now.minusHours(23), "STARTED", staffId));
        list.add(light);

        // 3. RESOLVED: work finished, waiting for the administrator to close it.
        Ticket card = new Ticket("T-1003", "One-card reader not responding",
                "The reader at the main entrance rejects every card", library,
                com.cjlu.campusdesk.model.Priority.MEDIUM, "Library", "Main entrance",
                reporterId, now.minusHours(6));
        card.addWorkLog(new WorkLog("WL-1003-1", "Ticket raised by the student.",
                now.minusHours(6), "CREATED", reporterId));
        card.assignTo(staffId);
        card.startProgress();
        card.resolve();
        card.addWorkLog(new WorkLog("WL-1003-2", "Reader firmware re-flashed; cards accepted again.",
                now.minusHours(2), "RESOLVED", staffId));
        list.add(card);

        // 4. REOPENED: the student was not satisfied after the first resolution.
        Ticket projector = new Ticket("T-1004", "Projector will not switch on",
                "The projector in room 201 stays on standby", network,
                com.cjlu.campusdesk.model.Priority.MEDIUM, "Engineering Building", "201",
                reporterId, now.minusHours(5));
        projector.addWorkLog(new WorkLog("WL-1004-1", "Ticket raised by the student.",
                now.minusHours(5), "CREATED", reporterId));
        projector.assignTo(staffId);
        projector.startProgress();
        projector.resolve();
        projector.addWorkLog(new WorkLog("WL-1004-2", "Cable replaced; projector powered on in testing.",
                now.minusHours(3), "RESOLVED", staffId));
        projector.reopen();
        projector.addWorkLog(new WorkLog("WL-1004-3", "Re-opened: the projector still would not start 2h after the fix.",
                now.minusHours(1), "REOPENED", reporterId));
        list.add(projector);

        // 5. CLOSED: fully finished and archived.
        Ticket chair = new Ticket("T-1005", "Broken chair in group study room",
                "One chair lost a wheel and tips over", other,
                com.cjlu.campusdesk.model.Priority.LOW, "Library", "2F study room",
                reporterId, now.minusHours(70));
        chair.addWorkLog(new WorkLog("WL-1005-1", "Ticket raised by the student.",
                now.minusHours(70), "CREATED", reporterId));
        chair.assignTo(staffId);
        chair.startProgress();
        chair.resolve();
        chair.close();
        chair.addWorkLog(new WorkLog("WL-1005-2", "Chair replaced from stores.",
                now.minusHours(60), "RESOLVED", staffId));
        chair.addWorkLog(new WorkLog("WL-1005-3", "Closed by the administrator.",
                now.minusHours(58), "CLOSED", adminId));
        list.add(chair);

        return list;
    }

    private static Category find(List<Category> categories, String categoryId) {
        for (Category c : categories) {
            if (categoryId.equals(c.getCategoryId())) {
                return c;
            }
        }
        throw new IllegalArgumentException("Missing seeded category " + categoryId);
    }
}


