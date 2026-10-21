package com.cjlu.campusdesk.model;

/**
 * Ticket priority. Implemented as an enum (design decision S5: the class diagram
 * keeps TicketStatus as a class for extensibility, but code uses enums).
 */
public enum Priority {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    URGENT(4, "Urgent");

    private final int level;
    private final String name;

    Priority(int level, String name) {
        this.level = level;
        this.name = name;
    }

    public int getLevel() {
        return level;
    }

    public String getName() {
        return name;
    }

    public static Priority fromLevel(int lvl) {
        for (Priority p : values()) {
            if (p.level == lvl) {
                return p;
            }
        }
        return MEDIUM;
    }

    public boolean isHigherThan(Priority other) {
        return this.level > other.level;
    }
}
