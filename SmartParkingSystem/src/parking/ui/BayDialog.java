package parking.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDateTime;

import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import parking.model.ParkingSession;
import parking.model.ParkingSlot;
import parking.model.Reservation;
import parking.model.SlotStatus;
import parking.model.VehicleType;
import parking.service.FeeCalculator;
import parking.service.Fmt;
import parking.ui.components.Chip;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.UIButton;
import parking.ui.components.Ui;

/** Details of one bay, opened by clicking it on the lot map. */
public final class BayDialog {

    private BayDialog() {
    }

    public static void show(AppContext app, ParkingSlot slot) {
        JDialog d = new JDialog(app.frame(), "Bay " + slot.getId(), true);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(24, 26, 22, 26));
        SlotStatus st = slot.getStatus();

        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        head.add(new IconBadge(slot.getType() == VehicleType.CAR ? "car" : "bike", Theme.statusSoft(st),
                Theme.statusText(st), 52), BorderLayout.WEST);
        head.add(Ui.vbox(Ui.label("Bay " + slot.getId(), Theme.bold(22), Theme.TEXT),
                Ui.muted(slot.getFloorLabel() + "  \u00b7  " + slot.getType().getLabel() + " bay  \u00b7  "
                        + slot.getDistance() + " m from the entrance")), BorderLayout.CENTER);
        head.add(Ui.vbox(Chip.status(st)), BorderLayout.EAST);
        root.add(head, BorderLayout.NORTH);

        JPanel body = Ui.vbox();
        LocalDateTime now = app.now();
        ParkingSession s = slot.getCurrentSession();
        if (s != null) {
            long mins = now.isBefore(s.getCheckIn()) ? 0 : FeeCalculator.minutesBetween(s.getCheckIn(), now);
            double fee = FeeCalculator.fee(mins, app.lot().rateFor(s.getVehicle().getType()));
            Ui.add(body, infoBox("PARKED NOW",
                    s.getVehicle().getPlate() + "  \u00b7  " + s.getVehicle().getDriverName(),
                    "Since " + Fmt.shortTime(s.getCheckIn()) + "  \u00b7  " + Fmt.duration(mins)
                            + "  \u00b7  " + Fmt.money(fee) + " so far", Theme.RED_SOFT));
            Ui.add(body, Ui.gap(10));
        }
        if (slot.getBookingCount() > 0) {
            for (Reservation r : slot.getBookings()) {
                if (r.getStatus() == Reservation.Status.ACTIVE) {
                    Ui.add(body, infoBox("BOOKED  \u00b7  " + r.getId(),
                            r.getVehicle().getPlate() + "  \u00b7  " + r.getVehicle().getDriverName(),
                            Fmt.window(r.getStart(), r.getEnd()), Theme.AMBER_SOFT));
                    Ui.add(body, Ui.gap(10));
                }
            }
        }
        if (s == null && slot.getBookingCount() == 0) {
            Ui.add(body, infoBox(st == SlotStatus.OUT_OF_SERVICE ? "OUT OF SERVICE" : "AVAILABLE",
                    st == SlotStatus.OUT_OF_SERVICE ? "Closed for maintenance" : "No vehicle and no bookings",
                    st == SlotStatus.OUT_OF_SERVICE ? "A supervisor can reopen it." : "Ready for a reservation or walk-in.",
                    Theme.statusSoft(st)));
        }
        root.add(body, BorderLayout.CENTER);

        JPanel actions = Ui.rowRight(8);
        boolean supervisor = app.user() != null && app.user().isSupervisor();
        if (supervisor && s == null && slot.getBookingCount() == 0) {
            actions.add(UIButton.of(slot.isOutOfService() ? "Reopen bay" : "Close bay", UIButton.Variant.SECONDARY,
                    "parking", e -> {
                        try {
                            app.lot().setOutOfService(slot.getId(), !slot.isOutOfService(), app.now());
                            app.showNotices();
                            app.toast("Bay " + slot.getId() + " is now " + slot.getStatus().getLabel() + ".",
                                    parking.ui.components.Toast.Kind.SUCCESS);
                            d.dispose();
                        } catch (RuntimeException ex) {
                            app.error(ex);
                        }
                    }));
        }
        if (s != null) {
            String plate = s.getVehicle().getPlate();
            actions.add(UIButton.of("Check out", UIButton.Variant.PRIMARY, "money", e -> {
                d.dispose();
                app.go("checkout", plate);
            }));
        } else if (slot.getNextBooking() != null) {
            String plate = slot.getNextBooking().getVehicle().getPlate();
            actions.add(UIButton.of("Check in " + plate, UIButton.Variant.PRIMARY, "checkin", e -> {
                d.dispose();
                app.go("checkin", plate);
            }));
        }
        if (!slot.isOutOfService()) {
            actions.add(UIButton.of("Reserve this bay", s == null && slot.getBookingCount() == 0
                    ? UIButton.Variant.PRIMARY : UIButton.Variant.SECONDARY, "calendar", e -> {
                d.dispose();
                app.go("reserve", slot.getId());
            }));
        }
        actions.add(UIButton.of("Close", UIButton.Variant.SECONDARY, null, e -> d.dispose()));
        root.add(actions, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.pack();
        d.setSize(new Dimension(Math.max(560, d.getWidth()), d.getHeight()));
        d.setLocationRelativeTo(app.frame());
        d.setVisible(true);
    }

    private static JPanel infoBox(String label, String main, String sub, java.awt.Color fill) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), fill, 14);
        p.setBorder(new EmptyBorder(12, 14, 12, 14));
        p.add(Ui.vbox(Ui.label(label, Theme.bold(11), Theme.MUTED), Ui.gap(4),
                Ui.label(main, Theme.bold(15), Theme.TEXT), Ui.label(sub, Theme.plain(13), Theme.MUTED)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }
}
