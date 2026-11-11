package parking.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import parking.ui.Icons;
import parking.ui.Theme;

/** A short message that appears at the bottom of the window and fades away. */
public final class Toast extends JPanel {

    public enum Kind { SUCCESS, ERROR, INFO }

    private static Toast current;
    private final Color fill;
    private float alpha = 1f;

    private Toast(String message, Kind kind) {
        super(new FlowLayout(FlowLayout.LEFT, 10, 0));
        setOpaque(false);
        fill = kind == Kind.SUCCESS ? new Color(0x0F7A4C) : kind == Kind.ERROR ? new Color(0xC9353A) : Theme.NAVY_2;
        String icon = kind == Kind.SUCCESS ? "tick" : kind == Kind.ERROR ? "warning" : "clock";
        JLabel l = new JLabel("<html><body style='width:" + Math.min(520, 7 * message.length()) + "px'>"
                + escape(message) + "</body></html>", Icons.get(icon, 18, Color.WHITE), JLabel.LEFT);
        l.setIconTextGap(10);
        l.setForeground(Color.WHITE);
        l.setFont(Theme.bold(14));
        add(l);
        setBorder(new EmptyBorder(12, 16, 12, 18));
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void show(JRootPane root, String message, Kind kind) {
        JLayeredPane layer = root.getLayeredPane();
        if (current != null) {
            layer.remove(current);
        }
        Toast t = new Toast(message, kind);
        current = t;
        Dimension d = t.getPreferredSize();
        t.setBounds(layer.getWidth() - d.width - 26, layer.getHeight() - d.height - 22, d.width, d.height);
        layer.add(t, JLayeredPane.POPUP_LAYER);
        layer.revalidate();
        layer.repaint();
        int life = kind == Kind.ERROR ? 5200 : 3600;
        Timer fade = new Timer(40, null);
        fade.addActionListener(e -> {
            t.alpha -= 0.08f;
            if (t.alpha <= 0) {
                fade.stop();
                layer.remove(t);
                layer.repaint();
                if (current == t) {
                    current = null;
                }
            } else {
                t.repaint();
            }
        });
        Timer wait = new Timer(life, e -> fade.start());
        wait.setRepeats(false);
        wait.start();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, Math.max(0, alpha)));
        g.setColor(new Color(0, 0, 0, 40));
        g.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 16, 16);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 4, 16, 16);
        g.dispose();
    }

    @Override
    protected void paintChildren(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, Math.max(0, alpha)));
        super.paintChildren(g);
        g.dispose();
    }
}
