package parking.ui.screens;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.Random;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import parking.dsa.DynamicArray;
import parking.dsa.HashTable;
import parking.dsa.Searching;
import parking.dsa.Sorting;
import parking.model.ParkingSlot;
import parking.model.Vehicle;
import parking.model.VehicleType;
import parking.ui.AppContext;
import parking.ui.Screen;
import parking.ui.Theme;
import parking.ui.components.BarChart;
import parking.ui.components.Chip;
import parking.ui.components.RoundedPanel;
import parking.ui.components.SegmentedControl;
import parking.ui.components.Tables;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.UITextField;
import parking.ui.components.Ui;

/**
 * Interactive showcase of the data structures and algorithms from slide 5:
 * search (hash table vs binary vs linear), a sorting race, the hash table's buckets,
 * and a live table of every structure the app uses.
 */
public class DsaLabScreen extends Screen {

    private final SegmentedControl tabs = new SegmentedControl("Search", "Sort race", "Hash table", "Structures");
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final Random random = new Random();

    // ----- search tab -----
    private final SegmentedControl dataset = new SegmentedControl("This lot", "1,000 bays", "10,000 bays");
    private final UITextField target = new UITextField("Bay ID, e.g. A03", 10);
    private final ResultTile hashTile = new ResultTile("Hash table", "O(1)", Theme.GREEN, Theme.GREEN_SOFT);
    private final ResultTile binTile = new ResultTile("Binary search", "O(log n)", Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final ResultTile linTile = new ResultTile("Linear search", "O(n)", Theme.RED, Theme.RED_SOFT);
    private final TraceView trace = new TraceView();
    private final JLabel traceInfo = Ui.muted("Run a search to see each step.");
    private DynamicArray<ParkingSlot> dataUnsorted;
    private DynamicArray<ParkingSlot> dataSorted;
    private HashTable<String, ParkingSlot> dataTable;
    private int loadedDataset = -1;

    // ----- sort tab -----
    private final SegmentedControl sortSize = new SegmentedControl("100", "1,000", "5,000");
    private final SegmentedControl sortKey = new SegmentedControl("Distance", "Bay ID");
    private final DefaultTableModel sortModel = Tables.model("Algorithm", "Complexity", "Comparisons", "Time", "Correct?");
    private final BarChart sortChart = new BarChart();
    private final JLabel sortNote = Ui.muted("Press Run race. Each algorithm sorts the same shuffled list.");

    // ----- hash tab -----
    private final SegmentedControl hashWhich = new SegmentedControl("Bays", "Vehicles", "Demo: 200 plates");
    private final JPanel hashStats = new JPanel(new GridLayout(1, 5, 10, 0));
    private final BucketGrid buckets = new BucketGrid();
    private final UITextField probeKey = new UITextField("Key, e.g. GA 11-2233", 12);
    private final JLabel probeResult = Ui.label(" ", Theme.plain(13), Theme.TEXT);
    private HashTable<String, ?> demoTable;

    // ----- structures tab -----
    private final DefaultTableModel structModel = Tables.model("Structure (our class)", "Like Java's", "Holds", "Size now", "Main operation");

    public DsaLabScreen(AppContext app) {
        super(app);
        JPanel top = Ui.row(14, tabs, Ui.muted("Everything here is written by hand in the parking.dsa package."));
        top.setBorder(new EmptyBorder(0, 0, 16, 0));
        add(top, BorderLayout.NORTH);
        body.setOpaque(false);
        body.add(buildSearch(), "search");
        body.add(buildSort(), "sort");
        body.add(buildHash(), "hash");
        body.add(buildStructures(), "structures");
        add(body, BorderLayout.CENTER);
        tabs.addChangeListener(i -> {
            cards.show(body, new String[]{"search", "sort", "hash", "structures"}[i]);
            refresh();
        });
    }

    @Override
    public String getTitle() {
        return "DSA Lab";
    }

    @Override
    public String getSubtitle() {
        return "See the data structures and algorithms from slide 5 at work, with real numbers.";
    }

    // ==================================================================
    //  SEARCH
    // ==================================================================

    private JComponent buildSearch() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);

        RoundedPanel left = RoundedPanel.card(new BorderLayout(0, 14), 20);
        target.setName("dsaTarget");
        target.addActionListener(e -> runSearch());
        left.add(Ui.vbox(Ui.title("Find a bay by ID"), Ui.muted("Three ways to find the same bay. Compare the work done."),
                Ui.gap(14), Ui.vbox(Ui.fieldLabel("DATA"), dataset), Ui.gap(12),
                Ui.vbox(Ui.fieldLabel("BAY ID TO FIND"), Ui.row(8, Ui.width(target, 170),
                        UIButton.of("Search", UIButton.Variant.PRIMARY, "search", e -> runSearch()),
                        UIButton.of("Random", UIButton.Variant.SECONDARY, null, e -> {
                            ensureData();
                            target.setText(dataUnsorted.get(random.nextInt(dataUnsorted.size())).getId());
                            runSearch();
                        })))), BorderLayout.NORTH);
        JPanel tiles = new JPanel(new GridLayout(3, 1, 0, 10));
        tiles.setOpaque(false);
        tiles.add(hashTile);
        tiles.add(binTile);
        tiles.add(linTile);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(tiles, BorderLayout.NORTH);
        left.add(holder, BorderLayout.CENTER);
        dataset.addChangeListener(i -> {
            ensureData();
            target.setText(i == 0 ? "A03" : dataUnsorted.get(dataUnsorted.size() / 3).getId());
            runSearch();
        });

        RoundedPanel right = RoundedPanel.card(new BorderLayout(0, 12), 20);
        right.add(Ui.vbox(Ui.title("Binary search, step by step"), traceInfo), BorderLayout.NORTH);
        right.add(Tables.scroll(trace), BorderLayout.CENTER);

        grid.add(Ui.flex(left), Ui.gbc(0, 0, 1, 1, 0.42, 1));
        grid.add(Ui.flex(right), Ui.gbc(1, 0, 1, 1, 0.58, 1));
        return grid;
    }

    private void ensureData() {
        int which = dataset.getSelectedIndex();
        if (which == loadedDataset && dataUnsorted != null) {
            return;
        }
        if (which == 0) {
            dataUnsorted = app.lot().getSlots();
        } else {
            int n = which == 1 ? 1000 : 10000;
            dataUnsorted = new DynamicArray<>(n);
            for (int i = 0; i < n; i++) {
                dataUnsorted.add(new ParkingSlot(String.format(Locale.US, "%c%04d", (char) ('A' + i % 26), i), 1 + i % 5,
                        1 + random.nextInt(900), VehicleType.CAR));
            }
            for (int i = n - 1; i > 0; i--) {             // Fisher-Yates shuffle so the list is unsorted
                int j = random.nextInt(i + 1);
                ParkingSlot t = dataUnsorted.get(i);
                dataUnsorted.set(i, dataUnsorted.get(j));
                dataUnsorted.set(j, t);
            }
        }
        dataSorted = new DynamicArray<>(dataUnsorted);
        Sorting.mergeSort(dataSorted, ParkingSlot.BY_ID);
        dataTable = new HashTable<>();
        for (ParkingSlot s : dataUnsorted) {
            dataTable.put(s.getId(), s);
        }
        loadedDataset = which;
    }

    private void runSearch() {
        ensureData();
        if (dataset.getSelectedIndex() == 0) {
            dataUnsorted = app.lot().getSlots();      // always the live lot
            dataSorted = new DynamicArray<>(dataUnsorted);
            Sorting.mergeSort(dataSorted, ParkingSlot.BY_ID);
            dataTable = app.lot().getSlotTable();
        }
        String key = target.getText().trim().toUpperCase();
        if (key.isEmpty()) {
            app.toast("Type a bay ID, or press Random.", Toast.Kind.ERROR);
            return;
        }
        int n = dataUnsorted.size();
        ParkingSlot viaHash = dataTable.get(key);
        int probes = dataTable.getLastProbes();
        int bin = Searching.binarySearch(dataSorted, key, ParkingSlot::getId);
        int binSteps = Searching.lastComparisons;
        DynamicArray<int[]> steps = Searching.lastTrace;
        int lin = Searching.linearSearch(dataUnsorted, s -> s.getId().equals(key));
        int linSteps = Searching.lastComparisons;

        hashTile.set(viaHash != null, Math.max(1, probes) + " probe" + (probes == 1 ? "" : "s"),
                "hash(key) -> bucket " + dataTable.bucketOf(key) + " of " + dataTable.capacity());
        binTile.set(bin >= 0, binSteps + " comparison" + (binSteps == 1 ? "" : "s"),
                String.format(Locale.US, "log2(%d) = %.1f  \u00b7  list sorted by ID first", n, Math.log(n) / Math.log(2)));
        linTile.set(lin >= 0, linSteps + " comparison" + (linSteps == 1 ? "" : "s"),
                "checks one bay after another (" + n + " bays)");
        trace.setTrace(dataSorted, steps, key, bin);
        traceInfo.setText((bin >= 0 ? "Found " + key + " at index " + bin : key + " is not in the list") + " after "
                + binSteps + " step(s). Each step halves the range [low, high].");
    }

    /** One result card in the search tab. */
    private static final class ResultTile extends RoundedPanel {
        private final JLabel value = Ui.label("-", Theme.bold(22), Theme.TEXT);
        private final JLabel note = Ui.muted(" ");
        private final Chip found = new Chip("", Theme.GREY_SOFT, Theme.MUTED);

        ResultTile(String name, String bigO, Color color, Color soft) {
            super(new BorderLayout(10, 0), soft, 14);
            setBorder(new EmptyBorder(12, 16, 12, 16));
            JPanel head = Ui.row(8, Ui.label(name, Theme.bold(14), Theme.TEXT), new Chip(bigO, Color.WHITE, color), found);
            add(Ui.vbox(head, Ui.gap(4), value, note), BorderLayout.CENTER);
        }

        void set(boolean ok, String v, String n) {
            value.setText(v);
            note.setText(n);
            found.setText(ok ? "found" : "not found");
            found.setColors(ok ? Theme.GREEN_SOFT : Theme.RED_SOFT, ok ? Theme.GREEN_TEXT : Theme.RED_TEXT);
        }
    }

    /** Draws each binary-search step as a bar: grey = whole list, blue = [low, high], amber = mid. */
    private static final class TraceView extends JComponent {
        private DynamicArray<ParkingSlot> list = new DynamicArray<>();
        private DynamicArray<int[]> steps = new DynamicArray<>();
        private String key = "";
        private int found = -1;

        TraceView() {
            setOpaque(false);
        }

        void setTrace(DynamicArray<ParkingSlot> list, DynamicArray<int[]> steps, String key, int found) {
            this.list = list;
            this.steps = steps;
            this.key = key;
            this.found = found;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(400, 20 + steps.size() * 78);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int n = Math.max(1, list.size());
            int x0 = 70;
            int w = getWidth() - x0 - 16;
            for (int i = 0; i < steps.size(); i++) {
                int[] s = steps.get(i);
                int y = 10 + i * 78;
                g.setFont(Theme.bold(12));
                g.setColor(Theme.MUTED);
                g.drawString("STEP " + (i + 1), 4, y + 18);
                g.setColor(Theme.GREY_SOFT);
                g.fillRoundRect(x0, y + 6, w, 16, 16, 16);
                int lx = x0 + (int) ((long) s[0] * w / n);
                int hx = x0 + (int) ((long) (s[2] + 1) * w / n);
                g.setColor(Theme.PRIMARY);
                g.fillRoundRect(lx, y + 6, Math.max(6, hx - lx), 16, 16, 16);
                int mx = x0 + (int) (((long) s[1] * w + w / 2) / n);
                g.setColor(Theme.AMBER);
                g.fillRoundRect(mx - 4, y, 8, 28, 8, 8);
                String midId = list.get(s[1]).getId();
                int cmp = midId.compareTo(key);
                String decision = cmp == 0 ? "found it" : cmp < 0 ? midId + " < " + key + ", search right half"
                        : midId + " > " + key + ", search left half";
                g.setFont(Theme.plain(12));
                g.setColor(Theme.TEXT);
                g.drawString("low " + s[0] + "  \u00b7  mid " + s[1] + " (" + midId + ")  \u00b7  high " + s[2]
                        + "   \u2192   " + decision, x0, y + 44);
                g.setColor(Theme.FAINT);
                g.drawString((s[2] - s[0] + 1) + " bay(s) still possible", x0, y + 61);
            }
            if (steps.isEmpty()) {
                g.setFont(Theme.plain(13));
                g.setColor(Theme.FAINT);
                g.drawString(list.isEmpty() ? "Press Search." : "The list was empty.", 4, 24);
            }
            if (found >= 0 && !steps.isEmpty()) {
                FontMetrics fm = g.getFontMetrics();
                g.setColor(Theme.GREEN_TEXT);
                g.setFont(Theme.bold(13));
                g.drawString("\u2713  " + key + " found at index " + found, x0, 10 + steps.size() * 78 - 4 + fm.getAscent() / 2);
            }
            g.dispose();
        }
    }

    // ==================================================================
    //  SORT RACE
    // ==================================================================

    private JComponent buildSort() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        RoundedPanel left = RoundedPanel.card(new BorderLayout(0, 14), 20);
        left.add(Ui.vbox(Ui.title("Sorting race"), Ui.muted("The same shuffled bays, sorted by three algorithms."),
                Ui.gap(14), Ui.vbox(Ui.fieldLabel("NUMBER OF BAYS"), sortSize), Ui.gap(12),
                Ui.vbox(Ui.fieldLabel("SORT BY"), sortKey), Ui.gap(16),
                Ui.row(0, UIButton.of("Run race", UIButton.Variant.PRIMARY, "chart", e -> runRace()))), BorderLayout.NORTH);
        JTable t = Tables.table(sortModel);
        Tables.widths(t, 128, 112, 108, 76, 76);
        Tables.chipColumn(t, 4, text -> text.startsWith("Yes") ? new Color[]{Theme.GREEN_SOFT, Theme.GREEN_TEXT}
                : new Color[]{Theme.RED_SOFT, Theme.RED_TEXT});
        JPanel tableBox = new JPanel(new BorderLayout(0, 10));
        tableBox.setOpaque(false);
        JPanel tableHolder = new JPanel(new BorderLayout());
        tableHolder.setOpaque(false);
        tableHolder.add(t.getTableHeader(), BorderLayout.NORTH);
        tableHolder.add(t, BorderLayout.CENTER);
        tableBox.add(tableHolder, BorderLayout.NORTH);
        sortNote.setVerticalAlignment(JLabel.TOP);
        sortNote.setBorder(new EmptyBorder(14, 2, 0, 0));
        tableBox.add(sortNote, BorderLayout.CENTER);
        left.add(tableBox, BorderLayout.CENTER);

        RoundedPanel right = RoundedPanel.card(new BorderLayout(0, 12), 20);
        right.add(Ui.vbox(Ui.title("Comparisons made"), Ui.muted("Fewer is better. O(n log n) grows far slower than O(n\u00b2).")),
                BorderLayout.NORTH);
        right.add(sortChart, BorderLayout.CENTER);

        grid.add(Ui.flex(left), Ui.gbc(0, 0, 1, 1, 0.5, 1));
        grid.add(Ui.flex(right), Ui.gbc(1, 0, 1, 1, 0.5, 1));
        return grid;
    }

    private void runRace() {
        int n = new int[]{100, 1000, 5000}[sortSize.getSelectedIndex()];
        java.util.Comparator<ParkingSlot> cmp = sortKey.getSelectedIndex() == 0 ? ParkingSlot.BY_DISTANCE : ParkingSlot.BY_ID;
        DynamicArray<ParkingSlot> base = new DynamicArray<>(n);
        for (int i = 0; i < n; i++) {
            base.add(new ParkingSlot(String.format(Locale.US, "%c%04d", (char) ('A' + random.nextInt(26)), random.nextInt(10000)),
                    1 + random.nextInt(5), 1 + random.nextInt(900), VehicleType.CAR));
        }
        String[] names = {"Merge sort", "Quick sort", "Insertion sort"};
        String[] big = {"O(n log n)", "O(n log n) avg", "O(n\u00b2)"};
        double[] comps = new double[3];
        String[] compText = new String[3];
        sortModel.setRowCount(0);
        for (int a = 0; a < 3; a++) {
            DynamicArray<ParkingSlot> copy = new DynamicArray<>(base);
            long t0 = System.nanoTime();
            if (a == 0) {
                Sorting.mergeSort(copy, cmp);
            } else if (a == 1) {
                Sorting.quickSort(copy, cmp);
            } else {
                Sorting.insertionSort(copy, cmp);
            }
            double ms = (System.nanoTime() - t0) / 1e6;
            comps[a] = Sorting.lastComparisons;
            compText[a] = String.format(Locale.US, "%,d", Sorting.lastComparisons);
            boolean ok = true;
            for (int i = 1; i < copy.size() && ok; i++) {
                ok = cmp.compare(copy.get(i - 1), copy.get(i)) <= 0;
            }
            sortModel.addRow(new Object[]{names[a], big[a], compText[a], String.format(Locale.US, "%.2f ms", ms),
                    ok ? "Yes" : "No"});
        }
        sortChart.setData(names, comps, compText, new Color[]{Theme.GREEN, Theme.PRIMARY, Theme.RED});
        sortNote.setText(String.format(Locale.US, "<html>n = %,d. n log2 n = %,.0f and n\u00b2/4 = %,.0f, which is why "
                + "insertion sort falls behind as n grows. The app uses merge sort because it is O(n log n) in every case and "
                + "stable (equal items keep their order).</html>", n, n * Math.log(n) / Math.log(2), n * (double) n / 4));
    }

    // ==================================================================
    //  HASH TABLE
    // ==================================================================

    private JComponent buildHash() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        RoundedPanel left = RoundedPanel.card(new BorderLayout(0, 14), 20);
        hashStats.setOpaque(false);
        probeKey.setName("probeKey");
        probeKey.addActionListener(e -> probe());
        left.add(Ui.vbox(Ui.title("Inside our hash table"), Ui.muted("<html>Separate chaining: each bucket holds a linked "
                        + "chain. The table doubles when entries / buckets &gt; 0.75.</html>"),
                Ui.gap(14), hashWhich, Ui.gap(14), hashStats, Ui.gap(18),
                Ui.vbox(Ui.fieldLabel("WHERE DOES A KEY GO?"), Ui.row(8, Ui.width(probeKey, 200),
                        UIButton.of("Look up", UIButton.Variant.PRIMARY, "search", e -> probe()))),
                Ui.gap(10), probeResult), BorderLayout.NORTH);
        RoundedPanel legend = new RoundedPanel(new BorderLayout(), new Color(0xF6F8FB), 12);
        legend.setBorder(new EmptyBorder(12, 14, 12, 14));
        legend.add(Ui.vbox(Ui.label("Colour = chain length", Theme.bold(12), Theme.TEXT), Ui.gap(6),
                Ui.row(6, new Chip("empty", Theme.GREY_SOFT, Theme.MUTED), new Chip("1", Theme.GREEN_SOFT, Theme.GREEN_TEXT),
                        new Chip("2", Theme.AMBER_SOFT, Theme.AMBER_TEXT), new Chip("3+", Theme.RED_SOFT, Theme.RED_TEXT)),
                Ui.gap(6), Ui.muted("Hover a bucket to see its keys. Look up a key to highlight its bucket.")));
        JPanel lh = new JPanel(new BorderLayout());
        lh.setOpaque(false);
        lh.add(legend, BorderLayout.NORTH);
        left.add(lh, BorderLayout.CENTER);

        RoundedPanel right = RoundedPanel.card(new BorderLayout(0, 12), 20);
        right.add(Ui.vbox(Ui.title("Buckets"), Ui.muted("Each row is one bucket and its linked chain of keys (small tables). Large tables show chain lengths only.")), BorderLayout.NORTH);
        right.add(Tables.scroll(buckets), BorderLayout.CENTER);

        grid.add(Ui.flex(left), Ui.gbc(0, 0, 1, 1, 0.45, 1));
        grid.add(Ui.flex(right), Ui.gbc(1, 0, 1, 1, 0.55, 1));
        hashWhich.addChangeListener(i -> {
            probeResult.setText(" ");
            buckets.highlight = -1;
            probeKey.setText(i == 0 ? "A03" : i == 1 ? "GA 11-2233" : "");
            refresh();
        });
        return grid;
    }

    private HashTable<String, ?> currentTable() {
        switch (hashWhich.getSelectedIndex()) {
            case 0:
                return app.lot().getSlotTable();
            case 1:
                return app.lot().getVehicleTable();
            default:
                if (demoTable == null) {
                    HashTable<String, Integer> t = new HashTable<>();
                    Random r = new Random(5);
                    for (int i = 0; i < 200; i++) {
                        String[] cls = {"GA", "KHA", "GHA", "HA", "CHA"};
                        t.put(String.format(Locale.US, "%s %02d-%04d", cls[r.nextInt(cls.length)], 11 + r.nextInt(89),
                                r.nextInt(10000)), i);
                    }
                    demoTable = t;
                }
                return demoTable;
        }
    }

    private void refreshHash() {
        HashTable<String, ?> t = currentTable();
        hashStats.removeAll();
        hashStats.add(miniStat("Buckets", String.valueOf(t.capacity())));
        hashStats.add(miniStat("Entries", String.valueOf(t.size())));
        hashStats.add(miniStat("Load factor", String.format(Locale.US, "%.2f", t.loadFactor())));
        hashStats.add(miniStat("Used", t.usedBuckets() + "/" + t.capacity()));
        hashStats.add(miniStat("Longest", String.valueOf(t.longestChain())));
        hashStats.revalidate();
        hashStats.repaint();
        buckets.setTable(t);
    }

    private JComponent miniStat(String label, String value) {
        RoundedPanel p = new RoundedPanel(new BorderLayout(), new Color(0xF6F8FB), 12);
        p.setBorder(new EmptyBorder(8, 10, 8, 10));
        p.add(Ui.vbox(Ui.label(label, Theme.bold(10), Theme.MUTED), Ui.label(value, Theme.bold(16), Theme.TEXT)));
        return p;
    }

    private void probe() {
        HashTable<String, ?> t = currentTable();
        String key = hashWhich.getSelectedIndex() == 0 ? probeKey.getText().trim().toUpperCase()
                : probeKey.getText().trim().toUpperCase().replaceAll("\\s+", " ");
        if (key.isEmpty()) {
            app.toast("Type a key first.", Toast.Kind.ERROR);
            return;
        }
        Object v = t.get(key);
        int probes = t.getLastProbes();
        int bucket = t.bucketOf(key);
        buckets.highlight = bucket;
        buckets.repaint();
        probeResult.setText("<html>\"" + key + "\".hashCode() = " + key.hashCode() + "  \u2192  bucket <b>" + bucket
                + "</b>  \u2192  " + (v != null ? "<font color='#0E7A4A'><b>found</b></font>" : "<font color='#B4232A'><b>not found</b></font>")
                + " after " + probes + " probe(s).</html>");
    }

    /**
     * Small tables: one row per bucket showing its linked chain (bucket -> key -> key).
     * Large tables: a compact grid of buckets coloured by chain length.
     */
    private static final class BucketGrid extends JComponent {
        private HashTable<String, ?> table;
        int highlight = -1;
        private static final int CELL = 34;
        private static final int ROW = 40;

        BucketGrid() {
            setToolTipText("");
        }

        void setTable(HashTable<String, ?> t) {
            table = t;
            revalidate();
            repaint();
        }

        private boolean chains() {
            return table != null && table.capacity() <= 64;
        }

        private int cols() {
            return Math.max(1, (getWidth() - 4) / (CELL + 6));
        }

        @Override
        public Dimension getPreferredSize() {
            int n = table == null ? 0 : table.capacity();
            if (chains()) {
                return new Dimension(400, n * ROW + 6);
            }
            int cols = Math.max(1, (Math.max(getWidth(), 400) - 4) / (CELL + 6));
            return new Dimension(400, ((n + cols - 1) / cols) * (CELL + 6) + 10);
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            if (table == null) {
                return null;
            }
            int b = chains() ? e.getY() / ROW : (e.getY() / (CELL + 6)) * cols() + e.getX() / (CELL + 6);
            if (b < 0 || b >= table.capacity()) {
                return null;
            }
            DynamicArray<String> keys = table.keysInBucket(b);
            return "Bucket " + b + ": " + (keys.isEmpty() ? "empty" : keys.toString());
        }

        private static Color fill(int len) {
            return len == 0 ? Theme.GREY_SOFT : len == 1 ? Theme.GREEN_SOFT : len == 2 ? Theme.AMBER_SOFT : Theme.RED_SOFT;
        }

        private static Color text(int len) {
            return len == 0 ? Theme.FAINT : len == 1 ? Theme.GREEN_TEXT : len == 2 ? Theme.AMBER_TEXT : Theme.RED_TEXT;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            if (table == null) {
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (chains()) {
                paintChains(g);
            } else {
                paintGrid(g);
            }
            g.dispose();
        }

        private void paintChains(Graphics2D g) {
            for (int b = 0; b < table.capacity(); b++) {
                int y = b * ROW + 3;
                DynamicArray<String> keys = table.keysInBucket(b);
                int len = keys.size();
                if (b == highlight) {
                    g.setColor(Theme.PRIMARY_SOFT);
                    g.fillRoundRect(0, y - 2, getWidth() - 4, ROW - 2, 12, 12);
                }
                g.setColor(b == highlight ? Theme.PRIMARY : Theme.NAVY_2);
                g.fillRoundRect(4, y + 4, 44, ROW - 12, 10, 10);
                g.setFont(Theme.bold(12));
                FontMetrics fm = g.getFontMetrics();
                String idx = String.valueOf(b);
                g.setColor(Color.WHITE);
                g.drawString(idx, 4 + (44 - fm.stringWidth(idx)) / 2, y + 4 + (ROW - 12 - fm.getHeight()) / 2 + fm.getAscent());
                int x = 56;
                if (len == 0) {
                    g.setColor(Theme.FAINT);
                    g.setFont(Theme.plain(12));
                    g.drawString("null", x + 6, y + ROW / 2 + 2);
                    continue;
                }
                for (String k : keys) {
                    g.setColor(Theme.MUTED);
                    g.drawLine(x, y + ROW / 2 - 2, x + 14, y + ROW / 2 - 2);
                    g.fillPolygon(new int[]{x + 14, x + 9, x + 9}, new int[]{y + ROW / 2 - 2, y + ROW / 2 - 6, y + ROW / 2 + 2}, 3);
                    x += 18;
                    g.setFont(Theme.bold(12));
                    fm = g.getFontMetrics();
                    int w = fm.stringWidth(k) + 20;
                    g.setColor(fill(len));
                    g.fillRoundRect(x, y + 4, w, ROW - 12, 10, 10);
                    g.setColor(text(len));
                    g.drawString(k, x + 10, y + 4 + (ROW - 12 - fm.getHeight()) / 2 + fm.getAscent());
                    x += w + 4;
                }
            }
        }

        private void paintGrid(Graphics2D g) {
            int cols = cols();
            g.setFont(Theme.bold(12));
            FontMetrics fm = g.getFontMetrics();
            for (int b = 0; b < table.capacity(); b++) {
                int x = (b % cols) * (CELL + 6);
                int y = (b / cols) * (CELL + 6);
                int len = table.chainLength(b);
                g.setColor(fill(len));
                g.fillRoundRect(x, y, CELL, CELL, 10, 10);
                if (b == highlight) {
                    g.setColor(Theme.PRIMARY);
                    g.setStroke(new java.awt.BasicStroke(2.5f));
                    g.drawRoundRect(x + 1, y + 1, CELL - 2, CELL - 2, 10, 10);
                }
                String s = len == 0 ? "\u00b7" : String.valueOf(len);
                g.setColor(text(len));
                g.drawString(s, x + (CELL - fm.stringWidth(s)) / 2, y + (CELL - fm.getHeight()) / 2 + fm.getAscent());
            }
        }
    }

    // ==================================================================
    //  STRUCTURES
    // ==================================================================

    private JComponent buildStructures() {
        RoundedPanel card = RoundedPanel.card(new BorderLayout(0, 12), 20);
        card.add(Ui.vbox(Ui.title("Data structures used by the app"), Ui.muted("Live sizes from the running system.")),
                BorderLayout.NORTH);
        JTable t = Tables.table(structModel);
        Tables.widths(t, 260, 120, 260, 80, 260);
        card.add(Tables.scroll(t), BorderLayout.CENTER);
        RoundedPanel algos = new RoundedPanel(new BorderLayout(), Theme.NAVY, 14);
        algos.setBorder(new EmptyBorder(14, 18, 14, 18));
        algos.add(Ui.vbox(Ui.label("ALGORITHMS", Theme.bold(11), Theme.AMBER), Ui.gap(6),
                Ui.label("<html><table cellpadding='3'>"
                        + "<tr><td><b>Linear search</b></td><td>nearest free bay (list kept nearest-first)</td><td>O(n)</td></tr>"
                        + "<tr><td><b>Binary search</b></td><td>bay by ID on a list sorted by ID</td><td>O(log n)</td></tr>"
                        + "<tr><td><b>Merge sort</b></td><td>bays, sessions, bookings, activity log</td><td>O(n log n)</td></tr>"
                        + "<tr><td><b>Sorted insert</b></td><td>new bay placed in the nearest-first list</td><td>O(n)</td></tr>"
                        + "<tr><td><b>Interval overlap</b></td><td>start1 &lt; end2 and start2 &lt; end1 (double booking)</td><td>O(1) per pair</td></tr>"
                        + "<tr><td><b>Fee</b></td><td>ceil(minutes / 60) x hourly rate, minimum 1 hour</td><td>O(1)</td></tr>"
                        + "</table></html>", Theme.plain(13), Theme.ON_DARK)));
        card.add(algos, BorderLayout.SOUTH);
        return card;
    }

    private void refreshStructures() {
        structModel.setRowCount(0);
        structModel.addRow(new Object[]{"HashTable<String, ParkingSlot>", "HashMap", "bay ID \u2192 bay", app.lot().getSlots().size(), "find a bay: O(1)"});
        structModel.addRow(new Object[]{"DynamicArray<ParkingSlot>", "ArrayList", "all bays, nearest first", app.lot().getSlots().size(), "scan: O(n)"});
        structModel.addRow(new Object[]{"HashTable<String, Vehicle>", "HashMap", "plate \u2192 vehicle", app.lot().getVehicleCount(), "returning driver: O(1)"});
        structModel.addRow(new Object[]{"HashTable<String, Reservation>", "HashMap", "reservation ID \u2192 booking", app.lot().getReservationCount(), "find booking: O(1)"});
        structModel.addRow(new Object[]{"HashTable<String, Reservation>", "HashMap", "plate \u2192 open booking", app.lot().getOpenReservationCount(), "check-in lookup: O(1)"});
        structModel.addRow(new Object[]{"HashTable<String, ParkingSession>", "HashMap", "plate \u2192 active session", app.lot().getActiveSessionCount(), "check-out lookup: O(1)"});
        structModel.addRow(new Object[]{"LinkedQueue<WaitingRequest>", "Queue", "waiting list (FIFO)", app.lot().getWaitingCount(), "join / serve: O(1)"});
        structModel.addRow(new Object[]{"ArrayStack<BayChange>", "Stack", "undo bay changes (LIFO)", app.lot().getUndoDepth(), "push / pop: O(1)"});
        structModel.addRow(new Object[]{"DynamicArray<ParkingSession>", "ArrayList", "finished visits (receipts)", app.lot().getSessionHistory().size(), "append: O(1)"});
        structModel.addRow(new Object[]{"DynamicArray<LogEntry>", "ArrayList", "activity log", app.lot().getActivityLog().size(), "append: O(1)"});
    }

    // ==================================================================

    @Override
    public void onShow(Object arg) {
        if (target.getText().isEmpty()) {
            target.setText("A03");
        }
        if (probeKey.getText().isEmpty()) {
            probeKey.setText("A03");
        }
        refresh();
        if (tabs.getSelectedIndex() == 0) {
            runSearch();
        }
    }

    @Override
    public void refresh() {
        switch (tabs.getSelectedIndex()) {
            case 2:
                refreshHash();
                break;
            case 3:
                refreshStructures();
                break;
            default:
                break;
        }
    }
}
