package parking.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * One visit from check-in to check-out. After check-out it is also the receipt record.
 * Module: Session & billing (Nasif Kadir Fardeen)
 */
public class ParkingSession implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final Reservation reservation;
    private final LocalDateTime checkIn;
    private final String checkedInBy;
    private LocalDateTime checkOut;      // null while parked
    private long minutesParked;
    private int billedHours;
    private double rate;
    private double fee;
    private PaymentMethod paymentMethod;
    private double amountTendered;
    private String checkedOutBy;

    public ParkingSession(String id, Reservation reservation, LocalDateTime checkIn, String checkedInBy) {
        this.id = id;
        this.reservation = reservation;
        this.checkIn = checkIn;
        this.checkedInBy = checkedInBy;
    }

    public void close(LocalDateTime checkOut, long minutesParked, int billedHours, double rate, double fee,
                      PaymentMethod method, double amountTendered, String checkedOutBy) {
        this.checkOut = checkOut;
        this.minutesParked = minutesParked;
        this.billedHours = billedHours;
        this.rate = rate;
        this.fee = fee;
        this.paymentMethod = method;
        this.amountTendered = amountTendered;
        this.checkedOutBy = checkedOutBy;
    }

    public boolean isActive() {
        return checkOut == null;
    }

    /** Minutes past the end of the booking (0 if none). */
    public long getOverstayMinutes() {
        if (checkOut == null || !checkOut.isAfter(reservation.getEnd())) {
            return 0;
        }
        return java.time.Duration.between(reservation.getEnd(), checkOut).toMinutes();
    }

    public String getId() {
        return id;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public Vehicle getVehicle() {
        return reservation.getVehicle();
    }

    public ParkingSlot getSlot() {
        return reservation.getSlot();
    }

    public LocalDateTime getCheckIn() {
        return checkIn;
    }

    public LocalDateTime getCheckOut() {
        return checkOut;
    }

    public long getMinutesParked() {
        return minutesParked;
    }

    public int getBilledHours() {
        return billedHours;
    }

    public double getRate() {
        return rate;
    }

    public double getFee() {
        return fee;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    public double getChange() {
        return Math.max(0, amountTendered - fee);
    }

    public String getCheckedInBy() {
        return checkedInBy;
    }

    public String getCheckedOutBy() {
        return checkedOutBy;
    }
}
