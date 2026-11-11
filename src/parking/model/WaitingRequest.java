package parking.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** A driver waiting for a bay. Kept in a FIFO LinkedQueue. */
public class WaitingRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int ticketNo;
    private final Vehicle vehicle;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final LocalDateTime joinedAt;

    public WaitingRequest(int ticketNo, Vehicle vehicle, LocalDateTime start, LocalDateTime end, LocalDateTime joinedAt) {
        this.ticketNo = ticketNo;
        this.vehicle = vehicle;
        this.start = start;
        this.end = end;
        this.joinedAt = joinedAt;
    }

    public int getTicketNo() {
        return ticketNo;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
