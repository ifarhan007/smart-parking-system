package parking.service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The fee rule (slide 5):  fee = billed hours x hourly rate
 * Billed hours = time parked rounded UP to the next whole hour, minimum 1.
 *     0-60 min -> 1 h,  61-120 min -> 2 h,  121-180 min -> 3 h ...
 * Integer maths only, so there are no rounding surprises. O(1).
 *
 * Module: Session & billing (Nasif Kadir Fardeen)
 */
public final class FeeCalculator {

    private FeeCalculator() {
    }

    /** Whole minutes between entry and exit. Exit before entry is rejected. */
    public static long minutesBetween(LocalDateTime entry, LocalDateTime exit) {
        if (entry == null || exit == null) {
            throw new IllegalArgumentException("Entry and exit times are required.");
        }
        if (exit.isBefore(entry)) {
            throw new IllegalArgumentException("Exit time (" + Fmt.shortTime(exit)
                    + ") is before the entry time (" + Fmt.shortTime(entry) + ").");
        }
        return Duration.between(entry, exit).toMinutes();
    }

    /** ceil(minutes / 60), minimum 1. */
    public static int billedHours(long minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Duration cannot be negative.");
        }
        if (minutes == 0) {
            return 1;
        }
        return (int) ((minutes + 59) / 60);
    }

    public static double fee(long minutes, double ratePerHour) {
        return billedHours(minutes) * ratePerHour;
    }

    /** Everything the check-out screen and the receipt need. */
    public static final class Quote {
        public final long minutes;
        public final int billedHours;
        public final double rate;
        public final double fee;

        public Quote(long minutes, double rate) {
            this.minutes = minutes;
            this.billedHours = billedHours(minutes);
            this.rate = rate;
            this.fee = billedHours * rate;
        }
    }
}
