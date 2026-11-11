package parking.ui;

import java.time.LocalDateTime;

import javax.swing.JFrame;

import parking.model.User;
import parking.service.Clock;
import parking.service.ParkingLot;
import parking.ui.components.Toast;

/** What every screen can use from the main window. */
public interface AppContext {

    ParkingLot lot();

    Clock clock();

    User user();

    JFrame frame();

    default LocalDateTime now() {
        return clock().now();
    }

    /** Opens a screen; arg is optional extra input (e.g. a plate or bay to preselect). */
    void go(String screenId, Object arg);

    void toast(String message, Toast.Kind kind);

    default void error(Throwable e) {
        toast(e.getMessage() == null ? e.toString() : e.getMessage(), Toast.Kind.ERROR);
    }

    /** Shows waiting-list news produced by the last action. */
    void showNotices();

    void login(User user);

    void logout();

    void resetDemoData();
}
