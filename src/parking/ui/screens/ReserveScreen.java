package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;

import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import parking.model.ParkingSlot;
import parking.model.Reservation;
import parking.model.Vehicle;
import parking.model.VehicleType;
import parking.model.WaitingRequest;
import parking.service.FeeCalculator;
import parking.service.Fmt;
import parking.service.ParkingLot;
import parking.service.Validator;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.BayChoice;
import parking.ui.components.Chip;
import parking.ui.components.DateTimeField;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.SpinnerField;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/** Step 2 of the demo: register a vehicle against a bay for a time window. */
public class ReserveScreen extends Screen {

    private final UITextField plate = new UITextField("e.g. GA 11-2233", 12);
    private final Chip lookup = new Chip("Type a number plate", Theme.GREY_SOFT, Theme.MUTED);
    private final UITextField name = new UITextField("Driver's full name", 14);
    private final UITextField phone = new UITextField("e.g. 01712 345678", 12);
    private final SegmentedControl type = new SegmentedControl("Car", "Motorbike");
    private final DateTimeField start = new DateTimeField();
    private final SpinnerField hours = new SpinnerField(new SpinnerNumberModel(2, 1, ParkingLot.MAX_BOOKING_HOURS, 1));
    private final JLabel endLabel = Ui.muted("");
    private final SegmentedControl bayMode = new SegmentedControl("Nearest free bay", "Choose a bay");
    private final JPanel bayGrid = new JPanel(new GridLayout(0, 5, 8, 8));
    private final JLabel freeCount = Ui.label("", Theme.bold(13), Theme.GREEN_TEXT);
    private final UIButton confirm = new UIButton("Confirm reservation", UIButton.Variant.PRIMARY, "tick");
    private final UIButton joinQueue = new UIButton("Join waiting list", UIButton.Variant.SECONDARY, "queue");
    private String chosenBay;

    private final CardLayout summaryCards = new CardLayout();
    private final JPanel summary = new JPanel(summaryCards);
    private final JLabel sPlate = value();
    private final JLabel sDriver = value();
    private final JLabel sWindow = value();
    private final JLabel sBay = value();
    private final JLabel sFee = value();
    private final JLabel sWarning = Ui.label(" ", Theme.bold(12), Theme.RED_TEXT);
    private final JLabel doneTitle = Ui.label("", Theme.bold(22), Theme.TEXT);
    private final JLabel doneBody = Ui.label("", Theme.plain(14), Theme.MUTED);
    private String donePlate;

    public ReserveScreen(AppContext app) {
        super(app);
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(buildForm()), Ui.gbc(0, 0, 1, 2, 0.6, 1));
        grid.add(Ui.flex(Ui.column(buildHowItWorks(), buildSummary())), Ui.gbc(1, 0, 1, 2, 0.4, 1));
        add(grid, BorderLayout.CENTER);

        plate.setName("plate");
        name.setName("name");
        phone.setName("phone");
        plate.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                lookUpPlate();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                lookUpPlate();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                lookUpPlate();
            }
        });
        name.getDocument().addDocumentListener(simple(this::updateSummary));
        type.addChangeListener(i -> updateAvailability());
        start.addChangeListener(e -> updateAvailability());
        hours.addChangeListener(e -> updateAvailability());
        bayMode.addChangeListener(i -> {
            if (i == 0) {
                chosenBay = null;
            }
            updateAvailability();
        });
        confirm.addActionListener(e -> confirm());
        joinQueue.addActionListener(e -> joinQueue());
    }

    @Override
    public String getTitle() {
        return "Reserve a bay";
    }

    @Override
    public String getSubtitle() {
        return "Register a vehicle against a free bay. The same bay can never be double-booked.";
    }

    // ------------------------------------------------------------------

    private JComponent buildForm() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(), 24);
        JPanel form = Ui.vbox();

        Ui.add(form, sectionHead(1, "Vehicle & driver", "Returning drivers are found instantly by plate (hash table, O(1))."));
        Ui.add(form, Ui.gap(12));
        JPanel row1 = new JPanel(new GridLayout(1, 2, 14, 0));
        row1.setOpaque(false);
        row1.add(Ui.field("NUMBER PLATE", plate));
        JPanel lookupBox = Ui.vbox(Ui.fieldLabel(" "), Ui.row(0, lookup));
        row1.add(lookupBox);
        Ui.add(form, row1);
        Ui.add(form, Ui.gap(12));
        JPanel row2 = new JPanel(new GridLayout(1, 3, 14, 0));
        row2.setOpaque(false);
        row2.add(Ui.field("DRIVER NAME", name));
        row2.add(Ui.field("PHONE", phone));
        row2.add(Ui.vbox(Ui.fieldLabel("VEHICLE TYPE"), type));
        Ui.add(form, row2);

        Ui.add(form, Ui.gap(22));
        Ui.add(form, sectionHead(2, "When", "Start time and how long the bay is needed."));
        Ui.add(form, Ui.gap(12));
        UIButton nowBtn = UIButton.of("Now", UIButton.Variant.SECONDARY, "clock", e -> start.setDateTime(app.now()));
        JPanel row3 = Ui.row(14, Ui.vbox(Ui.fieldLabel("START"), Ui.row(8, start, nowBtn)),
                Ui.vbox(Ui.fieldLabel("HOURS"), Ui.width(hours, 110)), Ui.vbox(Ui.fieldLabel(" "), endLabel));
        ((java.awt.FlowLayout) row3.getLayout()).setHgap(18);
        Ui.add(form, row3);

        Ui.add(form, Ui.gap(22));
        Ui.add(form, sectionHead(3, "Bay", "Pick the nearest free bay automatically, or choose one yourself."));
        Ui.add(form, Ui.gap(12));
        Ui.add(form, Ui.row(14, bayMode, freeCount));
        Ui.add(form, Ui.gap(12));
        bayGrid.setOpaque(false);
        Ui.add(form, bayGrid);
        card.add(form, BorderLayout.NORTH);

        JPanel buttons = Ui.row(10, confirm, joinQueue,
                UIButton.of("Clear", UIButton.Variant.GHOST, null, e -> clearForm()));
        buttons.setBorder(new EmptyBorder(18, 0, 0, 0));
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JComponent sectionHead(int n, String title, String sub) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JLabel num = Ui.label(String.valueOf(n), Theme.bold(13), Theme.PRIMARY);
        num.setHorizontalAlignment(JLabel.CENTER);
        RoundedPanel circle = new RoundedPanel(new BorderLayout(), Theme.PRIMARY_SOFT, 28);
        circle.setPreferredSize(new Dimension(28, 28));
        circle.add(num);
        p.add(Ui.vbox(circle), BorderLayout.WEST);
        p.add(Ui.vbox(Ui.label(title, Theme.bold(16), Theme.TEXT), Ui.muted(sub)), BorderLayout.CENTER);
        return p;
    }

    private JComponent buildSummary() {
        summary.setOpaque(false);

        RoundedPanel preview = RoundedPanel.card(new BorderLayout(0, 12), 22);
        preview.add(Ui.title("Booking summary"), BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridLayout(5, 1, 0, 10));
        rows.setOpaque(false);
        rows.add(summaryRow("Vehicle", sPlate));
        rows.add(summaryRow("Driver", sDriver));
        rows.add(summaryRow("Time", sWindow));
        rows.add(summaryRow("Bay", sBay));
        rows.add(summaryRow("Estimated fee", sFee));
        preview.add(rows, BorderLayout.CENTER);
        preview.add(sWarning, BorderLayout.SOUTH);

        RoundedPanel done = RoundedPanel.card(new BorderLayout(0, 14), 24);
        done.add(new IconBadge("tick", Theme.GREEN_SOFT, Theme.GREEN, 54), BorderLayout.NORTH);
        done.add(Ui.vbox(doneTitle, Ui.gap(6), doneBody), BorderLayout.CENTER);
        done.add(Ui.row(10,
                UIButton.of("Check in now", UIButton.Variant.PRIMARY, "checkin", e -> app.go("checkin", donePlate)),
                UIButton.of("New reservation", UIButton.Variant.SECONDARY, "plus", e -> clearForm())),
                BorderLayout.SOUTH);

        summary.add(preview, "preview");
        summary.add(done, "done");
        return summary;
    }

    private JComponent buildHowItWorks() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), Theme.NAVY, 16);
        card.setShadow(true);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));
        card.add(Ui.label("HOW IT WORKS", Theme.bold(11), Theme.AMBER), BorderLayout.NORTH);
        card.add(Ui.vbox(
                Ui.gap(4),
                how("search", "Nearest free bay", "Linear search over the bay list, which is kept nearest-to-entrance first. O(n)."),
                Ui.gap(12),
                how("calendar", "Double-booking guard", "New window [start, end) is compared with every open booking on the bay: start1 &lt; end2 and start2 &lt; end1. O(1) per pair."),
                Ui.gap(12),
                how("queue", "Lot full?", "Join the waiting list (a FIFO queue). The first in line gets the next bay that frees up.")),
                BorderLayout.CENTER);
        BorderLayout bl = (BorderLayout) card.getLayout();
        java.awt.Component body = bl.getLayoutComponent(BorderLayout.CENTER);
        card.remove(body);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(body, BorderLayout.NORTH);
        card.add(holder, BorderLayout.CENTER);
        return card;
    }

    private JComponent how(String icon, String title, String text) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.add(Ui.vbox(new IconBadge(icon, Theme.NAVY_3, Theme.AMBER, 32)), BorderLayout.WEST);
        p.add(Ui.vbox(Ui.label(title, Theme.bold(14), Color.WHITE),
                Ui.label("<html>" + text + "</html>", Theme.plain(12), Theme.ON_DARK_MUTED)), BorderLayout.CENTER);
        return p;
    }

    private static JLabel value() {
        return Ui.label("-", Theme.bold(14), Theme.TEXT);
    }

    private JComponent summaryRow(String label, JLabel value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Ui.muted(label), BorderLayout.WEST);
        value.setHorizontalAlignment(JLabel.RIGHT);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------

    @Override
    public void onShow(Object arg) {
        if (plate.getText().trim().isEmpty() && !"done".equals(currentCard)) {
            start.setDateTime(app.now());
        }
        if (arg instanceof String) {
            ParkingSlot slot = app.lot().findSlot((String) arg);
            if (slot != null) {
                showCard("preview");
                if (lookedUp == null) {
                    type.setSelectedIndex(slot.getType() == VehicleType.CAR ? 0 : 1);
                }
                bayMode.setSelectedIndex(1);
                chosenBay = slot.getId();
            }
        }
        updateAvailability();
    }

    @Override
    public void refresh() {
        updateAvailability();
    }

    private Vehicle lookedUp;
    private String currentCard = "preview";

    private void lookUpPlate() {
        String p = Validator.normalizePlate(plate.getText());
        lookedUp = p.isEmpty() ? null : app.lot().findVehicle(p);
        if (lookedUp != null) {
            lookup.setText("Returning driver \u00b7 " + lookedUp.getType().getLabel());
            lookup.setColors(Theme.GREEN_SOFT, Theme.GREEN_TEXT);
            name.setText(lookedUp.getDriverName());
            phone.setText(lookedUp.getPhone());
            type.setSelectedIndex(lookedUp.getType() == VehicleType.CAR ? 0 : 1);
        } else if (p.isEmpty()) {
            lookup.setText("Type a number plate");
            lookup.setColors(Theme.GREY_SOFT, Theme.MUTED);
        } else {
            lookup.setText("New vehicle \u00b7 fill in the details");
            lookup.setColors(Theme.PRIMARY_SOFT, Theme.PRIMARY_DARK);
        }
        name.setEnabled(lookedUp == null);
        phone.setEnabled(lookedUp == null);
        type.setEnabled(lookedUp == null);
        if (lookedUp == null && !p.isEmpty() && !name.isEnabled()) {
            name.setText("");
        }
        updateAvailability();
    }

    private VehicleType selectedType() {
        return type.getSelectedIndex() == 0 ? VehicleType.CAR : VehicleType.MOTORBIKE;
    }

    private void updateAvailability() {
        LocalDateTime s = start.getDateTime();
        LocalDateTime e = s.plusHours(hours.intValue());
        endLabel.setText("<html>Ends <b>" + Fmt.shortTime(e) + "</b></html>");
        VehicleType t = selectedType();
        ParkingLot lot = app.lot();
        ParkingSlot nearest = lot.findNearestFree(t, s, e);

        bayGrid.removeAll();
        ButtonGroup group = new ButtonGroup();
        int free = 0;
        for (ParkingSlot slot : lot.getSlots()) {               // nearest-first
            if (slot.getType() != t) {
                continue;
            }
            boolean isFree = slot.isFreeFor(s, e);
            if (isFree) {
                free++;
            }
            String caption = isFree ? (slot == nearest ? "Nearest \u00b7 " : "") + slot.getDistance() + " m"
                    : slot.isOutOfService() ? "Closed" : "Booked";
            BayChoice c = new BayChoice(slot.getId(), caption, isFree, slot == nearest && bayMode.getSelectedIndex() == 0);
            group.add(c);
            if (bayMode.getSelectedIndex() == 1 && slot.getId().equals(chosenBay)) {
                c.setSelected(true);
            }
            c.addActionListener(ev -> {
                chosenBay = slot.getId();
                if (bayMode.getSelectedIndex() != 1) {
                    bayMode.setSelectedIndex(1);
                } else {
                    updateSummary();
                }
            });
            bayGrid.add(c);
        }
        freeCount.setText(free + " " + t.getLabel().toLowerCase() + " bay" + (free == 1 ? "" : "s") + " free for this time");
        freeCount.setForeground(free > 0 ? Theme.GREEN_TEXT : Theme.RED_TEXT);
        bayGrid.revalidate();
        bayGrid.repaint();
        confirm.setEnabled(free > 0 || chosenBay != null);
        joinQueue.setEnabled(free == 0);
        updateSummary();
    }

    private void updateSummary() {
        LocalDateTime s = start.getDateTime();
        LocalDateTime e = s.plusHours(hours.intValue());
        VehicleType t = selectedType();
        String p = Validator.normalizePlate(plate.getText());
        sPlate.setText(p.isEmpty() ? "-" : p + "  (" + t.getLabel() + ")");
        sDriver.setText(name.getText().trim().isEmpty() ? "-" : name.getText().trim());
        sWindow.setText(Fmt.window(s, e));
        sWarning.setText(" ");
        if (bayMode.getSelectedIndex() == 1 && chosenBay != null) {
            ParkingSlot slot = app.lot().findSlot(chosenBay);
            sBay.setText(chosenBay + (slot != null ? "  \u00b7  " + slot.getFloorLabel() : ""));
            if (slot != null && !slot.isFreeFor(s, e)) {
                sWarning.setText("Bay " + chosenBay + " is taken for this time - the system will block it.");
            }
        } else {
            ParkingSlot nearest = app.lot().findNearestFree(t, s, e);
            sBay.setText(nearest == null ? "None free" : nearest.getId() + "  (nearest, " + nearest.getDistance() + " m)");
        }
        int h = hours.intValue();
        double rate = app.lot().rateFor(t);
        sFee.setText(h + " h x " + Fmt.money(rate) + " = " + Fmt.money(FeeCalculator.fee(h * 60L, rate)));
    }

    // ------------------------------------------------------------------

    private void ensureVehicle() {
        if (app.lot().findVehicle(plate.getText()) == null) {
            app.lot().registerVehicle(plate.getText(), name.getText(), phone.getText(), selectedType(), app.now());
        }
    }

    private void confirm() {
        LocalDateTime s = start.getDateTime();
        LocalDateTime e = s.plusHours(hours.intValue());
        String bay = bayMode.getSelectedIndex() == 1 ? chosenBay : null;
        if (bayMode.getSelectedIndex() == 1 && bay == null) {
            app.toast("Choose a bay first, or switch to \"Nearest free bay\".", Toast.Kind.ERROR);
            return;
        }
        final Reservation[] made = new Reservation[1];
        boolean ok = attempt(() -> {
            Validator.requireValidPlate(plate.getText());
            ensureVehicle();
            made[0] = app.lot().reserve(plate.getText(), s, e, bay, app.now());
        });
        if (!ok) {
            return;
        }
        if (made[0] == null) {
            app.toast("No bay is free for that time. You can join the waiting list.", Toast.Kind.ERROR);
            return;
        }
        Reservation r = made[0];
        donePlate = r.getVehicle().getPlate();
        doneTitle.setText("Reservation " + r.getId() + " confirmed");
        doneBody.setText("<html>" + r.getVehicle().getPlate() + " (" + r.getVehicle().getDriverName() + ")<br>Bay <b>"
                + r.getSlot().getId() + "</b> \u00b7 " + r.getSlot().getFloorLabel() + " \u00b7 " + r.getSlot().getDistance()
                + " m from the entrance<br>" + Fmt.window(r.getStart(), r.getEnd()) + "<br><br>Bay " + r.getSlot().getId()
                + " now shows <b>" + r.getSlot().getStatus().getLabel() + "</b> on the dashboard.</html>");
        showCard("done");
        lookUpPlate();
        app.toast("Reservation " + r.getId() + " confirmed for bay " + r.getSlot().getId() + ".", Toast.Kind.SUCCESS);
    }

    private void joinQueue() {
        LocalDateTime s = start.getDateTime();
        LocalDateTime e = s.plusHours(hours.intValue());
        final WaitingRequest[] w = new WaitingRequest[1];
        if (attempt(() -> {
            Validator.requireValidPlate(plate.getText());
            ensureVehicle();
            w[0] = app.lot().joinWaitingQueue(plate.getText(), s, e, app.now());
        })) {
            app.toast("Added to the waiting list: ticket #" + w[0].getTicketNo() + ", position "
                    + app.lot().waitingPosition(plate.getText()) + ".", Toast.Kind.SUCCESS);
            clearForm();
        }
    }

    private void clearForm() {
        plate.setText("");
        name.setText("");
        phone.setText("");
        hours.setValue(2);
        start.setDateTime(app.now());
        bayMode.setSelectedIndex(0);
        chosenBay = null;
        showCard("preview");
        updateAvailability();
        plate.requestFocusInWindow();
    }

    private void showCard(String id) {
        currentCard = id;
        summaryCards.show(summary, id);
    }

    private static DocumentListener simple(Runnable r) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                r.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                r.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                r.run();
            }
        };
    }
}
