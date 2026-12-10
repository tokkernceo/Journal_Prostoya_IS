package ru.downtimejournal.ui;

import javax.swing.*;
import java.awt.*;

public final class UiTheme {
    public static final Color BACKGROUND = new Color(245, 247, 251);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXT = new Color(32, 42, 56);
    public static final Color MUTED = new Color(105, 118, 137);
    public static final Color ACCENT = new Color(43, 105, 190);
    public static final Color SELECTED = new Color(224, 238, 255);
    public static final Color BORDER = new Color(222, 228, 237);

    private UiTheme() { }

    public static void install() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) { }
        Font font = new Font("Segoe UI", Font.PLAIN, 13);
        UIManager.put("defaultFont", font);
        for (String key : new String[]{"Label.font", "Button.font", "ToggleButton.font", "TextField.font", "TextArea.font", "ComboBox.font", "Table.font", "TableHeader.font", "Menu.font", "MenuItem.font", "TabbedPane.font", "List.font"})
            UIManager.put(key, font);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("ComboBox.background", SURFACE);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", SELECTED);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.background", new Color(239, 243, 248));
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TabbedPane.selected", SURFACE);
    }
}
