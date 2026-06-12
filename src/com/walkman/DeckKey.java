package com.walkman;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** A cassette-deck transport key: dark bevelled cap with a painted glyph. */
public class DeckKey extends JButton {

    public enum Glyph { PLAY, PAUSE, STOP, REWIND, FFWD, EJECT }

    private Glyph glyph;

    public DeckKey(Glyph glyph, String tooltip) {
        this.glyph = glyph;
        setToolTipText(tooltip);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public void setGlyph(Glyph g) { this.glyph = g; repaint(); }
    public Glyph getGlyph() { return glyph; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        boolean pressed = getModel().isArmed() && getModel().isPressed();
        boolean hover   = getModel().isRollover();

        // bevelled metallic cap
        RoundRectangle2D cap = new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 9, 9);
        Color top = pressed ? new Color(0x2B2B30) : new Color(0x53565E);
        Color bot = pressed ? new Color(0x17171B) : new Color(0x2A2C31);
        g.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
        g.fill(cap);

        // top highlight + bottom shadow for the bevel
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(new Color(255, 255, 255, pressed ? 30 : 70));
        g.draw(new RoundRectangle2D.Float(3, 3, w - 6, h - 6, 8, 8));
        g.setColor(new Color(0, 0, 0, 120));
        g.draw(new Line2D.Float(6, h - 4, w - 6, h - 4));

        if (hover && !pressed) {
            g.setColor(new Color(120, 200, 255, 35));
            g.fill(cap);
        }

        // glyph
        Color ink = new Color(0xE8, 0xEA, 0xEE);
        g.setColor(ink);
        int cx = w / 2, cy = h / 2;
        int s = Math.min(w, h);
        double u = s * 0.16;
        double yoff = pressed ? 1 : 0;

        switch (glyph) {
            case PLAY: {
                Path2D p = new Path2D.Double();
                p.moveTo(cx - u * 0.8, cy - u + yoff);
                p.lineTo(cx - u * 0.8, cy + u + yoff);
                p.lineTo(cx + u * 1.1, cy + yoff);
                p.closePath();
                g.fill(p);
                break;
            }
            case PAUSE: {
                double bw = u * 0.6, gap = u * 0.5, bh = u * 1.9;
                g.fill(new RoundRectangle2D.Double(cx - gap - bw, cy - bh / 2 + yoff, bw, bh, 2, 2));
                g.fill(new RoundRectangle2D.Double(cx + gap, cy - bh / 2 + yoff, bw, bh, 2, 2));
                break;
            }
            case STOP: {
                double sq = u * 1.7;
                g.fill(new RoundRectangle2D.Double(cx - sq / 2, cy - sq / 2 + yoff, sq, sq, 3, 3));
                break;
            }
            case REWIND: {
                tri(g, cx + u * 1.4, cy + yoff, -u, u * 1.4);
                tri(g, cx,           cy + yoff, -u, u * 1.4);
                break;
            }
            case FFWD: {
                tri(g, cx - u * 1.4, cy + yoff, u, u * 1.4);
                tri(g, cx,          cy + yoff, u, u * 1.4);
                break;
            }
            case EJECT: {
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - u * 1.1 + yoff);
                p.lineTo(cx - u, cy + u * 0.1 + yoff);
                p.lineTo(cx + u, cy + u * 0.1 + yoff);
                p.closePath();
                g.fill(p);
                g.fill(new Rectangle2D.Double(cx - u, cy + u * 0.6 + yoff, u * 2, u * 0.5));
                break;
            }
        }
        g.dispose();
    }

    /** A triangle pointing right (dir>0) or left (dir<0) with the given apex. */
    private void tri(Graphics2D g, double apexX, double cy, double dir, double half) {
        Path2D p = new Path2D.Double();
        p.moveTo(apexX, cy);
        p.lineTo(apexX - dir, cy - half);
        p.lineTo(apexX - dir, cy + half);
        p.closePath();
        g.fill(p);
    }
}
