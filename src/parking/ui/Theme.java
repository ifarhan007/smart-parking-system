package parking.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

import parking.model.SlotStatus;

/**
 * Colours and fonts taken from the project presentation:
 * dark navy title slides, light grey content slides, a strong blue primary,
 * and amber / green / red / purple for the icon circles.
 */
public final class Theme {

    // ----- from the slides -----
    public static final Color NAVY = new Color(0x11151C);          // dark slide background
    public static final Color NAVY_2 = new Color(0x1E2530);        // dark cards
    public static final Color NAVY_3 = new Color(0x2A3341);        // hover on dark
    public static final Color BG = new Color(0xEEF1F5);            // light slide background
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xDDE1E7);
    public static final Color BORDER_SOFT = new Color(0xE9ECF1);
    public static final Color TEXT = new Color(0x11151C);
    public static final Color MUTED = new Color(0x667085);
    public static final Color FAINT = new Color(0x8A8F98);
    public static final Color ON_DARK = new Color(0xE7EAF0);
    public static final Color ON_DARK_MUTED = new Color(0x9AA3B2);

    public static final Color PRIMARY = new Color(0x2F6BFF);
    public static final Color PRIMARY_DARK = new Color(0x2456D6);
    public static final Color PRIMARY_SOFT = new Color(0xE8EFFF);
    public static final Color AMBER = new Color(0xFFC83D);
    public static final Color AMBER_TEXT = new Color(0x9A6700);
    public static final Color AMBER_SOFT = new Color(0xFFF4D6);
    public static final Color GREEN = new Color(0x13A463);
    public static final Color GREEN_TEXT = new Color(0x0E7A4A);
    public static final Color GREEN_SOFT = new Color(0xE2F5EB);
    public static final Color RED = new Color(0xE5484D);
    public static final Color RED_TEXT = new Color(0xB4232A);
    public static final Color RED_SOFT = new Color(0xFDE8E8);
    public static final Color PURPLE = new Color(0x7B5CF7);
    public static final Color PURPLE_SOFT = new Color(0xEFEBFE);
    public static final Color GREY = new Color(0x9AA1AC);
    public static final Color GREY_SOFT = new Color(0xECEEF1);

    public static final String FAMILY = pickFamily();

    private Theme() {
    }

    private static String pickFamily() {
        List<String> installed = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : new String[]{"Segoe UI", "Inter", "Helvetica Neue", "Calibri", "Arial"}) {
            if (installed.contains(f)) {
                return f;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, Math.round(size));
    }

    public static Font plain(float size) {
        return font(Font.PLAIN, size);
    }

    public static Font bold(float size) {
        return font(Font.BOLD, size);
    }

    public static Font mono(float size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, Math.round(size));
    }

    public static Color statusColor(SlotStatus s) {
        switch (s) {
            case AVAILABLE: return GREEN;
            case RESERVED: return AMBER;
            case OCCUPIED: return RED;
            default: return GREY;
        }
    }

    public static Color statusSoft(SlotStatus s) {
        switch (s) {
            case AVAILABLE: return GREEN_SOFT;
            case RESERVED: return AMBER_SOFT;
            case OCCUPIED: return RED_SOFT;
            default: return GREY_SOFT;
        }
    }

    public static Color statusText(SlotStatus s) {
        switch (s) {
            case AVAILABLE: return GREEN_TEXT;
            case RESERVED: return AMBER_TEXT;
            case OCCUPIED: return RED_TEXT;
            default: return MUTED;
        }
    }

    /** Sets Swing defaults so standard components match the theme. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // default look and feel is fine
        }
        FontUIResource base = new FontUIResource(plain(14));
        for (String key : new String[]{"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "List.font", "Spinner.font", "TextArea.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "ToolTip.font", "RadioButton.font",
                "CheckBox.font", "FormattedTextField.font", "TabbedPane.font", "Menu.font", "MenuItem.font"}) {
            UIManager.put(key, base);
        }
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("OptionPane.background", new ColorUIResource(CARD));
        UIManager.put("Viewport.background", new ColorUIResource(CARD));
        UIManager.put("Label.foreground", new ColorUIResource(TEXT));
        UIManager.put("Table.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("Table.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("List.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("ToolTip.background", new ColorUIResource(NAVY));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ComboBox.background", new ColorUIResource(CARD));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXT));
        UIManager.put("ScrollBar.width", 10);
    }
}
