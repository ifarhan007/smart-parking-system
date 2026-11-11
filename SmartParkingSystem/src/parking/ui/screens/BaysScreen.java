package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.dsa.Sorting;
import parking.model.BayChange;
import parking.model.ParkingSlot;
import parking.model.Reservation;
import parking.model.VehicleType;
import parking.service.Fmt;
import parking.service.ParkingLot;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.SpinnerField;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Supervisor page: create bays, close/reopen them (with undo), sort the list, set the rates. */
public class BaysScreen extends Screen {

    private final SegmentedControl sortBy = new SegmentedControl("Distance", "Bay ID", "Status", "Level");
    private final JLabel sortInfo = Ui.label("", Theme.plain(12), Theme.MUTED);
    private final DefaultTableModel model = Tables.model("Bay", "Level", "Type", "Metres", "Status", "Vehicle / next booking", "Open");
    private final JTable table = Tables.table(model);
    private final DynamicArray<ParkingSlot> rows = new DynamicArray<>();
    private final JLabel undoInfo = Ui.label("", Theme.plain(12), Theme.MUTED);
    private final UIButton undo = new UIButton("Undo last change", UIButton.Variant.SECONDARY, "undo");

    private final UITextField newId = new UITextField("e.g. C01", 6);
    private final SpinnerField newLevel = new SpinnerField(new SpinnerNumberModel(3, 0, ParkingLot.MAX_FLOOR, 1));
    private final SpinnerField newDistance = new SpinnerField(new SpinnerNumberModel(60, 1, ParkingLot.MAX_DISTANCE, 1));
    private final SegmentedControl newType = new SegmentedControl("Car", "Motorbike");
    private final SpinnerField carRate = new SpinnerField(new SpinnerNumberModel(30.0, 1.0, 1000.0, 5.0));
    private final SpinnerField bikeRate = new SpinnerField(new SpinnerNumberModel(15.0, 1.0, 1000.0, 5.0));

    public BaysScreen(AppContext app) {
        super(app);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildTable()), Ui.gbc(0, 0, 1, 1, 0.62, 1));
        grid.add(Ui.flex(Ui.column(null, buildAdd(), buildRates(), buildReset())), Ui.gbc(1, 0, 1, 1, 0.38, 1));
        add(grid, BorderLayout.CENTER);
        sortBy.addChangeListener(i -> refresh());
        undo.addActionListener(e -> {
            final BayChange[] c = new BayChange[1];
            if (attempt(() -> c[0] = app.lot().undoLastBayChange(app.now()))) {
                app.toast("Undone: " + c[0].describe() + ".", Toast.Kind.SUCCESS);
            }
        });
    }

    @Override
    public String getTitle() {
        return "Manage bays";
    }

    @Override
    public String getSubtitle() {
        return "Create bays, take them out of service, and review their status. Supervisor only.";
    }

    private JComponent buildTable() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("All bays"), sortInfo, Ui.gap(12), Ui.row(10, Ui.muted("Sort by"), sortBy)),
                BorderLayout.NORTH);
        Tables.widths(table, 52, 70, 104, 64, 100, 190, 52);
        Tables.chipColumn(table, 2, Tables::standardChip);
        Tables.chipColumn(table, 4, Tables::standardChip);
        card.add(Tables.scroll(table), BorderLayout.CENTER);
        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.add(Ui.row(10,
                UIButton.of("Close / reopen", UIButton.Variant.SECONDARY, "parking", e -> toggleSelected()),
                UIButton.of("Remove", UIButton.Variant.SECONDARY, "x", e -> removeSelected()), undo), BorderLayout.WEST);
        foot.add(undoInfo, BorderLayout.SOUTH);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildAdd() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("Add a bay"), Ui.muted("Stored in the hash table and inserted nearest-first.")),
                BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(1, 3, 10, 0));
        fields.setOpaque(false);
        fields.add(Ui.field("BAY ID", newId));
        fields.add(Ui.field("LEVEL", newLevel));
        fields.add(Ui.field("METRES", newDistance));
        newId.setName("newBayId");
        card.add(Ui.vbox(fields, Ui.gap(10), Ui.vbox(Ui.fieldLabel("TYPE"), newType)), BorderLayout.CENTER);
        card.add(Ui.row(0, UIButton.of("Add bay", UIButton.Variant.PRIMARY, "plus", e -> addBay())), BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildRates() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("Hourly rates"), Ui.muted("Billed per started hour, minimum 1 hour.")), BorderLayout.NORTH);
        JPanel fields = new JPanel(new GridLayout(1, 2, 10, 0));
        fields.setOpaque(false);
        fields.add(Ui.field("CAR (" + Fmt.CURRENCY + "/H)", carRate));
        fields.add(Ui.field("MOTORBIKE (" + Fmt.CURRENCY + "/H)", bikeRate));
        card.add(fields, BorderLayout.CENTER);
        card.add(Ui.row(0, UIButton.of("Save rates", UIButton.Variant.SECONDARY, "tick", e -> {
            if (attempt(() -> app.lot().setRates(carRate.doubleValue(), bikeRate.doubleValue(), app.now()))) {
                app.toast("Rates saved: car " + Fmt.money(carRate.doubleValue()) + "/h, motorbike "
                        + Fmt.money(bikeRate.doubleValue()) + "/h.", Toast.Kind.SUCCESS);
            }
        })), BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildReset() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 10), 20);
        card.add(Ui.vbox(Ui.title("Demo data"), Ui.muted("<html>Everything is saved automatically in the <b>data</b> "
                + "folder. Reset to start a presentation from the same state.</html>")), BorderLayout.NORTH);
        card.add(Ui.row(0, UIButton.of("Reset demo data", UIButton.Variant.DANGER, "undo", e -> app.resetDemoData())),
                BorderLayout.CENTER);
        return card;
    }

    // ------------------------------------------------------------------

    @Override
    public void onShow(Object arg) {
        carRate.setValue(app.lot().rateFor(VehicleType.CAR));
        bikeRate.setValue(app.lot().rateFor(VehicleType.MOTORBIKE));
        refresh();
    }

    @Override
    public void refresh() {
        DynamicArray<ParkingSlot> slots = app.lot().getSlots();       // stored nearest-first
        String how;
        switch (sortBy.getSelectedIndex()) {
            case 1:
                Sorting.mergeSort(slots, ParkingSlot.BY_ID);
                how = "Merge sort by bay ID: " + Sorting.lastComparisons + " comparisons";
                break;
            case 2:
                Sorting.mergeSort(slots, ParkingSlot.BY_STATUS);
                how = "Merge sort by status: " + Sorting.lastComparisons + " comparisons";
                break;
            case 3:
                Sorting.mergeSort(slots, ParkingSlot.BY_FLOOR);
                how = "Merge sort by level: " + Sorting.lastComparisons + " comparisons";
                break;
            default:
                how = "Stored order: nearest to the entrance first (kept sorted on insert)";
        }
        int n = slots.size();
        if (sortBy.getSelectedIndex() > 0 && n > 1) {
            how += String.format(" \u00b7 n log2 n = %.0f", n * Math.log(n) / Math.log(2));
        }
        sortInfo.setText(n + " bays  \u00b7  " + how);
        Object keep = Tables.selectedKey(table);
        model.setRowCount(0);
        rows.clear();
        for (ParkingSlot s : slots) {
            rows.add(s);
            String who;
            if (s.getCurrentSession() != null) {
                who = s.getCurrentSession().getVehicle().getPlate() + " (parked)";
            } else {
                Reservation next = s.getNextBooking();
                who = next == null ? "" : next.getVehicle().getPlate() + " at " + Fmt.clock(next.getStart());
            }
            model.addRow(new Object[]{s.getId(), s.getFloorLabel(), s.getType().getLabel(), s.getDistance() + " m",
                    s.getStatus().getLabel(), who, s.getBookingCount()});
        }
        Tables.reselect(table, keep);
        BayChange top = app.lot().peekUndo();
        undo.setEnabled(top != null);
        undoInfo.setText("<html>Undo stack (LIFO): <b>" + app.lot().getUndoDepth() + "</b> change(s)"
                + (top == null ? "" : " \u00b7 top: " + top.describe() + " by " + top.getBy()) + "</html>");
    }

    private ParkingSlot selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            app.toast("Select a bay in the table first.", Toast.Kind.ERROR);
            return null;
        }
        return rows.get(row);
    }

    private void toggleSelected() {
        ParkingSlot s = selected();
        if (s != null && attempt(() -> app.lot().setOutOfService(s.getId(), !s.isOutOfService(), app.now()))) {
            app.toast("Bay " + s.getId() + " is now " + s.getStatus().getLabel() + ".", Toast.Kind.SUCCESS);
        }
    }

    private void removeSelected() {
        ParkingSlot s = selected();
        if (s == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(app.frame(), "Remove bay " + s.getId() + "?", "Remove bay",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok == JOptionPane.OK_OPTION && attempt(() -> app.lot().removeSlot(s.getId(), app.now()))) {
            app.toast("Bay " + s.getId() + " removed.", Toast.Kind.SUCCESS);
        }
    }

    private void addBay() {
        final ParkingSlot[] made = new ParkingSlot[1];
        if (attempt(() -> made[0] = app.lot().addSlot(newId.getText(), newLevel.intValue(), newDistance.intValue(),
                newType.getSelectedIndex() == 0 ? VehicleType.CAR : VehicleType.MOTORBIKE, app.now()))) {
            app.toast("Bay " + made[0].getId() + " added.", Toast.Kind.SUCCESS);
            newId.setText("");
        }
    }
}
