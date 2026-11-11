package parking.ui.components;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** A panel with rounded corners, an optional hairline border and a soft shadow (card). */
public class RoundedPanel extends JPanel {

    private Color fill;
    private Color borderColor;
    private final int radius;
    private boolean shadow;

    public RoundedPanel(LayoutManager layout, Color fill, int radius) {
        super(layout);
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
    }

    /** A white card with border, shadow and padding. */
    public static RoundedPanel card(LayoutManager layout, int padding) {
        RoundedPanel p = new RoundedPanel(layout, parking.ui.Theme.CARD, 16);
        p.setBorderColor(parking.ui.Theme.BORDER_SOFT);
        p.setShadow(true);
        p.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return p;
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setShadow(boolean shadow) {
        this.shadow = shadow;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (shadow) {
            for (int i = 0; i < 3; i++) {
                g.setColor(new Color(17, 21, 28, 7 - i * 2));
                g.fillRoundRect(i, 2 + i, w - 2 * i, h - 2 - i, radius + 2, radius + 2);
            }
        }
        g.setColor(fill);
        g.fillRoundRect(0, 0, w - 1, h - (shadow ? 2 : 1), radius, radius);
        if (borderColor != null) {
            g.setColor(borderColor);
            g.drawRoundRect(0, 0, w - 1, h - (shadow ? 2 : 1), radius, radius);
        }
        g.dispose();
        super.paintComponent(g0);
    }
}
