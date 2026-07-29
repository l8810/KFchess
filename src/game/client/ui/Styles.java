package game.client.ui;

import game.view.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * Swing half of {@link Theme}: applies the same palette and type scale to the windows
 * around the rendered board, so the login screen, room dialog and game chrome read as one
 * product rather than a themed canvas sitting inside a default grey frame.
 */
public final class Styles {

    private Styles() {}

    /** Preferred UI face, falling back to the platform sans if it is not installed. */
    private static final String FAMILY = pickFamily("Segoe UI", "Inter", "Helvetica Neue");

    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 19);
    public static final Font SUBTITLE = new Font(FAMILY, Font.PLAIN, 13);
    public static final Font BODY = new Font(FAMILY, Font.PLAIN, 13);
    public static final Font BUTTON = new Font(FAMILY, Font.BOLD, 13);
    public static final Font BANNER = new Font(FAMILY, Font.BOLD, 15);

    private static String pickFamily(String... candidates) {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : candidates) {
            if (Arrays.asList(installed).contains(candidate)) return candidate;
        }
        return Font.SANS_SERIF;
    }

    /** Page-level surface: the window background everything else sits on. */
    public static <T extends JComponent> T page(T component) {
        component.setOpaque(true);
        component.setBackground(Theme.BACKGROUND);
        return component;
    }

    /** Raised panel with a hairline border and interior padding. */
    public static <T extends JComponent> T card(T component, int padding) {
        component.setOpaque(true);
        component.setBackground(Theme.SURFACE);
        component.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(padding, padding, padding, padding)));
        return component;
    }

    public static JLabel title(JLabel label) {
        label.setFont(TITLE);
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel body(JLabel label) {
        label.setFont(BODY);
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel muted(JLabel label) {
        label.setFont(SUBTITLE);
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    /** Solid accent button for the one action a screen is really about. */
    public static JButton primary(JButton button) {
        return flat(button, Theme.ACCENT, Theme.BACKGROUND, Theme.ACCENT);
    }

    /** Quieter button for everything alongside the primary one. */
    public static JButton secondary(JButton button) {
        return flat(button, Theme.SURFACE_ALT, Theme.TEXT, Theme.BORDER);
    }

    private static JButton flat(JButton button, Color background, Color foreground, Color border) {
        button.setFont(BUTTON);
        button.setForeground(foreground);
        button.setBackground(background);
        button.setOpaque(true);
        button.setFocusPainted(false);
        // Swing's native button border repaints over the background on Windows; replacing it
        // outright is the only way a flat fill survives.
        button.setBorderPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(border, 1, true),
            BorderFactory.createEmptyBorder(7, 18, 7, 18)));
        return button;
    }

    public static JTextField field(JTextField field) {
        field.setFont(BODY);
        field.setForeground(Theme.TEXT);
        field.setBackground(Theme.SURFACE_ALT);
        field.setCaretColor(Theme.ACCENT);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return field;
    }
}
