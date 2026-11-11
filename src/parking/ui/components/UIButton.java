package parking.ui.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

import parking.ui.Icons;
import parking.ui.Theme;

/** Rounded button in the theme colours, with hover and pressed states. */
public class UIButton extends JButton {

    public enum Variant { PRIMARY, SECONDARY, DANGER, SUCCESS, GHOST, DARK, AMBER }

    private final Variant variant;
    private final String iconName;

    public UIButton(String text, Variant variant) {
        this(text, variant, null);
    }

    public UIButton(String text, Variant variant, String iconName) {
        super(text);
        this.variant = variant;
        this.iconName = iconName;
        setFont(Theme.bold(14));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(9, 16, 9, 16));
        setIconTextGap(8);
        setForeground(textColor());
        updateIcon();
    }

    public static UIButton of(String text, Variant variant, String icon, ActionListener action) {
        UIButton b = new UIButton(text, variant, icon);
        b.addActionListener(action);
        return b;
    }

    private void updateIcon() {
        if (iconName != null) {
            Icon icon = Icons.get(iconName, 16, isEnabled() ? textColor() : Theme.FAINT);
            setIcon(icon);
            setDisabledIcon(Icons.get(iconName, 16, Theme.FAINT));
        }
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        updateIcon();
    }

    private Color textColor() {
        switch (variant) {
            case SECONDARY:
                return Theme.TEXT;
            case GHOST:
                return Theme.PRIMARY;
            case AMBER:
                return Theme.NAVY;
            default:
                return Color.WHITE;
        }
    }

    private Color baseColor() {
        switch (variant) {
            case PRIMARY: return Theme.PRIMARY;
            case DANGER: return Theme.RED;
            case SUCCESS: return Theme.GREEN;
            case DARK: return Theme.NAVY_2;
            case AMBER: return Theme.AMBER;
            case SECONDARY: return Color.WHITE;
            default: return new Color(0, 0, 0, 0);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(d.height, 40));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean hover = getModel().isRollover();
        boolean pressed = getModel().isPressed();
        Color bg = baseColor();
        if (!isEnabled()) {
            bg = variant == Variant.GHOST ? new Color(0, 0, 0, 0) : Theme.GREY_SOFT;
            setForeground(Theme.FAINT);
        } else {
            setForeground(textColor());
            if (variant == Variant.SECONDARY) {
                bg = pressed ? Theme.GREY_SOFT : hover ? new Color(0xF5F7FA) : Color.WHITE;
            } else if (variant == Variant.GHOST) {
                bg = pressed ? new Color(0xD6E2FF) : hover ? Theme.PRIMARY_SOFT : new Color(0, 0, 0, 0);
            } else if (pressed) {
                bg = bg.darker();
            } else if (hover) {
                bg = blend(bg, Color.BLACK, 0.10);
            }
        }
        g.setColor(bg);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        if (variant == Variant.SECONDARY && isEnabled()) {
            g.setColor(Theme.BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
        }
        g.dispose();
        super.paintComponent(g0);
    }

    private static Color blend(Color a, Color b, double t) {
        return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t),
                (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
                (int) (a.getBlue() * (1 - t) + b.getBlue() * t), a.getAlpha());
    }
}
