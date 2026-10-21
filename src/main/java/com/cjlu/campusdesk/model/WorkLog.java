package com.cjlu.campusdesk.model;

import java.time.LocalDateTime;

/**
 * An audit record attached to a ticket (Ticket 1 -- 1..* WorkLog, composition).
 * The authorId makes every state-changing action attributable (BR-6).
 */
public class WorkLog {
    private final String logId;
    private final String content;
    private final LocalDateTime timestamp;
    private final String action;
    private final String authorId;

    public WorkLog(String logId, String content, LocalDateTime timestamp, String action, String authorId) {
        this.logId = logId;
        this.content = content;
        this.timestamp = timestamp;
        this.action = action;
        this.authorId = authorId;
    }

    public String getLogId() {
        return logId;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getAction() {
        return action;
    }

    public String getAuthorId() {
        return authorId;
    }
}
