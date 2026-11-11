package parking.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** One line of the activity log (staff oversight). */
public class LogEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Kind { BAY, RESERVATION, CHECK_IN, CHECK_OUT, QUEUE, CANCEL, STAFF }

    private final LocalDateTime time;
    private final String user;
    private final Kind kind;
    private final String message;

    public LogEntry(LocalDateTime time, String user, Kind kind, String message) {
        this.time = time;
        this.user = user;
        this.kind = kind;
        this.message = message;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public String getUser() {
        return user;
    }

    public Kind getKind() {
        return kind;
    }

    public String getMessage() {
        return message;
    }
}
