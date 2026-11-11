package parking.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/** Small line icons drawn with Java2D on a 24 x 24 grid, so no image files are needed. */
public final class Icons {

    private Icons() {
    }

    public static Icon get(String name, int size, Color color) {
        return new VectorIcon(name, size, color);
    }

    private static final class VectorIcon implements Icon {
        private final String name;
        private final int size;
        private final Color color;

        VectorIcon(String name, int size, Color color) {
            this.name = name;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            g.scale(size / 24.0, size / 24.0);
            g.setColor(color);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g, name);
            g.dispose();
        }
    }

    private static void draw(Graphics2D g, String name) {
        Path2D p = new Path2D.Double();
        switch (name) {
            case "dashboard":
                g.draw(rr(3, 3, 8, 8, 2.5));
                g.draw(rr(13, 3, 8, 8, 2.5));
                g.draw(rr(3, 13, 8, 8, 2.5));
                g.draw(rr(13, 13, 8, 8, 2.5));
                break;
            case "calendar":
                g.draw(rr(3, 5, 18, 16, 3));
                g.draw(new Line2D.Double(3, 10, 21, 10));
                g.draw(new Line2D.Double(8, 3, 8, 7));
                g.draw(new Line2D.Double(16, 3, 16, 7));
                g.fill(new Ellipse2D.Double(7, 13, 3, 3));
                break;
            case "checkin":
                p.moveTo(14, 4);
                p.lineTo(19, 4);
                p.lineTo(19, 20);
                p.lineTo(14, 20);
                p.moveTo(3, 12);
                p.lineTo(14, 12);
                p.moveTo(10, 8);
                p.lineTo(14, 12);
                p.lineTo(10, 16);
                g.draw(p);
                break;
            case "checkout":
            case "logout":
                p.moveTo(10, 4);
                p.lineTo(5, 4);
                p.lineTo(5, 20);
                p.lineTo(10, 20);
                p.moveTo(10, 12);
                p.lineTo(21, 12);
                p.moveTo(17, 8);
                p.lineTo(21, 12);
                p.lineTo(17, 16);
                g.draw(p);
                break;
            case "list":
                g.draw(new Line2D.Double(9, 6, 20, 6));
                g.draw(new Line2D.Double(9, 12, 20, 12));
                g.draw(new Line2D.Double(9, 18, 20, 18));
                g.fill(new Ellipse2D.Double(3, 4.5, 3, 3));
                g.fill(new Ellipse2D.Double(3, 10.5, 3, 3));
                g.fill(new Ellipse2D.Double(3, 16.5, 3, 3));
                break;
            case "queue":
                g.draw(rr(2, 8, 5, 8, 1.5));
                g.draw(rr(9.5, 8, 5, 8, 1.5));
                g.draw(rr(17, 8, 5, 8, 1.5));
                g.draw(new Line2D.Double(2, 20, 22, 20));
                break;
            case "parking":
                g.draw(rr(3, 3, 18, 18, 4));
                p.moveTo(9.5, 17);
                p.lineTo(9.5, 7);
                p.lineTo(13, 7);
                p.quadTo(16.5, 7, 16.5, 10.5);
                p.quadTo(16.5, 14, 13, 14);
                p.lineTo(9.5, 14);
                g.draw(p);
                break;
            case "clock":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                p.moveTo(12, 7);
                p.lineTo(12, 12);
                p.lineTo(15.5, 14);
                g.draw(p);
                break;
            case "chart":
                g.draw(new Line2D.Double(4, 20, 20, 20));
                g.draw(new Line2D.Double(7, 16, 7, 12));
                g.draw(new Line2D.Double(12, 16, 12, 6));
                g.draw(new Line2D.Double(17, 16, 17, 9));
                break;
            case "lab":
                p.moveTo(9, 3);
                p.lineTo(9, 9);
                p.lineTo(4, 18.5);
                p.quadTo(3.5, 21, 6, 21);
                p.lineTo(18, 21);
                p.quadTo(20.5, 21, 20, 18.5);
                p.lineTo(15, 9);
                p.lineTo(15, 3);
                p.moveTo(7.5, 3);
                p.lineTo(16.5, 3);
                p.moveTo(6.5, 15);
                p.lineTo(17.5, 15);
                g.draw(p);
                break;
            case "check":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                p.moveTo(8, 12.5);
                p.lineTo(11, 15.5);
                p.lineTo(16.5, 9.5);
                g.draw(p);
                break;
            case "tick":
                p.moveTo(5, 12.5);
                p.lineTo(10, 17.5);
                p.lineTo(19.5, 7);
                g.draw(p);
                break;
            case "car":
                g.draw(rr(2.5, 10, 19, 7, 2.5));
                p.moveTo(5, 10);
                p.lineTo(7.5, 5.5);
                p.lineTo(16.5, 5.5);
                p.lineTo(19, 10);
                g.draw(p);
                g.fill(new Ellipse2D.Double(5, 15, 4.5, 4.5));
                g.fill(new Ellipse2D.Double(14.5, 15, 4.5, 4.5));
                break;
            case "bike":
                g.draw(new Ellipse2D.Double(1.5, 12, 7, 7));
                g.draw(new Ellipse2D.Double(15.5, 12, 7, 7));
                p.moveTo(5, 15.5);
                p.lineTo(9.5, 9);
                p.lineTo(15, 9);
                p.lineTo(19, 15.5);
                p.moveTo(9.5, 9);
                p.lineTo(12, 15.5);
                p.moveTo(15, 9);
                p.lineTo(14, 5.5);
                p.lineTo(17, 5.5);
                g.draw(p);
                break;
            case "money":
                g.draw(rr(2, 6, 20, 12, 2.5));
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                break;
            case "user":
                g.draw(new Ellipse2D.Double(8, 3, 8, 8));
                p.moveTo(4, 21);
                p.quadTo(4, 14, 12, 14);
                p.quadTo(20, 14, 20, 21);
                g.draw(p);
                break;
            case "plus":
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case "undo":
                p.moveTo(9, 5);
                p.lineTo(4, 10);
                p.lineTo(9, 15);
                p.moveTo(4, 10);
                p.lineTo(14, 10);
                p.quadTo(20, 10, 20, 15);
                p.quadTo(20, 20, 14, 20);
                p.lineTo(9, 20);
                g.draw(p);
                break;
            case "search":
                g.draw(new Ellipse2D.Double(3.5, 3.5, 12.5, 12.5));
                g.draw(new Line2D.Double(14.5, 14.5, 20.5, 20.5));
                break;
            case "warning":
                p.moveTo(12, 3.5);
                p.lineTo(21.5, 20);
                p.lineTo(2.5, 20);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.8, 16, 2.4, 2.4));
                break;
            case "x":
                g.draw(new Line2D.Double(6, 6, 18, 18));
                g.draw(new Line2D.Double(18, 6, 6, 18));
                break;
            case "receipt":
                p.moveTo(5, 3);
                p.lineTo(19, 3);
                p.lineTo(19, 21);
                p.lineTo(16.5, 19.5);
                p.lineTo(14, 21);
                p.lineTo(12, 19.5);
                p.lineTo(10, 21);
                p.lineTo(7.5, 19.5);
                p.lineTo(5, 21);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(9, 8, 15, 8));
                g.draw(new Line2D.Double(9, 12, 15, 12));
                break;
            case "lock":
                g.draw(rr(4, 10, 16, 11, 2.5));
                p.moveTo(8, 10);
                p.lineTo(8, 7);
                p.quadTo(8, 3, 12, 3);
                p.quadTo(16, 3, 16, 7);
                p.lineTo(16, 10);
                g.draw(p);
                break;
            case "forward":
                p.moveTo(4, 12);
                p.lineTo(20, 12);
                p.moveTo(14, 6);
                p.lineTo(20, 12);
                p.lineTo(14, 18);
                g.draw(p);
                break;
            default:
                g.draw(new Ellipse2D.Double(4, 4, 16, 16));
        }
    }

    private static RoundRectangle2D rr(double x, double y, double w, double h, double r) {
        return new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2);
    }
}
