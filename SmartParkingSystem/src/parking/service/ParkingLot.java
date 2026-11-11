package parking.service;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import parking.dsa.ArrayStack;
import parking.dsa.DynamicArray;
import parking.dsa.HashTable;
import parking.dsa.LinkedQueue;
import parking.dsa.Sorting;
import parking.model.BayChange;
import parking.model.LogEntry;
import parking.model.ParkingSession;
import parking.model.ParkingSlot;
import parking.model.PaymentMethod;
import parking.model.Reservation;
import parking.model.Role;
import parking.model.SlotStatus;
import parking.model.User;
import parking.model.Vehicle;
import parking.model.VehicleType;
import parking.model.WaitingRequest;

/**
 * The heart of the system: it owns every data structure and enforces every rule.
 * The GUI only collects input and shows results.
 *
 * Integration: Nusaiba Saeerah (project coordination)
 *
 * A broken rule throws IllegalArgumentException (bad input) or IllegalStateException
 * (not allowed right now), with a message written for the user.
 */
public class ParkingLot implements Serializable {

    private static final long serialVersionUID = 2L;   // 2 = Taka rates; older saved data starts fresh

    public static final int MAX_BOOKING_HOURS = 24;
    public static final int MAX_FLOOR = 9;
    public static final int MAX_DISTANCE = 999;

    // ==================================================================
    //  DATA STRUCTURES (slide 5) - all written by hand in parking.dsa
    // ==================================================================

    /** Bay storage: slot ID -> bay. O(1) lookup. */
    private final HashTable<String, ParkingSlot> slotTable = new HashTable<>();
    /** All bays, always kept nearest-to-entrance first, so linear search finds the closest free bay. */
    private final DynamicArray<ParkingSlot> slotList = new DynamicArray<>();
    /** Number plate -> vehicle. */
    private final HashTable<String, Vehicle> vehicles = new HashTable<>();
    /** Reservation ID -> reservation (every reservation ever made). */
    private final HashTable<String, Reservation> reservationById = new HashTable<>();
    /** Number plate -> that vehicle's open reservation (at most one). */
    private final HashTable<String, Reservation> openReservationByPlate = new HashTable<>();
    /** Every reservation in the order it was made. */
    private final DynamicArray<Reservation> allReservations = new DynamicArray<>();
    /** Number plate -> active parking session. O(1) at check-out. */
    private final HashTable<String, ParkingSession> activeSessions = new HashTable<>();
    /** Finished sessions = receipt records. */
    private final DynamicArray<ParkingSession> sessionHistory = new DynamicArray<>();
    /** Drivers waiting for a bay - FIFO. */
    private final LinkedQueue<WaitingRequest> waitingQueue = new LinkedQueue<>();
    /** Bay open/close changes, newest on top - for "Undo". LIFO. */
    private final ArrayStack<BayChange> undoStack = new ArrayStack<>();
    /** Staff accounts: username -> user. */
    private final HashTable<String, User> users = new HashTable<>();
    /** Everything that happened, oldest first. */
    private final DynamicArray<LogEntry> activityLog = new DynamicArray<>();

    private double carRate = 30.00;       // Tk per hour
    private double motorbikeRate = 15.00; // Tk per hour

    private int nextReservationNo = 1001;
    private int nextSessionNo = 5001;
    private int nextTicketNo = 1;

    private String actor = "System";
    private transient DynamicArray<String> notices;
    private transient DynamicArray<Runnable> listeners;

    public ParkingLot() {
        addUser("admin", "admin123", "Duty Supervisor", Role.SUPERVISOR);
        addUser("staff", "staff123", "Gate Attendant", Role.ATTENDANT);
    }

    // ==================================================================
    //  STAFF ACCOUNTS
    // ==================================================================

    private void addUser(String username, String password, String name, Role role) {
        String salt = PasswordHasher.newSalt();
        users.put(username, new User(username, name, role, salt, PasswordHasher.hash(salt, password)));
    }

    /** Returns the user, or throws if the username or password is wrong. */
    public User login(String username, String password) {
        String key = username == null ? "" : username.trim().toLowerCase();
        User u = users.get(key);
        if (u == null || password == null || !PasswordHasher.hash(u.getSalt(), password).equals(u.getPasswordHash())) {
            throw new IllegalArgumentException("Wrong username or password.");
        }
        actor = u.getDisplayName();
        return u;
    }

    public void setActor(String name) {
        actor = name;
    }

    // ==================================================================
    //  PARKING-SPACE MODULE (Ramisa Anjum Liana)
    // ==================================================================

    public ParkingSlot addSlot(String rawId, int floor, int distance, VehicleType type, LocalDateTime now) {
        String id = Validator.requireValidSlotId(rawId);
        if (slotTable.containsKey(id)) {
            throw new IllegalArgumentException("Bay " + id + " already exists.");
        }
        if (floor < 0 || floor > MAX_FLOOR) {
            throw new IllegalArgumentException("Floor must be between 0 and " + MAX_FLOOR + ".");
        }
        if (distance < 1 || distance > MAX_DISTANCE) {
            throw new IllegalArgumentException("Distance must be between 1 and " + MAX_DISTANCE + " metres.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Choose a bay type.");
        }
        ParkingSlot slot = new ParkingSlot(id, floor, distance, type);
        slotTable.put(id, slot);                                          // O(1)
        Sorting.insertSorted(slotList, slot, ParkingSlot.BY_DISTANCE);    // O(n), keeps nearest-first
        log(now, LogEntry.Kind.BAY, "Bay " + id + " added (" + slot.getFloorLabel() + ", " + type.getLabel() + ", " + distance + " m)");
        serveWaitingQueue(now);
        changed();
        return slot;
    }

    /** Only a bay with no vehicle and no bookings can be removed. */
    public void removeSlot(String rawId, LocalDateTime now) {
        ParkingSlot slot = requireSlot(rawId);
        if (slot.getCurrentSession() != null || slot.getBookingCount() > 0) {
            throw new IllegalStateException("Bay " + slot.getId() + " is in use and cannot be removed.");
        }
        slotTable.remove(slot.getId());
        slotList.remove(slot);
        log(now, LogEntry.Kind.BAY, "Bay " + slot.getId() + " removed");
        changed();
    }

    public ParkingSlot findSlot(String rawId) {
        return rawId == null ? null : slotTable.get(rawId.trim().toUpperCase());
    }

    private ParkingSlot requireSlot(String rawId) {
        String id = Validator.requireValidSlotId(rawId);
        ParkingSlot slot = slotTable.get(id);
        if (slot == null) {
            throw new IllegalArgumentException("There is no bay " + id + ".");
        }
        return slot;
    }

    /** Close or reopen a bay. A bay can only close when it is empty and has no bookings. */
    public void setOutOfService(String rawId, boolean closed, LocalDateTime now) {
        applyBayChange(requireSlot(rawId), closed, now);
        undoStack.push(new BayChange(requireSlot(rawId).getId(), closed, actor));
        changed();
    }

    private void applyBayChange(ParkingSlot slot, boolean closed, LocalDateTime now) {
        if (closed) {
            if (slot.isOutOfService()) {
                throw new IllegalStateException("Bay " + slot.getId() + " is already closed.");
            }
            if (slot.getCurrentSession() != null) {
                throw new IllegalStateException("Bay " + slot.getId() + " is occupied by "
                        + slot.getDisplayPlate() + ". Check the vehicle out first.");
            }
            if (slot.getBookingCount() > 0) {
                throw new IllegalStateException("Bay " + slot.getId() + " has " + slot.getBookingCount()
                        + " open reservation(s). Cancel them first.");
            }
            slot.setOutOfService(true);
            log(now, LogEntry.Kind.BAY, "Bay " + slot.getId() + " taken out of service");
        } else {
            if (!slot.isOutOfService()) {
                throw new IllegalStateException("Bay " + slot.getId() + " is already open.");
            }
            slot.setOutOfService(false);
            log(now, LogEntry.Kind.BAY, "Bay " + slot.getId() + " back in service");
            serveWaitingQueue(now);
        }
    }

    /** Pops the most recent bay change off the stack and reverses it. */
    public BayChange undoLastBayChange(LocalDateTime now) {
        if (undoStack.isEmpty()) {
            throw new IllegalStateException("There is nothing to undo.");
        }
        BayChange last = undoStack.peek();
        ParkingSlot slot = findSlot(last.getSlotId());
        if (slot == null) {
            undoStack.pop();
            throw new IllegalStateException("Bay " + last.getSlotId() + " no longer exists.");
        }
        applyBayChange(slot, !last.isClosedAfter(), now);   // throws if the reverse is not allowed now
        undoStack.pop();
        log(now, LogEntry.Kind.STAFF, "Undo: " + last.describe());
        changed();
        return last;
    }

    public BayChange peekUndo() {
        return undoStack.peek();
    }

    public int getUndoDepth() {
        return undoStack.size();
    }

    /** Copy of the bay list, nearest-first. */
    public DynamicArray<ParkingSlot> getSlots() {
        return new DynamicArray<>(slotList);
    }

    public int countByStatus(SlotStatus status) {
        int count = 0;
        for (ParkingSlot s : slotList) {
            if (s.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    public DynamicArray<ParkingSlot> findFreeSlots(VehicleType type, LocalDateTime start, LocalDateTime end) {
        DynamicArray<ParkingSlot> result = new DynamicArray<>();
        for (ParkingSlot s : slotList) {
            if (s.getType() == type && s.isFreeFor(start, end)) {
                result.add(s);
            }
        }
        return result;
    }

    /** Linear search over the nearest-first list: the first match is the closest free bay. O(n). */
    public ParkingSlot findNearestFree(VehicleType type, LocalDateTime start, LocalDateTime end) {
        for (ParkingSlot s : slotList) {
            if (s.getType() == type && s.isFreeFor(start, end)) {
                return s;
            }
        }
        return null;
    }

    // ==================================================================
    //  VEHICLE & RESERVATION MODULE (Farhan Islam)
    // ==================================================================

    public Vehicle registerVehicle(String rawPlate, String rawName, String rawPhone, VehicleType type, LocalDateTime now) {
        String plate = Validator.requireValidPlate(rawPlate);
        if (vehicles.containsKey(plate)) {
            throw new IllegalArgumentException("Vehicle " + plate + " is already registered.");
        }
        String name = Validator.requireValidName(rawName);
        String phone = Validator.requireValidPhone(rawPhone);
        if (type == null) {
            throw new IllegalArgumentException("Choose a vehicle type.");
        }
        Vehicle v = new Vehicle(plate, name, phone, type);
        vehicles.put(plate, v);
        log(now, LogEntry.Kind.RESERVATION, "Vehicle " + plate + " registered to " + name);
        changed();
        return v;
    }

    public Vehicle findVehicle(String rawPlate) {
        return vehicles.get(Validator.normalizePlate(rawPlate));
    }

    private Vehicle requireVehicle(String rawPlate) {
        String plate = Validator.requireValidPlate(rawPlate);
        Vehicle v = vehicles.get(plate);
        if (v == null) {
            throw new IllegalArgumentException("Vehicle " + plate + " is not registered.");
        }
        return v;
    }

    /** Throws if the vehicle is already parked, booked, or waiting. */
    public void checkCanBook(String rawPlate) {
        String plate = requireVehicle(rawPlate).getPlate();
        ParkingSession s = activeSessions.get(plate);
        if (s != null) {
            throw new IllegalStateException(plate + " is already parked in bay " + s.getSlot().getId() + ".");
        }
        Reservation r = openReservationByPlate.get(plate);
        if (r != null) {
            throw new IllegalStateException(plate + " already has reservation " + r.getId() + " for bay "
                    + r.getSlot().getId() + " (" + Fmt.window(r.getStart(), r.getEnd()) + ").");
        }
        int pos = waitingPosition(plate);
        if (pos > 0) {
            throw new IllegalStateException(plate + " is already on the waiting list (position " + pos + ").");
        }
    }

    /**
     * Books a bay for [start, end).
     * preferredSlotId null  -> linear search picks the nearest free bay.
     * preferredSlotId given -> hash table finds the bay, then the overlap check runs.
     * Returns null only if no suitable bay is free (the caller can offer the waiting list).
     */
    public Reservation reserve(String rawPlate, LocalDateTime start, LocalDateTime end, String preferredSlotId,
                               LocalDateTime now) {
        checkCanBook(rawPlate);
        Vehicle v = requireVehicle(rawPlate);
        Validator.requireValidWindow(start, end, MAX_BOOKING_HOURS);
        if (now != null && !end.isAfter(now)) {
            throw new IllegalArgumentException("That time window has already ended.");
        }
        ParkingSlot slot;
        if (preferredSlotId != null) {
            slot = requireSlot(preferredSlotId);
            checkSlotCanTake(slot, v, start, end, null);
        } else {
            slot = findNearestFree(v.getType(), start, end);
            if (slot == null) {
                return null;
            }
        }
        return createReservation(v, slot, start, end, now, false, false);
    }

    /** The double-booking guard: the new window against every open booking on the bay. */
    private void checkSlotCanTake(ParkingSlot slot, Vehicle v, LocalDateTime start, LocalDateTime end, Reservation ignore) {
        if (slot.isOutOfService()) {
            throw new IllegalStateException("Bay " + slot.getId() + " is closed.");
        }
        if (slot.getType() != v.getType()) {
            throw new IllegalStateException("Bay " + slot.getId() + " is a " + slot.getType().getLabel().toLowerCase()
                    + " bay, but " + v.getPlate() + " is a " + v.getType().getLabel().toLowerCase() + ".");
        }
        Reservation clash = slot.findConflict(start, end, ignore);
        if (clash != null) {
            throw new IllegalStateException("Double booking blocked: bay " + slot.getId() + " is already booked by "
                    + clash.getId() + " for " + Fmt.window(clash.getStart(), clash.getEnd()) + ".");
        }
    }

    private Reservation createReservation(Vehicle v, ParkingSlot slot, LocalDateTime start, LocalDateTime end,
                                          LocalDateTime now, boolean fromQueue, boolean walkIn) {
        Reservation r = new Reservation("R" + nextReservationNo++, v, slot, start, end,
                now == null ? start : now, fromQueue, walkIn);
        slot.addBooking(r);
        reservationById.put(r.getId(), r);
        openReservationByPlate.put(v.getPlate(), r);
        allReservations.add(r);
        log(now == null ? start : now, LogEntry.Kind.RESERVATION, "Reservation " + r.getId() + ": " + v.getPlate()
                + " -> bay " + slot.getId() + ", " + Fmt.window(start, end) + (fromQueue ? " (from waiting list)" : ""));
        changed();
        return r;
    }

    /** Cancels an ACTIVE reservation, found by ID (R1001) or number plate. */
    public Reservation cancelReservation(String idOrPlate, LocalDateTime now) {
        Reservation r = findReservation(idOrPlate);
        if (r == null) {
            r = openReservationByPlate.get(Validator.normalizePlate(idOrPlate));
        }
        if (r == null) {
            throw new IllegalArgumentException("No reservation found for \"" + idOrPlate + "\".");
        }
        if (r.getStatus() == Reservation.Status.CHECKED_IN) {
            throw new IllegalStateException(r.getId() + " is already checked in. Use check-out instead.");
        }
        if (r.getStatus() != Reservation.Status.ACTIVE) {
            throw new IllegalStateException(r.getId() + " is already " + r.getStatus().getLabel().toLowerCase() + ".");
        }
        r.setStatus(Reservation.Status.CANCELLED);
        r.getSlot().removeBooking(r);
        openReservationByPlate.remove(r.getVehicle().getPlate());
        log(now, LogEntry.Kind.CANCEL, "Reservation " + r.getId() + " cancelled, bay " + r.getSlot().getId() + " released");
        serveWaitingQueue(now);
        changed();
        return r;
    }

    /**
     * Releases bookings whose time ran out without a check-in (no-shows), so a bay
     * never stays "Reserved" for nobody. Returns how many were released.
     */
    public int releaseNoShows(LocalDateTime now) {
        DynamicArray<Reservation> expired = new DynamicArray<>();
        for (Reservation r : allReservations) {
            if (r.getStatus() == Reservation.Status.ACTIVE && !r.getEnd().isAfter(now)) {
                expired.add(r);
            }
        }
        for (Reservation r : expired) {
            r.setStatus(Reservation.Status.CANCELLED);
            r.getSlot().removeBooking(r);
            openReservationByPlate.remove(r.getVehicle().getPlate());
            log(now, LogEntry.Kind.CANCEL, "No-show: " + r.getId() + " (" + r.getVehicle().getPlate()
                    + ") released bay " + r.getSlot().getId());
        }
        if (!expired.isEmpty()) {
            serveWaitingQueue(now);
            changed();
        }
        return expired.size();
    }

    public Reservation findReservation(String id) {
        return id == null ? null : reservationById.get(id.trim().toUpperCase());
    }

    public Reservation getOpenReservation(String rawPlate) {
        return openReservationByPlate.get(Validator.normalizePlate(rawPlate));
    }

    // ----- waiting list (FIFO queue) -----

    public WaitingRequest joinWaitingQueue(String rawPlate, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        checkCanBook(rawPlate);
        Vehicle v = requireVehicle(rawPlate);
        Validator.requireValidWindow(start, end, MAX_BOOKING_HOURS);
        WaitingRequest w = new WaitingRequest(nextTicketNo++, v, start, end, now);
        waitingQueue.enqueue(w);                                  // O(1) at the back
        log(now, LogEntry.Kind.QUEUE, "Waiting list: ticket #" + w.getTicketNo() + " for " + v.getPlate());
        changed();
        return w;
    }

    public WaitingRequest leaveWaitingQueue(String rawPlate, LocalDateTime now) {
        String plate = Validator.normalizePlate(rawPlate);
        for (WaitingRequest w : waitingQueue) {
            if (w.getVehicle().getPlate().equals(plate)) {
                waitingQueue.remove(w);
                log(now, LogEntry.Kind.QUEUE, "Waiting list: ticket #" + w.getTicketNo() + " (" + plate + ") left");
                changed();
                return w;
            }
        }
        throw new IllegalArgumentException(plate + " is not on the waiting list.");
    }

    /** 1-based position on the waiting list, or -1. */
    public int waitingPosition(String rawPlate) {
        String plate = Validator.normalizePlate(rawPlate);
        int pos = 1;
        for (WaitingRequest w : waitingQueue) {
            if (w.getVehicle().getPlate().equals(plate)) {
                return pos;
            }
            pos++;
        }
        return -1;
    }

    /**
     * Runs whenever a bay may have become free. Walks the queue once, front to back:
     * a request that now fits gets a bay; the rest go back in the same order.
     */
    public DynamicArray<Reservation> serveWaitingQueue(LocalDateTime now) {
        DynamicArray<Reservation> assigned = new DynamicArray<>();
        int size = waitingQueue.size();
        for (int i = 0; i < size; i++) {
            WaitingRequest w = waitingQueue.dequeue();                       // O(1) from the front
            boolean stillValid = now == null || w.getEnd().isAfter(now);
            ParkingSlot slot = stillValid ? findNearestFree(w.getVehicle().getType(), w.getStart(), w.getEnd()) : null;
            if (slot != null) {
                Reservation r = createReservation(w.getVehicle(), slot, w.getStart(), w.getEnd(), now, true, false);
                assigned.add(r);
                notices().add("Waiting ticket #" + w.getTicketNo() + " (" + w.getVehicle().getPlate()
                        + ") was given bay " + slot.getId() + " - reservation " + r.getId() + ".");
            } else if (stillValid) {
                waitingQueue.enqueue(w);                                     // keeps its place in line
            } else {
                log(now, LogEntry.Kind.QUEUE, "Waiting list: ticket #" + w.getTicketNo() + " expired");
            }
        }
        return assigned;
    }

    // ==================================================================
    //  SESSION & BILLING MODULE (Nasif Kadir Fardeen)
    // ==================================================================

    public ParkingSession checkIn(String rawPlate, LocalDateTime arrival) {
        Vehicle v = requireVehicle(rawPlate);
        String plate = v.getPlate();
        if (arrival == null) {
            throw new IllegalArgumentException("Arrival time is required.");
        }
        ParkingSession existing = activeSessions.get(plate);
        if (existing != null) {
            throw new IllegalStateException(plate + " is already checked in at bay " + existing.getSlot().getId() + ".");
        }
        Reservation r = openReservationByPlate.get(plate);
        if (r == null) {
            throw new IllegalStateException("No reservation found for " + plate + ". Reserve a bay or use walk-in.");
        }
        if (!arrival.isBefore(r.getEnd())) {
            throw new IllegalStateException("Reservation " + r.getId() + " ended at " + Fmt.shortTime(r.getEnd())
                    + ". Please make a new booking.");
        }
        ParkingSlot slot = r.getSlot();
        if (slot.getCurrentSession() != null) {
            throw new IllegalStateException("Bay " + slot.getId() + " is still occupied by "
                    + slot.getCurrentSession().getVehicle().getPlate() + ". Please ask staff for help.");
        }
        if (arrival.isBefore(r.getStart())) {        // early arrival must not eat into someone else's booking
            Reservation clash = slot.findConflict(arrival, r.getEnd(), r);
            if (clash != null) {
                throw new IllegalStateException("Too early: bay " + slot.getId() + " is booked by " + clash.getId()
                        + " until " + Fmt.clock(clash.getEnd()) + ". Check-in opens at " + Fmt.clock(clash.getEnd()) + ".");
            }
        }
        ParkingSession session = new ParkingSession("S" + nextSessionNo++, r, arrival, actor);
        r.setStatus(Reservation.Status.CHECKED_IN);
        slot.setCurrentSession(session);
        activeSessions.put(plate, session);
        log(arrival, LogEntry.Kind.CHECK_IN, "Check-in " + session.getId() + ": " + plate + " at bay " + slot.getId());
        changed();
        return session;
    }

    /** Drive-up without a booking: nearest free bay from now for the expected stay, then check in. */
    public ParkingSession walkIn(String rawPlate, LocalDateTime arrival, int expectedHours) {
        if (expectedHours < 1 || expectedHours > MAX_BOOKING_HOURS) {
            throw new IllegalArgumentException("Expected stay must be 1-" + MAX_BOOKING_HOURS + " hours.");
        }
        if (arrival == null) {
            throw new IllegalArgumentException("Arrival time is required.");
        }
        checkCanBook(rawPlate);
        Vehicle v = requireVehicle(rawPlate);
        LocalDateTime end = arrival.plusHours(expectedHours);
        ParkingSlot slot = null;
        for (ParkingSlot s : slotList) {         // nearest bay that is free for the stay AND empty right now
            if (s.getType() == v.getType() && s.isFreeFor(arrival, end) && s.getCurrentSession() == null) {
                slot = s;
                break;
            }
        }
        if (slot == null) {
            return null;
        }
        createReservation(v, slot, arrival, end, arrival, false, true);
        return checkIn(rawPlate, arrival);
    }

    public FeeCalculator.Quote quote(String rawPlate, LocalDateTime exit) {
        ParkingSession s = activeSessions.get(Validator.normalizePlate(rawPlate));
        if (s == null) {
            throw new IllegalStateException(Validator.normalizePlate(rawPlate) + " is not checked in.");
        }
        return new FeeCalculator.Quote(FeeCalculator.minutesBetween(s.getCheckIn(), exit), rateFor(s.getVehicle().getType()));
    }

    /** Ends the session: fee, receipt record, bay released, waiting list served. */
    public ParkingSession checkOut(String rawPlate, LocalDateTime exit, PaymentMethod method, double amountTendered) {
        String plate = Validator.requireValidPlate(rawPlate);
        ParkingSession s = activeSessions.get(plate);                     // O(1)
        if (s == null) {
            throw new IllegalStateException(plate + " is not checked in.");
        }
        if (method == null) {
            throw new IllegalArgumentException("Choose a payment method.");
        }
        FeeCalculator.Quote q = new FeeCalculator.Quote(FeeCalculator.minutesBetween(s.getCheckIn(), exit),
                rateFor(s.getVehicle().getType()));
        double tendered = method == PaymentMethod.CASH ? amountTendered : q.fee;
        if (method == PaymentMethod.CASH && tendered + 0.0001 < q.fee) {
            throw new IllegalArgumentException("Cash received (" + Fmt.money(tendered) + ") is less than the fee ("
                    + Fmt.money(q.fee) + ").");
        }
        s.close(exit, q.minutes, q.billedHours, q.rate, q.fee, method, tendered, actor);

        Reservation r = s.getReservation();
        r.setStatus(Reservation.Status.COMPLETED);
        ParkingSlot slot = r.getSlot();
        slot.removeBooking(r);
        slot.setCurrentSession(null);
        activeSessions.remove(plate);
        openReservationByPlate.remove(plate);
        sessionHistory.add(s);
        log(exit, LogEntry.Kind.CHECK_OUT, "Check-out " + s.getId() + ": " + plate + " left bay " + slot.getId()
                + ", paid " + Fmt.money(s.getFee()) + " by " + method.getLabel());
        serveWaitingQueue(exit);
        changed();
        return s;
    }

    public ParkingSession getActiveSession(String rawPlate) {
        return activeSessions.get(Validator.normalizePlate(rawPlate));
    }

    public ParkingSession findSessionById(String id) {
        String key = id == null ? "" : id.trim().toUpperCase();
        for (ParkingSession s : sessionHistory) {          // linear search
            if (s.getId().equals(key)) {
                return s;
            }
        }
        for (ParkingSession s : activeSessions.values()) {
            if (s.getId().equals(key)) {
                return s;
            }
        }
        return null;
    }

    // ----- rates -----

    public double rateFor(VehicleType type) {
        return type == VehicleType.MOTORBIKE ? motorbikeRate : carRate;
    }

    public void setRates(double car, double motorbike, LocalDateTime now) {
        if (car < 1 || motorbike < 1 || car > 1000 || motorbike > 1000) {
            throw new IllegalArgumentException("Rates must be between " + Fmt.money(1) + " and " + Fmt.money(1000) + " per hour.");
        }
        carRate = car;
        motorbikeRate = motorbike;
        log(now, LogEntry.Kind.STAFF, "Rates changed: car " + Fmt.money(car) + "/h, motorbike " + Fmt.money(motorbike) + "/h");
        changed();
    }

    // ==================================================================
    //  REPORTS AND VIEWS
    // ==================================================================

    /** Active sessions, oldest check-in first (merge sort). */
    public DynamicArray<ParkingSession> getActiveSessions() {
        DynamicArray<ParkingSession> list = activeSessions.values();
        Sorting.mergeSort(list, (a, b) -> a.getCheckIn().compareTo(b.getCheckIn()));
        return list;
    }

    public DynamicArray<ParkingSession> getSessionHistory() {
        return new DynamicArray<>(sessionHistory);
    }

    public DynamicArray<Reservation> getAllReservations() {
        return new DynamicArray<>(allReservations);
    }

    public DynamicArray<WaitingRequest> getWaitingQueue() {
        DynamicArray<WaitingRequest> list = new DynamicArray<>();
        for (WaitingRequest w : waitingQueue) {
            list.add(w);
        }
        return list;
    }

    public DynamicArray<LogEntry> getActivityLog() {
        return new DynamicArray<>(activityLog);
    }

    public DynamicArray<Vehicle> getVehicles() {
        return vehicles.values();
    }

    public double totalRevenue() {
        double total = 0;
        for (ParkingSession s : sessionHistory) {
            total += s.getFee();
        }
        return total;
    }

    public double revenueOn(LocalDate day) {
        double total = 0;
        for (ParkingSession s : sessionHistory) {
            if (s.getCheckOut().toLocalDate().equals(day)) {
                total += s.getFee();
            }
        }
        return total;
    }

    public int sessionsOn(LocalDate day) {
        int count = 0;
        for (ParkingSession s : sessionHistory) {
            if (s.getCheckOut().toLocalDate().equals(day)) {
                count++;
            }
        }
        return count;
    }

    /** Latest time recorded anywhere - the clock is never allowed to go back before it. */
    public LocalDateTime latestEventTime() {
        LocalDateTime latest = null;
        for (LogEntry e : activityLog) {
            if (latest == null || e.getTime().isAfter(latest)) {
                latest = e.getTime();
            }
        }
        return latest;
    }

    // ----- raw structures, read-only use by the DSA Lab -----

    public HashTable<String, ParkingSlot> getSlotTable() {
        return slotTable;
    }

    public HashTable<String, Vehicle> getVehicleTable() {
        return vehicles;
    }

    public int getVehicleCount() {
        return vehicles.size();
    }

    public int getReservationCount() {
        return reservationById.size();
    }

    public int getOpenReservationCount() {
        return openReservationByPlate.size();
    }

    public int getActiveSessionCount() {
        return activeSessions.size();
    }

    public int getWaitingCount() {
        return waitingQueue.size();
    }

    // ==================================================================
    //  CHANGE NOTIFICATION
    // ==================================================================

    public void addListener(Runnable r) {
        listeners().add(r);
    }

    private void changed() {
        for (Runnable r : listeners()) {
            r.run();
        }
    }

    /** Messages produced as a side effect (waiting-list assignments). Returns and clears them. */
    public DynamicArray<String> takeNotices() {
        DynamicArray<String> copy = new DynamicArray<>(notices());
        notices().clear();
        return copy;
    }

    private DynamicArray<String> notices() {
        if (notices == null) {
            notices = new DynamicArray<>();
        }
        return notices;
    }

    private DynamicArray<Runnable> listeners() {
        if (listeners == null) {
            listeners = new DynamicArray<>();
        }
        return listeners;
    }

    private void log(LocalDateTime time, LogEntry.Kind kind, String message) {
        activityLog.add(new LogEntry(time == null ? LocalDateTime.now().withSecond(0).withNano(0) : time, actor, kind, message));
    }
}
