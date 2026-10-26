package com.cjlu.campusdesk.observer;

/** Observer interface: notified whenever ticket data changes in the service. */
public interface TicketChangeListener {
    void ticketsChanged();
}
