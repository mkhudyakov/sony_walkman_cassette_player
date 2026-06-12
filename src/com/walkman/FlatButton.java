package com.walkman;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * A flat, dark, self-painting button. We draw the background and the label
 * ourselves so the native look-and-feel (notably macOS Aqua) can't override
 * our colors and leave the text washed-out / unreadable.
 */
public class FlatButton extends JButton {

    public FlatButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setOpaque(false);
        setForeground(new Color(0xEDEFF2));
        setFont(new Font("SansSerif", Font.PLAIN, 13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(7, 15, 7, 15));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        ButtonModel m = getModel();
        boolean pressed = m.isArmed() && m.isPressed();
        boolean hover   = m.isRollover();
        boolean enabled = isEnabled();

        Color top, bot;
        if (!enabled)      { top = new Color(0x262A30); bot = new Color(0x202327); }
        else if (pressed)  { top = new Color(0x22262C); bot = new Color(0x17191D); }
        else if (hover)    { top = new Color(0x3B424C); bot = new Color(0x262B31); }
        else               { top = new Color(0x333941); bot = new Color(0x23272D); }

        RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 10, 10);
        g.setPaint(new GradientPaint(0, 0, top, 0, h, bot));
        g.fill(r);
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(255, 255, 255, pressed ? 22 : 50));
        g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 9, 9));
        g.setColor(new Color(0, 0, 0, 130));
        g.draw(r);

        FontMetrics fm = g.getFontMetrics(getFont());
        String t = getText();
        int tx = (w - fm.stringWidth(t)) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + (pressed ? 1 : 0);
        g.setFont(getFont());
        g.setColor(enabled ? getForeground() : new Color(0x6B7078));
        g.drawString(t, tx, ty);

        g.dispose();
    }
}
