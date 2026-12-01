package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.Duration;
import java.util.List;

/** Administrator view: assign / close tickets and manage categories & users. */
public final class AdminPanel extends BasePanel {

    private final Administrator admin;
    private JButton assignButton;
    private JButton reassignButton;
    private JButton closeButton;
    private JButton reopenButton;
    private JButton workLogButton;

    public AdminPanel(TicketService service, Administrator admin) {
        super(service);
        this.admin = admin;
        init();
    }

    @Override
    protected void buildActions(JPanel actions) {
        JPanel ticket = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ticket.setBorder(BorderFactory.createTitledBorder("Ticket administration"));
        assignButton = button("Assign to staff", e -> assign());
        ticket.add(assignButton);
        reassignButton = button("Reassign", e -> reassign());
        ticket.add(reassignButton);
        closeButton = button("Close", e -> {
            Ticket t = selectedTicket();
            if (t != null && UiTheme.confirm(this, "Close ticket " + t.getTicketId()
                    + " (" + t.getTitle() + ")?\n\nA closed ticket can only be reopened afterwards.")) {
                runAction(this, v -> service.closeTicket(admin, t));
            }
        });
        ticket.add(closeButton);
        reopenButton = button("Reopen any", e -> {
            Ticket t = selectedTicket();
            if (t != null) runAction(this, v -> service.reopenTicket(admin, t));
        });
        ticket.add(reopenButton);
        workLogButton = button("Work log", e -> viewWorkLog(selectedTicket()));
        ticket.add(workLogButton);
        actions.add(ticket);

        JPanel data = new JPanel(new FlowLayout(FlowLayout.LEFT));
        data.setBorder(BorderFactory.createTitledBorder("Reference data"));
        data.add(button("Categories", e -> manageCategories()));
        data.add(button("Users", e -> manageUsers()));
        actions.add(data);
    }

    /** Assign only for NEW/REOPENED, reassign only mid-lifecycle, close only when RESOLVED. */
    @Override
    protected void updateActionStates() {
        Ticket t = selectedOrNull();
        enableFor(assignButton, t, TicketStatus.NEW, TicketStatus.REOPENED);
        enableFor(reassignButton, t, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS);
        enableFor(closeButton, t, TicketStatus.RESOLVED);
        enableFor(reopenButton, t, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        workLogButton.setEnabled(t != null);
    }

    private MaintenanceStaff chooseStaff() {
        List<MaintenanceStaff> staff = service.getUsers().stream()
                .filter(MaintenanceStaff.class::isInstance)
                .map(MaintenanceStaff.class::cast)
                .toList();
        if (staff.isEmpty()) {
            UiTheme.showError(this, "No maintenance staff registered.");
            return null;
        }
        return (MaintenanceStaff) JOptionPane.showInputDialog(this,
                "Select maintenance staff:", "Assign ticket", JOptionPane.QUESTION_MESSAGE,
                null, staff.toArray(), staff.get(0));
    }

    private void assign() {
        Ticket t = selectedTicket();
        if (t == null) return;
        MaintenanceStaff s = chooseStaff();
        if (s != null) runAction(this, v -> service.assignTicket(admin, t, s));
    }

    private void reassign() {
        Ticket t = selectedTicket();
        if (t == null) return;
        MaintenanceStaff s = chooseStaff();
        if (s != null) runAction(this, v -> service.reassignTicket(admin, t, s));
    }

    private void manageCategories() {
        DefaultListModel<Category> model = new DefaultListModel<>();
        service.getCategories().forEach(model::addElement);
        JList<Category> list = new JList<>(model);
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField name = new JTextField(14);
        JTextField resp = new JTextField(6);
        JTextField resolve = new JTextField(6);
        form.add(new JLabel("Name")); form.add(name);
        form.add(new JLabel("Resp h")); form.add(resp);
        form.add(new JLabel("Resolve h")); form.add(resolve);

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        panel.add(form, BorderLayout.NORTH);

        Object[] opts = {"Add", "Delete", "Close"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(this, panel, "Manage categories",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opts, "Close");
            if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) break;
            try {
                if (choice == 0) {
                    if (name.getText().trim().isEmpty()) {
                        UiTheme.showError(this, "Name is required.");
                        continue;
                    }
                    Category c = new Category(service.nextCategoryId(), name.getText().trim(), "Admin added");
                    c.addPolicy(new com.cjlu.campusdesk.model.SlaPolicy("SLA-" + c.getCategoryId(),
                            Duration.ofHours(parseLong(resp.getText(), 1)),
                            Duration.ofHours(parseLong(resolve.getText(), 8))));
                    service.addCategory(c);
                } else if (choice == 1) {
                    Category c = list.getSelectedValue();
                    if (c == null) {
                        UiTheme.showInfo(this, "Select a category first.");
                        continue;
                    }
                    if (service.isCategoryInUse(c.getCategoryId())) {
                        UiTheme.showError(this, "Category is referenced by a ticket and cannot be deleted.");
                        continue;
                    }
                    if (!UiTheme.confirm(this, "Delete category \"" + c.getName() + "\" ("
                            + c.getCategoryId() + ")?\n\nIt will disappear from every category drop-down.")) {
                        continue;
                    }
                    service.deleteCategory(c.getCategoryId());
                }
                model.clear();
                service.getCategories().forEach(model::addElement);
            } catch (RuntimeException ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private void manageUsers() {
        DefaultListModel<String> model = new DefaultListModel<>();
        service.getUsers().forEach(u -> model.addElement(
                u.getUserId() + " | " + u.getRole() + " | " + u.getName()));
        JList<String> list = new JList<>(model);
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(420, 220));
        panel.add(new JScrollPane(list), BorderLayout.CENTER);

        Object[] opts = {"Delete", "Close"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(this, panel, "Manage users",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opts, "Close");
            if (choice == 1 || choice == JOptionPane.CLOSED_OPTION) break;
            String selected = list.getSelectedValue();
            if (selected == null) {
                UiTheme.showInfo(this, "Select a user first.");
                continue;
            }
            String id = selected.split(" \\| ")[0];
            if (id.equals(admin.getUserId())) {
                UiTheme.showError(this, "You cannot delete the currently logged-in administrator.");
                continue;
            }
            if (!UiTheme.confirm(this, "Delete user " + id + "?\n\nThis cannot be undone.")) {
                continue;
            }
            try {
                service.deleteUser(id);
                model.clear();
                service.getUsers().forEach(u -> model.addElement(
                        u.getUserId() + " | " + u.getRole() + " | " + u.getName()));
            } catch (RuntimeException ex) {
                UiTheme.showError(this, ex.getMessage());
            }
        }
    }

    private static long parseLong(String s, long dflt) {
        try {
            long v = Long.parseLong(s.trim());
            return v > 0 ? v : dflt;
        } catch (Exception e) {
            return dflt;
        }
    }

    @Override
    protected List<Ticket> loadRows() {
        return service.findAllTickets();
    }
}
