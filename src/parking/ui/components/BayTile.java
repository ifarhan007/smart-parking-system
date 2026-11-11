package parking.ui.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

import javax.swing.Icon;
import javax.swing.JComponent;

import parking.model.ParkingSlot;
import parking.model.SlotStatus;
import parking.model.VehicleType;
import parking.ui.Icons;
import parking.ui.Theme;

/** One bay on the live lot map, coloured by status. Click to see details. */
public class BayTile extends JComponent {

    private final ParkingSlot slot;
    private boolean hover;

    public BayTile(ParkingSlot slot, Consumer<ParkingSlot> onClick) {
        this.slot = slot;
        setPreferredSize(new Dimension(118, 104));
        setMinimumSize(new Dimension(96, 96));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(slot + " - " + slot.getStatus().getLabel());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.accept(slot);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        SlotStatus st = slot.getStatus();
        Color main = Theme.statusColor(st);
        int w = getWidth() - 4;
        int h = getHeight() - 4;
        int lift = hover ? 0 : 1;

        g.setColor(new Color(17, 21, 28, hover ? 30 : 14));
        g.fillRoundRect(2, 4 + lift, w, h - 1, 18, 18);
        g.setColor(Theme.statusSoft(st));
        g.fillRoundRect(2, lift, w, h, 18, 18);
        g.setColor(hover ? main : new Color(main.getRed(), main.getGreen(), main.getBlue(), 110));
        g.setStroke(new BasicStroke(hover ? 2f : 1.4f));
        g.drawRoundRect(2, lift, w, h, 18, 18);

        // bay ID and type
        g.setFont(Theme.bold(15));
        g.setColor(Theme.TEXT);
        g.drawString(slot.getId(), 14, 26 + lift);
        Icon typeIcon = Icons.get(slot.getType() == VehicleType.CAR ? "car" : "bike", 18, Theme.statusText(st));
        typeIcon.paintIcon(this, g, w - 24, 11 + lift);

        // status pill
        String label = st.getLabel().toUpperCase();
        g.setFont(Theme.bold(10));
        FontMetrics fm = g.getFontMetrics();
        int pw = fm.stringWidth(label) + 14;
        g.setColor(main);
        g.fillRoundRect(14, 38 + lift, pw, 18, 18, 18);
        g.setColor(st == SlotStatus.RESERVED ? Theme.NAVY : Color.WHITE);
        g.drawString(label, 21, 51 + lift);

        // plate or "Available"
        String plate = slot.getDisplayPlate();
        g.setFont(plate.isEmpty() ? Theme.plain(12) : Theme.bold(13));
        g.setColor(plate.isEmpty() ? Theme.MUTED : Theme.TEXT);
        String text = plate.isEmpty() ? (st == SlotStatus.OUT_OF_SERVICE ? "Maintenance" : "Available") : plate;
        fm = g.getFontMetrics();
        while (fm.stringWidth(text) > w - 24 && text.length() > 3) {
            text = text.substring(0, text.length() - 1);
        }
        g.drawString(text, 14, 80 + lift);
        g.setFont(Theme.plain(11));
        g.setColor(Theme.FAINT);
        g.drawString(slot.getDistance() + " m", 14, 96 + lift);
        g.dispose();
    }
}
