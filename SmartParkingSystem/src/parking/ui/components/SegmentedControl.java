package parking.ui.components;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;

import javax.swing.JComponent;

import parking.dsa.DynamicArray;
import parking.ui.Theme;

/** A row of options where exactly one is selected (like iOS tabs). */
public class SegmentedControl extends JComponent {

    private final String[] options;
    private int selected;
    private final DynamicArray<IntConsumer> listeners = new DynamicArray<>();

    public SegmentedControl(String... options) {
        this.options = options;
        setFont(Theme.bold(13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                int i = Math.min(options.length - 1, Math.max(0, e.getX() * options.length / Math.max(1, getWidth())));
                setSelectedIndex(i);
            }
        });
    }

    public void addChangeListener(IntConsumer listener) {
        listeners.add(listener);
    }

    public int getSelectedIndex() {
        return selected;
    }

    public void setSelectedIndex(int i) {
        if (i == selected) {
            return;
        }
        selected = i;
        repaint();
        for (IntConsumer l : listeners) {
            l.accept(i);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int widest = 0;
        for (String o : options) {
            widest = Math.max(widest, fm.stringWidth(o));
        }
        return new Dimension((widest + 28) * options.length + 8, 40);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g.setColor(Theme.GREY_SOFT);
        g.fillRoundRect(0, 0, w, h, 14, 14);
        double seg = (w - 8) / (double) options.length;
        FontMetrics fm = g.getFontMetrics(getFont());
        g.setFont(getFont());
        for (int i = 0; i < options.length; i++) {
            int x = (int) Math.round(4 + i * seg);
            int sw = (int) Math.round(seg);
            if (i == selected) {
                g.setColor(new java.awt.Color(17, 21, 28, 18));
                g.fillRoundRect(x, 5, sw, h - 8, 10, 10);
                g.setColor(isEnabled() ? Theme.CARD : Theme.BORDER_SOFT);
                g.fillRoundRect(x, 4, sw, h - 9, 10, 10);
            }
            g.setColor(!isEnabled() ? Theme.FAINT : i == selected ? Theme.PRIMARY : Theme.MUTED);
            int tx = x + (sw - fm.stringWidth(options[i])) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(options[i], tx, ty);
        }
        g.dispose();
    }
}
