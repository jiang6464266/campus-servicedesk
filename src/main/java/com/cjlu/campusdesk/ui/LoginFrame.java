package com.cjlu.campusdesk.ui;

import com.cjlu.campusdesk.model.Administrator;
import com.cjlu.campusdesk.model.MaintenanceStaff;
import com.cjlu.campusdesk.model.Student;
import com.cjlu.campusdesk.model.User;
import com.cjlu.campusdesk.service.TicketService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Login window. The Project 1 system used role-based login with no passwords;
 * Project 2 keeps that business rule but adds a real GUI, listing the actual
 * seeded accounts loaded from Derby so the user picks who they are.
 */
public final class LoginFrame extends JFrame {

    private final TicketService service;
    private final JComboBox<User> userBox = new JComboBox<>();

    public LoginFrame(TicketService service) {
        super("Campus Service Desk - Login");
        this.service = service;
        buildUi();
        reloadUsers();
        setSize(460, 260);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        JLabel title = new JLabel("Campus Service Desk", JLabel.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel sub = new JLabel("Maintenance ticket system - Project 2", JLabel.CENTER);
        sub.setFont(UiTheme.BODY);
        JPanel north = new JPanel(new java.awt.GridLayout(2, 1));
        north.add(title);
        north.add(sub);
        root.add(north, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Select your account"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.gridx = 0; g.gridy = 0;
        form.add(new JLabel("User:"), g);
        g.gridx = 1; g.gridy = 0; g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        form.add(userBox, g);
        root.add(form, BorderLayout.CENTER);

        JButton login = new JButton("Login");
        login.setFont(UiTheme.HEADING);
        login.addActionListener(e -> doLogin());
        JPanel south = new JPanel();
        south.add(login);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void reloadUsers() {
        User keep = (User) userBox.getSelectedItem();
        userBox.removeAllItems();
        List<User> users = service.getUsers();
        users.sort((a, b) -> a.getRole().compareTo(b.getRole()));
        for (User u : users) {
            userBox.addItem(u);
        }
        if (keep != null) {
            userBox.setSelectedItem(keep);
        }
    }

    private void doLogin() {
        User u = (User) userBox.getSelectedItem();
        if (u == null) {
            UiTheme.showError(this, "No account available. Restart the app to reseed data.");
            return;
        }
        BasePanel panel;
        if (u instanceof Student s) {
            panel = new StudentPanel(service, s);
        } else if (u instanceof MaintenanceStaff st) {
            panel = new StaffPanel(service, st);
        } else if (u instanceof Administrator a) {
            panel = new AdminPanel(service, a);
        } else {
            UiTheme.showError(this, "Unsupported user role.");
            return;
        }
        JFrame workspace = new JFrame("Campus Service Desk - " + u.getRole()
                + " (" + u.getName() + ")");
        workspace.setContentPane(panel);
        // Use the content's preferred size but never smaller than a usable
        // workspace, and clamp to the screen so 1024px-wide displays work
        // without dragging or resizing.
        workspace.setMinimumSize(new Dimension(900, 560));
        workspace.pack();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        Dimension size = workspace.getSize();
        workspace.setSize(Math.min(Math.max(size.width, 900), screen.width - 40),
                Math.min(Math.max(size.height, 560), screen.height - 80));
        workspace.setLocationRelativeTo(this);
        workspace.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        workspace.setVisible(true);
        setVisible(false);
        // When the workspace closes, unregister its observer and bring login back.
        workspace.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                panel.detach();
                reloadUsers();
                setVisible(true);
            }
        });
    }

    public static void launch(TicketService service) {
        SwingUtilities.invokeLater(() -> new LoginFrame(service).setVisible(true));
    }
}
