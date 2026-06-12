package com.walkman;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * The painted Walkman device: champagne-silver body, top tuner scale, SONY /
 * WALKMAN wordmarks, a cassette window with two animated reels, an LCD strip
 * showing the current song + time + progress, and the transport keys.
 *
 * Visuals are drawn proportionally to the panel size so it scales cleanly.
 */
public class WalkmanBody extends JPanel {

    private final TapePlayer player;

    // transport keys (wired up by WalkmanFrame)
    public final DeckKey playKey   = new DeckKey(DeckKey.Glyph.PLAY,   "Start / Play (Space)");
    public final DeckKey stopKey   = new DeckKey(DeckKey.Glyph.STOP,   "Stop (S)");
    public final DeckKey rewKey    = new DeckKey(DeckKey.Glyph.REWIND, "Rewind (\u2190)");
    public final DeckKey ffKey     = new DeckKey(DeckKey.Glyph.FFWD,   "Fast-forward (\u2192)");
    public final DeckKey ejectKey  = new DeckKey(DeckKey.Glyph.EJECT,  "Eject");

    // animation state
    private double reelAngle = 0;       // degrees
    private double marquee   = 0;       // px scroll offset
    private long   lastNanos = System.nanoTime();

    private String tapeName = "NO TAPE";
    private boolean ejected  = false;

    public WalkmanBody(TapePlayer player) {
        this.player = player;
        setLayout(null);
        setOpaque(true);
        add(rewKey); add(playKey); add(stopKey); add(ffKey); add(ejectKey);
        setPreferredSize(new Dimension(384, 600));
    }

    public void setTapeName(String name) {
        this.tapeName = (name == null || name.isBlank()) ? "NO TAPE" : name.toUpperCase();
    }

    /** When ejected, the cassette is removed from the window (empty deck). */
    public void setEjected(boolean ejected) { this.ejected = ejected; }
    public boolean isEjected() { return ejected; }

    /** Advance animation. Called by the frame's timer ~30 fps. */
    public void tick() {
        long now = System.nanoTime();
        double dt = (now - lastNanos) / 1_000_000_000.0;
        lastNanos = now;
        dt = Math.min(dt, 0.1);

        int wind = player.getWinding();
        double degPerSec;
        if (wind == -1)      degPerSec = -900;          // rewind: fast & backward
        else if (wind == 1)  degPerSec =  900;          // fast-forward
        else if (player.isPlaying()) degPerSec = 150;   // normal play
        else                 degPerSec = 0;             // stopped / paused
        reelAngle = (reelAngle + degPerSec * dt) % 360;

        if (player.isPlaying() || wind != 0) marquee += 40 * dt;
    }

    // ----------------------------------------------------------- layout

    /**
     * The device occupies a centered portrait rectangle (taller than wide), so
     * when the surrounding panel gets wider the Walkman stays a tall rectangle
     * on a dark surface instead of stretching into a square.
     */
    private Rectangle deviceRect() {
        int w = getWidth(), h = getHeight();
        final double aspect = 0.63;                       // width / height
        int margin = (int) Math.round(Math.min(w, h) * 0.03);
        int availW = Math.max(1, w - margin * 2);
        int availH = Math.max(1, h - margin * 2);
        int bh = availH;
        int bw = (int) Math.round(bh * aspect);
        if (bw > availW) { bw = availW; bh = (int) Math.round(bw / aspect); }
        int bx = (w - bw) / 2;
        int by = (h - bh) / 2;
        return new Rectangle(bx, by, bw, bh);
    }

    @Override
    public void doLayout() {
        Rectangle keys = keyRowRect(deviceRect());
        int n = 5;
        int gap = Math.max(6, keys.width / 40);
        int kw = (keys.width - gap * (n - 1)) / n;
        int kh = keys.height;
        int x = keys.x;
        DeckKey[] order = { rewKey, playKey, stopKey, ffKey, ejectKey };
        for (DeckKey k : order) {
            k.setBounds(x, keys.y, kw, kh);
            x += kw + gap;
        }
    }

    private Rectangle keyRowRect(Rectangle d) {
        int margin = d.x + (int) (d.width * 0.09);
        int kh = (int) (d.height * 0.085);
        int y  = d.y + (int) (d.height * 0.875);
        return new Rectangle(margin, y, d.width - (int) (d.width * 0.18), kh);
    }

    // ----------------------------------------------------------- painting

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();

        // backdrop behind the device
        g.setColor(new Color(0x111316));
        g.fillRect(0, 0, w, h);

        // device body (centered portrait rectangle)
        Rectangle d = deviceRect();
        int bx = d.x, by = d.y, bw = d.width, bh = d.height;
        paintBody(g, bx, by, bw, bh);
        paintTuner(g, bx, by, bw, bh);
        paintCassetteWindow(g, bx, by, bw, bh);
        paintLcd(g, bx, by, bw, bh);
        paintBranding(g, bx, by, bw, bh);

        g.dispose();
    }

    private void paintBody(Graphics2D g, int bx, int by, int bw, int bh) {
        RoundRectangle2D body = new RoundRectangle2D.Float(bx, by, bw, bh, 36, 36);
        // outer shadow
        g.setColor(new Color(0, 0, 0, 120));
        g.fill(new RoundRectangle2D.Float(bx + 5, by + 8, bw, bh, 36, 36));
        // champagne silver gradient
        g.setPaint(new GradientPaint(bx, by, new Color(0xEDEAE1),
                                     bx, by + bh, new Color(0xBDB6A4)));
        g.fill(body);
        // left vertical highlight
        g.setPaint(new GradientPaint(bx, 0, new Color(255, 255, 255, 130),
                                     bx + bw * 0.4f, 0, new Color(255, 255, 255, 0)));
        g.fill(body);
        // bevel
        g.setStroke(new BasicStroke(1.4f));
        g.setColor(new Color(255, 255, 255, 150));
        g.draw(new RoundRectangle2D.Float(bx + 1, by + 1, bw - 2, bh - 2, 35, 35));
        g.setColor(new Color(0x8C8472));
        g.draw(new RoundRectangle2D.Float(bx, by, bw - 1, bh - 1, 36, 36));

        // side play button hint on the right edge (like the photo)
        int sbW = (int) (bw * 0.05), sbH = (int) (bh * 0.10);
        int sbx = bx + bw - 2, sby = by + (int) (bh * 0.42);
        g.setPaint(new GradientPaint(sbx, sby, new Color(0x2C2C30), sbx, sby + sbH, new Color(0x161618)));
        g.fill(new RoundRectangle2D.Float(sbx, sby, sbW, sbH, 8, 8));
    }

    private void paintTuner(Graphics2D g, int bx, int by, int bw, int bh) {
        int tx = bx + (int) (bw * 0.07);
        int ty = by + (int) (bh * 0.05);
        int tw = (int) (bw * 0.86);
        int th = (int) (bh * 0.075);
        // dark tuner plate
        g.setPaint(new GradientPaint(tx, ty, new Color(0x4A463F), tx, ty + th, new Color(0x2B2823)));
        RoundRectangle2D plate = new RoundRectangle2D.Float(tx, ty, tw, th, 10, 10);
        g.fill(plate);
        g.setColor(new Color(0, 0, 0, 120));
        g.setStroke(new BasicStroke(1f));
        g.draw(plate);

        // FM / AM rows with little scale ticks + amber numbers
        Font small = baseFont(Font.BOLD, Math.max(8, th * 0.30f));
        g.setFont(small);
        FontMetrics fm = g.getFontMetrics();
        int rowFM = ty + (int) (th * 0.40);
        int rowAM = ty + (int) (th * 0.78);

        g.setColor(new Color(0xCFC9BC));
        g.drawString("FM", tx + 8, rowFM + fm.getAscent() / 2 - 1);
        g.drawString("AM", tx + 8, rowAM + fm.getAscent() / 2 - 1);
        g.setColor(new Color(0xB7AE9C));
        g.drawString("MHz", tx + tw - fm.stringWidth("MHz") - 8, rowFM + fm.getAscent() / 2 - 1);
        g.drawString("kHz", tx + tw - fm.stringWidth("kHz") - 8, rowAM + fm.getAscent() / 2 - 1);

        // ticks
        int sx = tx + (int) (tw * 0.20), ex = tx + (int) (tw * 0.80);
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= 24; i++) {
            int x = sx + (ex - sx) * i / 24;
            boolean major = i % 4 == 0;
            g.setColor(new Color(0x9C9486));
            g.drawLine(x, rowFM - (major ? 5 : 3), x, rowFM);
            g.drawLine(x, rowAM, x, rowAM + (major ? 5 : 3));
        }
        String[] fmNums = {"88", "92", "96", "100", "104", "108"};
        g.setColor(new Color(0xE0A94A));
        for (int i = 0; i < fmNums.length; i++) {
            int x = sx + (ex - sx) * (i) / (fmNums.length - 1);
            g.drawString(fmNums[i], x - fm.stringWidth(fmNums[i]) / 2, rowFM - 7);
        }

        // SONY wordmark below the plate
        g.setFont(baseFont(Font.BOLD, th * 0.85f));
        g.setColor(new Color(0x1B1B1B));
        g.drawString("SONY", tx + 4, ty + th + (int) (th * 1.15f));

        // ANTI-ROLLING tag
        g.setFont(baseFont(Font.BOLD, th * 0.34f));
        g.setColor(new Color(0xB98B86));
        FontMetrics fm2 = g.getFontMetrics();
        g.drawString("ANTI-ROLLING", tx + tw - fm2.stringWidth("ANTI-ROLLING"),
                ty + th + (int) (th * 0.95f));
    }

    private void paintCassetteWindow(Graphics2D g, int bx, int by, int bw, int bh) {
        int wx = bx + (int) (bw * 0.10);
        int wy = by + (int) (bh * 0.235);
        int ww = (int) (bw * 0.80);
        int wh = (int) (bh * 0.235);

        // smoked window
        RoundRectangle2D win = new RoundRectangle2D.Float(wx, wy, ww, wh, 16, 16);
        g.setPaint(new GradientPaint(wx, wy, new Color(0x24272D), wx, wy + wh, new Color(0x14161A)));
        g.fill(win);
        g.setColor(new Color(0, 0, 0, 160));
        g.setStroke(new BasicStroke(2f));
        g.draw(win);

        if (ejected) {
            // empty deck: inner shadow + faint hint, no cassette
            g.setColor(new Color(0, 0, 0, 90));
            g.fill(new RoundRectangle2D.Float(wx + 6, wy + 6, ww - 12, wh - 12, 12, 12));
            g.setFont(baseFont(Font.BOLD, wh * 0.12f));
            g.setColor(new Color(0x5A6068));
            FontMetrics efm = g.getFontMetrics();
            String msg = "NO TAPE";
            g.drawString(msg, wx + (ww - efm.stringWidth(msg)) / 2, wy + wh / 2 + efm.getAscent() / 2);
            return;
        }

        // cassette shell inside the window
        int sx = wx + (int) (ww * 0.06), sy = wy + (int) (wh * 0.12);
        int sw = ww - (int) (ww * 0.12), sh = wh - (int) (wh * 0.24);
        RoundRectangle2D shell = new RoundRectangle2D.Float(sx, sy, sw, sh, 10, 10);
        g.setPaint(new GradientPaint(sx, sy, new Color(0x3A3F47), sx, sy + sh, new Color(0x282C32)));
        g.fill(shell);
        g.setColor(new Color(255, 255, 255, 22));
        g.setStroke(new BasicStroke(1f));
        g.draw(shell);

        // label strip with the tape name
        int lx = sx + (int) (sw * 0.08), ly = sy + (int) (sh * 0.10);
        int lw = sw - (int) (sw * 0.16), lh = (int) (sh * 0.30);
        RoundRectangle2D label = new RoundRectangle2D.Float(lx, ly, lw, lh, 6, 6);
        g.setPaint(new GradientPaint(lx, ly, new Color(0xF3EFE6), lx, ly + lh, new Color(0xDED8C8)));
        g.fill(label);
        g.setColor(new Color(0x8A8270));
        g.draw(label);
        g.setColor(new Color(0xB8543F));
        g.fillRect(lx, ly, lw, Math.max(2, lh / 6));
        g.setFont(baseFont(Font.BOLD, lh * 0.5f));
        g.setColor(new Color(0x33312B));
        FontMetrics lfm = g.getFontMetrics();
        String nm = clip(tapeName, lfm, lw - 14);
        g.drawString(nm, lx + 7, ly + lh / 2 + lfm.getAscent() / 2);

        // two reels
        int reelR = (int) (sh * 0.26);
        int cy = sy + (int) (sh * 0.66);
        int lcx = sx + (int) (sw * 0.27);
        int rcx = sx + (int) (sw * 0.73);

        double p = progressFraction();
        // supply (left) empties, take-up (right) fills
        int leftPack  = (int) (reelR * lerp(1.0, 0.55, p));
        int rightPack = (int) (reelR * lerp(0.55, 1.0, p));
        paintReel(g, lcx, cy, reelR, leftPack, reelAngle);
        paintReel(g, rcx, cy, reelR, rightPack, reelAngle);

        // the tape spanning between the reels
        g.setColor(new Color(0x120E0C));
        g.setStroke(new BasicStroke(Math.max(2f, reelR * 0.10f)));
        g.draw(new Line2D.Float(lcx + leftPack, cy + reelR * 0.15f,
                                rcx - rightPack, cy + reelR * 0.15f));
    }

    private void paintReel(Graphics2D g, int cx, int cy, int rimR, int packR, double angleDeg) {
        // tape pack (wound magnetic tape)
        g.setColor(new Color(0x241B16));
        g.fill(new Ellipse2D.Float(cx - packR, cy - packR, packR * 2, packR * 2));
        g.setColor(new Color(0x3A2C24));
        g.setStroke(new BasicStroke(1f));
        for (int r = packR; r > rimR * 0.42; r -= Math.max(2, packR / 8)) {
            g.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        }

        // hub
        int hubR = (int) (rimR * 0.42);
        g.setPaint(new GradientPaint(cx - hubR, cy - hubR, new Color(0xCBD0D6),
                                     cx + hubR, cy + hubR, new Color(0x8C9298)));
        g.fill(new Ellipse2D.Float(cx - hubR, cy - hubR, hubR * 2, hubR * 2));
        g.setColor(new Color(0x5A5F66));
        g.draw(new Ellipse2D.Float(cx - hubR, cy - hubR, hubR * 2, hubR * 2));

        // spokes / teeth rotating with the reel
        Graphics2D gr = (Graphics2D) g.create();
        gr.translate(cx, cy);
        gr.rotate(Math.toRadians(angleDeg));
        gr.setColor(new Color(0x4C5158));
        int teeth = 6;
        for (int i = 0; i < teeth; i++) {
            gr.rotate(Math.toRadians(360.0 / teeth));
            gr.fill(new RoundRectangle2D.Float(-hubR * 0.16f, -hubR * 0.95f,
                    hubR * 0.32f, hubR * 0.70f, 3, 3));
        }
        // center hole
        gr.setColor(new Color(0x202327));
        int ch = (int) (hubR * 0.34);
        gr.fill(new Ellipse2D.Float(-ch, -ch, ch * 2, ch * 2));
        gr.dispose();
    }

    private void paintLcd(Graphics2D g, int bx, int by, int bw, int bh) {
        int lx = bx + (int) (bw * 0.10);
        int ly = by + (int) (bh * 0.515);
        int lw = (int) (bw * 0.80);
        int lh = (int) (bh * 0.105);

        RoundRectangle2D scr = new RoundRectangle2D.Float(lx, ly, lw, lh, 10, 10);
        g.setPaint(new GradientPaint(lx, ly, new Color(0x0C2A1C), lx, ly + lh, new Color(0x071B12)));
        g.fill(scr);
        g.setColor(new Color(0x021009));
        g.setStroke(new BasicStroke(2f));
        g.draw(scr);

        Shape clip = g.getClip();
        g.setClip(new RoundRectangle2D.Float(lx + 4, ly + 3, lw - 8, lh - 6, 8, 8));

        boolean active = player.isPlaying() || player.getWinding() != 0;
        Color lcdInk = active ? new Color(0x76F2A8) : new Color(0x3E8C64);

        // status + time row
        g.setFont(baseFont(Font.BOLD, lh * 0.30f));
        FontMetrics tf = g.getFontMetrics();
        g.setColor(lcdInk);
        String status = statusText();
        g.drawString(status, lx + 10, ly + tf.getAscent() + 4);
        String time = timeText();
        g.drawString(time, lx + lw - tf.stringWidth(time) - 10, ly + tf.getAscent() + 4);

        // song title row (marquee if long)
        g.setFont(baseFont(Font.BOLD, lh * 0.40f));
        FontMetrics nf = g.getFontMetrics();
        String song = player.getCurrentDisplayName();
        if (ejected) song = "-- no tape --";
        if (song == null || song.isBlank()) song = "-- insert a tape --";
        int textY = ly + lh - 8;
        int avail = lw - 20;
        int textW = nf.stringWidth(song);
        if (textW <= avail) {
            marquee = 0;
            g.drawString(song, lx + 10, textY);
        } else {
            String pad = song + "     \u2022     ";
            int pw = nf.stringWidth(pad);
            int off = (int) (marquee % pw);
            g.drawString(pad, lx + 10 - off, textY);
            g.drawString(pad, lx + 10 - off + pw, textY);
        }
        g.setClip(clip);

        // progress bar just under the LCD
        int px = lx, py = ly + lh + (int) (bh * 0.012), pw = lw, ph = Math.max(4, (int) (bh * 0.012));
        g.setColor(new Color(0x6B6557));
        g.fill(new RoundRectangle2D.Float(px, py, pw, ph, ph, ph));
        double frac = progressFraction();
        g.setColor(new Color(0x2E8B57));
        g.fill(new RoundRectangle2D.Float(px, py, (int) (pw * frac), ph, ph, ph));

        // little PLAY LED
        int lr = Math.max(5, (int) (bh * 0.012));
        g.setColor(player.isPlaying() ? new Color(0x46E07A) : new Color(0x355C45));
        g.fill(new Ellipse2D.Float(lx, ly - lr * 2 - 2, lr, lr));
        g.setFont(baseFont(Font.BOLD, lr * 1.7f));
        g.setColor(new Color(0x6B6457));
        g.drawString("PLAY", lx + lr + 5, ly - lr * 0.3f);
    }

    private void paintBranding(Graphics2D g, int bx, int by, int bw, int bh) {
        int cx = bx + (int) (bw * 0.10);

        // FM/AM in green
        g.setFont(baseFont(Font.BOLD, bh * 0.040f));
        g.setColor(new Color(0x2E8B57));
        g.drawString("FM/AM", cx, by + (int) (bh * 0.715));

        // AUTO SHUT OFF / AVLS / model
        g.setFont(baseFont(Font.PLAIN, bh * 0.022f));
        g.setColor(new Color(0x7A7363));
        g.drawString("AUTO SHUT OFF", cx, by + (int) (bh * 0.745));
        g.drawString("AVLS   WM-FX141", cx, by + (int) (bh * 0.770));
        g.setStroke(new BasicStroke(1f));
        FontMetrics afm = g.getFontMetrics();
        int avw = afm.stringWidth("AVLS");
        g.drawRoundRect(cx - 2, by + (int) (bh * 0.755), avw + 4, (int) (bh * 0.020), 8, 8);

        // WALKMAN wordmark (embossed)
        drawWalkman(g, cx, by + (int) (bh * 0.825), bw - (int) (bw * 0.20), (int) (bh * 0.045));
    }

    private void drawWalkman(Graphics2D g, int x, int y, int maxW, int targetH) {
        String word = "WALKMAN";
        Font f = new Font("SansSerif", Font.BOLD, targetH);
        // expand letter spacing by drawing per-char
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        int base = fm.stringWidth(word);
        double track = Math.max(2, (maxW - base) / (double) (word.length()));
        double px = x;
        for (char c : word.toCharArray()) {
            String s = String.valueOf(c);
            // emboss: light below, dark glyph
            g.setColor(new Color(255, 255, 255, 150));
            g.drawString(s, (float) px + 1, y + 1);
            g.setColor(new Color(0xAFA792));
            g.drawString(s, (float) px, y);
            px += fm.stringWidth(s) + track;
        }
    }

    // ----------------------------------------------------------- helpers

    private double progressFraction() {
        double d = player.getDurationSeconds();
        if (d <= 0) return player.isPlaying() ? 0.0 : 0.0;
        return Math.max(0, Math.min(1, player.getElapsedSeconds() / d));
    }

    private String statusText() {
        if (player.getWinding() == -1) return "\u25C0\u25C0 REW";
        if (player.getWinding() == 1)  return "\u25B6\u25B6 FF";
        if (player.isPlaying())        return "\u25B6 PLAY";
        if (player.isPaused())         return "\u2016 PAUSE";
        return "\u25A0 STOP";
    }

    private String timeText() {
        int idx = player.getIndex() + 1, cnt = Math.max(player.getCount(), 0);
        String pos = fmt(player.getElapsedSeconds());
        return (cnt > 0 ? ("A" + idx + "/" + cnt + "  ") : "") + pos;
    }

    private static String fmt(double sec) {
        if (sec < 0 || Double.isNaN(sec)) sec = 0;
        int s = (int) Math.round(sec);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    private static String clip(String s, FontMetrics fm, int max) {
        if (fm.stringWidth(s) <= max) return s;
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (fm.stringWidth(sb.toString() + c + "\u2026") > max) break;
            sb.append(c);
        }
        return sb + "\u2026";
    }

    private static Font baseFont(int style, float size) {
        return new Font("SansSerif", style, Math.max(7, Math.round(size)));
    }
}
