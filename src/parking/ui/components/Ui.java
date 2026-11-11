package parking.ui.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import parking.ui.Theme;

/** Small layout and label helpers used by every screen. */
public final class Ui {

    private Ui() {
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) {
        return label(text, Theme.bold(17), Theme.TEXT);
    }

    public static JLabel muted(String text) {
        return label(text, Theme.plain(13), Theme.MUTED);
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = label(text, Theme.bold(12), Theme.MUTED);
        l.setBorder(new javax.swing.border.EmptyBorder(0, 2, 6, 0));
        return l;
    }

    /** Vertical stack, children left-aligned. */
    public static JPanel vbox(Component... children) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (Component c : children) {
            add(p, c);
        }
        return p;
    }

    public static void add(JPanel vbox, Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        vbox.add(c);
    }

    /** Horizontal row, left-aligned, with a gap. */
    public static JPanel row(int gap, Component... children) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        p.setOpaque(false);
        p.setBorder(new javax.swing.border.EmptyBorder(0, -gap, 0, 0));   // no gap before the first item
        for (Component c : children) {
            p.add(c);
        }
        return p;
    }

    public static JPanel rowRight(int gap, Component... children) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, gap, 0));
        p.setOpaque(false);
        p.setBorder(new javax.swing.border.EmptyBorder(0, 0, 0, -gap));   // no gap after the last item
        for (Component c : children) {
            p.add(c);
        }
        return p;
    }

    /** Label above a field. */
    public static JPanel field(String label, JComponent input) {
        JPanel p = vbox(fieldLabel(label), input);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, input.getPreferredSize().height));
        return p;
    }

    public static Component gap(int h) {
        return Box.createVerticalStrut(h);
    }

    public static Component hgap(int w) {
        return Box.createHorizontalStrut(w);
    }

    /** Cards stacked at the top with 16 px gaps; 'fill' (may be null) takes the remaining height. */
    public static JPanel column(JComponent fill, JComponent... top) {
        JPanel stack = vbox();
        for (int i = 0; i < top.length; i++) {
            add(stack, top[i]);
            if (i < top.length - 1 || fill != null) {
                add(stack, gap(16));
            }
        }
        JPanel p = new JPanel(new java.awt.BorderLayout());
        p.setOpaque(false);
        p.add(stack, java.awt.BorderLayout.NORTH);
        if (fill != null) {
            p.add(fill, java.awt.BorderLayout.CENTER);
        }
        return p;
    }

    /** Lets GridBag weights decide the size (instead of the content's preferred size). */
    public static <T extends JComponent> T flex(T c) {
        c.setPreferredSize(new Dimension(80, 80));
        c.setMinimumSize(new Dimension(80, 80));
        return c;
    }

    public static GridBagConstraints gbc(int x, int y, int w, int h, double wx, double wy) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = w;
        c.gridheight = h;
        c.weightx = wx;
        c.weighty = wy;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, 16, 16);
        return c;
    }

    /** Fixed width for a component (keeps forms tidy). */
    public static <T extends JComponent> T width(T c, int w) {
        Dimension d = new Dimension(w, c.getPreferredSize().height);
        c.setPreferredSize(d);
        c.setMaximumSize(d);
        return c;
    }
}
