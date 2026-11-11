package parking.ui.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import parking.ui.Theme;

/** A simple vertical bar chart with value labels on top of each bar. */
public class BarChart extends JComponent {

    private String[] labels = new String[0];
    private double[] values = new double[0];
    private String[] valueText = new String[0];
    private Color[] colors = new Color[0];

    public BarChart() {
        setPreferredSize(new Dimension(400, 220));
    }

    public void setData(String[] labels, double[] values, String[] valueText, Color[] colors) {
        this.labels = labels;
        this.values = values;
        this.valueText = valueText;
        this.colors = colors;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int n = values.length;
        if (n == 0) {
            g.dispose();
            return;
        }
        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        if (max <= 0) {
            max = 1;
        }
        int top = 24;
        int bottom = getHeight() - 26;
        int chartH = bottom - top;
        double slot = getWidth() / (double) n;
        int barW = (int) Math.min(56, slot * 0.58);
        g.setColor(Theme.BORDER_SOFT);
        g.drawLine(0, bottom, getWidth(), bottom);
        for (int i = 0; i < n; i++) {
            int bh = (int) Math.round(values[i] / max * chartH);
            int x = (int) (i * slot + (slot - barW) / 2);
            g.setColor(colors.length > i ? colors[i] : Theme.PRIMARY);
            if (bh > 0) {
                g.fillRoundRect(x, bottom - bh, barW, bh, 8, 8);
                g.fillRect(x, bottom - Math.min(bh, 4), barW, Math.min(bh, 4));
            }
            g.setFont(Theme.bold(11));
            g.setColor(Theme.TEXT);
            FontMetrics fm = g.getFontMetrics();
            String vt = valueText.length > i ? valueText[i] : "";
            g.drawString(vt, x + (barW - fm.stringWidth(vt)) / 2, bottom - bh - 6);
            g.setFont(Theme.plain(11));
            g.setColor(Theme.MUTED);
            fm = g.getFontMetrics();
            String lb = labels[i];
            g.drawString(lb, (int) (i * slot + (slot - fm.stringWidth(lb)) / 2), bottom + 17);
        }
        g.dispose();
    }
}
