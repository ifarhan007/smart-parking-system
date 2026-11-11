package parking.ui.components;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.JTextField;

import parking.ui.Theme;

/** Text field with a rounded border and grey placeholder text. */
public class UITextField extends JTextField {

    private String placeholder;

    public UITextField(String placeholder, int columns) {
        super(columns);
        this.placeholder = placeholder;
        setFont(Theme.plain(14));
        setForeground(Theme.TEXT);
        setCaretColor(Theme.PRIMARY);
        setBackground(Theme.CARD);
        setBorder(new RoundBorder(9, 12));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(d.height, 40));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (getText().isEmpty() && placeholder != null) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.FAINT);
            g.setFont(getFont());
            int y = (getHeight() - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent();
            g.drawString(placeholder, getInsets().left, y);
            g.dispose();
        }
    }
}
