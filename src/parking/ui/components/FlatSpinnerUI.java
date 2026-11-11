package parking.ui.components;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.plaf.basic.BasicSpinnerUI;

import parking.ui.Theme;

/** Spinner with small flat chevron buttons instead of the old 3D arrows. */
public class FlatSpinnerUI extends BasicSpinnerUI {

    @Override
    protected Component createNextButton() {
        return chevron(true);
    }

    @Override
    protected Component createPreviousButton() {
        return chevron(false);
    }

    private Component chevron(boolean up) {
        JButton b = new JButton() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isRollover() ? Theme.PRIMARY : Theme.MUTED);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                if (up) {
                    g.drawPolyline(new int[]{cx - 4, cx, cx + 4}, new int[]{cy + 2, cy - 2, cy + 2}, 3);
                } else {
                    g.drawPolyline(new int[]{cx - 4, cx, cx + 4}, new int[]{cy - 2, cy + 2, cy - 2}, 3);
                }
                g.dispose();
            }
        };
        b.setPreferredSize(new Dimension(22, 14));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (up) {
            installNextButtonListeners(b);
        } else {
            installPreviousButtonListeners(b);
        }
        return b;
    }
}
