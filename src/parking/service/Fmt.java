package parking.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting helpers for money, times and durations. */
public final class Fmt {

    /** Currency shown everywhere. Change it here if needed. */
    public static final String CURRENCY = "Tk";      // Bangladeshi Taka

    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm", Locale.US);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.US);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US);
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.US);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US);

    private Fmt() {
    }

    public static String money(double amount) {
        return String.format(Locale.US, "%s %.2f", CURRENCY, amount);
    }

    /** Whole Taka for summary cards: 1234.0 -> "Tk 1,234". */
    public static String moneyWhole(double amount) {
        return String.format(Locale.US, "%s %,.0f", CURRENCY, amount);
    }

    public static String full(LocalDateTime t) {
        return t == null ? "-" : t.format(FULL);
    }

    public static String shortTime(LocalDateTime t) {
        return t == null ? "-" : t.format(SHORT);
    }

    public static String stamp(LocalDateTime t) {
        return t == null ? "-" : t.format(STAMP);
    }

    public static String clock(LocalDateTime t) {
        return t == null ? "-" : t.format(CLOCK);
    }

    public static String day(LocalDate d) {
        return d.format(DAY);
    }

    /** "9 Nov, 10:00 - 12:00", with both dates if the window crosses midnight. */
    public static String window(LocalDateTime start, LocalDateTime end) {
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return shortTime(start) + " - " + clock(end);
        }
        return shortTime(start) + " - " + shortTime(end);
    }

    /** 125 -> "2 h 05 min", 40 -> "40 min" */
    public static String duration(long minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        return (minutes / 60) + " h " + String.format(Locale.US, "%02d", minutes % 60) + " min";
    }
}
