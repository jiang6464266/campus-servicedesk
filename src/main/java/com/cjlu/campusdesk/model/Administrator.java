package com.cjlu.campusdesk.model;

/** System administrator: assigns tickets, closes them, manages accounts. */
public class Administrator extends User {
    private final int adminLevel;

    public Administrator(String userId, String name, String phone, int adminLevel) {
        super(userId, name, phone);
        this.adminLevel = adminLevel;
    }

    public int getAdminLevel() {
        return adminLevel;
    }

    @Override
    public String getRole() {
        return "Administrator";
    }
}
