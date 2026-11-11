package parking.ui.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JToggleButton;

import parking.ui.Theme;

/** A selectable bay "chip" in the reservation form. */
public class BayChoice extends JToggleButton {

    private final String bayId;
    private final String caption;
    private final boolean free;
    private final boolean nearest;

    public BayChoice(String bayId, String caption, boolean free, boolean nearest) {
        this.bayId = bayId;
        this.caption = caption;
        this.free = free;
        this.nearest = nearest;
        setPreferredSize(new Dimension(92, 58));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(free ? "Free for the chosen time" : "Already booked or closed for the chosen time");
    }

    public String getBayId() {
        return bayId;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        boolean sel = isSelected();
        Color fill = sel ? (free ? Theme.PRIMARY : Theme.RED) : free ? Theme.CARD : Theme.GREY_SOFT;
        g.setColor(fill);
        g.fillRoundRect(0, 0, w, h, 14, 14);
        g.setStroke(new BasicStroke(nearest && !sel ? 2f : 1f));
        g.setColor(sel ? fill : nearest ? Theme.GREEN : getModel().isRollover() ? Theme.PRIMARY : Theme.BORDER);
        g.drawRoundRect(0, 0, w, h, 14, 14);
        g.setFont(Theme.bold(15));
        g.setColor(sel ? Color.WHITE : free ? Theme.TEXT : Theme.FAINT);
        g.drawString(bayId, 12, 25);
        g.setFont(Theme.plain(11));
        g.setColor(sel ? new Color(255, 255, 255, 210) : nearest ? Theme.GREEN_TEXT : Theme.MUTED);
        g.drawString(caption, 12, 44);
        g.dispose();
    }
}
