package parking.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.Icon;
import javax.swing.JComponent;

/** One entry in the dark sidebar. */
public class NavItem extends JComponent {

    final String screenId;
    final boolean supervisorOnly;
    private final String text;
    private final String iconName;
    private boolean selected;
    private boolean hover;
    private String badge;

    public NavItem(String screenId, String text, String iconName, boolean supervisorOnly, Runnable onClick) {
        this.screenId = screenId;
        this.text = text;
        this.iconName = iconName;
        this.supervisorOnly = supervisorOnly;
        setPreferredSize(new Dimension(220, 42));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }
        });
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    public void setBadge(String badge) {
        this.badge = badge;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (selected) {
            g.setColor(Theme.PRIMARY);
            g.fillRoundRect(12, 3, getWidth() - 24, getHeight() - 6, 12, 12);
        } else if (hover) {
            g.setColor(Theme.NAVY_3);
            g.fillRoundRect(12, 3, getWidth() - 24, getHeight() - 6, 12, 12);
        }
        Color fg = selected ? Color.WHITE : Theme.ON_DARK_MUTED;
        Icon icon = Icons.get(iconName, 18, selected ? Color.WHITE : hover ? Theme.ON_DARK : Theme.ON_DARK_MUTED);
        icon.paintIcon(this, g, 26, (getHeight() - 18) / 2);
        g.setFont(selected ? Theme.bold(14) : Theme.plain(14));
        g.setColor(selected || hover ? Color.WHITE : fg);
        int ty = (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
        g.drawString(text, 56, ty);
        if (badge != null && !badge.isEmpty()) {
            g.setFont(Theme.bold(11));
            int bw = Math.max(20, g.getFontMetrics().stringWidth(badge) + 12);
            int bx = getWidth() - 24 - bw;
            g.setColor(selected ? Color.WHITE : Theme.AMBER);
            g.fillRoundRect(bx, (getHeight() - 20) / 2, bw, 20, 20, 20);
            g.setColor(selected ? Theme.PRIMARY : Theme.NAVY);
            g.drawString(badge, bx + (bw - g.getFontMetrics().stringWidth(badge)) / 2,
                    (getHeight() - 20) / 2 + 14);
        }
        g.dispose();
    }
}
