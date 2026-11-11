package parking.ui.components;

import java.awt.Dimension;

import javax.swing.JComponent;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;

import parking.ui.Theme;

/** Number spinner with the app's rounded border. */
public class SpinnerField extends JSpinner {

    public SpinnerField(SpinnerNumberModel model) {
        super(model);
        setUI(new FlatSpinnerUI());
        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) getEditor();
        editor.getTextField().setFont(Theme.plain(14));
        editor.getTextField().setBorder(new EmptyBorder(0, 4, 0, 0));
        editor.getTextField().setBackground(Theme.CARD);
        editor.getTextField().setHorizontalAlignment(javax.swing.JTextField.LEFT);
        setBorder(new RoundBorder(6, 8));
        setBackground(Theme.CARD);
        for (java.awt.Component c : getComponents()) {
            if (c instanceof JComponent) {
                ((JComponent) c).setOpaque(false);
            }
        }
    }

    public int intValue() {
        return ((Number) getValue()).intValue();
    }

    public double doubleValue() {
        return ((Number) getValue()).doubleValue();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(d.width, 120), 40);
    }
}
