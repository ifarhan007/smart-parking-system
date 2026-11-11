package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import parking.dsa.DynamicArray;
import parking.dsa.Sorting;
import parking.model.ParkingSlot;
import parking.model.SlotStatus;
import parking.model.User;
import parking.ui.AppContext;
import parking.ui.MainFrame;
import parking.ui.Theme;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.UIButton;
import parking.ui.components.UIPasswordField;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Sign-in page: project branding on the left (like the title slide), login card on the right. */
public class LoginScreen extends JPanel {

    private final AppContext app;
    private final UITextField username = new UITextField("Username", 20);
    private final UIPasswordField password = new UIPasswordField(20);
    private final JLabel error = Ui.label(" ", Theme.bold(13), Theme.RED_TEXT);
    private final LotPreview preview;

    public LoginScreen(AppContext app) {
        super(new GridLayout(1, 2));
        this.app = app;
        preview = new LotPreview();
        add(buildBrand());
        add(buildForm());
    }

    public void reset() {
        username.setText("");
        password.setText("");
        error.setText(" ");
        preview.repaint();
    }

    private JComponent buildBrand() {
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Theme.NAVY);
        left.setBorder(new EmptyBorder(48, 56, 40, 48));

        JPanel top = Ui.vbox(
                Ui.row(12, new MainFrame.LogoMark(46),
                        Ui.label("PROJECT  \u00b7  DATA STRUCTURES & ALGORITHMS", Theme.bold(12), Theme.AMBER)),
                Ui.gap(34),
                Ui.label("\u201cARRAY OF HOPE\u201d presents", Theme.bold(15), Theme.AMBER),
                Ui.gap(8),
                Ui.label("Smart Parking", Theme.bold(42), Color.WHITE),
                Ui.label("Management System", Theme.bold(42), Color.WHITE),
                Ui.gap(14),
                Ui.label("<html>A digital way to discover, reserve, and manage<br>parking spaces with less uncertainty.</html>",
                        Theme.plain(16), Theme.ON_DARK_MUTED),
                Ui.gap(30),
                preview);
        left.add(top, BorderLayout.NORTH);

        JPanel members = new JPanel(new GridLayout(2, 2, 12, 10));
        members.setOpaque(false);
        String[] names = {"Nusaiba Saeerah", "Ramisa Anjum Liana", "Farhan Islam", "Nasif Kadir Fardeen"};
        String[] roles = {"Coordination", "Parking-space module", "Vehicle & reservation", "Session & billing"};
        Color[] colors = {Theme.PRIMARY, Theme.GREEN, Theme.PURPLE, Theme.RED};
        for (int i = 0; i < names.length; i++) {
            JPanel m = new JPanel(new BorderLayout(10, 0));
            m.setOpaque(false);
            m.add(new IconBadge("user", colors[i], Color.WHITE, 30), BorderLayout.WEST);
            m.add(Ui.vbox(Ui.label(names[i], Theme.bold(13), Color.WHITE),
                    Ui.label(roles[i], Theme.plain(11), Theme.ON_DARK_MUTED)), BorderLayout.CENTER);
            members.add(m);
        }
        JPanel bottom = Ui.vbox(Ui.label("GROUP MEMBERS", Theme.bold(11), Theme.AMBER), Ui.gap(10), members, Ui.gap(16),
                Ui.label("Course: Data Structures & Algorithms [BIC2214]  \u00b7  Lecturer: Dr. Syed Akhter Hossain  \u00b7  Group 6",
                        Theme.plain(12), Theme.ON_DARK_MUTED));
        left.add(bottom, BorderLayout.SOUTH);
        return left;
    }

    private JComponent buildForm() {
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Theme.BG);

        RoundedPanel card = RoundedPanel.card(null, 36);
        card.setLayout(new BorderLayout());

        UIButton signIn = UIButton.of("Sign in", UIButton.Variant.PRIMARY, "forward", e -> submit());
        signIn.setHorizontalTextPosition(javax.swing.SwingConstants.LEFT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> submit());

        JPanel form = Ui.vbox(
                new IconBadge("lock", Theme.PRIMARY_SOFT, Theme.PRIMARY, 48),
                Ui.gap(18),
                Ui.label("Welcome back", Theme.bold(26), Theme.TEXT),
                Ui.muted("Sign in to manage the parking lot."),
                Ui.gap(24),
                Ui.field("USERNAME", username),
                Ui.gap(14),
                Ui.field("PASSWORD", password),
                Ui.gap(10),
                error,
                Ui.gap(10),
                signIn,
                Ui.gap(26),
                Ui.label("DEMO ACCOUNTS  (click to fill)", Theme.bold(11), Theme.FAINT),
                Ui.gap(8),
                demoRow("Supervisor", "admin", "admin123", "Everything, incl. bays & revenue", Theme.PRIMARY),
                Ui.gap(8),
                demoRow("Attendant", "staff", "staff123", "Bookings, check-in and check-out", Theme.PURPLE));
        card.add(form, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(440, card.getPreferredSize().height + 8));
        right.add(card);
        return right;
    }

    private JComponent demoRow(String role, String user, String pass, String desc, Color color) {
        RoundedPanel row = new RoundedPanel(new BorderLayout(12, 0), new Color(0xF6F8FB), 12);
        row.setBorderColor(Theme.BORDER_SOFT);
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.add(new IconBadge("user", color, Color.WHITE, 32), BorderLayout.WEST);
        row.add(Ui.vbox(Ui.label(role + "   " + user + " / " + pass, Theme.bold(13), Theme.TEXT),
                Ui.label(desc, Theme.plain(12), Theme.MUTED)), BorderLayout.CENTER);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                username.setText(user);
                password.setText(pass);
                error.setText(" ");
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                row.setBorderColor(Theme.PRIMARY);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                row.setBorderColor(Theme.BORDER_SOFT);
            }
        });
        return row;
    }

    private void submit() {
        try {
            User u = app.lot().login(username.getText(), new String(password.getPassword()));
            error.setText(" ");
            SwingUtilities.invokeLater(() -> app.login(u));
        } catch (IllegalArgumentException ex) {
            error.setText(ex.getMessage());
            password.setText("");
            password.requestFocusInWindow();
        }
    }

    /** The "LIVE LOT STATUS" card from the title slide, drawn from the real data. */
    private final class LotPreview extends JComponent {

        LotPreview() {
            setPreferredSize(new Dimension(380, 196));
            setMaximumSize(new Dimension(380, 196));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.NAVY_2);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            DynamicArray<ParkingSlot> slots = app.lot().getSlots();
            Sorting.mergeSort(slots, ParkingSlot.BY_FLOOR);
            int free = app.lot().countByStatus(SlotStatus.AVAILABLE);
            g.setFont(Theme.bold(11));
            g.setColor(Theme.AMBER);
            g.drawString("LIVE LOT STATUS", 20, 28);
            g.setColor(Color.WHITE);
            String count = free + " / " + slots.size() + " free";
            g.drawString(count, getWidth() - 20 - g.getFontMetrics().stringWidth(count), 28);
            int cols = 5;
            int cellW = (getWidth() - 40 - (cols - 1) * 10) / cols;
            int cellH = 56;
            for (int i = 0; i < slots.size() && i < 10; i++) {
                ParkingSlot s = slots.get(i);
                int x = 20 + (i % cols) * (cellW + 10);
                int y = 44 + (i / cols) * (cellH + 12);
                Color c = Theme.statusColor(s.getStatus());
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 45));
                g.fillRoundRect(x, y, cellW, cellH, 12, 12);
                g.setColor(c);
                g.drawRoundRect(x, y, cellW, cellH, 12, 12);
                g.setFont(Theme.bold(12));
                g.setColor(Color.WHITE);
                g.drawString(s.getId(), x + 10, y + 22);
                g.setFont(Theme.plain(10));
                g.setColor(c);
                g.drawString(s.getStatus().getLabel(), x + 10, y + 42);
            }
            g.dispose();
        }
    }
}
