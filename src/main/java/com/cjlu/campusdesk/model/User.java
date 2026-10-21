package com.cjlu.campusdesk.model;

/**
 * Abstract base for all system actors. The concrete subclasses (Student,
 * MaintenanceStaff, Administrator) carry the role-specific identity, so the
 * redundant "role" field was removed from this class.
 */
public abstract class User {
    private final String userId;
    private final String name;
    private final String phone;

    protected User(String userId, String name, String phone) {
        this.userId = userId;
        this.name = name;
        this.phone = phone;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    /** Role is expressed by the concrete subclass, not a field. */
    public abstract String getRole();
}
