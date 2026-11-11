package parking.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

/**
 * Input rules (slide 7, "Invalid input": required fields, formats, unusual values).
 * Each requireXxx returns the cleaned value or throws IllegalArgumentException
 * with a message that can be shown straight to the user.
 */
public final class Validator {

    private static final Pattern SLOT_ID = Pattern.compile("[A-Z][0-9]{2}");
    private static final Pattern PLATE = Pattern.compile("[A-Z0-9][A-Z0-9 -]{1,13}[A-Z0-9]");
    private static final Pattern NAME = Pattern.compile("\\p{L}[\\p{L} .'-]{1,39}");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{7,15}");

    private Validator() {
    }

    public static String normalizePlate(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase().replaceAll("\\s+", " ");
    }

    public static String requireValidPlate(String raw) {
        String p = normalizePlate(raw);
        if (p.isEmpty()) {
            throw new IllegalArgumentException("Number plate is required.");
        }
        if (!PLATE.matcher(p).matches() || !p.matches(".*[A-Z].*") || !p.matches(".*[0-9].*")) {
            throw new IllegalArgumentException("\"" + p + "\" is not a valid number plate. "
                    + "Use 3-15 letters and digits, e.g. GA 11-2233.");
        }
        return p;
    }

    public static String requireValidSlotId(String raw) {
        String id = raw == null ? "" : raw.trim().toUpperCase();
        if (!SLOT_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("\"" + id + "\" is not a valid bay ID. Use a letter and two digits, e.g. C01.");
        }
        return id;
    }

    public static String requireValidName(String raw) {
        String n = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (n.isEmpty()) {
            throw new IllegalArgumentException("Driver name is required.");
        }
        if (!NAME.matcher(n).matches()) {
            throw new IllegalArgumentException("Driver name should be 2-40 letters (spaces . ' - allowed).");
        }
        return n;
    }

    public static String requireValidPhone(String raw) {
        String ph = raw == null ? "" : raw.trim().replaceAll("[ -]", "");
        if (ph.isEmpty()) {
            throw new IllegalArgumentException("Phone number is required.");
        }
        if (!PHONE.matcher(ph).matches()) {
            throw new IllegalArgumentException("Phone number should be 7-15 digits, optionally starting with +.");
        }
        return ph;
    }

    public static void requireValidWindow(LocalDateTime start, LocalDateTime end, int maxHours) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end time are required.");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after the start time.");
        }
        if (Duration.between(start, end).toMinutes() > maxHours * 60L) {
            throw new IllegalArgumentException("A booking can be at most " + maxHours + " hours long.");
        }
    }
}
