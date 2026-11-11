package parking.model;

import java.io.Serializable;

/** One staff change to a bay, kept on the undo stack. */
public class BayChange implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String slotId;
    private final boolean closedAfter;
    private final String by;

    public BayChange(String slotId, boolean closedAfter, String by) {
        this.slotId = slotId;
        this.closedAfter = closedAfter;
        this.by = by;
    }

    public String getSlotId() {
        return slotId;
    }

    /** True if this change closed the bay, false if it reopened it. */
    public boolean isClosedAfter() {
        return closedAfter;
    }

    public String getBy() {
        return by;
    }

    public String describe() {
        return (closedAfter ? "Closed bay " : "Reopened bay ") + slotId;
    }
}
