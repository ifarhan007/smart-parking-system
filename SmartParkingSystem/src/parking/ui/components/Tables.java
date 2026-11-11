package parking.ui.components;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import parking.ui.Theme;

/** Helpers that make a JTable look like the rest of the app. */
public final class Tables {

    private Tables() {
    }

    /** A read-only table model. */
    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(38);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setBackground(Theme.CARD);
        t.setFont(Theme.plain(13));
        t.setForeground(Theme.TEXT);
        t.setDefaultRenderer(Object.class, new StripedRenderer());
        t.setAutoCreateRowSorter(false);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 36));
        h.setDefaultRenderer(new HeaderRenderer());
        return t;
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.CARD);
        sp.setBackground(Theme.CARD);
        sp.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollBarUI());
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.setOpaque(false);
        return sp;
    }

    /** Uses a pill renderer for one column; cell text is looked up in the colour function. */
    public static void chipColumn(JTable t, int column, ChipStyle style) {
        t.getColumnModel().getColumn(column).setCellRenderer(new ChipRenderer(style));
    }

    /** Value in column 0 of the selected row (used to keep the selection across refreshes). */
    public static Object selectedKey(JTable t) {
        int row = t.getSelectedRow();
        return row < 0 ? null : t.getModel().getValueAt(row, 0);
    }

    /** Selects the row whose column 0 equals key, if it is still there. */
    public static void reselect(JTable t, Object key) {
        if (key == null) {
            return;
        }
        for (int r = 0; r < t.getModel().getRowCount(); r++) {
            if (key.equals(t.getModel().getValueAt(r, 0))) {
                t.setRowSelectionInterval(r, r);
                return;
            }
        }
    }

    public static void widths(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            if (widths[i] > 0) {
                t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            }
        }
    }

    /** Text -> {fill, text colour}. */
    public interface ChipStyle {
        Color[] colors(String text);
    }

    private static final class StripedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, false, row, column);
            setBorder(new EmptyBorder(0, 12, 0, 8));
            setFont(column == 0 ? Theme.bold(13) : Theme.plain(13));
            setForeground(Theme.TEXT);
            if (selected) {
                setBackground(Theme.PRIMARY_SOFT);
            } else {
                setBackground(row % 2 == 0 ? Theme.CARD : new Color(0xF8F9FB));
            }
            return this;
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setText(value == null ? "" : value.toString().toUpperCase());
            setFont(Theme.bold(11));
            setForeground(Theme.MUTED);
            setBackground(new Color(0xF4F6F9));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_SOFT), new EmptyBorder(0, 12, 0, 8)));
            return this;
        }
    }

    private static final class ChipRenderer implements TableCellRenderer {
        private final ChipStyle style;
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        private final Chip chip = new Chip("", Theme.GREY_SOFT, Theme.MUTED);

        ChipRenderer(ChipStyle style) {
            this.style = style;
            panel.add(chip);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            String text = value == null ? "" : value.toString();
            Color[] c = style.colors(text);
            chip.setText(text);
            chip.setColors(c[0], c[1]);
            chip.setVisible(!text.isEmpty());
            panel.setBackground(selected ? Theme.PRIMARY_SOFT : row % 2 == 0 ? Theme.CARD : new Color(0xF8F9FB));
            return panel;
        }
    }

    /** Standard colours for the words used across the app. */
    public static Color[] standardChip(String text) {
        switch (text) {
            case "Free":
            case "Completed":
            case "PASS":
            case "Checked in":
            case "Parked":
                return new Color[]{Theme.GREEN_SOFT, Theme.GREEN_TEXT};
            case "Reserved":
            case "Active":
            case "Waiting":
                return new Color[]{Theme.AMBER_SOFT, Theme.AMBER_TEXT};
            case "Occupied":
            case "Cancelled":
            case "FAIL":
                return new Color[]{Theme.RED_SOFT, Theme.RED_TEXT};
            case "Booking":
            case "Car":
                return new Color[]{Theme.PRIMARY_SOFT, Theme.PRIMARY_DARK};
            case "Walk-in":
            case "Motorbike":
            case "Waiting list":
                return new Color[]{Theme.PURPLE_SOFT, Theme.PURPLE};
            default:
                return new Color[]{Theme.GREY_SOFT, Theme.MUTED};
        }
    }

    public static JLabel emptyLabel(String text) {
        JLabel l = new JLabel(text, JLabel.CENTER);
        l.setFont(Theme.plain(13));
        l.setForeground(Theme.FAINT);
        return l;
    }
}
