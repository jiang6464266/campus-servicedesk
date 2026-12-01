package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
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
    private JButton claimButton;
    private JButton startButton;
    private JButton noteButton;
    private JButton resolveButton;
    private JButton workLogButton;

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
        claimButton = button("Claim", e -> {
            Ticket t = selectedTicket();
            if (t != null) {
                runAction(this, v -> service.claimTicket(staff, t));
                followTicket(t);
            }
        });
        p.add(claimButton);
        startButton = button("Start work", e -> {
            Ticket t = selectedTicket();
            if (t != null) {
                runAction(this, v -> service.startProgress(staff, t));
                followTicket(t);
            }
        });
        p.add(startButton);
        noteButton = button("Add note", e -> {
            Ticket t = selectedTicket();
            if (t != null) {
                String note = javax.swing.JOptionPane.showInputDialog(this,
                        "Repair note for " + t.getTicketId() + ":", "Add note",
                        javax.swing.JOptionPane.QUESTION_MESSAGE);
                if (note != null && !note.isBlank()) {
                    runAction(this, v -> service.addRepairNote(staff, t, note));
                }
            }
        });
        p.add(noteButton);
        resolveButton = button("Resolve", e -> {
            Ticket t = selectedTicket();
            if (t != null) {
                runAction(this, v -> service.resolveTicket(staff, t));
                followTicket(t);
            }
        });
        p.add(resolveButton);
        workLogButton = button("Work log", e -> viewWorkLog(selectedTicket()));
        p.add(workLogButton);
        actions.add(p);
    }

    /**
     * Mirrors the state machine: Claim only for NEW/REOPENED, Start work only for
     * ASSIGNED, Resolve only for IN_PROGRESS. The service still re-checks, so a
     * stale click cannot corrupt the lifecycle. A repair note only makes sense
     * while the ticket is somebody's work: it is enabled for the assignee alone,
     * and only in ASSIGNED / IN_PROGRESS.
     */
    @Override
    protected void updateActionStates() {
        Ticket t = selectedOrNull();
        enableFor(claimButton, t, TicketStatus.NEW, TicketStatus.REOPENED);
        enableFor(startButton, t, TicketStatus.ASSIGNED);
        enableFor(resolveButton, t, TicketStatus.IN_PROGRESS);
        noteButton.setEnabled(t != null
                && staff.getUserId().equals(t.getAssigneeId())
                && (t.getStatus() == TicketStatus.ASSIGNED
                    || t.getStatus() == TicketStatus.IN_PROGRESS));
        workLogButton.setEnabled(t != null);
    }

    /**
     * After a state change the ticket may no longer match the current filter
     * (a claimed ticket leaves the "Open queue"). Instead of dropping the
     * selection and making the technician guess which filter to pick next, the
     * filter follows the ticket so the next legal action stays available.
     */
    private void followTicket(Ticket t) {
        if (t == null) {
            return;
        }
        String f = (String) filterBox.getSelectedItem();
        boolean visible;
        if (f == null || "All".equals(f)) {
            visible = true;
        } else if ("Open queue".equals(f)) {
            visible = t.getStatus() == TicketStatus.NEW || t.getStatus() == TicketStatus.REOPENED;
        } else {
            visible = t.getStatus().name().equals(f);
        }
        if (!visible) {
            filterBox.setSelectedItem(t.getStatus().name());
        }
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

