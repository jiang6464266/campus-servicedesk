package com.cjlu.campusdesk;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.SlaPolicy;
import com.cjlu.campusdesk.persistence.CategoryDao;
import com.cjlu.campusdesk.persistence.DatabaseManager;
import com.cjlu.campusdesk.persistence.UserDao;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.util.SeedData;

import java.sql.Connection;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/** Shared fixture: a fresh in-memory Derby database per test class. */
public final class TestSupport {

    private static final AtomicInteger DB_COUNTER = new AtomicInteger();

    private TestSupport() {}

    public static Fixture fresh() {
        // Class.forName is unnecessary: jdbc autoloading finds the driver.
        String url = "jdbc:derby:memory:p2test" + DB_COUNTER.incrementAndGet() + ";create=true";
        DatabaseManager.configure(url, "app", "app");
        DatabaseManager db = DatabaseManager.getInstance();
        try {
            db.initialiseSchema();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        CategoryDao categoryDao = new CategoryDao(db);
        UserDao userDao = new UserDao(db);
        for (Category c : SeedData.buildCategories()) {
            categoryDao.save(c);
        }
        for (var u : SeedData.buildUsers()) {
            userDao.save(u);
        }
        return new Fixture(db, new TicketService(
                new com.cjlu.campusdesk.persistence.TicketDao(db, categoryDao),
                categoryDao, userDao));
    }

    public static final class Fixture {
        public final DatabaseManager db;
        public final TicketService service;

        Fixture(DatabaseManager db, TicketService service) {
            this.db = db;
            this.service = service;
        }

        public void exec(String sql) {
            try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
                s.execute(sql);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
