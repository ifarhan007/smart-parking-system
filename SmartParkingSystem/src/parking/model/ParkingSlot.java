package parking.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Comparator;

import parking.dsa.DynamicArray;
import parking.dsa.Intervals;

/**
 * One parking bay.
 * Module: Parking-space (Ramisa Anjum Liana)
 *
 * Status is derived, never stored (slide 7, "Inaccurate status"):
 *   CLOSED   staff took the bay out of service
 *   OCCUPIED a vehicle is checked in
 *   RESERVED no vehicle yet, but at least one open booking
 *   FREE     none of the above
 */
public class ParkingSlot implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final Comparator<ParkingSlot> BY_ID = (a, b) -> a.id.compareTo(b.id);
    public static final Comparator<ParkingSlot> BY_DISTANCE =
            (a, b) -> a.distance != b.distance ? Integer.compare(a.distance, b.distance) : a.id.compareTo(b.id);
    public static final Comparator<ParkingSlot> BY_FLOOR =
            (a, b) -> a.floor != b.floor ? Integer.compare(a.floor, b.floor) : a.id.compareTo(b.id);
    public static final Comparator<ParkingSlot> BY_STATUS = (a, b) -> {
        int c = a.getStatus().compareTo(b.getStatus());
        return c != 0 ? c : BY_DISTANCE.compare(a, b);
    };

    private final String id;          // e.g. "A01"
    private final int floor;
    private final int distance;       // metres from the entrance
    private final VehicleType type;
    private boolean outOfService;
    private ParkingSession currentSession;
    private final DynamicArray<Reservation> bookings = new DynamicArray<>();   // open bookings only

    public ParkingSlot(String id, int floor, int distance, VehicleType type) {
        this.id = id;
        this.floor = floor;
        this.distance = distance;
        this.type = type;
    }

    public SlotStatus getStatus() {
        if (outOfService) {
            return SlotStatus.OUT_OF_SERVICE;
        }
        if (currentSession != null) {
            return SlotStatus.OCCUPIED;
        }
        if (!bookings.isEmpty()) {
            return SlotStatus.RESERVED;
        }
        return SlotStatus.AVAILABLE;
    }

    /** First open booking overlapping [start, end), skipping 'ignore'. O(k) for k bookings. */
    public Reservation findConflict(LocalDateTime start, LocalDateTime end, Reservation ignore) {
        for (Reservation r : bookings) {
            if (r != ignore && Intervals.overlap(start, end, r.getStart(), r.getEnd())) {
                return r;
            }
        }
        return null;
    }

    public boolean isFreeFor(LocalDateTime start, LocalDateTime end) {
        return !outOfService && findConflict(start, end, null) == null;
    }

    /** The open booking that starts first. */
    public Reservation getNextBooking() {
        Reservation next = null;
        for (Reservation r : bookings) {
            if (next == null || r.getStart().isBefore(next.getStart())) {
                next = r;
            }
        }
        return next;
    }

    /** Plate to show on the lot map: who is parked here, or who it is held for. */
    public String getDisplayPlate() {
        if (currentSession != null) {
            return currentSession.getVehicle().getPlate();
        }
        Reservation next = getNextBooking();
        return next == null ? "" : next.getVehicle().getPlate();
    }

    // ----- changed only by ParkingLot, after it has checked the rules -----

    public void addBooking(Reservation r) {
        bookings.add(r);
    }

    public void removeBooking(Reservation r) {
        bookings.remove(r);
    }

    public void setCurrentSession(ParkingSession session) {
        this.currentSession = session;
    }

    public void setOutOfService(boolean outOfService) {
        this.outOfService = outOfService;
    }

    // ----- getters -----

    public String getId() {
        return id;
    }

    public int getFloor() {
        return floor;
    }

    public String getFloorLabel() {
        return floor == 0 ? "Ground" : "Level " + floor;
    }

    public int getDistance() {
        return distance;
    }

    public VehicleType getType() {
        return type;
    }

    public boolean isOutOfService() {
        return outOfService;
    }

    public ParkingSession getCurrentSession() {
        return currentSession;
    }

    public int getBookingCount() {
        return bookings.size();
    }

    public DynamicArray<Reservation> getBookings() {
        return new DynamicArray<>(bookings);
    }

    @Override
    public String toString() {
        return id + " (" + getFloorLabel() + ", " + type.getLabel() + ", " + distance + " m)";
    }
}
