package parking.model;

/** Every bay is built for one vehicle type, and each type has its own hourly rate. */
public enum VehicleType {
    CAR("Car"),
    MOTORBIKE("Motorbike");

    private final String label;

    VehicleType(String label) {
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
