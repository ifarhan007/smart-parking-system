package parking.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import parking.dsa.DynamicArray;
import parking.dsa.HashTable;
import parking.model.SlotStatus;
import parking.model.User;
import parking.service.Clock;
import parking.service.DemoData;
import parking.service.Fmt;
import parking.service.ParkingLot;
import parking.service.Storage;
import parking.ui.components.Chip;
import parking.ui.components.IconBadge;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.Ui;
import parking.ui.screens.BaysScreen;
import parking.ui.screens.CheckInScreen;
import parking.ui.screens.CheckOutScreen;
import parking.ui.screens.DashboardScreen;
import parking.ui.screens.DsaLabScreen;
import parking.ui.screens.HistoryScreen;
import parking.ui.screens.LoginScreen;
import parking.ui.screens.ReservationsScreen;
import parking.ui.screens.ReserveScreen;
import parking.ui.screens.TestLabScreen;

/** The main window: login page, then sidebar + header + screens. */
public class MainFrame extends JFrame implements AppContext {

    private ParkingLot lot;
    private final Storage storage;
    private final Clock clock = new Clock();
    private User user;

    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final CardLayout screenCards = new CardLayout();
    private final JPanel content = new JPanel(screenCards);
    private final HashTable<String, Screen> screens = new HashTable<>();
    private final DynamicArray<NavItem> navItems = new DynamicArray<>();
    private Screen current;
    private JComponent managementLabel;
    private String currentId;
    private boolean refreshPending;

    private final JLabel pageTitle = Ui.label("", Theme.bold(24), Theme.TEXT);
    private final JLabel pageSubtitle = Ui.label("", Theme.plain(13), Theme.MUTED);
    private final JLabel clockLabel = Ui.label("", Theme.bold(14), Theme.TEXT);
    private final Chip clockMode = new Chip("LIVE", Theme.GREEN_SOFT, Theme.GREEN_TEXT);
    private final Chip freeChip = new Chip("", Theme.GREEN_SOFT, Theme.GREEN_TEXT);
    private final JLabel userName = Ui.label("", Theme.bold(14), Color.WHITE);
    private final JLabel userRole = Ui.label("", Theme.plain(12), Theme.ON_DARK_MUTED);
    private final LoginScreen loginScreen;

    public MainFrame(ParkingLot lot, Storage storage) {
        super("Smart Parking Management System");
        this.lot = lot;
        this.storage = storage;
        clock.catchUpTo(lot.latestEventTime());
        lot.releaseNoShows(clock.now());
        lot.takeNotices();

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1100, screen.width), Math.min(700, screen.height)));
        setSize(Math.min(1400, screen.width - 40), Math.min(880, screen.height - 20));
        setLocationRelativeTo(null);
        if (screen.width < 1300 || screen.height < 820) {
            setExtendedState(JFrame.MAXIMIZED_BOTH);      // small laptop screen: use all of it
        }
        setIconImage(appIcon());

        loginScreen = new LoginScreen(this);
        root.add(loginScreen, "login");
        root.add(buildShell(), "app");
        setContentPane(root);
        rootCards.show(root, "login");

        watch(lot);
        clock.addListener(() -> {
            this.lot.releaseNoShows(clock.now());
            showNotices();
            scheduleRefresh();
        });
        Timer tick = new Timer(15000, e -> {
            this.lot.releaseNoShows(clock.now());
            showNotices();
            scheduleRefresh();
        });
        tick.start();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                storage.save(MainFrame.this.lot);
                dispose();
                System.exit(0);
            }
        });
    }

    private void watch(ParkingLot l) {
        l.addListener(this::scheduleRefresh);
    }

    // ==================================================================
    //  LAYOUT
    // ==================================================================

    private JComponent buildShell() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(Theme.BG);
        shell.add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(buildHeader(), BorderLayout.NORTH);
        content.setOpaque(false);
        main.add(content, BorderLayout.CENTER);
        shell.add(main, BorderLayout.CENTER);

        addScreen("dashboard", new DashboardScreen(this));
        addScreen("reserve", new ReserveScreen(this));
        addScreen("checkin", new CheckInScreen(this));
        addScreen("checkout", new CheckOutScreen(this));
        addScreen("reservations", new ReservationsScreen(this));
        addScreen("bays", new BaysScreen(this));
        addScreen("history", new HistoryScreen(this));
        addScreen("dsa", new DsaLabScreen(this));
        addScreen("tests", new TestLabScreen(this));
        return shell;
    }

    private void addScreen(String id, Screen s) {
        screens.put(id, s);
        content.add(s, id);
    }

    private JComponent buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.NAVY);
        side.setPreferredSize(new Dimension(246, 100));
        side.setBorder(new EmptyBorder(22, 0, 18, 0));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(0, 22, 22, 16));
        brand.add(new LogoMark(40), BorderLayout.WEST);
        brand.add(Ui.vbox(Ui.label("Smart Parking", Theme.bold(17), Color.WHITE),
                Ui.label("Array of Hope \u00b7 Group 6", Theme.plain(12), Theme.ON_DARK_MUTED)), BorderLayout.CENTER);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        side.add(brand);

        side.add(section("OPERATIONS"));
        side.add(nav("dashboard", "Dashboard", "dashboard", false));
        side.add(nav("reserve", "Reserve a bay", "calendar", false));
        side.add(nav("checkin", "Check in", "checkin", false));
        side.add(nav("checkout", "Check out & pay", "money", false));
        side.add(nav("reservations", "Bookings & queue", "queue", false));
        managementLabel = section("MANAGEMENT");
        side.add(managementLabel);
        side.add(nav("bays", "Manage bays", "parking", true));
        side.add(nav("history", "History & revenue", "chart", true));
        side.add(section("DATA STRUCTURES"));
        side.add(nav("dsa", "DSA Lab", "lab", false));
        side.add(nav("tests", "Test Lab", "check", false));
        side.add(Box.createVerticalGlue());

        JPanel userBox = new JPanel(new BorderLayout(10, 0));
        userBox.setOpaque(false);
        userBox.setBorder(new EmptyBorder(14, 22, 0, 16));
        userBox.add(new IconBadge("user", Theme.NAVY_3, Theme.ON_DARK, 38), BorderLayout.WEST);
        userBox.add(Ui.vbox(userName, userRole), BorderLayout.CENTER);
        UIButton logout = UIButton.of("", UIButton.Variant.DARK, "logout", e -> logout());
        logout.setToolTipText("Sign out");
        logout.setBorder(new EmptyBorder(8, 10, 8, 10));
        userBox.add(logout, BorderLayout.EAST);
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JPanel line = new JPanel();
        line.setBackground(Theme.NAVY_3);
        line.setPreferredSize(new Dimension(10, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        side.add(line);
        side.add(userBox);
        return side;
    }

    private JComponent section(String text) {
        JLabel l = Ui.label(text, Theme.bold(11), new Color(0x6B7484));
        l.setBorder(new EmptyBorder(14, 26, 6, 0));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(l);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return p;
    }

    private NavItem nav(String id, String text, String icon, boolean supervisorOnly) {
        NavItem item = new NavItem(id, text, icon, supervisorOnly, () -> go(id, null));
        navItems.add(item);
        return item;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(22, 28, 18, 28));
        header.add(Ui.vbox(pageTitle, pageSubtitle), BorderLayout.CENTER);

        UIButton plus15 = small("+15 min", () -> clock.advance(15));
        UIButton plus60 = small("+1 h", () -> clock.advance(60));
        UIButton live = small("Live", () -> {
            clock.resetToLive();
            clock.catchUpTo(lot.latestEventTime());
            if (clock.isSimulated()) {
                toast("The clock cannot go back before recorded check-ins.", Toast.Kind.INFO);
            }
        });
        plus15.setToolTipText("Fast-forward the clock for a demo (e.g. to show a long stay)");
        plus60.setToolTipText("Fast-forward the clock by one hour");
        live.setToolTipText("Return to the real time");

        JPanel clockCard = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.CARD);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g.setColor(Theme.BORDER_SOFT);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g.dispose();
            }
        };
        clockCard.setOpaque(false);
        clockCard.setBorder(new EmptyBorder(6, 12, 6, 8));
        JLabel clockIcon = new JLabel(Icons.get("clock", 18, Theme.PRIMARY));
        clockCard.add(clockIcon, BorderLayout.WEST);
        clockCard.add(Ui.vbox(clockLabel, Ui.row(6, clockMode)), BorderLayout.CENTER);
        clockCard.add(Ui.row(4, plus15, plus60, live), BorderLayout.EAST);

        JPanel right = Ui.row(12, freeChip, clockCard);
        header.add(right, BorderLayout.EAST);
        freeChip.setFont(Theme.bold(13));
        freeChip.setBorder(new EmptyBorder(8, 14, 8, 14));
        return header;
    }

    private UIButton small(String text, Runnable action) {
        UIButton b = UIButton.of(text, UIButton.Variant.GHOST, null, e -> action.run());
        b.setFont(Theme.bold(12));
        b.setBorder(new EmptyBorder(6, 8, 6, 8));
        return b;
    }

    // ==================================================================
    //  NAVIGATION AND REFRESH
    // ==================================================================

    @Override
    public void go(String id, Object arg) {
        Screen s = screens.get(id);
        if (s == null) {
            return;
        }
        for (NavItem n : navItems) {
            if (n.screenId.equals(id) && n.supervisorOnly && (user == null || !user.isSupervisor())) {
                toast("Only a supervisor can open this page.", Toast.Kind.ERROR);
                return;
            }
        }
        for (NavItem n : navItems) {
            n.setSelected(n.screenId.equals(id));
        }
        current = s;
        currentId = id;
        screenCards.show(content, id);
        pageTitle.setText(s.getTitle());
        pageSubtitle.setText(s.getSubtitle());
        refreshHeader();
        s.onShow(arg);
    }

    private void scheduleRefresh() {
        if (refreshPending) {
            return;
        }
        refreshPending = true;
        SwingUtilities.invokeLater(() -> {
            refreshPending = false;
            storage.save(lot);
            refreshHeader();
            if (current != null && user != null) {
                current.refresh();
            }
        });
    }

    private void refreshHeader() {
        clockLabel.setText(Fmt.full(clock.now()));
        if (clock.isSimulated()) {
            long off = clock.getOffsetMinutes();
            clockMode.setText("DEMO TIME  +" + Fmt.duration(off));
            clockMode.setColors(Theme.AMBER_SOFT, Theme.AMBER_TEXT);
        } else {
            clockMode.setText("LIVE");
            clockMode.setColors(Theme.GREEN_SOFT, Theme.GREEN_TEXT);
        }
        int free = lot.countByStatus(SlotStatus.AVAILABLE);
        freeChip.setText(free + " / " + lot.getSlots().size() + " bays free");
        freeChip.setColors(free > 0 ? Theme.GREEN_SOFT : Theme.RED_SOFT, free > 0 ? Theme.GREEN_TEXT : Theme.RED_TEXT);
        for (NavItem n : navItems) {
            if (n.screenId.equals("reservations")) {
                n.setBadge(lot.getWaitingCount() > 0 ? String.valueOf(lot.getWaitingCount()) : null);
            }
            if (n.screenId.equals("checkout")) {
                n.setBadge(lot.getActiveSessionCount() > 0 ? String.valueOf(lot.getActiveSessionCount()) : null);
            }
        }
    }

    // ==================================================================
    //  AppContext
    // ==================================================================

    @Override
    public ParkingLot lot() {
        return lot;
    }

    @Override
    public Clock clock() {
        return clock;
    }

    @Override
    public User user() {
        return user;
    }

    @Override
    public JFrame frame() {
        return this;
    }

    @Override
    public void toast(String message, Toast.Kind kind) {
        Toast.show(getRootPane(), message, kind);
    }

    @Override
    public void showNotices() {
        DynamicArray<String> notes = lot.takeNotices();
        if (!notes.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String n : notes) {
                sb.append(sb.length() > 0 ? "  " : "").append(n);
            }
            Timer later = new Timer(1200, e -> toast(sb.toString(), Toast.Kind.INFO));
            later.setRepeats(false);
            later.start();
        }
    }

    @Override
    public void login(User u) {
        user = u;
        lot.setActor(u.getDisplayName());
        userName.setText(u.getDisplayName());
        userRole.setText(u.getRole().getLabel());
        for (NavItem n : navItems) {
            n.setVisible(!n.supervisorOnly || u.isSupervisor());
        }
        managementLabel.setVisible(u.isSupervisor());
        rootCards.show(root, "app");
        go("dashboard", null);
        toast("Welcome, " + u.getDisplayName() + ".", Toast.Kind.SUCCESS);
    }

    @Override
    public void logout() {
        user = null;
        lot.setActor("System");
        storage.save(lot);
        loginScreen.reset();
        rootCards.show(root, "login");
    }

    @Override
    public void resetDemoData() {
        int ok = JOptionPane.showConfirmDialog(this,
                "Replace ALL bays, bookings and history with fresh demo data?", "Reset demo data",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        clock.resetToLive();
        lot = DemoData.create(clock.now());
        if (user != null) {
            lot.setActor(user.getDisplayName());
        }
        watch(lot);
        storage.save(lot);
        go(currentId == null ? "dashboard" : currentId, null);
        toast("Demo data restored.", Toast.Kind.SUCCESS);
    }

    // ==================================================================

    /** The blue "P" logo from the slides. */
    public static final class LogoMark extends JComponent {
        private final int size;

        public LogoMark(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            paintLogo(g, size);
            g.dispose();
        }
    }

    static void paintLogo(Graphics2D g, int size) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Theme.PRIMARY);
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        g.setColor(Color.WHITE);
        g.setFont(Theme.bold(size * 0.62f));
        java.awt.FontMetrics fm = g.getFontMetrics();
        g.drawString("P", (size - fm.stringWidth("P")) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
        g.setColor(Theme.AMBER);
        g.fillRect(size / 5, size - size / 6, size * 3 / 5, Math.max(2, size / 14));
    }

    private static java.awt.image.BufferedImage appIcon() {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        paintLogo(g, 64);
        g.dispose();
        return img;
    }

    static JComponent divider() {
        JPanel p = new JPanel();
        p.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER_SOFT));
        p.setOpaque(false);
        return p;
    }
}
