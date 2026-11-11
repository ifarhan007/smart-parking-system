package parking.dsa;

import java.time.LocalDateTime;

/**
 * Time-window overlap test - the double-booking guard (slide 5, "Fee & overlap check").
 */
public final class Intervals {

    private Intervals() {
    }

    /**
     * Two half-open windows [s1, e1) and [s2, e2) overlap when each starts before the
     * other ends. Back-to-back bookings (one ends 12:00, next starts 12:00) do NOT overlap.
     * O(1).
     */
    public static boolean overlap(LocalDateTime s1, LocalDateTime e1, LocalDateTime s2, LocalDateTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }
}
