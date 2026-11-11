package parking.ui.components;

import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.JPasswordField;

import parking.ui.Theme;

public class UIPasswordField extends JPasswordField {

    public UIPasswordField(int columns) {
        super(columns);
        setFont(Theme.plain(14));
        setForeground(Theme.TEXT);
        setCaretColor(Theme.PRIMARY);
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

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(d.height, 40));
    }
}
