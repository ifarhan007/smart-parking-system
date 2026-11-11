package parking.model;

/** Staff roles (slide 2, "Support staff oversight"). */
public enum Role {
    SUPERVISOR("Supervisor"),   // everything, including bay management, history and revenue
    ATTENDANT("Attendant");     // front desk: reservations, check-in, check-out

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
