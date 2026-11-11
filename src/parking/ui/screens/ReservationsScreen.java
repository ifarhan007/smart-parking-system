package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.model.Reservation;
import parking.model.WaitingRequest;
import parking.service.Fmt;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.Chip;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.ScrollablePanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Every reservation (with filters) and the FIFO waiting list. */
public class ReservationsScreen extends Screen {

    private final SegmentedControl filter = new SegmentedControl("All", "Open", "Completed", "Cancelled");
    private final UITextField search = new UITextField("Search plate or ID", 14);
    private final DefaultTableModel model = Tables.model("ID", "Plate", "Driver", "Bay", "Time", "Source", "Status");
    private final JTable table = Tables.table(model);
    private final JLabel shown = Ui.muted("");
    private final JPanel queuePanel = new ScrollablePanel();
    private final JLabel queueCount = Ui.label("", Theme.bold(13), Theme.PURPLE);
    private final DynamicArray<Reservation> rows = new DynamicArray<>();

    public ReservationsScreen(AppContext app) {
        super(app);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildTable()), Ui.gbc(0, 0, 1, 1, 0.70, 1));
        grid.add(Ui.flex(buildQueue()), Ui.gbc(1, 0, 1, 1, 0.30, 1));
        add(grid, BorderLayout.CENTER);
        filter.addChangeListener(i -> refresh());
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }
        });
    }

    @Override
    public String getTitle() {
        return "Bookings & waiting list";
    }

    @Override
    public String getSubtitle() {
        return "Every booking with its driver, vehicle and bay, plus the waiting list.";
    }

    private JComponent buildTable() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("All bookings"), shown, Ui.gap(12), Ui.row(10, filter, Ui.width(search, 200))),
                BorderLayout.NORTH);
        Tables.widths(table, 66, 96, 128, 48, 170, 108, 108);
        Tables.chipColumn(table, 5, Tables::standardChip);
        Tables.chipColumn(table, 6, Tables::standardChip);
        card.add(Tables.scroll(table), BorderLayout.CENTER);
        card.add(Ui.row(10,
                UIButton.of("Check in selected", UIButton.Variant.SECONDARY, "checkin", e -> {
                    Reservation r = selected();
                    if (r != null) {
                        app.go("checkin", r.getVehicle().getPlate());
                    }
                }),
                UIButton.of("Cancel selected", UIButton.Variant.SECONDARY, "x", e -> cancelSelected()),
                UIButton.of("New booking", UIButton.Variant.PRIMARY, "plus", e -> app.go("reserve", null))),
                BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildQueue() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.row(10, Ui.title("Waiting list"), queueCount),
                Ui.muted("<html>A FIFO queue (our LinkedQueue): join at the back, served from the front. "
                        + "Both are O(1).</html>")), BorderLayout.NORTH);
        JScrollPane sp = Tables.scroll(queuePanel);
        sp.getViewport().setBackground(Theme.CARD);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private Reservation selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            app.toast("Select a booking in the table first.", Toast.Kind.ERROR);
            return null;
        }
        return rows.get(row);
    }

    private void cancelSelected() {
        Reservation r = selected();
        if (r != null && attempt(() -> app.lot().cancelReservation(r.getId(), app.now()))) {
            app.toast("Reservation " + r.getId() + " cancelled. Bay " + r.getSlot().getId() + " released.", Toast.Kind.SUCCESS);
        }
    }

    @Override
    public void refresh() {
        String q = search.getText().trim().toUpperCase();
        int f = filter.getSelectedIndex();
        Object keep = Tables.selectedKey(table);
        model.setRowCount(0);
        rows.clear();
        DynamicArray<Reservation> all = app.lot().getAllReservations();
        for (int i = all.size() - 1; i >= 0; i--) {                // newest first
            Reservation r = all.get(i);
            boolean statusOk = f == 0 || (f == 1 && r.isOpen()) || (f == 2 && r.getStatus() == Reservation.Status.COMPLETED)
                    || (f == 3 && r.getStatus() == Reservation.Status.CANCELLED);
            boolean textOk = q.isEmpty() || r.getId().contains(q) || r.getVehicle().getPlate().contains(q);   // linear search
            if (statusOk && textOk) {
                rows.add(r);
                model.addRow(new Object[]{r.getId(), r.getVehicle().getPlate(), r.getVehicle().getDriverName(),
                        r.getSlot().getId(), Fmt.window(r.getStart(), r.getEnd()), r.getSource(), r.getStatus().getLabel()});
            }
        }
        Tables.reselect(table, keep);
        shown.setText(rows.size() + " shown of " + all.size() + "  \u00b7  " + app.lot().getOpenReservationCount() + " open");

        queuePanel.removeAll();
        DynamicArray<WaitingRequest> queue = app.lot().getWaitingQueue();
        queueCount.setText(queue.size() + " waiting");
        if (queue.isEmpty()) {
            Ui.add(queuePanel, Ui.gap(20));
            Ui.add(queuePanel, new IconBadge("queue", Theme.PURPLE_SOFT, Theme.PURPLE, 48));
            Ui.add(queuePanel, Ui.gap(12));
            Ui.add(queuePanel, Ui.label("Nobody is waiting", Theme.bold(16), Theme.TEXT));
            Ui.add(queuePanel, Ui.muted("<html>To demo it: book every car bay for the same time, then try one more "
                    + "car and choose <b>Join waiting list</b>. Cancel any booking and watch the first driver in line "
                    + "get that bay.</html>"));
        } else {
            int pos = 1;
            for (WaitingRequest w : queue) {
                Ui.add(queuePanel, ticket(w, pos, pos == 1, pos == queue.size()));
                Ui.add(queuePanel, Ui.gap(8));
                pos++;
            }
        }
        queuePanel.revalidate();
        queuePanel.repaint();
    }

    private JComponent ticket(WaitingRequest w, int pos, boolean front, boolean back) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(12, 0), front ? Theme.PURPLE_SOFT : new Color(0xF6F8FB), 14);
        p.setBorderColor(front ? Theme.PURPLE : Theme.BORDER_SOFT);
        p.setBorder(new EmptyBorder(10, 12, 10, 12));
        JLabel num = Ui.label("#" + w.getTicketNo(), Theme.bold(16), Theme.PURPLE);
        num.setPreferredSize(new Dimension(44, 30));
        p.add(num, BorderLayout.WEST);
        p.add(Ui.vbox(Ui.label(w.getVehicle().getPlate() + "  \u00b7  " + w.getVehicle().getType().getLabel(), Theme.bold(14), Theme.TEXT),
                Ui.label(Fmt.window(w.getStart(), w.getEnd()), Theme.plain(12), Theme.MUTED)), BorderLayout.CENTER);
        JPanel right = Ui.vbox();
        if (front) {
            Ui.add(right, new Chip("FRONT", Theme.PURPLE, Color.WHITE));
        } else if (back) {
            Ui.add(right, new Chip("BACK", Theme.GREY_SOFT, Theme.MUTED));
        } else {
            Ui.add(right, new Chip("No. " + pos, Theme.GREY_SOFT, Theme.MUTED));
        }
        UIButton leave = UIButton.of("Leave", UIButton.Variant.GHOST, null, e -> {
            if (attempt(() -> app.lot().leaveWaitingQueue(w.getVehicle().getPlate(), app.now()))) {
                app.toast(w.getVehicle().getPlate() + " left the waiting list.", Toast.Kind.SUCCESS);
            }
        });
        leave.setFont(Theme.bold(12));
        leave.setBorder(new EmptyBorder(4, 6, 4, 6));
        Ui.add(right, leave);
        p.add(right, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }
}
