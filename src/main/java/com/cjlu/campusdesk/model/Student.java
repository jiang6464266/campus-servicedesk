package com.cjlu.campusdesk.model;

/** A ticket requester: a campus student. */
public class Student extends User {
    private final String studentId;
    private final String major;

    public Student(String userId, String name, String phone, String studentId, String major) {
        super(userId, name, phone);
        this.studentId = studentId;
        this.major = major;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getMajor() {
        return major;
    }

    @Override
    public String getRole() {
        return "Student";
    }
}
