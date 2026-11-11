package parking.service;

import java.time.LocalDateTime;

import parking.model.PaymentMethod;
import parking.model.VehicleType;

/**
 * Starting data for a demo: 10 bays on two levels, matching the "4 / 10 free"
 * lot on the title slide, plus two days of history so the reports are not empty.
 */
public final class DemoData {

    private DemoData() {
    }

    public static ParkingLot create(LocalDateTime now) {
        ParkingLot lot = new ParkingLot();
        lot.setActor("System");
        LocalDateTime setup = now.minusDays(2).withHour(7).withMinute(0);

        lot.addSlot("A01", 1, 12, VehicleType.CAR, setup);
        lot.addSlot("A02", 1, 18, VehicleType.CAR, setup);
        lot.addSlot("A03", 1, 24, VehicleType.CAR, setup);
        lot.addSlot("A04", 1, 30, VehicleType.CAR, setup);
        lot.addSlot("A05", 1, 8, VehicleType.MOTORBIKE, setup);
        lot.addSlot("B01", 2, 40, VehicleType.CAR, setup);
        lot.addSlot("B02", 2, 46, VehicleType.CAR, setup);
        lot.addSlot("B03", 2, 52, VehicleType.CAR, setup);
        lot.addSlot("B04", 2, 58, VehicleType.CAR, setup);
        lot.addSlot("B05", 2, 36, VehicleType.MOTORBIKE, setup);

        String[][] people = {
                {"GA 11-2233", "Rahim Uddin", "01711000081", "CAR"},
                {"KHA 12-3456", "Sadia Rahman", "01711000082", "CAR"},
                {"GA 21-4680", "Tanvir Hasan", "01711000083", "CAR"},
                {"GHA 13-0007", "Nadia Karim", "01711000084", "CAR"},
                {"HA 14-9012", "Arif Hossain", "01711000085", "MOTORBIKE"},
                {"GA 15-3456", "Farzana Akter", "01711000086", "CAR"},
                {"KHA 16-7788", "Imran Chowdhury", "01711000087", "CAR"},
                {"HA 17-4321", "Nusrat Jahan", "01711000088", "MOTORBIKE"},
                {"GA 18-1100", "Mehedi Hasan", "01711000089", "CAR"},
        };
        for (String[] p : people) {
            lot.registerVehicle(p[0], p[1], p[2], VehicleType.valueOf(p[3]), setup);
        }

        // ----- two days of finished visits (history, revenue, receipts) -----
        Object[][] visits = {
                // plate, days ago, start hour, start minute, minutes parked, payment
                {"KHA 12-3456", 2, 8, 10, 145, PaymentMethod.CARD},
                {"GA 21-4680", 2, 9, 30, 50, PaymentMethod.CASH},
                {"HA 14-9012", 2, 10, 5, 200, PaymentMethod.EWALLET},
                {"KHA 16-7788", 2, 13, 40, 95, PaymentMethod.EWALLET},
                {"GA 15-3456", 1, 8, 0, 480, PaymentMethod.CARD},
                {"HA 17-4321", 1, 9, 15, 75, PaymentMethod.CASH},
                {"GA 18-1100", 1, 11, 20, 130, PaymentMethod.EWALLET},
                {"GHA 13-0007", 1, 14, 0, 61, PaymentMethod.CARD},
                {"GA 21-4680", 1, 16, 45, 185, PaymentMethod.EWALLET},
        };
        for (Object[] v : visits) {
            String plate = (String) v[0];
            LocalDateTime in = now.minusDays((Integer) v[1]).withHour((Integer) v[2]).withMinute((Integer) v[3]);
            LocalDateTime out = in.plusMinutes((Integer) v[4]);
            int hours = (int) Math.max(1, Math.ceil((Integer) v[4] / 60.0));
            lot.walkIn(plate, in, hours);
            PaymentMethod m = (PaymentMethod) v[5];
            double fee = FeeCalculator.billedHours((Integer) v[4]) * lot.rateFor(lot.findVehicle(plate).getType());
            lot.checkOut(plate, out, m, m == PaymentMethod.CASH ? Math.ceil(fee / 50.0) * 50 : fee);
        }

        // ----- earlier today -----
        Object[][] today = {
                {"GA 18-1100", 420, 95, PaymentMethod.CARD},
                {"HA 17-4321", 330, 50, PaymentMethod.CASH},
                {"GHA 13-0007", 260, 125, PaymentMethod.EWALLET},
        };
        for (Object[] v : today) {
            String plate = (String) v[0];
            LocalDateTime in = now.minusMinutes((Integer) v[1]);
            int mins = (Integer) v[2];
            lot.walkIn(plate, in, (int) Math.max(1, Math.ceil(mins / 60.0)));
            PaymentMethod m = (PaymentMethod) v[3];
            double fee = FeeCalculator.billedHours(mins) * lot.rateFor(lot.findVehicle(plate).getType());
            lot.checkOut(plate, in.plusMinutes(mins), m, m == PaymentMethod.CASH ? Math.ceil(fee / 50.0) * 50 : fee);
        }

        // ----- right now: 3 parked, 2 booked, 1 closed -> 4 / 10 free -----
        lot.walkIn("GA 11-2233", now.minusMinutes(95), 3);       // A01
        lot.walkIn("HA 14-9012", now.minusMinutes(40), 2);       // A05 (motorbike)
        lot.reserve("KHA 16-7788", now.minusMinutes(150), now.plusMinutes(90), "B02", now.minusMinutes(170));
        lot.checkIn("KHA 16-7788", now.minusMinutes(150));        // B02
        lot.reserve("KHA 12-3456", now.plusMinutes(45), now.plusMinutes(165), "A03", now.minusMinutes(20));
        lot.reserve("GA 15-3456", now.plusHours(2), now.plusHours(4), "B01", now.minusMinutes(10));
        lot.setOutOfService("B04", true, now.minusMinutes(60));

        lot.takeNotices();
        return lot;
    }
}
