package parking.ui;

import java.awt.BorderLayout;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Base class for the pages shown in the main area. */
public abstract class Screen extends JPanel {

    protected final AppContext app;

    protected Screen(AppContext app) {
        super(new BorderLayout());
        this.app = app;
        setOpaque(false);
        setBorder(new EmptyBorder(4, 28, 12, 12));
    }

    public abstract String getTitle();

    public abstract String getSubtitle();

    /** Called when data changes or the clock ticks. Must not clear what the user is typing. */
    public void refresh() {
    }

    /** Called when the screen is opened. */
    public void onShow(Object arg) {
        refresh();
    }

    /** Runs an action and turns a broken rule into a red message instead of a crash. */
    protected boolean attempt(Runnable action) {
        try {
            action.run();
            app.showNotices();
            return true;
        } catch (IllegalArgumentException | IllegalStateException e) {
            app.error(e);
            return false;
        }
    }
}
