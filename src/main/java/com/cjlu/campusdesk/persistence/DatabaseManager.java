package com.cjlu.campusdesk.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton that owns the single Apache Derby EMBEDDED connection factory and
 * creates the schema on first use.
 *
 * <p>Design pattern: <b>Singleton</b>. There is exactly one instance per JVM,
 * obtained through {@link #getInstance()}. No database service is started and
 * no manual setup is required: the embedded engine runs inside this process and
 * the catalog is created by {@link #initialiseSchema()} on first launch.
 *
 * <p>The JDBC URL can be overridden (via {@link #configure(String, String, String)})
 * so tests can run against a fresh in-memory database while the shipped app
 * uses an on-disk embedded database under {@code ./data/}.
 */
public final class DatabaseManager {

    private static volatile DatabaseManager instance;

    private final String url;
    private final String user;
    private final String password;
    private boolean schemaReady;

    private DatabaseManager(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /** Lazily creates the one shared instance using the on-disk embedded DB. */
    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager(
                            "jdbc:derby:data/campusdb;create=true", "app", "app");
                }
            }
        }
        return instance;
    }

    /**
     * Replaces the configuration. Intended for tests (in-memory DB) before the
     * first connection is opened; calling it mid-run is safe because connections
     * are created fresh per operation.
     */
    public static synchronized void configure(String url, String user, String password) {
        instance = new DatabaseManager(url, user, password);
    }

    /** Opens a new JDBC connection to the embedded database. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Creates all tables if they do not exist. Safe to call repeatedly. */
    public synchronized void initialiseSchema() throws SQLException {
        if (schemaReady) {
            return;
        }
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE CATEGORIES ("
                    + "CATEGORY_ID VARCHAR(32) PRIMARY KEY, "
                    + "NAME VARCHAR(80) NOT NULL, "
                    + "DESCRIPTION VARCHAR(200), "
                    + "RESPONSE_HOURS INTEGER NOT NULL, "
                    + "RESOLVE_HOURS INTEGER NOT NULL)");
            s.execute("CREATE TABLE USERS ("
                    + "USER_ID VARCHAR(32) PRIMARY KEY, "
                    + "ROLE VARCHAR(32) NOT NULL, "
                    + "NAME VARCHAR(80) NOT NULL, "
                    + "PHONE VARCHAR(40), "
                    + "STUDENT_ID VARCHAR(40), "
                    + "MAJOR VARCHAR(80), "
                    + "STAFF_ID VARCHAR(40), "
                    + "DEPARTMENT VARCHAR(80), "
                    + "ADMIN_LEVEL INTEGER)");
            s.execute("CREATE TABLE TICKETS ("
                    + "TICKET_ID VARCHAR(32) PRIMARY KEY, "
                    + "TITLE VARCHAR(200) NOT NULL, "
                    + "DESCRIPTION VARCHAR(2000), "
                    + "CATEGORY_ID VARCHAR(32), "
                    + "PRIORITY VARCHAR(16) NOT NULL, "
                    + "STATUS VARCHAR(16) NOT NULL, "
                    + "BUILDING VARCHAR(80), "
                    + "ROOM VARCHAR(40), "
                    + "REPORTER_ID VARCHAR(32), "
                    + "ASSIGNEE_ID VARCHAR(32), "
                    + "CREATED_AT TIMESTAMP NOT NULL, "
                    + "IS_DUPLICATE BOOLEAN NOT NULL DEFAULT FALSE)");
            s.execute("CREATE TABLE WORKLOGS ("
                    + "LOG_ID VARCHAR(64) PRIMARY KEY, "
                    + "TICKET_ID VARCHAR(32) NOT NULL, "
                    + "CONTENT VARCHAR(1000), "
                    + "ACTION VARCHAR(32), "
                    + "AUTHOR_ID VARCHAR(32), "
                    + "LOGGED_AT TIMESTAMP NOT NULL)");
            s.execute("CREATE INDEX IDX_TICKETS_STATUS ON TICKETS(STATUS)");
            schemaReady = true;
        } catch (SQLException e) {
            // Derby reports X0Y32 when a table already exists. Treat that as
            // success so repeated launches never fail.
            if ("X0Y32".equals(e.getSQLState())) {
                schemaReady = true;
            } else {
                throw e;
            }
        }
    }

    public String getUrl() {
        return url;
    }
}
