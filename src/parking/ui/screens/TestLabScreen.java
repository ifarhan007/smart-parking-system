package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.test.SystemTests;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.StatCard;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.Ui;

/** Runs the automatic checks from slide 4 ("How we will test it") inside the app. */
public class TestLabScreen extends Screen {

    private final StatCard passedCard = new StatCard("Checks passed", "check", Theme.GREEN, Theme.GREEN_SOFT);
    private final StatCard groupsCard = new StatCard("Test groups", "list", Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard timeCard = new StatCard("Run time", "clock", Theme.PURPLE, Theme.PURPLE_SOFT);
    private final DefaultTableModel model = Tables.model("#", "Group", "Check", "Result");
    private final JTable table = Tables.table(model);
    private final UIButton run = new UIButton("Run all tests", UIButton.Variant.PRIMARY, "check");
    private final JLabel status = Ui.muted("Tests have not been run yet.");

    public TestLabScreen(AppContext app) {
        super(app);
        RoundedPanel intro = new RoundedPanel(new BorderLayout(16, 0), Theme.NAVY, 16);
        intro.setShadow(true);
        intro.setBorder(new EmptyBorder(18, 20, 18, 20));
        intro.add(new IconBadge("lab", Theme.NAVY_3, Theme.AMBER, 48), BorderLayout.WEST);
        intro.add(Ui.vbox(Ui.label("HOW WE WILL TEST IT  \u00b7  SLIDE 4", Theme.bold(11), Theme.AMBER),
                Ui.label("Automatic checks for every promise in the presentation", Theme.bold(17), java.awt.Color.WHITE),
                Ui.label("<html>Status updates, no double booking, correct entry/exit times, fee rules, invalid input, the "
                        + "FIFO waiting list, staff rules, and our own data structures cross-checked against Java's. "
                        + "Each group uses a fresh lot with fixed times, so live data is never touched.</html>",
                        Theme.plain(13), Theme.ON_DARK_MUTED)), BorderLayout.CENTER);
        intro.add(Ui.vbox(run), BorderLayout.EAST);

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        stats.add(passedCard);
        stats.add(groupsCard);
        stats.add(timeCard);
        passedCard.set("-", "Press Run all tests");
        groupsCard.set("11", "Slide 4 + data structures");
        timeCard.set("-", "");

        RoundedPanel tableCard = RoundedPanel.card(new BorderLayout(0, 12), 18);
        tableCard.add(Ui.vbox(Ui.title("Results"), status), BorderLayout.NORTH);
        Tables.widths(table, 40, 280, 520, 80);
        Tables.chipColumn(table, 3, Tables::standardChip);
        tableCard.add(Tables.scroll(table), BorderLayout.CENTER);

        JPanel top = Ui.column(null, intro, stats);
        top.setBorder(new EmptyBorder(0, 0, 16, 16));
        add(top, BorderLayout.NORTH);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setBorder(new EmptyBorder(0, 0, 16, 16));
        holder.add(tableCard);
        add(holder, BorderLayout.CENTER);
        run.addActionListener(e -> runTests());
    }

    @Override
    public String getTitle() {
        return "Test Lab";
    }

    @Override
    public String getSubtitle() {
        return "Proof that the system does what the presentation promised.";
    }

    private void runTests() {
        run.setEnabled(false);
        status.setText("Running...");
        new SwingWorker<DynamicArray<SystemTests.Result>, Void>() {
            private long ms;

            @Override
            protected DynamicArray<SystemTests.Result> doInBackground() {
                long t0 = System.nanoTime();
                DynamicArray<SystemTests.Result> r = SystemTests.runAll();
                ms = (System.nanoTime() - t0) / 1_000_000;
                return r;
            }

            @Override
            protected void done() {
                run.setEnabled(true);
                try {
                    show(get(), ms);
                } catch (Exception ex) {
                    app.error(ex);
                }
            }
        }.execute();
    }

    private void show(DynamicArray<SystemTests.Result> results, long ms) {
        model.setRowCount(0);
        int passed = 0;
        int groups = 0;
        String last = null;
        int i = 1;
        for (SystemTests.Result r : results) {
            if (!r.group.equals(last)) {
                groups++;
                last = r.group;
            }
            if (r.passed) {
                passed++;
            }
            model.addRow(new Object[]{i++, r.group, r.name, r.passed ? "PASS" : "FAIL"});
        }
        boolean all = passed == results.size();
        passedCard.set(passed + " / " + results.size(), all ? "All checks passed" : (results.size() - passed) + " failed");
        groupsCard.set(String.valueOf(groups), "Slide 4 + data structures");
        timeCard.set(ms + " ms", "Including 2,000-item sort checks");
        status.setText(all ? "Every check passed." : "Some checks failed - see the red rows.");
        app.toast(passed + " / " + results.size() + " checks passed.", all ? Toast.Kind.SUCCESS : Toast.Kind.ERROR);
    }
}
