package parking.service;

import java.util.Locale;

import parking.model.ParkingSession;
import parking.model.PaymentMethod;

/** Builds the plain-text receipt shown on screen and saved to a .txt file. */
public final class ReceiptFormatter {

    private static final int WIDTH = 40;

    private ReceiptFormatter() {
    }

    public static String format(ParkingSession s) {
        StringBuilder sb = new StringBuilder();
        String line = repeat('=', WIDTH);
        String thin = repeat('-', WIDTH);
        sb.append(line).append('\n');
        sb.append(center("SMART PARKING")).append('\n');
        sb.append(center("Payment Receipt")).append('\n');
        sb.append(line).append('\n');
        row(sb, "Receipt no", s.getId());
        row(sb, "Reservation", s.getReservation().getId());
        row(sb, "Driver", s.getVehicle().getDriverName());
        row(sb, "Vehicle", s.getVehicle().getPlate());
        row(sb, "Type", s.getVehicle().getType().getLabel());
        row(sb, "Bay", s.getSlot().getId() + " (" + s.getSlot().getFloorLabel() + ")");
        sb.append(thin).append('\n');
        row(sb, "Check-in", Fmt.stamp(s.getCheckIn()));
        row(sb, "Check-out", Fmt.stamp(s.getCheckOut()));
        row(sb, "Duration", Fmt.duration(s.getMinutesParked()));
        row(sb, "Billed", s.getBilledHours() + " h x " + Fmt.money(s.getRate()));
        if (s.getOverstayMinutes() > 0) {
            row(sb, "Overstay", Fmt.duration(s.getOverstayMinutes()));
        }
        sb.append(thin).append('\n');
        row(sb, "TOTAL", Fmt.money(s.getFee()));
        row(sb, "Paid by", s.getPaymentMethod().getLabel());
        if (s.getPaymentMethod() == PaymentMethod.CASH) {
            row(sb, "Cash", Fmt.money(s.getAmountTendered()));
            row(sb, "Change", Fmt.money(s.getChange()));
        }
        row(sb, "Served by", s.getCheckedOutBy());
        sb.append(line).append('\n');
        sb.append(center("Less circling. Better parking.")).append('\n');
        sb.append(line);
        return sb.toString();
    }

    private static void row(StringBuilder sb, String label, String value) {
        sb.append(String.format(Locale.US, "%-12s%28s%n", label, value));
    }

    private static String center(String text) {
        int left = Math.max(0, (WIDTH - text.length()) / 2);
        return repeat(' ', left) + text;
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }
}
