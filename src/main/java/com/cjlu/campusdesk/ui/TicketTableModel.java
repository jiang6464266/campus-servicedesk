package com.cjlu.campusdesk.ui;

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
            "Reporter", "Assignee", "Created", "SLA"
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
            case 10 -> statusLabel(t);
            default -> "";
        };
    }

    private String statusLabel(Ticket t) {
        if (t.getStatus() == TicketStatus.CLOSED) {
            return "closed";
        }
        return t.isDuplicate() ? "possible duplicate" : "normal";
    }
}
