package com.cjlu.campusdesk.model;

import com.cjlu.campusdesk.state.TicketStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A maintenance ticket. Encapsulates the 6-state lifecycle and rejects any
 * transition the state machine does not allow (IllegalStateException).
 */
public class Ticket {
    private final String ticketId;
    private String title;
    private String description;
    private final LocalDateTime createdAt;
    private Priority priority;
    private TicketStatus status;
    private String building;
    private String room;
    private Category category;
    private String reporterId;
    private String assigneeId;
    private boolean duplicate;
    private final List<WorkLog> workLogs = new ArrayList<>();

    public Ticket(String ticketId, String title, String description, Category category,
                  Priority priority, String building, String room, String reporterId) {
        this(ticketId, title, description, category, priority, building, room, reporterId, LocalDateTime.now());
    }

    public Ticket(String ticketId, String title, String description, Category category,
                  Priority priority, String building, String room, String reporterId,
                  LocalDateTime createdAt) {
        this.ticketId = ticketId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.building = building;
        this.room = room;
        this.reporterId = reporterId;
        this.createdAt = createdAt;
        this.status = TicketStatus.NEW;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public String getBuilding() {
        return building;
    }

    public String getRoom() {
        return room;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getReporterId() {
        return reporterId;
    }

    public String getAssigneeId() {
        return assigneeId;
    }

    /** BR-7: true when an open ticket with the same category, building and room
     *  already existed at creation time (possible duplicate repair request). */
    public boolean isDuplicate() {
        return duplicate;
    }

    /** Used when marking a duplicate at creation, or restoring from the store. */
    public void setDuplicate(boolean duplicate) {
        this.duplicate = duplicate;
    }

    /** Used only when restoring a ticket from the CSV store. */
    public void setAssigneeId(String assigneeId) {
        this.assigneeId = assigneeId;
    }

    /** Used only when restoring a ticket from the CSV store. */
    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public List<WorkLog> getWorkLogs() {
        return Collections.unmodifiableList(workLogs);
    }

    /** Hours elapsed since creation; feeds the SLA breach check (FR-12). */
    public long hoursSinceCreated() {
        return Duration.between(createdAt, LocalDateTime.now()).toHours();
    }

    /** True while the ticket is not yet closed. */
    public boolean isOpen() {
        return status != TicketStatus.CLOSED;
    }

    /**
     * BR-7: warns when an open ticket with the same category, building and room
     * already exists (likely a duplicate repair request).
     */
    public boolean checkDuplicate(List<Ticket> all) {
        for (Ticket t : all) {
            if (t == this || !t.isOpen()) {
                continue;
            }
            if (same(categoryId(t), categoryId(this))
                    && same(t.getBuilding(), this.building)
                    && same(t.getRoom(), this.room)) {
                return true;
            }
        }
        return false;
    }

    private static String categoryId(Ticket t) {
        return t.category == null ? null : t.category.getCategoryId();
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    // --- State transitions (validated against the 6-state machine) ---

    public void assignTo(String assigneeId) {
        if (status != TicketStatus.NEW && status != TicketStatus.REOPENED) {
            throw new IllegalStateException("Can only assign a NEW or REOPENED ticket, current=" + status);
        }
        this.assigneeId = assigneeId;
        this.status = TicketStatus.ASSIGNED;
    }

    public void startProgress() {
        require(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS);
    }

    public void resolve() {
        require(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
    }

    public void reopen() {
        if (status != TicketStatus.RESOLVED && status != TicketStatus.CLOSED) {
            throw new IllegalStateException("Can only reopen a RESOLVED or CLOSED ticket, current=" + status);
        }
        this.status = TicketStatus.REOPENED;
    }

    public void close() {
        require(TicketStatus.RESOLVED, TicketStatus.CLOSED);
    }

    public void addWorkLog(WorkLog log) {
        workLogs.add(log);
    }

    private void require(TicketStatus from, TicketStatus to) {
        if (status != from) {
            throw new IllegalStateException("Cannot transition from " + status + " to " + to);
        }
        if (!status.canTransitionTo(to)) {
            throw new IllegalStateException("Invalid transition " + status + " -> " + to);
        }
        this.status = to;
    }
}
