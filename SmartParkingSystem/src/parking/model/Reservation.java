package parking.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * A booking that links a driver's vehicle to one bay for a time window
 * (slide 4: "Reservation linked to driver, vehicle, and bay").
 * Module: Vehicle & reservation (Farhan Islam)
 *
 * ACTIVE -> CHECKED_IN -> COMPLETED,  or  ACTIVE -> CANCELLED.
 * ACTIVE and CHECKED_IN are "open" and block the bay for their window.
 */
public class Reservation implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Status {
        ACTIVE("Active"), CHECKED_IN("Checked in"), COMPLETED("Completed"), CANCELLED("Cancelled");

        private final String label;

        Status(String label) {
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

    private final String id;
    private final Vehicle vehicle;
    private final ParkingSlot slot;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final LocalDateTime createdAt;
    private final boolean fromWaitingQueue;
    private final boolean walkIn;
    private Status status = Status.ACTIVE;

    public Reservation(String id, Vehicle vehicle, ParkingSlot slot, LocalDateTime start, LocalDateTime end,
                       LocalDateTime createdAt, boolean fromWaitingQueue, boolean walkIn) {
        this.id = id;
        this.vehicle = vehicle;
        this.slot = slot;
        this.start = start;
        this.end = end;
        this.createdAt = createdAt;
        this.fromWaitingQueue = fromWaitingQueue;
        this.walkIn = walkIn;
    }

    public boolean isOpen() {
        return status == Status.ACTIVE || status == Status.CHECKED_IN;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public ParkingSlot getSlot() {
        return slot;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isFromWaitingQueue() {
        return fromWaitingQueue;
    }

    public boolean isWalkIn() {
        return walkIn;
    }

    public String getSource() {
        return fromWaitingQueue ? "Waiting list" : walkIn ? "Walk-in" : "Booking";
    }
}
