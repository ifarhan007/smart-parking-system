package parking.test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

import parking.dsa.ArrayStack;
import parking.dsa.DynamicArray;
import parking.dsa.HashTable;
import parking.dsa.Intervals;
import parking.dsa.LinkedQueue;
import parking.dsa.Searching;
import parking.dsa.Sorting;
import parking.model.ParkingSession;
import parking.model.ParkingSlot;
import parking.model.PaymentMethod;
import parking.model.Reservation;
import parking.model.SlotStatus;
import parking.model.VehicleType;
import parking.service.FeeCalculator;
import parking.service.ParkingLot;
import parking.service.ReceiptFormatter;
import parking.service.Validator;

/**
 * Automatic checks for every point of slide 4 ("How we will test it"), the waiting list,
 * the staff rules, and our own data structures (each one is cross-checked against Java's).
 *
 * Every group uses a fresh lot with fixed times, so results never depend on the clock
 * and the live data is never touched. Run from the Test Lab screen or with:
 *     java -cp out parking.Main --test
 */
public final class SystemTests {

    /** One check and whether it passed. */
    public static final class Result {
        public final String group;
        public final String name;
        public final boolean passed;

        Result(String group, String name, boolean passed) {
            this.group = group;
            this.name = name;
            this.passed = passed;
        }
    }

    private final DynamicArray<Result> results = new DynamicArray<>();
    private String group = "";

    private SystemTests() {
    }

    public static void main(String[] args) {
        DynamicArray<Result> results = runAll();
        String lastGroup = null;
        int passed = 0;
        for (Result r : results) {
            if (!r.group.equals(lastGroup)) {
                System.out.println();
                System.out.println("> " + r.group);
                lastGroup = r.group;
            }
            System.out.println("  [" + (r.passed ? "PASS" : "FAIL") + "] " + r.name);
            if (r.passed) {
                passed++;
            }
        }
        System.out.println();
        System.out.println(passed + " / " + results.size() + " checks passed");
        if (passed != results.size()) {
            System.exit(1);
        }
    }

    public static DynamicArray<Result> runAll() {
        SystemTests t = new SystemTests();
        t.bayStorage();
        t.statusUpdates();
        t.reservationLinks();
        t.doubleBooking();
        t.sessionTimes();
        t.feeRules();
        t.invalidInput();
        t.waitingQueue();
        t.staffRules();
        t.dataStructures();
        t.searchAndSort();
        return t.results;
    }

    // ------------------------------------------------------------------

    private static LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2026, 11, 9, hour, minute);
    }

    private static final LocalDateTime SETUP = at(6, 0);

    /** 3 car bays + 1 motorbike bay, 6 vehicles. */
    private static ParkingLot freshLot() {
        ParkingLot lot = new ParkingLot();
        lot.addSlot("A01", 1, 30, VehicleType.CAR, SETUP);
        lot.addSlot("A02", 1, 10, VehicleType.CAR, SETUP);
        lot.addSlot("A03", 2, 20, VehicleType.CAR, SETUP);
        lot.addSlot("M01", 1, 5, VehicleType.MOTORBIKE, SETUP);
        for (int i = 1; i <= 5; i++) {
            lot.registerVehicle("CAR 100" + i, "Driver " + word(i), "012345670" + i, VehicleType.CAR, SETUP);
        }
        lot.registerVehicle("BIKE 2001", "Rider One", "0123456799", VehicleType.MOTORBIKE, SETUP);
        return lot;
    }

    private static String word(int i) {
        String[] w = {"", "One", "Two", "Three", "Four", "Five"};
        return w[i];
    }

    private void bayStorage() {
        group = "Organized list of bays and their status";
        ParkingLot lot = freshLot();
        check("All 4 bays are stored", lot.getSlots().size() == 4);
        ParkingSlot a02 = lot.findSlot("a02");
        check("Hash table finds bay A02 (typed as 'a02')", a02 != null && a02.getId().equals("A02"));
        check("Unknown bay Z99 is not found", lot.findSlot("Z99") == null);
        check("Bays are kept nearest-first: M01, A02, A03, A01", ids(lot.getSlots()).equals("M01,A02,A03,A01"));
        check("New bays start as Free", lot.countByStatus(SlotStatus.AVAILABLE) == 4);
    }

    private void statusUpdates() {
        group = "Display updates when a bay changes";
        ParkingLot lot = freshLot();
        ParkingSlot a02 = lot.findSlot("A02");
        lot.reserve("CAR 1001", at(10, 0), at(12, 0), "A02", at(9, 0));
        check("After booking, A02 shows Reserved", a02.getStatus() == SlotStatus.RESERVED);
        check("Free count drops from 4 to 3", lot.countByStatus(SlotStatus.AVAILABLE) == 3);
        lot.checkIn("CAR 1001", at(10, 0));
        check("After check-in, A02 shows Occupied", a02.getStatus() == SlotStatus.OCCUPIED);
        lot.checkOut("CAR 1001", at(11, 30), PaymentMethod.CARD, 0);
        check("After check-out, A02 shows Free again", a02.getStatus() == SlotStatus.AVAILABLE);
        lot.reserve("CAR 1002", at(13, 0), at(14, 0), "A01", at(9, 0));
        lot.cancelReservation("CAR 1002", at(9, 5));
        check("After cancelling, A01 shows Free again", lot.findSlot("A01").getStatus() == SlotStatus.AVAILABLE);
        lot.reserve("CAR 1003", at(10, 0), at(11, 0), "A03", at(9, 0));
        check("A no-show is released once its time has passed", lot.releaseNoShows(at(11, 0)) == 1
                && lot.findSlot("A03").getStatus() == SlotStatus.AVAILABLE);
    }

    private void reservationLinks() {
        group = "Reservation linked to driver, vehicle and bay";
        ParkingLot lot = freshLot();
        Reservation r = lot.reserve("CAR 1001", at(10, 0), at(12, 0), null, at(9, 0));
        check("Automatic booking picks the nearest car bay (A02, not bike bay M01)", r != null && r.getSlot().getId().equals("A02"));
        check("Reservation holds the vehicle", r != null && r.getVehicle().getPlate().equals("CAR 1001"));
        check("Reservation holds the driver", r != null && r.getVehicle().getDriverName().equals("Driver One"));
        check("Reservation can be found by its ID", r != null && lot.findReservation(r.getId()) == r);
        check("Reservation can be found by number plate", r != null && lot.getOpenReservation("car 1001") == r);
        check("The bay lists the reservation", r != null && lot.findSlot("A02").getBookings().contains(r));
    }

    private void doubleBooking() {
        group = "The same bay is never double-booked";
        ParkingLot lot = freshLot();
        LocalDateTime now = at(7, 0);
        lot.reserve("CAR 1001", at(10, 0), at(12, 0), "A02", now);
        expectError("Overlapping 11:00-13:00 on A02", () -> lot.reserve("CAR 1002", at(11, 0), at(13, 0), "A02", now));
        expectError("Window covering it (09:00-15:00)", () -> lot.reserve("CAR 1002", at(9, 0), at(15, 0), "A02", now));
        expectError("Window inside it (10:30-11:00)", () -> lot.reserve("CAR 1002", at(10, 30), at(11, 0), "A02", now));
        check("Back-to-back 12:00-14:00 is allowed", lot.reserve("CAR 1002", at(12, 0), at(14, 0), "A02", now) != null);
        check("Back-to-back 08:00-10:00 is allowed", lot.reserve("CAR 1003", at(8, 0), at(10, 0), "A02", now) != null);
        expectError("One vehicle holding two bookings", () -> lot.reserve("CAR 1001", at(15, 0), at(16, 0), "A01", now));
        check("Overlap rule: 10-12 and 12-14 do not overlap", !Intervals.overlap(at(10, 0), at(12, 0), at(12, 0), at(14, 0)));
        check("Overlap rule: 10-12 and 11-13 overlap", Intervals.overlap(at(10, 0), at(12, 0), at(11, 0), at(13, 0)));
        expectError("Early check-in into someone else's time", () -> lot.checkIn("CAR 1002", at(11, 0)));
        lot.checkIn("CAR 1001", at(10, 0));
        expectError("Check-in while the previous car is still in the bay", () -> lot.checkIn("CAR 1002", at(12, 0)));
    }

    private void sessionTimes() {
        group = "Entry and exit times are stored correctly";
        ParkingLot lot = freshLot();
        lot.reserve("CAR 1001", at(10, 0), at(12, 0), "A02", at(9, 0));
        ParkingSession s = lot.checkIn("CAR 1001", at(10, 5));
        check("Check-in time stored as 10:05", s.getCheckIn().equals(at(10, 5)));
        check("Active session found by plate (hash table)", lot.getActiveSession("CAR 1001") == s);
        lot.checkOut("CAR 1001", at(12, 10), PaymentMethod.CARD, 0);
        check("Check-out time stored as 12:10", at(12, 10).equals(s.getCheckOut()));
        check("Time parked = 125 minutes", s.getMinutesParked() == 125);
        check("Overstay past the 12:00 booking = 10 minutes", s.getOverstayMinutes() == 10);
        check("Session moved to history", lot.getSessionHistory().contains(s) && lot.getActiveSession("CAR 1001") == null);
        check("Reservation marked Completed", s.getReservation().getStatus() == Reservation.Status.COMPLETED);
        ParkingSession w = lot.walkIn("CAR 1002", at(13, 0), 2);
        check("Walk-in gets the nearest free bay and is checked in", w != null && w.getSlot().getId().equals("A02"));
    }

    private void feeRules() {
        group = "Fee follows the rate and duration rules";
        check("0 min -> 1 billed hour (minimum)", FeeCalculator.billedHours(0) == 1);
        check("1 min -> 1 billed hour", FeeCalculator.billedHours(1) == 1);
        check("60 min -> 1 billed hour", FeeCalculator.billedHours(60) == 1);
        check("61 min -> 2 billed hours (rounded up)", FeeCalculator.billedHours(61) == 2);
        check("150 min -> 3 billed hours", FeeCalculator.billedHours(150) == 3);
        check("24 h -> 24 billed hours (long stay)", FeeCalculator.billedHours(24 * 60) == 24);
        check("Car 2 h 30 min at Tk 30 = Tk 90", FeeCalculator.fee(150, 30.0) == 90.0);
        check("Motorbike 61 min at Tk 15 = Tk 30", FeeCalculator.fee(61, 15.0) == 30.0);
        expectError("Exit before entry", () -> FeeCalculator.minutesBetween(at(12, 0), at(11, 0)));

        ParkingLot lot = freshLot();
        lot.reserve("CAR 1001", at(10, 0), at(12, 0), "A02", at(9, 0));
        lot.checkIn("CAR 1001", at(10, 0));
        expectError("Check-out before check-in", () -> lot.checkOut("CAR 1001", at(9, 0), PaymentMethod.CARD, 0));
        expectError("Cash less than the fee", () -> lot.checkOut("CAR 1001", at(12, 30), PaymentMethod.CASH, 50.0));
        check("...and the vehicle stays checked in", lot.getActiveSession("CAR 1001") != null);
        ParkingSession s = lot.checkOut("CAR 1001", at(12, 30), PaymentMethod.CASH, 100.0);
        check("Fee Tk 90.00 and change Tk 10.00", s.getFee() == 90.0 && Math.abs(s.getChange() - 10.0) < 1e-9);
        check("Receipt shows the same total", ReceiptFormatter.format(s).contains("Tk 90.00"));
        check("Revenue total adds up", lot.totalRevenue() == 90.0);
        lot.setRates(40.0, 20.0, at(13, 0));
        check("Supervisor can change the car rate", lot.rateFor(VehicleType.CAR) == 40.0);
        expectError("Rate of 0 is refused", () -> lot.setRates(0, 1, at(13, 0)));
    }

    private void invalidInput() {
        group = "Invalid input is rejected safely";
        ParkingLot lot = freshLot();
        LocalDateTime now = at(7, 0);
        expectError("Empty plate", () -> Validator.requireValidPlate(""));
        expectError("Plate with symbols '!!!'", () -> Validator.requireValidPlate("!!!"));
        expectError("Plate with no digit 'ABCDEF'", () -> Validator.requireValidPlate("ABCDEF"));
        check("Plate '  wxy   1234 ' is cleaned to 'WXY 1234'", Validator.requireValidPlate("  wxy   1234 ").equals("WXY 1234"));
        expectError("Bay ID 'A1'", () -> Validator.requireValidSlotId("A1"));
        expectError("Duplicate bay A01", () -> lot.addSlot("A01", 1, 10, VehicleType.CAR, now));
        expectError("Floor -1", () -> lot.addSlot("C01", -1, 10, VehicleType.CAR, now));
        expectError("Distance 0 m", () -> lot.addSlot("C01", 1, 0, VehicleType.CAR, now));
        expectError("Name '12345'", () -> Validator.requireValidName("12345"));
        expectError("Phone 'abc'", () -> Validator.requireValidPhone("abc"));
        expectError("Unregistered vehicle booking", () -> lot.reserve("NEW 9999", at(10, 0), at(11, 0), null, now));
        expectError("Booking an unknown bay", () -> lot.reserve("CAR 1001", at(10, 0), at(11, 0), "Z99", now));
        expectError("End time before start time", () -> lot.reserve("CAR 1001", at(12, 0), at(10, 0), null, now));
        expectError("Booking longer than 24 hours", () -> lot.reserve("CAR 1001", at(10, 0), at(10, 0).plusHours(25), null, now));
        expectError("Booking a window that already ended", () -> lot.reserve("CAR 1001", at(5, 0), at(6, 0), null, now));
        expectError("Car in a motorbike bay", () -> lot.reserve("CAR 1001", at(10, 0), at(11, 0), "M01", now));
        expectError("Check-out of a car that is not parked", () -> lot.checkOut("CAR 1002", at(12, 0), PaymentMethod.CARD, 0));
        expectError("Wrong password", () -> lot.login("admin", "nope"));
        check("Correct password logs in as Supervisor", lot.login("admin", "admin123").isSupervisor());
    }

    private void waitingQueue() {
        group = "Waiting list is first come, first served (FIFO)";
        ParkingLot lot = freshLot();
        LocalDateTime now = at(7, 0);
        lot.reserve("CAR 1001", at(10, 0), at(12, 0), null, now);
        lot.reserve("CAR 1002", at(10, 0), at(12, 0), null, now);
        lot.reserve("CAR 1003", at(10, 0), at(12, 0), null, now);
        check("With every car bay booked, a 4th car gets no bay", lot.reserve("CAR 1004", at(10, 0), at(12, 0), null, now) == null);
        lot.joinWaitingQueue("CAR 1004", at(10, 0), at(12, 0), now);
        lot.joinWaitingQueue("CAR 1005", at(10, 0), at(12, 0), now);
        check("CAR 1004 is 1st and CAR 1005 is 2nd", lot.waitingPosition("CAR 1004") == 1 && lot.waitingPosition("CAR 1005") == 2);
        expectError("Joining the list twice", () -> lot.joinWaitingQueue("CAR 1004", at(10, 0), at(12, 0), now));
        String freed = lot.getOpenReservation("CAR 1002").getSlot().getId();
        lot.cancelReservation("CAR 1002", now);
        Reservation got = lot.getOpenReservation("CAR 1004");
        check("A freed bay goes to the FIRST in line (CAR 1004)", got != null && got.getSlot().getId().equals(freed) && got.isFromWaitingQueue());
        check("CAR 1005 moves up to position 1", lot.waitingPosition("CAR 1005") == 1);
        check("The driver gets a notice", !lot.takeNotices().isEmpty());
        lot.checkIn("CAR 1001", at(10, 0));
        lot.checkOut("CAR 1001", at(10, 30), PaymentMethod.CARD, 0);
        check("Check-out also serves the list (CAR 1005 gets a bay)", lot.getOpenReservation("CAR 1005") != null && lot.getWaitingCount() == 0);
    }

    private void staffRules() {
        group = "Staff oversight rules";
        ParkingLot lot = freshLot();
        LocalDateTime now = at(7, 0);
        lot.setOutOfService("A02", true, now);
        check("Closed bay shows Closed", lot.findSlot("A02").getStatus() == SlotStatus.OUT_OF_SERVICE);
        Reservation r = lot.reserve("CAR 1001", at(10, 0), at(12, 0), null, now);
        check("Automatic booking skips the closed bay (gets A03)", r != null && r.getSlot().getId().equals("A03"));
        expectError("Booking a closed bay directly", () -> lot.reserve("CAR 1002", at(10, 0), at(12, 0), "A02", now));
        expectError("Closing a bay with an open booking", () -> lot.setOutOfService("A03", true, now));
        lot.checkIn("CAR 1001", at(10, 0));
        expectError("Closing an occupied bay", () -> lot.setOutOfService("A03", true, now));
        check("Undo stack holds the last change", lot.getUndoDepth() == 1 && lot.peekUndo().getSlotId().equals("A02"));
        lot.reserve("CAR 1002", at(10, 0), at(12, 0), null, now);         // A01, the last car bay
        lot.joinWaitingQueue("CAR 1003", at(10, 0), at(12, 0), now);
        lot.undoLastBayChange(now);                                       // reopens A02
        Reservation fromQueue = lot.getOpenReservation("CAR 1003");
        check("Undo reopens A02 and the waiting car gets it", fromQueue != null && fromQueue.getSlot().getId().equals("A02"));
        expectError("Undo with nothing left", () -> lot.undoLastBayChange(now));
        check("Activity log recorded the actions", lot.getActivityLog().size() > 10);
    }

    private void dataStructures() {
        group = "Our data structures (checked against Java's own)";
        DynamicArray<Integer> arr = new DynamicArray<>(2);
        List<Integer> javaList = new ArrayList<>();
        Random rnd = new Random(7);
        for (int i = 0; i < 500; i++) {
            int v = rnd.nextInt(1000);
            arr.add(v);
            javaList.add(v);
        }
        arr.add(0, -1);
        javaList.add(0, -1);
        arr.removeAt(10);
        javaList.remove(10);
        boolean same = arr.size() == javaList.size();
        for (int i = 0; same && i < arr.size(); i++) {
            same = arr.get(i).equals(javaList.get(i));
        }
        check("DynamicArray grows past its capacity and matches ArrayList", same && arr.capacity() >= arr.size());

        HashTable<String, Integer> table = new HashTable<>(4);
        HashMap<String, Integer> javaMap = new HashMap<>();
        for (int i = 0; i < 300; i++) {
            String key = "K" + rnd.nextInt(200);
            table.put(key, i);
            javaMap.put(key, i);
        }
        table.remove("K5");
        javaMap.remove("K5");
        boolean mapSame = table.size() == javaMap.size();
        for (String k : javaMap.keySet()) {
            mapSame &= javaMap.get(k).equals(table.get(k));
        }
        check("HashTable put/get/remove matches HashMap (300 operations)", mapSame && table.get("K5") == null);
        check("HashTable resized and keeps load factor <= 0.75", table.capacity() > 4 && table.loadFactor() <= 0.75);

        LinkedQueue<String> q = new LinkedQueue<>();
        q.enqueue("first");
        q.enqueue("second");
        q.enqueue("third");
        q.remove("second");
        check("LinkedQueue is FIFO and supports leaving the line",
                q.dequeue().equals("first") && q.dequeue().equals("third") && q.isEmpty());

        ArrayStack<Integer> st = new ArrayStack<>();
        st.push(1);
        st.push(2);
        st.push(3);
        check("ArrayStack is LIFO (3, 2, 1)", st.pop() == 3 && st.pop() == 2 && st.pop() == 1 && st.isEmpty());
    }

    private void searchAndSort() {
        group = "Searching and sorting algorithms";
        ParkingLot lot = freshLot();
        DynamicArray<ParkingSlot> byId = lot.getSlots();
        Sorting.mergeSort(byId, ParkingSlot.BY_ID);
        check("Merge sort by ID: A01, A02, A03, M01", ids(byId).equals("A01,A02,A03,M01"));
        check("Binary search finds A03 at index 2", Searching.binarySearch(byId, "A03", ParkingSlot::getId) == 2);
        check("Binary search used at most 3 comparisons for 4 bays", Searching.lastComparisons <= 3);
        check("Binary search reports Z99 as missing", Searching.binarySearch(byId, "Z99", ParkingSlot::getId) == -1);
        check("Linear search finds M01 at the front", Searching.linearSearch(lot.getSlots(), s -> s.getId().equals("M01")) == 0);
        DynamicArray<ParkingSlot> byFloor = lot.getSlots();
        Sorting.mergeSort(byFloor, (a, b) -> Integer.compare(a.getFloor(), b.getFloor()));
        check("Merge sort is stable (level 1 keeps nearest-first: M01, A02, A01)", ids(byFloor).equals("M01,A02,A01,A03"));

        Random rnd = new Random(42);
        DynamicArray<Integer> m = new DynamicArray<>();
        DynamicArray<Integer> qs = new DynamicArray<>();
        DynamicArray<Integer> ins = new DynamicArray<>();
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            int v = rnd.nextInt(5000);
            m.add(v);
            qs.add(v);
            ins.add(v);
            expected.add(v);
        }
        Collections.sort(expected);
        Sorting.mergeSort(m, Integer::compare);
        Sorting.quickSort(qs, Integer::compare);
        Sorting.insertionSort(ins, Integer::compare);
        check("Merge sort of 2000 numbers matches Java's sort", sameAs(m, expected));
        check("Quick sort of 2000 numbers matches Java's sort", sameAs(qs, expected));
        check("Insertion sort of 2000 numbers matches Java's sort", sameAs(ins, expected));
        DynamicArray<Integer> empty = new DynamicArray<>();
        Sorting.mergeSort(empty, Integer::compare);
        Sorting.quickSort(empty, Integer::compare);
        check("Sorting an empty list is safe", empty.isEmpty());
    }

    // ------------------------------------------------------------------

    private void check(String name, boolean condition) {
        results.add(new Result(group, name, condition));
    }

    private void expectError(String name, Runnable action) {
        boolean refused;
        try {
            action.run();
            refused = false;
        } catch (IllegalArgumentException | IllegalStateException e) {
            refused = true;
        }
        check(name + " -> rejected", refused);
    }

    private static String ids(DynamicArray<ParkingSlot> slots) {
        StringBuilder sb = new StringBuilder();
        for (ParkingSlot s : slots) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(s.getId());
        }
        return sb.toString();
    }

    private static boolean sameAs(DynamicArray<Integer> a, List<Integer> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).equals(b.get(i))) {
                return false;
            }
        }
        return true;
    }
}
