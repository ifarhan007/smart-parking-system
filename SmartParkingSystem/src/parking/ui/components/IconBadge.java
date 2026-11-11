package parking.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;
import javax.swing.JComponent;

import parking.ui.Icons;

/** An icon inside a coloured rounded square - the motif used on the slides. */
public class IconBadge extends JComponent {

    private final int size;
    private Color fill;
    private Icon icon;

    public IconBadge(String iconName, Color fill, Color iconColor, int size) {
        this.size = size;
        this.fill = fill;
        this.icon = Icons.get(iconName, (int) (size * 0.55), iconColor);
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
    }

    public void set(String iconName, Color fill, Color iconColor) {
        this.fill = fill;
        this.icon = Icons.get(iconName, (int) (size * 0.55), iconColor);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(0, 0, size, size, size / 2, size / 2);
        icon.paintIcon(this, g, (size - icon.getIconWidth()) / 2, (size - icon.getIconHeight()) / 2);
        g.dispose();
    }
}
