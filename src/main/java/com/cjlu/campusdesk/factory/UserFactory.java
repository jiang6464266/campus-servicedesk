package com.cjlu.campusdesk.factory;

import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.User;

/**
 * Factory pattern: centralises creation of the correct {@link User} subclass.
 *
 * <p>There are two creation paths, both of which go through this class:
 * <ul>
 *   <li>{@link #create(String, String, String, String, String, String)} is used
 *       by {@code SeedData} when setting up the three reference accounts.</li>
 *   <li>{@link #fromDbRow(String, String, String, String, String, String, String, String, int)}
 *       is used by {@code UserDao} when it rebuilds a user from a wide USERS row.</li>
 * </ul>
 * No caller therefore needs to know each subclass's constructor signature, and
 * the role-to-class mapping exists in exactly one place.
 */
public final class UserFactory {

    private UserFactory() {
        // utility class
    }

    /** Compact form used by seed data: the two detail fields depend on the role. */
    public static User create(String role, String userId, String name, String phone,
                              String detail1, String detail2) {
        return switch (role) {
            case "Student" -> new Student(userId, name, phone, detail1, detail2);
            case "MaintenanceStaff" -> new MaintenanceStaff(userId, name, phone, detail1, detail2);
            case "Administrator" -> new Administrator(userId, name, phone, parseInt(detail1, 1));
            default -> throw new IllegalArgumentException("Unknown role: " + role);
        };
    }

    /**
     * Full form used by the DAO. A USERS row carries every role-specific column,
     * so the factory decides which ones are relevant for the requested role.
     */
    public static User fromDbRow(String role, String userId, String name, String phone,
                                 String studentId, String major, String staffId,
                                 String department, int adminLevel) {
        return switch (role) {
            case "Student" -> new Student(userId, name, phone, studentId, major);
            case "MaintenanceStaff" -> new MaintenanceStaff(userId, name, phone, staffId, department);
            case "Administrator" -> new Administrator(userId, name, phone, adminLevel == 0 ? 1 : adminLevel);
            default -> throw new IllegalArgumentException("Unknown role: " + role);
        };
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
