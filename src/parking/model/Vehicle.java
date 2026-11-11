package parking.model;

import java.io.Serializable;

/**
 * A registered vehicle and its driver.
 * Module: Vehicle & reservation (Farhan Islam)
 */
public class Vehicle implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String plate;
    private final String driverName;
    private final String phone;
    private final VehicleType type;

    public Vehicle(String plate, String driverName, String phone, VehicleType type) {
        this.plate = plate;
        this.driverName = driverName;
        this.phone = phone;
        this.type = type;
    }

    public String getPlate() {
        return plate;
    }

    public String getDriverName() {
        return driverName;
    }

    public String getPhone() {
        return phone;
    }

    public VehicleType getType() {
        return type;
    }

    @Override
    public String toString() {
        return plate + " (" + type.getLabel() + ", " + driverName + ")";
    }
}
