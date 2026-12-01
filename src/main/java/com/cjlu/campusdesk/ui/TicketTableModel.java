package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.state.TicketStatus;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Table model that adapts the domain Ticket list to a Swing JTable. */
public final class TicketTableModel extends AbstractTableModel {

    private static final String[] COLS = {
            "ID", "Title", "Category", "Priority", "Status", "Building", "Room",
            "Reporter", "Assignee", "Created", "Flags"
    };
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final List<Ticket> rows = new ArrayList<>();

    public void setRows(List<Ticket> tickets) {
        rows.clear();
        if (tickets != null) {
            rows.addAll(tickets);
        }
        fireTableDataChanged();
    }

    public Ticket getTicketAt(int rowIndex) {
        return rows.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Ticket t = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> t.getTicketId();
            case 1 -> t.getTitle();
            case 2 -> t.getCategory() == null ? "-" : t.getCategory().getName();
            case 3 -> t.getPriority().getName();
            case 4 -> t.getStatus().name();
            case 5 -> t.getBuilding();
            case 6 -> t.getRoom();
            case 7 -> t.getReporterId();
            case 8 -> t.getAssigneeId() == null ? "-" : t.getAssigneeId();
            case 9 -> t.getCreatedAt().format(FMT);
            case 10 -> flags(t);
            default -> "";
        };
    }

    /**
     * One short flag column instead of a vague "SLA" cell: a CLOSED ticket shows
     * "closed", otherwise the cell lists the duplicate warning (BR-7) and whether
     * the category's resolve deadline has already passed (FR-12).
     */
    private String flags(Ticket t) {
        if (t.getStatus() == TicketStatus.CLOSED) {
            return "closed";
        }
        StringBuilder sb = new StringBuilder();
        if (t.isDuplicate()) {
            sb.append("duplicate");
        }
        SlaPolicy policy = resolvePolicy(t);
        if (policy != null && policy.isResolveBreached(t.getCreatedAt())) {
            if (sb.length() > 0) {
                sb.append(" + ");
            }
            sb.append("SLA breach");
        }
        return sb.length() == 0 ? "ok" : sb.toString();
    }

    private SlaPolicy resolvePolicy(Ticket t) {
        if (t.getCategory() == null || t.getCategory().getPolicies().isEmpty()) {
            return null;
        }
        return t.getCategory().getPolicies().get(0);
    }
}
