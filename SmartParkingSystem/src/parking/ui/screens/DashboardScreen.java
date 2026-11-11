package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import parking.dsa.DynamicArray;
import parking.dsa.Sorting;
import parking.model.LogEntry;
import parking.model.ParkingSlot;
import parking.model.SlotStatus;
import parking.service.Fmt;
import parking.ui.AppContext;
import parking.ui.BayDialog;
import parking.ui.Icons;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.BayTile;
import parking.ui.components.Chip;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.StatCard;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.Ui;

/** Live lot map, key numbers, the demo scenario from slide 4, and recent activity. */
public class DashboardScreen extends Screen {

    private final StatCard freeCard = new StatCard("Free bays", "parking", Theme.GREEN, Theme.GREEN_SOFT);
    private final StatCard occupiedCard = new StatCard("Occupied", "car", Theme.RED, Theme.RED_SOFT);
    private final StatCard reservedCard = new StatCard("Reserved", "calendar", Theme.AMBER_TEXT, Theme.AMBER_SOFT);
    private final StatCard queueCard = new StatCard("Waiting list", "queue", Theme.PURPLE, Theme.PURPLE_SOFT);
    private final StatCard revenueCard = new StatCard("Today's revenue", "money", Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final JPanel floors = new parking.ui.components.ScrollablePanel();
    private final JPanel legend = Ui.row(8);
    private final JPanel activity = new parking.ui.components.ScrollablePanel();

    public DashboardScreen(AppContext app) {
        super(app);
        JPanel stats = new JPanel(new GridLayout(1, 5, 16, 0));
        stats.setOpaque(false);
        stats.add(freeCard);
        stats.add(occupiedCard);
        stats.add(reservedCard);
        stats.add(queueCard);
        stats.add(revenueCard);
        stats.setBorder(new EmptyBorder(0, 0, 16, 16));
        add(stats, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildMap()), Ui.gbc(0, 0, 1, 2, 0.68, 1));
        grid.add(Ui.flex(Ui.column(buildActivity(), buildScenario())), Ui.gbc(1, 0, 1, 2, 0.32, 1));
        add(grid, BorderLayout.CENTER);
    }

    @Override
    public String getTitle() {
        return "Dashboard";
    }

    @Override
    public String getSubtitle() {
        return "Live view of every bay. Click a bay for details and actions.";
    }

    private JComponent buildMap() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 14), 20);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.vbox(Ui.title("Live lot status"), Ui.muted("Nearest bays to the entrance are listed first in searches.")),
                BorderLayout.WEST);
        head.add(legend, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        JScrollPane sp = Tables.scroll(floors);
        sp.getViewport().setOpaque(false);
        sp.setOpaque(false);
        sp.getViewport().setBackground(Theme.CARD);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildScenario() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Theme.NAVY, 16);
        card.setShadow(true);
        card.setBorder(new EmptyBorder(18, 18, 18, 18));
        card.add(Ui.vbox(Ui.label("DEMO SCENARIO", Theme.bold(11), Theme.AMBER),
                Ui.label("From arrival to exit in four steps", Theme.bold(15), Color.WHITE)), BorderLayout.NORTH);
        JPanel steps = new JPanel(new GridLayout(4, 1, 0, 8));
        steps.setOpaque(false);
        steps.add(step(1, "View available bays", "Green tiles on the map", Theme.PRIMARY, null));
        steps.add(step(2, "Reserve a bay", "Nearest bay or pick one", Theme.GREEN, "reserve"));
        steps.add(step(3, "Check in on arrival", "Session starts the clock", Theme.PURPLE, "checkin"));
        steps.add(step(4, "Pay & exit", "Fee + receipt, bay is freed", Theme.AMBER, "checkout"));
        card.add(steps, BorderLayout.CENTER);
        return card;
    }

    private JComponent step(int n, String title, String sub, Color color, String target) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(12, 0), Theme.NAVY_2, 12);
        row.setBorder(new EmptyBorder(9, 10, 9, 12));
        JLabel num = new JLabel(String.valueOf(n), JLabel.CENTER) {
            @Override
            protected void paintComponent(java.awt.Graphics g0) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        num.setPreferredSize(new Dimension(30, 30));
        num.setFont(Theme.bold(14));
        num.setForeground(color == Theme.AMBER ? Theme.NAVY : Color.WHITE);
        row.add(num, BorderLayout.WEST);
        row.add(Ui.vbox(Ui.label(title, Theme.bold(14), Color.WHITE), Ui.label(sub, Theme.plain(12), Theme.ON_DARK_MUTED)),
                BorderLayout.CENTER);
        row.add(new JLabel(Icons.get("forward", 16, Theme.ON_DARK_MUTED)), BorderLayout.EAST);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                row.setFill(Theme.NAVY_3);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setFill(Theme.NAVY_2);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (target == null) {
                    app.toast("Green bays on the map are free. Click one to reserve it.", Toast.Kind.INFO);
                } else {
                    app.go(target, null);
                }
            }
        });
        return row;
    }

    private JComponent buildActivity() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 10), 18);
        card.add(Ui.title("Recent activity"), BorderLayout.NORTH);
        JScrollPane sp = Tables.scroll(activity);
        sp.getViewport().setBackground(Theme.CARD);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        int total = app.lot().getSlots().size();
        int free = app.lot().countByStatus(SlotStatus.AVAILABLE);
        int occ = app.lot().countByStatus(SlotStatus.OCCUPIED);
        int res = app.lot().countByStatus(SlotStatus.RESERVED);
        int closed = app.lot().countByStatus(SlotStatus.OUT_OF_SERVICE);
        LocalDate today = app.now().toLocalDate();
        freeCard.set(free + " / " + total, closed > 0 ? closed + " closed" : "All in service");
        occupiedCard.set(String.valueOf(occ), "Cars parked now");
        reservedCard.set(String.valueOf(res), "Booked, not arrived");
        queueCard.set(String.valueOf(app.lot().getWaitingCount()), "FIFO queue");
        revenueCard.set(Fmt.moneyWhole(app.lot().revenueOn(today)), app.lot().sessionsOn(today) + " paid visits");

        legend.removeAll();
        for (SlotStatus s : SlotStatus.values()) {
            legend.add(new Chip(s.getLabel() + "  " + app.lot().countByStatus(s), Theme.statusSoft(s), Theme.statusText(s)));
        }

        floors.removeAll();
        DynamicArray<ParkingSlot> slots = app.lot().getSlots();
        Sorting.mergeSort(slots, ParkingSlot.BY_FLOOR);
        int i = 0;
        while (i < slots.size()) {
            int floor = slots.get(i).getFloor();
            JPanel tiles = new JPanel(new GridLayout(0, 5, 12, 12));
            tiles.setOpaque(false);
            int floorFree = 0;
            int count = 0;
            while (i < slots.size() && slots.get(i).getFloor() == floor) {
                ParkingSlot s = slots.get(i);
                if (s.getStatus() == SlotStatus.AVAILABLE) {
                    floorFree++;
                }
                tiles.add(new BayTile(s, slot -> BayDialog.show(app, slot)));
                count++;
                i++;
            }
            for (int pad = count; pad % 5 != 0; pad++) {
                JPanel empty = new JPanel();
                empty.setOpaque(false);
                tiles.add(empty);
            }
            JLabel title = Ui.label(slots.get(i - 1).getFloorLabel().toUpperCase() + "   \u00b7   " + floorFree + " of "
                    + count + " free", Theme.bold(12), Theme.MUTED);
            title.setBorder(new EmptyBorder(floors.getComponentCount() == 0 ? 0 : 18, 2, 10, 0));
            Ui.add(floors, title);
            tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, tiles.getPreferredSize().height));
            Ui.add(floors, tiles);
        }
        if (slots.isEmpty()) {
            Ui.add(floors, Tables.emptyLabel("No bays yet. A supervisor can add bays under Manage bays."));
        }
        floors.revalidate();
        floors.repaint();

        activity.removeAll();
        DynamicArray<LogEntry> log = app.lot().getActivityLog();
        Sorting.mergeSort(log, (a, b) -> b.getTime().compareTo(a.getTime()));    // newest first
        for (int k = 0; k < log.size() && k < 12; k++) {
            Ui.add(activity, activityRow(log.get(k)));
        }
        activity.revalidate();
        activity.repaint();
    }

    private JComponent activityRow(LogEntry e) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(7, 0, 7, 6));
        String icon;
        Color color;
        switch (e.getKind()) {
            case CHECK_IN: icon = "checkin"; color = Theme.PURPLE; break;
            case CHECK_OUT: icon = "money"; color = Theme.GREEN; break;
            case RESERVATION: icon = "calendar"; color = Theme.PRIMARY; break;
            case QUEUE: icon = "queue"; color = Theme.AMBER_TEXT; break;
            case CANCEL: icon = "x"; color = Theme.RED; break;
            default: icon = "parking"; color = Theme.MUTED;
        }
        row.add(new IconBadge(icon, new Color(color.getRed(), color.getGreen(), color.getBlue(), 28), color, 30),
                BorderLayout.WEST);
        JLabel msg = Ui.label("<html>" + e.getMessage() + "</html>", Theme.plain(12), Theme.TEXT);
        row.add(Ui.vbox(msg, Ui.label(Fmt.shortTime(e.getTime()) + "  \u00b7  " + e.getUser(), Theme.plain(11), Theme.FAINT)),
                BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 20));
        return row;
    }
}
