package parking.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import parking.model.SlotStatus;
import parking.ui.Theme;

/** Small rounded label, e.g. a status pill. */
public class Chip extends JLabel {

    private Color fill;

    public Chip(String text, Color fill, Color textColor) {
        super(text, SwingConstants.CENTER);
        this.fill = fill;
        setForeground(textColor);
        setFont(Theme.bold(12));
        setBorder(new EmptyBorder(3, 10, 3, 10));
        setOpaque(false);
    }

    public static Chip status(SlotStatus s) {
        return new Chip(s.getLabel(), Theme.statusSoft(s), Theme.statusText(s));
    }

    public void setColors(Color fill, Color text) {
        this.fill = fill;
        setForeground(text);
        repaint();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g.dispose();
        super.paintComponent(g0);
    }
}
