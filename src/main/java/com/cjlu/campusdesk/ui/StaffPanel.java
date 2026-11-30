package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.util.List;

/** Maintenance-staff view: claim tickets and drive the repair lifecycle. */
public final class StaffPanel extends BasePanel {

    private final MaintenanceStaff staff;
    private final JComboBox<String> filterBox = new JComboBox<>(
            new String[]{"Open queue", "ASSIGNED", "IN_PROGRESS", "RESOLVED", "CLOSED", "REOPENED", "All"});

    public StaffPanel(TicketService service, MaintenanceStaff staff) {
        super(service);
        this.staff = staff;
        filterBox.addActionListener(e -> refresh());
        init();
    }

    @Override
    protected void buildActions(JPanel actions) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT));
        p.setBorder(BorderFactory.createTitledBorder("Repair workflow"));
        p.add(new JLabel("Filter:"));
        p.add(filterBox);
        p.add(button("Claim", e -> {
            Ticket t = selectedTicket();
            if (t != null) runAction(this, v -> service.claimTicket(staff, t));
        }));
        p.add(button("Start work", e -> {
            Ticket t = selectedTicket();
            if (t != null) runAction(this, v -> service.startProgress(staff, t));
        }));
        p.add(button("Resolve", e -> {
            Ticket t = selectedTicket();
            if (t != null) runAction(this, v -> service.resolveTicket(staff, t));
        }));
        p.add(button("Work log", e -> viewWorkLog(selectedTicket())));
        actions.add(p);
    }

    @Override
    protected List<Ticket> loadRows() {
        List<Ticket> all = service.findAllTickets();
        String filter = (String) filterBox.getSelectedItem();
        if (filter == null || "All".equals(filter)) {
            return all;
        }
        if ("Open queue".equals(filter)) {
            return all.stream()
                    .filter(t -> t.getStatus() == TicketStatus.NEW
                            || t.getStatus() == TicketStatus.REOPENED)
                    .toList();
        }
        TicketStatus wanted = TicketStatus.valueOf(filter);
        return all.stream().filter(t -> t.getStatus() == wanted).toList();
    }
}
