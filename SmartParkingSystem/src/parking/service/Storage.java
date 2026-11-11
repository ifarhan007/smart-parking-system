package parking.service;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Saves every record to disk so nothing is lost when the program closes
 * (slide 3: paper logs and disconnected records make tracking harder).
 */
public final class Storage {

    private final File file;

    public Storage(File folder) {
        File dataDir = new File(folder, "data");
        if (!dataDir.exists() && !dataDir.mkdirs()) {
            System.err.println("Could not create " + dataDir);
        }
        this.file = new File(dataDir, "smart-parking.dat");
    }

    public File getFile() {
        return file;
    }

    /** Returns the saved lot, or null if there is none or it cannot be read. */
    public ParkingLot load() {
        if (!file.exists()) {
            return null;
        }
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            return (ParkingLot) in.readObject();
        } catch (Exception e) {
            System.err.println("Saved data could not be read, starting fresh: " + e);
            return null;
        }
    }

    /** Writes to a temporary file first, then swaps it in, so a crash never leaves half a file. */
    public void save(ParkingLot lot) {
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(temp)))) {
            out.writeObject(lot);
        } catch (Exception e) {
            System.err.println("Could not save data: " + e);
            return;
        }
        if (file.exists() && !file.delete()) {
            System.err.println("Could not replace " + file);
        }
        if (!temp.renameTo(file)) {
            System.err.println("Could not rename " + temp);
        }
    }

    public void delete() {
        if (file.exists() && !file.delete()) {
            System.err.println("Could not delete " + file);
        }
    }
}
