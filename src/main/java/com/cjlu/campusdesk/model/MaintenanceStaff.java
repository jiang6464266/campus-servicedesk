package com.cjlu.campusdesk.model;

/** A ticket agent: a maintenance worker who claims and resolves tickets. */
public class MaintenanceStaff extends User {
    private final String staffId;
    private final String department;

    public MaintenanceStaff(String userId, String name, String phone, String staffId, String department) {
        super(userId, name, phone);
        this.staffId = staffId;
        this.department = department;
    }

    public String getStaffId() {
        return staffId;
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public String getRole() {
        return "MaintenanceStaff";
    }
}
