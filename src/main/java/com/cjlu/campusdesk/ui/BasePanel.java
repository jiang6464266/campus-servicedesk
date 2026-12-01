package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.observer.TicketChangeListener;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.state.TicketStatus;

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
        table.setShowGrid(true);
        table.setGridColor(new java.awt.Color(0xC8, 0xC8, 0xC8));
        // Column widths are chosen so all eleven columns (including the Flags
        // column) fit inside the 1150px workspace without a horizontal scrollbar.
        int[] widths = {80, 205, 130, 70, 100, 95, 55, 85, 85, 110, 115};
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

        // Button availability follows the selected row, so a role can only press
        // an action that the state machine would actually accept.
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });
        // Double-clicking a row opens its work log, so the history of a ticket is
        // one gesture away instead of a separate button press.
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    viewWorkLog(selectedOrNull());
                }
            }
        });

        service.addListener(this);
        refresh();
    }

    /** Concrete panels add their buttons here. */
    protected abstract void buildActions(JPanel actions);

    /**
     * Enables or disables the panel's action buttons from the currently selected
     * ticket. Called whenever the selection or the data changes.
     */
    protected abstract void updateActionStates();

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
        String keep = selectedTicketId();
        tableModel.setRows(loadRows());
        restoreSelection(keep);
        updateActionStates();
    }

    /** Remembers the selected ticket so a refresh does not discard the selection. */
    private String selectedTicketId() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.getTicketAt(row).getTicketId();
    }

    private void restoreSelection(String ticketId) {
        if (ticketId == null) {
            return;
        }
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (ticketId.equals(tableModel.getTicketAt(i).getTicketId())) {
                table.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    /** Called when the role window closes: stop receiving service notifications. */
    public final void detach() {
        service.removeListener(this);
    }

    /** Selected ticket or null; never shows a dialog (used by the enable/disable logic). */
    protected Ticket selectedOrNull() {
        int row = table.getSelectedRow();
        return row < 0 ? null : tableModel.getTicketAt(row);
    }

    protected Ticket selectedTicket() {
        Ticket t = selectedOrNull();
        if (t == null) {
            UiTheme.showInfo(this, "Please select a ticket in the table first.");
        }
        return t;
    }

    /**
     * Enables {@code action} only while the selected ticket is in one of the
     * allowed states; keeps the buttons in step with the state machine (e.g.
     * Close is unreachable until the ticket is RESOLVED).
     */
    protected static void enableFor(JButton action, Ticket selected, TicketStatus... allowed) {
        if (action == null) {
            return;
        }
        boolean on = selected != null;
        if (on) {
            on = false;
            for (TicketStatus s : allowed) {
                if (selected.getStatus() == s) {
                    on = true;
                    break;
                }
            }
        }
        action.setEnabled(on);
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
