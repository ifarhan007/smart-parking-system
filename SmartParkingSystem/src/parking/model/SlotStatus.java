package parking.model;

/**
 * What a bay is doing right now. Never stored - always worked out from the bay's data
 * (see ParkingSlot.getStatus), so it cannot go out of date.
 */
public enum SlotStatus {
    AVAILABLE("Free"),
    RESERVED("Reserved"),
    OCCUPIED("Occupied"),
    OUT_OF_SERVICE("Closed");

    private final String label;

    SlotStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
