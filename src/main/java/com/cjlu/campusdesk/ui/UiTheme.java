package com.cjlu.campusdesk.ui;

import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.awt.Font;

/** Central UI constants and look-and-feel setup (consistent styling). */
public final class UiTheme {
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font HEADING = new Font("SansSerif", Font.BOLD, 14);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 13);

    private UiTheme() {}

    /** Applies the system look and feel so the app matches the host OS. */
    public static void apply() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException
                 | IllegalAccessException | UnsupportedLookAndFeelException ignored) {
            // Fall back to Swing's built-in look and feel.
        }
        UIManager.put("Button.font", BODY);
        UIManager.put("Label.font", BODY);
        UIManager.put("Table.font", BODY);
        UIManager.put("TextField.font", BODY);
        UIManager.put("ComboBox.font", BODY);
    }

    public static void showError(java.awt.Component parent, String message) {
        javax.swing.JOptionPane.showMessageDialog(parent, message, "Error",
                javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(java.awt.Component parent, String message) {
        javax.swing.JOptionPane.showMessageDialog(parent, message, "Information",
                javax.swing.JOptionPane.INFORMATION_MESSAGE);
    }
}
