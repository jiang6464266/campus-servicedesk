package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Priority;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/** Student view: raise, track and reopen tickets (FR-1, FR-2, FR-3, FR-7). */
public final class StudentPanel extends BasePanel {

    private final Student student;
    private final JTextField titleField = new JTextField(20);
    private final JTextField buildingField = new JTextField(12);
    private final JTextField roomField = new JTextField(8);
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());
    private final JComboBox<String> filterBox = new JComboBox<>(
            new String[]{"All", "NEW", "ASSIGNED", "IN_PROGRESS", "RESOLVED", "CLOSED", "REOPENED"});
    private final JTextField searchField = new JTextField(10);
    private JButton addInfoButton;
    private JButton reopenButton;
    private JButton workLogButton;

    public StudentPanel(TicketService service, Student student) {
        super(service);
        this.student = student;
        reloadCategories();
        filterBox.addActionListener(e -> refresh());
        init();
        // Live keyword filter: no need to press a button, the list narrows as the
        // student types (e.g. "wifi" or "Lab").
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                refresh();
            }
        });
    }

    private void reloadCategories() {
        Category selected = (Category) categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        for (Category c : service.getCategories()) {
            categoryBox.addItem(c);
        }
        if (selected != null) {
            categoryBox.setSelectedItem(selected);
        }
        categoryBox.addActionListener(e -> {
            Category c = (Category) categoryBox.getSelectedItem();
            if (c != null) {
                priorityBox.setSelectedItem(service.suggestPriority(c));
            }
        });
        if (categoryBox.getItemCount() > 0) {
            priorityBox.setSelectedItem(service.suggestPriority(categoryBox.getItemAt(0)));
        }
    }

    @Override
    protected void buildActions(JPanel actions) {
        JPanel create = new JPanel(new GridBagLayout());
        create.setBorder(BorderFactory.createTitledBorder("New ticket"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;
        int row = 0;
        addField(create, g, row++, "Title", titleField);
        addField(create, g, row++, "Building", buildingField);
        addField(create, g, row++, "Room", roomField);
        addField(create, g, row++, "Category", categoryBox);
        addField(create, g, row++, "Priority (suggested)", priorityBox);
        g.gridx = 1; g.gridy = row;
        create.add(button("Submit ticket", e -> submit()), g);
        actions.add(create);

        JPanel manage = new JPanel();
        manage.setBorder(BorderFactory.createTitledBorder("My tickets"));
        manage.add(new JLabel("Filter:"));
        manage.add(filterBox);
        manage.add(new JLabel("Search:"));
        manage.add(searchField);
        addInfoButton = button("Add extra info", e -> addInfo());
        manage.add(addInfoButton);
        reopenButton = button("Reopen", e -> reopen());
        manage.add(reopenButton);
        workLogButton = button("Work log", e -> viewWorkLog(selectedTicket()));
        manage.add(workLogButton);
        actions.add(manage);
    }

    /**
     * A closed ticket is immutable, so "Add extra info" is switched off once it
     * is CLOSED; "Reopen" appears only for a RESOLVED or CLOSED ticket.
     */
    @Override
    protected void updateActionStates() {
        Ticket t = selectedOrNull();
        addInfoButton.setEnabled(t != null && t.isOpen());
        enableFor(reopenButton, t, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        workLogButton.setEnabled(t != null);
    }

    private static void addField(JPanel p, GridBagConstraints g, int row, String label, java.awt.Component field) {
        g.gridx = 0; g.gridy = row;
        p.add(new JLabel(label), g);
        g.gridx = 1; g.gridy = row;
        p.add(field, g);
    }

    private void submit() {
        String title = titleField.getText().trim();
        String building = buildingField.getText().trim();
        String room = roomField.getText().trim();
        Category cat = (Category) categoryBox.getSelectedItem();
        String problem = validateSubmission(title, building, room, cat);
        if (problem != null) {
            UiTheme.showError(this, problem);
            return;
        }
        Priority pri = (Priority) priorityBox.getSelectedItem();
        final Category fcat = cat;
        final Priority fpri = pri == null ? service.suggestPriority(cat) : pri;
        runAction(this, v -> {
            Ticket t = service.createTicket(student, title,
                    "Submitted from Campus Service Desk GUI", fcat, fpri, building, room);
            if (t.isDuplicate()) {
                UiTheme.showInfo(this, "Ticket " + t.getTicketId()
                        + " created, but a possible duplicate was detected (same category/building/room).");
            } else {
                UiTheme.showInfo(this, "Ticket " + t.getTicketId() + " created.");
            }
            titleField.setText("");
        });
    }

    /**
     * Validates the new-ticket form before any service call. An empty category
     * combo box previously produced a ticket with category = null, which then
     * broke priority suggestion and rendered as "-" in the table.
     * Package-visible so the guard can be regression-tested without a window.
     */
    static String validateSubmission(String title, String building, String room, Category category) {
        if (title.isEmpty() || building.isEmpty() || room.isEmpty()) {
            return "Title, building and room are required.";
        }
        if (category == null) {
            return "Please select a ticket category first.";
        }
        return null;
    }

    private void addInfo() {
        Ticket t = selectedTicket();
        if (t == null) {
            return;
        }
        String info = JOptionPane.showInputDialog(this, "Extra information:", "Add extra info",
                JOptionPane.QUESTION_MESSAGE);
        if (info == null || info.trim().isEmpty()) {
            return;
        }
        runAction(this, v -> service.addExtraInfo(student, t, info.trim()));
    }

    private void reopen() {
        Ticket t = selectedTicket();
        if (t == null) {
            return;
        }
        runAction(this, v -> service.reopenTicket(student, t));
    }

    @Override
    protected List<Ticket> loadRows() {
        List<Ticket> all = service.queryByStudent(student);
        String filter = (String) filterBox.getSelectedItem();
        if (filter != null && !"All".equals(filter)) {
            TicketStatus wanted = TicketStatus.valueOf(filter);
            all = all.stream().filter(t -> t.getStatus() == wanted).toList();
        }
        String q = searchField.getText().trim().toLowerCase();
        if (q.isEmpty()) {
            return all;
        }
        return all.stream().filter(t -> matches(t, q)).toList();
    }

    /** Keyword match over the fields a student is likely to remember. */
    private static boolean matches(Ticket t, String q) {
        String haystack = t.getTicketId() + " " + t.getTitle() + " " + t.getBuilding() + " "
                + t.getRoom() + " " + (t.getCategory() == null ? "" : t.getCategory().getName())
                + " " + t.getDescription();
        return haystack.toLowerCase().contains(q);
    }
}
