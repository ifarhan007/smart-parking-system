package parking.ui.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.border.AbstractBorder;

import parking.ui.Theme;

/** Rounded input border that turns blue while the field has focus. */
public class RoundBorder extends AbstractBorder {

    private final int padH;
    private final int padV;
    private Color errorColor;

    public RoundBorder(int padV, int padH) {
        this.padV = padV;
        this.padH = padH;
    }

    public void setError(Color errorColor) {
        this.errorColor = errorColor;
    }

    @Override
    public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean focus = c.hasFocus();
        g.setColor(errorColor != null ? errorColor : focus ? Theme.PRIMARY : Theme.BORDER);
        g.drawRoundRect(x, y, w - 1, h - 1, 12, 12);
        if (focus && errorColor == null) {
            g.setColor(new Color(47, 107, 255, 40));
            g.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 10, 10);
        }
        g.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(padV, padH, padV, padH);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(padV, padH, padV, padH);
        return insets;
    }
}
