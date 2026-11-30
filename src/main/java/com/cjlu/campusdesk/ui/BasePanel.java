package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.observer.TicketChangeListener;
import com.cjlu.campusdesk.service.TicketService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.function.Consumer;

/**
 * Shared base for the three role panels. Holds the ticket table and provides
 * the refresh hook from the Observer pattern. Concrete panels add their own
 * action controls.
 */
public abstract class BasePanel extends JPanel implements TicketChangeListener {

    protected final TicketService service;
    protected final TicketTableModel tableModel = new TicketTableModel();
    protected final JTable table;

    protected BasePanel(TicketService service) {
        this.service = service;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(22);
        table.setFillsViewportHeight(true);
        // Give the title column enough room instead of truncating ticket names.
        int[] widths = {90, 240, 150, 90, 105, 100, 70, 100, 100, 130, 125};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    /**
     * Finishes construction. Called at the END of each concrete constructor,
     * after the subclass fields (filters, input boxes) exist. Doing this work
     * in the super constructor would call buildActions()/loadRows() before Java
     * has initialised subclass fields, causing a NullPointerException.
     */
    protected final void init() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setBorder(BorderFactory.createTitledBorder("Actions"));
        buildActions(actions);
        add(actions, BorderLayout.SOUTH);

        service.addListener(this);
        refresh();
    }

    /** Concrete panels add their buttons here. */
    protected abstract void buildActions(JPanel actions);

    /** Concrete panels decide which tickets to show. */
    protected abstract java.util.List<Ticket> loadRows();

    @Override
    public void ticketsChanged() {
        // Notification may arrive from a worker thread; marshal to EDT.
        if (SwingUtilities.isEventDispatchThread()) {
            refresh();
        } else {
            SwingUtilities.invokeLater(this::refresh);
        }
    }

    public final void refresh() {
        tableModel.setRows(loadRows());
    }

    /** Called when the role window closes: stop receiving service notifications. */
    public final void detach() {
        service.removeListener(this);
    }

    protected Ticket selectedTicket() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiTheme.showInfo(this, "Please select a ticket in the table first.");
            return null;
        }
        return tableModel.getTicketAt(row);
    }

    /** Runs an action and converts business-rule / DB failures into a clean dialog. */
    protected void runAction(Component parent, Consumer<Void> action) {
        try {
            action.accept(null);
            refresh();
        } catch (RuntimeException e) {
            UiTheme.showError(parent, e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    protected JButton button(String text, java.awt.event.ActionListener listener) {
        JButton b = new JButton(text);
        b.addActionListener(listener);
        return b;
    }

    protected void viewWorkLog(Ticket t) {
        if (t == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("Work log for ").append(t.getTicketId())
                .append(" - ").append(t.getTitle()).append("\n\n");
        if (t.getWorkLogs().isEmpty()) {
            sb.append("(no entries)");
        } else {
            t.getWorkLogs().forEach(w -> sb.append(w.getTimestamp().format(
                            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .append("  [").append(w.getAction()).append("] ")
                    .append(w.getContent()).append('\n'));
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Work log",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
