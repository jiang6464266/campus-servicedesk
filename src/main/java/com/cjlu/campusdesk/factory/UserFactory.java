package com.cjlu.campusdesk.factory;

import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.User;

/**
 * Factory pattern: centralises creation of the correct {@link User} subclass
 * from a role string. Used by the login screen and by seed-data setup, so no
 * caller needs to know each subclass's constructor signature.
 */
public final class UserFactory {

    private UserFactory() {
        // utility class
    }

    public static User create(String role, String userId, String name, String phone,
                              String detail1, String detail2) {
        return switch (role) {
            case "Student" -> new Student(userId, name, phone, detail1, detail2);
            case "MaintenanceStaff" -> new MaintenanceStaff(userId, name, phone, detail1, detail2);
            case "Administrator" -> new Administrator(userId, name, phone, parseInt(detail1, 1));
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
