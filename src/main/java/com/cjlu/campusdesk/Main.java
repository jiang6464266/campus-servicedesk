package com.cjlu.campusdesk;

import com.cjlu.campusdesk.model.Category;
import com.cjlu.campusdesk.model.Ticket;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.persistence.CategoryDao;
import com.cjlu.campusdesk.persistence.DatabaseManager;
import com.cjlu.campusdesk.persistence.TicketDao;
import com.cjlu.campusdesk.persistence.UserDao;
import com.cjlu.campusdesk.service.TicketService;
import com.cjlu.campusdesk.ui.LoginFrame;
import com.cjlu.campusdesk.ui.UiTheme;
import com.cjlu.campusdesk.util.SeedData;

import java.sql.SQLException;
import java.util.List;

/**
 * Application entry point for Project 2.
 *
 * <p>Sets up the embedded Derby database, creates the schema, seeds reference
 * data on first launch and hands control to the Swing GUI. Everything happens
 * automatically: no database service, no config file and no manual steps are
 * needed to run the program.
 */
public final class Main {

    private Main() {
        // utility class
    }

    public static void main(String[] args) {
        UiTheme.apply();

        DatabaseManager db = DatabaseManager.getInstance();
        try {
            db.initialiseSchema();
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(null,
                    "Could not initialise the database: " + e.getMessage(),
                    "Startup error", javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }

        CategoryDao categoryDao = new CategoryDao(db);
        UserDao userDao = new UserDao(db);
        TicketDao ticketDao = new TicketDao(db, categoryDao);
        TicketService service = new TicketService(ticketDao, categoryDao, userDao);

        seedIfNeeded(categoryDao, userDao, ticketDao);

        LoginFrame.launch(service);
    }

    /** Seeds categories, users and a small demo backlog only on the very first run. */
    private static void seedIfNeeded(CategoryDao categoryDao, UserDao userDao, TicketDao ticketDao) {
        if (categoryDao.isEmpty()) {
            for (Category c : SeedData.buildCategories()) {
                categoryDao.save(c);
            }
        }
        if (userDao.isEmpty()) {
            for (User u : SeedData.buildUsers()) {
                userDao.save(u);
            }
        }
        if (ticketDao.isEmpty()) {
            List<Category> cats = categoryDao.findAll();
            for (Ticket t : SeedData.buildSampleTickets(cats, "U-STU-1", "U-STF-1", "U-ADM-1")) {
                ticketDao.save(t);
            }
        }
    }
}
