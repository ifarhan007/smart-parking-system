package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.dsa.Sorting;
import parking.model.LogEntry;
import parking.model.ParkingSession;
import parking.model.PaymentMethod;
import parking.service.Fmt;
import parking.ui.AppContext;
import parking.ui.ReceiptDialog;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.BarChart;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.StatCard;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.Ui;

/** Supervisor page: revenue, every paid visit (receipts), and the full activity log. */
public class HistoryScreen extends Screen {

    private final StatCard total = new StatCard("Total revenue", "money", Theme.GREEN, Theme.GREEN_SOFT);
    private final StatCard visits = new StatCard("Paid visits", "receipt", Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard avgStay = new StatCard("Average stay", "clock", Theme.PURPLE, Theme.PURPLE_SOFT);
    private final StatCard avgFee = new StatCard("Average fee", "chart", Theme.AMBER_TEXT, Theme.AMBER_SOFT);
    private final BarChart byDay = new BarChart();
    private final BarChart byMethod = new BarChart();
    private final SegmentedControl view = new SegmentedControl("Paid visits", "Activity log");
    private final SegmentedControl sort = new SegmentedControl("Newest", "Highest fee", "Longest stay");
    private final DefaultTableModel visitModel = Tables.model("Receipt", "Plate", "Bay", "Check-in", "Check-out", "Duration", "Fee", "Paid by");
    private final JTable visitTable = Tables.table(visitModel);
    private final DefaultTableModel logModel = Tables.model("Time", "Staff", "What happened");
    private final JTable logTable = Tables.table(logModel);
    private final CardLayout cards = new CardLayout();
    private final JPanel tables = new JPanel(cards);
    private final JLabel sortInfo = Ui.label("", Theme.plain(12), Theme.MUTED);
    private final JPanel visitButtons;
    private final DynamicArray<ParkingSession> rows = new DynamicArray<>();

    public HistoryScreen(AppContext app) {
        super(app);
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(total);
        stats.add(visits);
        stats.add(avgStay);
        stats.add(avgFee);
        stats.setBorder(new EmptyBorder(0, 0, 16, 16));
        add(stats, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.add(Ui.flex(chartCard("Revenue by day", "Last 7 days, by check-out date", byDay)), Ui.gbc(0, 0, 1, 1, 0.6, 0.42));
        grid.add(Ui.flex(chartCard("By payment method", "All paid visits", byMethod)), Ui.gbc(1, 0, 1, 1, 0.4, 0.42));
        visitButtons = Ui.row(10, UIButton.of("View receipt", UIButton.Variant.SECONDARY, "receipt", e -> viewReceipt()),
                UIButton.of("Export CSV", UIButton.Variant.SECONDARY, "list", e -> exportCsv()));
        grid.add(Ui.flex(buildTables()), Ui.gbc(0, 1, 2, 1, 1, 0.58));
        add(grid, BorderLayout.CENTER);
        view.addChangeListener(i -> {
            cards.show(tables, i == 0 ? "visits" : "log");
            sort.setVisible(i == 0);
            visitButtons.setVisible(i == 0);
            refresh();
        });
        sort.addChangeListener(i -> refresh());
    }

    @Override
    public String getTitle() {
        return "History & revenue";
    }

    @Override
    public String getSubtitle() {
        return "Digital records instead of paper logs: every visit, payment and staff action. Supervisor only.";
    }

    private JComponent chartCard(String title, String sub, BarChart chart) {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 10), 18);
        card.add(Ui.vbox(Ui.title(title), Ui.muted(sub)), BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildTables() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 18);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.row(14, view, sort, sortInfo), BorderLayout.WEST);
        head.add(visitButtons, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        Tables.widths(visitTable, 70, 100, 50, 120, 120, 100, 80, 90);
        Tables.widths(logTable, 140, 140, 600);
        tables.setOpaque(false);
        tables.add(Tables.scroll(visitTable), "visits");
        tables.add(Tables.scroll(logTable), "log");
        card.add(tables, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        DynamicArray<ParkingSession> history = app.lot().getSessionHistory();
        double revenue = 0;
        long minutes = 0;
        double[] methodTotals = new double[PaymentMethod.values().length];
        for (ParkingSession s : history) {
            revenue += s.getFee();
            minutes += s.getMinutesParked();
            methodTotals[s.getPaymentMethod().ordinal()] += s.getFee();
        }
        int n = history.size();
        total.set(Fmt.moneyWhole(revenue), "Since records began");
        visits.set(String.valueOf(n), app.lot().getActiveSessionCount() + " still parked");
        avgStay.set(n == 0 ? "-" : Fmt.duration(minutes / n), "Per paid visit");
        avgFee.set(n == 0 ? "-" : Fmt.moneyWhole(revenue / n), "Per paid visit");

        LocalDate today = app.now().toLocalDate();
        String[] dayLabels = new String[7];
        double[] dayValues = new double[7];
        String[] dayText = new String[7];
        Color[] dayColors = new Color[7];
        for (int i = 0; i < 7; i++) {
            LocalDate d = today.minusDays(6 - i);
            dayLabels[i] = i == 6 ? "Today" : d.getDayOfWeek().toString().substring(0, 1)
                    + d.getDayOfWeek().toString().substring(1, 3).toLowerCase() + " " + d.getDayOfMonth();
            dayValues[i] = app.lot().revenueOn(d);
            dayText[i] = dayValues[i] == 0 ? "" : String.format(Locale.US, "%.0f", dayValues[i]);
            dayColors[i] = i == 6 ? Theme.AMBER : Theme.PRIMARY;
        }
        byDay.setData(dayLabels, dayValues, dayText, dayColors);
        String[] mLabels = new String[PaymentMethod.values().length];
        String[] mText = new String[mLabels.length];
        for (PaymentMethod m : PaymentMethod.values()) {
            mLabels[m.ordinal()] = m.getLabel();
            mText[m.ordinal()] = Fmt.moneyWhole(methodTotals[m.ordinal()]);
        }
        byMethod.setData(mLabels, methodTotals, mText, new Color[]{Theme.GREEN, Theme.PRIMARY, Theme.PURPLE});

        if (view.getSelectedIndex() == 0) {
            DynamicArray<ParkingSession> sorted = new DynamicArray<>(history);
            switch (sort.getSelectedIndex()) {
                case 1:
                    Sorting.mergeSort(sorted, (a, b) -> Double.compare(b.getFee(), a.getFee()));
                    break;
                case 2:
                    Sorting.mergeSort(sorted, (a, b) -> Long.compare(b.getMinutesParked(), a.getMinutesParked()));
                    break;
                default:
                    Sorting.mergeSort(sorted, (a, b) -> b.getCheckOut().compareTo(a.getCheckOut()));
            }
            sortInfo.setText("merge sort \u00b7 " + Sorting.lastComparisons + " comparisons");
            Object keep = Tables.selectedKey(visitTable);
            visitModel.setRowCount(0);
            rows.clear();
            for (ParkingSession s : sorted) {
                rows.add(s);
                visitModel.addRow(new Object[]{s.getId(), s.getVehicle().getPlate(), s.getSlot().getId(),
                        Fmt.shortTime(s.getCheckIn()), Fmt.shortTime(s.getCheckOut()), Fmt.duration(s.getMinutesParked()),
                        Fmt.money(s.getFee()), s.getPaymentMethod().getLabel()});
            }
            Tables.reselect(visitTable, keep);
        } else {
            DynamicArray<LogEntry> log = app.lot().getActivityLog();
            Sorting.mergeSort(log, (a, b) -> b.getTime().compareTo(a.getTime()));
            sortInfo.setText(log.size() + " entries, newest first");
            logModel.setRowCount(0);
            for (LogEntry e : log) {
                logModel.addRow(new Object[]{Fmt.shortTime(e.getTime()), e.getUser(), e.getMessage()});
            }
        }
    }

    private void viewReceipt() {
        int row = visitTable.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            app.toast("Select a visit in the table first.", Toast.Kind.ERROR);
            return;
        }
        ReceiptDialog.show(app, rows.get(row), false);
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("parking-history.csv"));
        if (chooser.showSaveDialog(app.frame()) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
            out.println("receipt,reservation,plate,driver,type,bay,check_in,check_out,minutes,billed_hours,rate,fee,payment");
            for (ParkingSession s : app.lot().getSessionHistory()) {
                out.println(String.join(",", s.getId(), s.getReservation().getId(), s.getVehicle().getPlate(),
                        "\"" + s.getVehicle().getDriverName() + "\"", s.getVehicle().getType().getLabel(), s.getSlot().getId(),
                        Fmt.stamp(s.getCheckIn()), Fmt.stamp(s.getCheckOut()), String.valueOf(s.getMinutesParked()),
                        String.valueOf(s.getBilledHours()), String.format(Locale.US, "%.2f", s.getRate()),
                        String.format(Locale.US, "%.2f", s.getFee()), s.getPaymentMethod().getLabel()));
            }
            app.toast("Exported " + app.lot().getSessionHistory().size() + " visits to "
                    + chooser.getSelectedFile().getName(), Toast.Kind.SUCCESS);
        } catch (Exception ex) {
            app.toast("Could not export: " + ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
