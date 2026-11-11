package parking.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;

import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import parking.model.ParkingSession;
import parking.service.Fmt;
import parking.service.ReceiptFormatter;
import parking.ui.components.IconBadge;
import parking.ui.components.RoundedPanel;
import parking.ui.components.Toast;
import parking.ui.components.UIButton;
import parking.ui.components.Ui;

/** Shows the receipt after payment, with Save and Print. */
public final class ReceiptDialog {

    private ReceiptDialog() {
    }

    public static void show(AppContext app, ParkingSession s, boolean justPaid) {
        JDialog d = new JDialog(app.frame(), "Receipt " + s.getId(), true);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(22, 26, 20, 26));

        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        head.add(new IconBadge(justPaid ? "tick" : "receipt", justPaid ? Theme.GREEN_SOFT : Theme.PRIMARY_SOFT,
                justPaid ? Theme.GREEN : Theme.PRIMARY, 48), BorderLayout.WEST);
        head.add(Ui.vbox(Ui.label(justPaid ? "Payment received" : "Receipt " + s.getId(), Theme.bold(20), Theme.TEXT),
                Ui.muted(Fmt.money(s.getFee()) + " by " + s.getPaymentMethod().getLabel() + "  \u00b7  bay "
                        + s.getSlot().getId() + " is free again")), BorderLayout.CENTER);
        root.add(head, BorderLayout.NORTH);

        String text = ReceiptFormatter.format(s);
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setFont(Theme.mono(13));
        area.setForeground(Theme.TEXT);
        area.setBackground(Color.WHITE);
        area.setBorder(new EmptyBorder(4, 4, 4, 4));
        RoundedPanel paper = new RoundedPanel(new BorderLayout(), Color.WHITE, 14);
        paper.setShadow(true);
        paper.setBorderColor(Theme.BORDER_SOFT);
        paper.setBorder(new EmptyBorder(18, 22, 18, 22));
        paper.add(area);
        root.add(paper, BorderLayout.CENTER);

        UIButton save = UIButton.of("Save as .txt", UIButton.Variant.SECONDARY, "receipt", e -> save(app, d, s, text));
        UIButton print = UIButton.of("Print", UIButton.Variant.SECONDARY, null, e -> {
            try {
                area.print();
            } catch (Exception ex) {
                app.toast("Printing is not available: " + ex.getMessage(), Toast.Kind.ERROR);
            }
        });
        root.add(Ui.rowRight(8, save, print, UIButton.of("Done", UIButton.Variant.PRIMARY, "tick", e -> d.dispose())),
                BorderLayout.SOUTH);
        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(app.frame());
        d.setVisible(true);
    }

    private static void save(AppContext app, JDialog owner, ParkingSession s, String text) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("receipt-" + s.getId() + ".txt"));
        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
            out.println(text);
            app.toast("Receipt saved to " + chooser.getSelectedFile().getName(), Toast.Kind.SUCCESS);
        } catch (Exception ex) {
            app.toast("Could not save: " + ex.getMessage(), Toast.Kind.ERROR);
        }
    }
}
