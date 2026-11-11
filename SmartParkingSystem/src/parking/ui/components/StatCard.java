package parking.ui.components;

import java.awt.BorderLayout;
import java.awt.Color;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import parking.ui.Theme;

/** Dashboard tile: icon badge, big number, label and a small caption. */
public class StatCard extends RoundedPanel {

    private final JLabel value = new JLabel();
    private final JLabel caption = new JLabel();

    public StatCard(String label, String iconName, Color accent, Color soft) {
        super(new BorderLayout(14, 0), Theme.CARD, 16);
        setBorderColor(Theme.BORDER_SOFT);
        setShadow(true);
        setBorder(new EmptyBorder(16, 16, 16, 16));
        add(new IconBadge(iconName, soft, accent, 44), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(label);
        title.setFont(Theme.plain(13));
        title.setForeground(Theme.MUTED);
        value.setFont(Theme.bold(24));
        value.setForeground(Theme.TEXT);
        caption.setFont(Theme.plain(12));
        caption.setForeground(Theme.FAINT);
        text.add(title);
        text.add(value);
        text.add(caption);
        add(text, BorderLayout.CENTER);
    }

    public void set(String valueText, String captionText) {
        value.setText(valueText);
        caption.setText(captionText);
    }
}
