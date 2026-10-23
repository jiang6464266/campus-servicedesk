package com.cjlu.campusdesk.persistence;

/** Unchecked wrapper for JDBC failures so the GUI can show a clean message. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
