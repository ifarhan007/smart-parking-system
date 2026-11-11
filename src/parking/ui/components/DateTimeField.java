package parking.ui.components;

import java.awt.Dimension;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.border.EmptyBorder;

import parking.ui.Theme;

/** Date and time picker (arrow keys or the spinner change the selected part). */
public class DateTimeField extends JSpinner {

    public DateTimeField() {
        super(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
        setUI(new FlatSpinnerUI());
        JSpinner.DateEditor editor = new JSpinner.DateEditor(this, "EEE d MMM yyyy   HH:mm");
        setEditor(editor);
        editor.getTextField().setFont(Theme.plain(14));
        editor.getTextField().setBorder(new EmptyBorder(0, 4, 0, 0));
        editor.getTextField().setBackground(Theme.CARD);
        setBorder(new RoundBorder(6, 8));
        setBackground(Theme.CARD);
        setBackground(Theme.CARD);
        for (java.awt.Component c : getComponents()) {
            if (c instanceof JComponent) {
                ((JComponent) c).setOpaque(false);
            }
        }
    }

    public LocalDateTime getDateTime() {
        Date d = (Date) getValue();
        return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault()).withSecond(0).withNano(0);
    }

    public void setDateTime(LocalDateTime t) {
        setValue(Date.from(t.atZone(ZoneId.systemDefault()).toInstant()));
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width, 250), 40);
    }
}
