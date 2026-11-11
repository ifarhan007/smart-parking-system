package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.dsa.Sorting;
import parking.model.ParkingSession;
import parking.model.Reservation;
import parking.model.Vehicle;
import parking.model.VehicleType;
import parking.service.Fmt;
import parking.service.ParkingLot;
import parking.service.Validator;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.Chip;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.SpinnerField;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Step 3 of the demo: start a parking session for a booking, or park a walk-in. */
public class CheckInScreen extends Screen {

    private final UITextField plate = new UITextField("Number plate, e.g. KHA 12-3456", 16);
    private final CardLayout cards = new CardLayout();
    private final JPanel result = new JPanel(cards);

    // booking card
    private final JLabel bPlate = Ui.label("", Theme.bold(24), Theme.TEXT);
    private final JLabel bDriver = Ui.muted("");
    private final JLabel bBay = Ui.label("", Theme.bold(34), Theme.PRIMARY);
    private final JLabel bBayInfo = Ui.muted("");
    private final JLabel bWindow = Ui.label("", Theme.bold(14), Theme.TEXT);
    private final JLabel bTiming = Ui.label("", Theme.plain(13), Theme.MUTED);
    private final Chip bStatus = new Chip("", Theme.AMBER_SOFT, Theme.AMBER_TEXT);

    // walk-in card
    private final JLabel wTitle = Ui.label("", Theme.bold(18), Theme.TEXT);
    private final UITextField wName = new UITextField("Driver's full name", 14);
    private final UITextField wPhone = new UITextField("Phone", 12);
    private final SegmentedControl wType = new SegmentedControl("Car", "Motorbike");
    private final SpinnerField wHours = new SpinnerField(new SpinnerNumberModel(2, 1, ParkingLot.MAX_BOOKING_HOURS, 1));
    private final JPanel wNewFields = new JPanel(new GridLayout(1, 3, 12, 0));

    // other states
    private final JLabel infoTitle = Ui.label("", Theme.bold(20), Theme.TEXT);
    private final JLabel infoBody = Ui.label("", Theme.plain(14), Theme.MUTED);
    private final IconBadge infoIcon = new IconBadge("checkin", Theme.PRIMARY_SOFT, Theme.PRIMARY, 54);
    private final UIButton infoAction = new UIButton("", UIButton.Variant.PRIMARY, "forward");
    private Runnable infoRun;

    private final DefaultTableModel arrivals = Tables.model("Plate", "Bay", "Booked for", "Status");
    private final JTable arrivalsTable = Tables.table(arrivals);
    private String current;

    public CheckInScreen(AppContext app) {
        super(app);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildLeft()), Ui.gbc(0, 0, 1, 1, 0.55, 1));
        grid.add(Ui.flex(buildArrivals()), Ui.gbc(1, 0, 1, 1, 0.45, 1));
        add(grid, BorderLayout.CENTER);
        plate.setName("checkinPlate");
        plate.addActionListener(e -> lookUp());
        infoAction.addActionListener(e -> {
            if (infoRun != null) {
                infoRun.run();
            }
        });
    }

    @Override
    public String getTitle() {
        return "Check in";
    }

    @Override
    public String getSubtitle() {
        return "Start the parking session when the driver arrives. Entry time comes from the clock above.";
    }

    private JComponent buildLeft() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 18), 24);
        JPanel search = new JPanel(new BorderLayout(10, 0));
        search.setOpaque(false);
        search.add(plate, BorderLayout.CENTER);
        search.add(UIButton.of("Look up", UIButton.Variant.PRIMARY, "search", e -> lookUp()), BorderLayout.EAST);
        card.add(Ui.vbox(Ui.title("Find the driver"), Ui.muted("Type the plate, or click a booking on the right."),
                Ui.gap(12), search), BorderLayout.NORTH);

        result.setOpaque(false);
        result.add(buildInfo(), "info");
        result.add(buildBooking(), "booking");
        result.add(buildWalkIn(), "walkin");
        card.add(result, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildInfo() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Ui.vbox(Ui.gap(20), infoIcon, Ui.gap(14), infoTitle, Ui.gap(6), infoBody, Ui.gap(18), Ui.row(0, infoAction)),
                BorderLayout.NORTH);
        return p;
    }

    private JComponent buildBooking() {
        RoundedPanel box = new RoundedPanel(new BorderLayout(0, 14), new java.awt.Color(0xF6F8FB), 16);
        box.setBorderColor(Theme.BORDER_SOFT);
        box.setBorder(new EmptyBorder(20, 22, 20, 22));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Ui.vbox(Ui.label("BOOKING FOUND", Theme.bold(11), Theme.GREEN_TEXT), bPlate, bDriver), BorderLayout.WEST);
        top.add(Ui.vbox(Ui.row(0, bStatus)), BorderLayout.EAST);
        box.add(top, BorderLayout.NORTH);
        JPanel mid = new JPanel(new GridLayout(1, 2, 16, 0));
        mid.setOpaque(false);
        mid.add(Ui.vbox(Ui.label("PARK IN BAY", Theme.bold(11), Theme.MUTED), bBay, bBayInfo));
        mid.add(Ui.vbox(Ui.label("BOOKED TIME", Theme.bold(11), Theme.MUTED), Ui.gap(8), bWindow, bTiming));
        box.add(mid, BorderLayout.CENTER);
        box.add(Ui.row(10, UIButton.of("Check in now", UIButton.Variant.SUCCESS, "checkin", e -> checkIn()),
                UIButton.of("Cancel booking", UIButton.Variant.GHOST, null, e -> cancelBooking())), BorderLayout.SOUTH);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(box, BorderLayout.NORTH);
        return wrap;
    }

    private JComponent buildWalkIn() {
        wNewFields.setOpaque(false);
        wNewFields.add(Ui.field("DRIVER NAME", wName));
        wNewFields.add(Ui.field("PHONE", wPhone));
        wNewFields.add(Ui.vbox(Ui.fieldLabel("TYPE"), wType));
        JPanel p = Ui.vbox(
                Ui.row(12, new IconBadge("car", Theme.PURPLE_SOFT, Theme.PURPLE, 44), Ui.vbox(wTitle,
                        Ui.muted("Walk-in: the nearest free bay is booked from now for the expected stay."))),
                Ui.gap(16), wNewFields, Ui.gap(14),
                Ui.vbox(Ui.fieldLabel("EXPECTED STAY (HOURS)"), Ui.width(wHours, 120)),
                Ui.gap(18),
                Ui.row(10, UIButton.of("Walk in & park", UIButton.Variant.PRIMARY, "checkin", e -> walkIn()),
                        UIButton.of("Make a booking instead", UIButton.Variant.SECONDARY, "calendar",
                                e -> app.go("reserve", null))));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(p, BorderLayout.NORTH);
        return wrap;
    }

    private JComponent buildArrivals() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("Arriving soon"), Ui.muted("Open bookings, earliest first (merge sort by start time).")),
                BorderLayout.NORTH);
        Tables.widths(arrivalsTable, 120, 60, 170, 110);
        Tables.chipColumn(arrivalsTable, 3, text -> text.startsWith("Due") ? new java.awt.Color[]{Theme.GREEN_SOFT, Theme.GREEN_TEXT}
                : text.startsWith("Late") ? new java.awt.Color[]{Theme.RED_SOFT, Theme.RED_TEXT}
                : new java.awt.Color[]{Theme.PRIMARY_SOFT, Theme.PRIMARY_DARK});
        arrivalsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = arrivalsTable.getSelectedRow();
                if (row >= 0) {
                    plate.setText((String) arrivals.getValueAt(row, 0));
                    lookUp();
                }
            }
        });
        card.add(Tables.scroll(arrivalsTable), BorderLayout.CENTER);
        return card;
    }

    // ------------------------------------------------------------------

    @Override
    public void onShow(Object arg) {
        if (arg instanceof String) {
            plate.setText((String) arg);
            lookUp();
        } else if (current == null) {
            showInfo("checkin", Theme.PRIMARY_SOFT, Theme.PRIMARY, "Waiting for a driver",
                    "Look up a number plate to start their parking session.", null, null);
        }
        refresh();
    }

    @Override
    public void refresh() {
        arrivals.setRowCount(0);
        LocalDateTime now = app.now();
        DynamicArray<Reservation> open = new DynamicArray<>();
        for (Reservation r : app.lot().getAllReservations()) {
            if (r.getStatus() == Reservation.Status.ACTIVE) {
                open.add(r);
            }
        }
        Sorting.mergeSort(open, (a, b) -> a.getStart().compareTo(b.getStart()));
        for (Reservation r : open) {
            arrivals.addRow(new Object[]{r.getVehicle().getPlate(), r.getSlot().getId(),
                    Fmt.window(r.getStart(), r.getEnd()), timing(r, now)});
        }
    }

    private static String timing(Reservation r, LocalDateTime now) {
        long mins = Duration.between(now, r.getStart()).toMinutes();
        if (mins > 15) {
            return "In " + Fmt.duration(mins);
        }
        if (mins >= -15) {
            return "Due now";
        }
        return "Late " + Fmt.duration(-mins);
    }

    private void lookUp() {
        String raw = plate.getText();
        String p;
        try {
            p = Validator.requireValidPlate(raw);
        } catch (IllegalArgumentException e) {
            app.error(e);
            return;
        }
        current = p;
        ParkingLot lot = app.lot();
        ParkingSession parked = lot.getActiveSession(p);
        if (parked != null) {
            showInfo("car", Theme.RED_SOFT, Theme.RED, p + " is already parked",
                    "In bay " + parked.getSlot().getId() + " since " + Fmt.shortTime(parked.getCheckIn()) + ".",
                    "Go to check-out", () -> app.go("checkout", p));
            return;
        }
        Reservation r = lot.getOpenReservation(p);
        if (r != null) {
            Vehicle v = r.getVehicle();
            bPlate.setText(v.getPlate());
            bDriver.setText(v.getDriverName() + "  \u00b7  " + v.getType().getLabel() + "  \u00b7  " + r.getId());
            bBay.setText(r.getSlot().getId());
            bBayInfo.setText(r.getSlot().getFloorLabel() + " \u00b7 " + r.getSlot().getDistance() + " m from the entrance");
            bWindow.setText(Fmt.window(r.getStart(), r.getEnd()));
            String t = timing(r, app.now());
            bTiming.setText(t.startsWith("In") ? "<html>Early arrival is fine if nobody else needs the bay first.</html>" : " ");
            bStatus.setText(t);
            bStatus.setColors(t.startsWith("Late") ? Theme.RED_SOFT : t.startsWith("Due") ? Theme.GREEN_SOFT : Theme.PRIMARY_SOFT,
                    t.startsWith("Late") ? Theme.RED_TEXT : t.startsWith("Due") ? Theme.GREEN_TEXT : Theme.PRIMARY_DARK);
            cards.show(result, "booking");
            return;
        }
        int pos = lot.waitingPosition(p);
        if (pos > 0) {
            showInfo("queue", Theme.AMBER_SOFT, Theme.AMBER_TEXT, p + " is on the waiting list",
                    "Position " + pos + ". A bay is assigned automatically when one frees up.",
                    "Open the waiting list", () -> app.go("reservations", null));
            return;
        }
        Vehicle v = lot.findVehicle(p);
        wTitle.setText("No booking for " + p);
        wNewFields.setVisible(v == null);
        if (v != null) {
            wType.setSelectedIndex(v.getType() == VehicleType.CAR ? 0 : 1);
        }
        cards.show(result, "walkin");
    }

    private void showInfo(String icon, java.awt.Color fill, java.awt.Color color, String title, String body,
                          String action, Runnable run) {
        infoIcon.set(icon, fill, color);
        infoTitle.setText(title);
        infoBody.setText("<html>" + body + "</html>");
        infoAction.setText(action == null ? "" : action);
        infoAction.setVisible(action != null);
        infoRun = run;
        cards.show(result, "info");
    }

    private void checkIn() {
        final ParkingSession[] s = new ParkingSession[1];
        if (attempt(() -> s[0] = app.lot().checkIn(current, app.now()))) {
            success(s[0]);
        }
    }

    private void cancelBooking() {
        if (attempt(() -> app.lot().cancelReservation(current, app.now()))) {
            app.toast("Booking for " + current + " cancelled.", Toast.Kind.SUCCESS);
            current = null;
            plate.setText("");
            onShow(null);
        }
    }

    private void walkIn() {
        final ParkingSession[] s = new ParkingSession[1];
        boolean ok = attempt(() -> {
            if (app.lot().findVehicle(current) == null) {
                app.lot().registerVehicle(current, wName.getText(), wPhone.getText(),
                        wType.getSelectedIndex() == 0 ? VehicleType.CAR : VehicleType.MOTORBIKE, app.now());
            }
            s[0] = app.lot().walkIn(current, app.now(), wHours.intValue());
        });
        if (!ok) {
            return;
        }
        if (s[0] == null) {
            showInfo("warning", Theme.RED_SOFT, Theme.RED, "The lot is full",
                    "No suitable bay is free for that stay. The driver can join the waiting list from the reservation page.",
                    "Open reservations", () -> app.go("reserve", null));
            return;
        }
        success(s[0]);
    }

    private void success(ParkingSession s) {
        showInfo("tick", Theme.GREEN_SOFT, Theme.GREEN, "Checked in \u00b7 park in bay " + s.getSlot().getId(),
                s.getVehicle().getPlate() + " entered at " + Fmt.clock(s.getCheckIn()) + " (session " + s.getId() + "). Bay "
                        + s.getSlot().getId() + " now shows <b>Occupied</b>.",
                "Back to dashboard", () -> app.go("dashboard", null));
        app.toast(s.getVehicle().getPlate() + " checked in to bay " + s.getSlot().getId() + ".", Toast.Kind.SUCCESS);
        plate.setText("");
        wName.setText("");
        wPhone.setText("");
        refresh();
    }
}
