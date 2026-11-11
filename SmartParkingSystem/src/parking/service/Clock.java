package parking.service;

import java.time.LocalDateTime;

import parking.dsa.DynamicArray;

/**
 * The time the system works with. Normally the real time; for demos staff can
 * fast-forward (e.g. +1 h) to show a long stay without waiting.
 */
public class Clock {

    private long offsetMinutes;
    private final DynamicArray<Runnable> listeners = new DynamicArray<>();

    public LocalDateTime now() {
        return LocalDateTime.now().withSecond(0).withNano(0).plusMinutes(offsetMinutes);
    }

    public void advance(long minutes) {
        offsetMinutes += minutes;
        fire();
    }

    /** Makes sure the clock is not earlier than t (used after loading saved data). */
    public void catchUpTo(LocalDateTime t) {
        LocalDateTime now = now();
        if (t != null && t.isAfter(now)) {
            offsetMinutes += java.time.Duration.between(now, t).toMinutes() + 1;
        }
    }

    public void resetToLive() {
        offsetMinutes = 0;
        fire();
    }

    public boolean isSimulated() {
        return offsetMinutes != 0;
    }

    public long getOffsetMinutes() {
        return offsetMinutes;
    }

    public void addListener(Runnable r) {
        listeners.add(r);
    }

    private void fire() {
        for (Runnable r : listeners) {
            r.run();
        }
    }
}
