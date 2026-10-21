package com.cjlu.campusdesk.state;

/**
 * Six-state ticket lifecycle (design: NEW -> ASSIGNED -> IN_PROGRESS ->
 * RESOLVED -> CLOSED, with REOPENED returning to ASSIGNED).
 *
 * <p>Implemented as an enum per design decision S5; the canTransitionTo() rule
 * keeps the diagram's 6-state machine in one place so the model classes stay
 * clean.
 */
public enum TicketStatus {
    NEW,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    REOPENED;

    /**
     * Structural validity of a state change. Business rules about WHO may trigger
     * a change (e.g. BR-4 close permission) are enforced in the service layer.
     */
    public boolean canTransitionTo(TicketStatus next) {
        switch (this) {
            case NEW:
                return next == ASSIGNED;
            case ASSIGNED:
                return next == IN_PROGRESS;
            case IN_PROGRESS:
                return next == RESOLVED;
            case RESOLVED:
                return next == CLOSED || next == REOPENED;
            case CLOSED:
                return next == REOPENED;
            case REOPENED:
                return next == ASSIGNED;
            default:
                return false;
        }
    }
}
