package parking;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.Locale;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import parking.service.DemoData;
import parking.service.ParkingLot;
import parking.service.Storage;
import parking.test.SystemTests;
import parking.ui.MainFrame;
import parking.ui.Theme;

/**
 * =====================================================================
 *   SMART PARKING MANAGEMENT SYSTEM  -  Data Structures & Algorithms Project
 *   Course   : Data Structures & Algorithms [BIC2214]
 *   Lecturer : Dr. Syed Akhter Hossain
 *   Group 6  : "Array of Hope"
 *     Nusaiba Saeerah      - project coordination, integration (ParkingLot, ui)
 *     Ramisa Anjum Liana   - parking-space module   (ParkingSlot, bay rules)
 *     Farhan Islam         - vehicle & reservation  (Vehicle, Reservation, waiting list)
 *     Nasif Kadir Fardeen  - session & billing      (ParkingSession, FeeCalculator, tests)
 * =====================================================================
 *
 * Start with no arguments for the GUI, or with --test to run the tests in the console.
 */
public final class Main {

    private static volatile boolean started;

    private Main() {
    }

    public static void main(String[] args) {
        // Always use Western digits (0-9), whatever the computer's region setting is.
        Locale.setDefault(Locale.Category.FORMAT, Locale.US);
        if (args.length > 0 && "--test".equals(args[0])) {
            SystemTests.main(new String[0]);
            return;
        }
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> report(error));
        SwingUtilities.invokeLater(() -> {
            try {
                Theme.install();
                Storage storage = new Storage(new File(System.getProperty("user.dir")));
                ParkingLot lot = storage.load();
                if (lot == null) {
                    lot = DemoData.create(LocalDateTime.now().withSecond(0).withNano(0));
                    storage.save(lot);
                }
                new MainFrame(lot, storage).setVisible(true);
                started = true;
            } catch (Throwable error) {
                report(error);
            }
        });
    }

    /** Saves any unexpected error to error-log.txt; during start-up it is also shown in a dialog. */
    private static void report(Throwable error) {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        System.err.println(trace);
        File log = new File(System.getProperty("user.dir"), "error-log.txt");
        try (PrintWriter out = new PrintWriter(new FileWriter(log, true))) {
            out.println("==== " + LocalDateTime.now() + " ====");
            out.println(trace);
        } catch (Exception ignored) {
            // logging is best effort
        }
        if (!started) {
            JOptionPane.showMessageDialog(null,
                    "The program could not start:\n\n" + error + "\n\nDetails were saved to:\n" + log.getAbsolutePath(),
                    "Smart Parking Management System", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
