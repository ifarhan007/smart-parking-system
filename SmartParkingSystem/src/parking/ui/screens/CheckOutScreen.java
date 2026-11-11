package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import parking.model.ParkingSession;
import parking.model.PaymentMethod;
import parking.service.FeeCalculator;
import parking.service.Fmt;
import parking.service.Validator;
import parking.ui.AppContext;
import parking.ui.ReceiptDialog;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.Tables;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Step 4 of the demo: work out the fee, take payment, print the receipt and free the bay. */
public class CheckOutScreen extends Screen {

    private final DefaultTableModel parked = Tables.model("Plate", "Bay", "Checked in", "Time parked", "Fee so far");
    private final JTable table = Tables.table(parked);
    private final UITextField plate = new UITextField("Number plate", 14);
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    private final JLabel pPlate = Ui.label("", Theme.bold(22), Theme.TEXT);
    private final JLabel pDriver = Ui.muted("");
    private final JLabel pIn = value();
    private final JLabel pOut = value();
    private final JLabel pDuration = value();
    private final JLabel pBilled = value();
    private final JLabel pTotal = Ui.label("", Theme.bold(34), Theme.TEXT);
    private final SegmentedControl method = new SegmentedControl("Cash", "Card", "E-wallet");
    private final UITextField cash = new UITextField("Amount received", 10);
    private final JLabel change = Ui.label("", Theme.bold(14), Theme.GREEN_TEXT);
    private final JPanel cashRow;
    private String current;

    public CheckOutScreen(AppContext app) {
        super(app);
        cashRow = Ui.vbox(Ui.fieldLabel("CASH RECEIVED (" + Fmt.CURRENCY + ")"),
                Ui.row(8, Ui.width(cash, 150), quick("Exact", 0), quick("50", 50), quick("100", 100), quick("500", 500)),
                Ui.gap(6), change);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildTable()), Ui.gbc(0, 0, 1, 1, 0.48, 1));
        grid.add(Ui.flex(buildPayment()), Ui.gbc(1, 0, 1, 1, 0.52, 1));
        add(grid, BorderLayout.CENTER);
        plate.setName("checkoutPlate");
        cash.setName("cash");
        plate.addActionListener(e -> select(plate.getText()));
        method.addChangeListener(i -> updateQuote());
        cash.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateChange();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateChange();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateChange();
            }
        });
    }

    @Override
    public String getTitle() {
        return "Check out & pay";
    }

    @Override
    public String getSubtitle() {
        return "Fee = billed hours x hourly rate, rounded up to the next hour (minimum 1 hour).";
    }

    private JComponent buildTable() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("Parked now"), Ui.muted("Click a vehicle to check it out. Looked up by plate in O(1).")),
                BorderLayout.NORTH);
        Tables.widths(table, 110, 50, 110, 110, 90);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    select((String) parked.getValueAt(row, 0));
                }
            }
        });
        card.add(Tables.scroll(table), BorderLayout.CENTER);
        return card;
    }

    private JComponent buildPayment() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 16), 24);
        JPanel search = new JPanel(new BorderLayout(10, 0));
        search.setOpaque(false);
        search.add(plate, BorderLayout.CENTER);
        search.add(UIButton.of("Find", UIButton.Variant.SECONDARY, "search", e -> select(plate.getText())), BorderLayout.EAST);
        card.add(Ui.vbox(Ui.title("Payment"), Ui.gap(10), search), BorderLayout.NORTH);

        body.setOpaque(false);
        JPanel empty = new JPanel(new BorderLayout());
        empty.setOpaque(false);
        empty.add(Ui.vbox(Ui.gap(30), new IconBadge("money", Theme.PRIMARY_SOFT, Theme.PRIMARY, 54), Ui.gap(14),
                Ui.label("Choose a parked vehicle", Theme.bold(18), Theme.TEXT),
                Ui.muted("The fee is worked out from the check-in time to now.")), BorderLayout.NORTH);
        body.add(empty, "empty");

        JPanel details = new JPanel(new GridLayout(2, 2, 16, 12));
        details.setOpaque(false);
        details.add(stat("CHECKED IN", pIn));
        details.add(stat("EXIT (NOW)", pOut));
        details.add(stat("TIME PARKED", pDuration));
        details.add(stat("BILLED", pBilled));

        RoundedPanel totalBox = new RoundedPanel(new BorderLayout(), Theme.NAVY, 16);
        totalBox.setBorder(new EmptyBorder(16, 20, 16, 20));
        pTotal.setForeground(java.awt.Color.WHITE);
        totalBox.add(Ui.vbox(Ui.label("AMOUNT DUE", Theme.bold(11), Theme.AMBER), pTotal), BorderLayout.WEST);
        totalBox.add(Ui.vbox(Ui.label("Fee rule", Theme.bold(12), Theme.ON_DARK),
                Ui.label("ceil(minutes / 60) x rate", Theme.plain(12), Theme.ON_DARK_MUTED)), BorderLayout.EAST);

        UIButton pay = UIButton.of("Pay & exit", UIButton.Variant.SUCCESS, "tick", e -> pay());
        JPanel bill = Ui.vbox(Ui.vbox(pPlate, pDriver), Ui.gap(16), details, Ui.gap(16), totalBox, Ui.gap(18),
                Ui.vbox(Ui.fieldLabel("PAYMENT METHOD"), method), Ui.gap(14), cashRow, Ui.gap(18), pay);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(bill, BorderLayout.NORTH);
        body.add(wrap, "bill");
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private UIButton quick(String label, double amount) {
        UIButton b = UIButton.of(label, UIButton.Variant.SECONDARY, null, e -> {
            double fee = currentFee();
            cash.setText(String.format(Locale.US, "%.2f", amount == 0 ? fee : amount));
        });
        b.setFont(Theme.bold(12));
        b.setBorder(new EmptyBorder(6, 10, 6, 10));
        return b;
    }

    private static JLabel value() {
        return Ui.label("", Theme.bold(15), Theme.TEXT);
    }

    private static JComponent stat(String label, JLabel value) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), new java.awt.Color(0xF6F8FB), 12);
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        p.add(Ui.vbox(Ui.label(label, Theme.bold(11), Theme.MUTED), Ui.gap(2), value));
        return p;
    }

    // ------------------------------------------------------------------

    @Override
    public void onShow(Object arg) {
        if (arg instanceof String) {
            select((String) arg);
        }
        refresh();
    }

    @Override
    public void refresh() {
        parked.setRowCount(0);
        LocalDateTime now = app.now();
        int selectRow = -1;
        int i = 0;
        for (ParkingSession s : app.lot().getActiveSessions()) {
            long mins = now.isBefore(s.getCheckIn()) ? 0 : FeeCalculator.minutesBetween(s.getCheckIn(), now);
            parked.addRow(new Object[]{s.getVehicle().getPlate(), s.getSlot().getId(), Fmt.shortTime(s.getCheckIn()),
                    Fmt.duration(mins), Fmt.money(FeeCalculator.fee(mins, app.lot().rateFor(s.getVehicle().getType())))});
            if (s.getVehicle().getPlate().equals(current)) {
                selectRow = i;
            }
            i++;
        }
        if (selectRow >= 0) {
            table.setRowSelectionInterval(selectRow, selectRow);
        }
        if (current != null && app.lot().getActiveSession(current) == null) {
            current = null;
        }
        if (current == null) {
            cards.show(body, "empty");
        } else {
            updateQuote();
        }
    }

    private void select(String raw) {
        String p = Validator.normalizePlate(raw);
        ParkingSession s = app.lot().getActiveSession(p);
        if (s == null) {
            app.toast(p.isEmpty() ? "Type a number plate." : p + " is not checked in.", parking.ui.components.Toast.Kind.ERROR);
            return;
        }
        current = p;
        plate.setText(p);
        cash.setText("");
        cards.show(body, "bill");
        refresh();
    }

    private double currentFee() {
        if (current == null) {
            return 0;
        }
        try {
            return app.lot().quote(current, app.now()).fee;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private void updateQuote() {
        ParkingSession s = app.lot().getActiveSession(current);
        if (s == null) {
            return;
        }
        LocalDateTime now = app.now();
        pPlate.setText(s.getVehicle().getPlate() + "  \u00b7  bay " + s.getSlot().getId());
        pDriver.setText(s.getVehicle().getDriverName() + "  \u00b7  " + s.getVehicle().getType().getLabel()
                + "  \u00b7  booking " + s.getReservation().getId());
        pIn.setText(Fmt.shortTime(s.getCheckIn()));
        pOut.setText(Fmt.shortTime(now));
        if (now.isBefore(s.getCheckIn())) {
            pDuration.setText("Clock is before check-in");
            pBilled.setText("-");
            pTotal.setText("-");
        } else {
            FeeCalculator.Quote q = app.lot().quote(current, now);
            pDuration.setText(Fmt.duration(q.minutes));
            pBilled.setText(q.billedHours + " h x " + Fmt.money(q.rate));
            pTotal.setText(Fmt.money(q.fee));
        }
        cashRow.setVisible(method.getSelectedIndex() == 0);
        updateChange();
    }

    private void updateChange() {
        double fee = currentFee();
        String text = cash.getText().trim();
        if (text.isEmpty()) {
            change.setText(" ");
            return;
        }
        try {
            double given = Double.parseDouble(text);
            if (given + 1e-9 < fee) {
                change.setText("Short by " + Fmt.money(fee - given));
                change.setForeground(Theme.RED_TEXT);
            } else {
                change.setText("Change to give: " + Fmt.money(given - fee));
                change.setForeground(Theme.GREEN_TEXT);
            }
        } catch (NumberFormatException e) {
            change.setText("Enter an amount like 100 or 150");
            change.setForeground(Theme.RED_TEXT);
        }
    }

    private void pay() {
        if (current == null) {
            return;
        }
        PaymentMethod m = PaymentMethod.values()[method.getSelectedIndex()];
        double tendered = 0;
        if (m == PaymentMethod.CASH) {
            try {
                tendered = Double.parseDouble(cash.getText().trim());
            } catch (NumberFormatException e) {
                app.toast("Enter the cash received (e.g. 100).", parking.ui.components.Toast.Kind.ERROR);
                return;
            }
        }
        final double given = tendered;
        final ParkingSession[] done = new ParkingSession[1];
        String plateNow = current;
        if (attempt(() -> done[0] = app.lot().checkOut(plateNow, app.now(), m, given))) {
            current = null;
            plate.setText("");
            cash.setText("");
            refresh();
            ReceiptDialog.show(app, done[0], true);
        }
    }
}
