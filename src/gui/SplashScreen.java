package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.Timer;

/**
 * Startup splash screen with the IoBM logo, animated progress bar,
 * and smooth fade-in / fade-out transition into CampusGUI.
 */
class SplashScreen extends JWindow {
    private float progress = 0f;
    private float opacity = 0f;
    private int phase = 0; // 0 = fade in, 1 = hold/load, 2 = fade out
    private long holdTicks = 0;

    SplashScreen(Runnable onFinished) {
        setSize(460, 290);
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);

        try {
            setBackground(new Color(0, 0, 0, 0));
        } catch (Exception ignored) { }

        JPanel content = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                int w = getWidth(), h = getHeight();

                // Soft outer drop shadow
                g.setColor(new Color(0, 0, 0, 55));
                g.fill(new RoundRectangle2D.Float(4, 6, w - 8, h - 8, 24, 24));

                // Deep IoBM Navy gradient card
                g.setPaint(new GradientPaint(0, 0, Theme.NAVY, w, h, Theme.NAVY_LIGHT));
                g.fill(new RoundRectangle2D.Float(0, 0, w - 4, h - 6, 22, 22));

                // Subtle gold border
                g.setColor(Theme.GOLD);
                g.setStroke(new java.awt.BasicStroke(2f));
                g.draw(new RoundRectangle2D.Float(1, 1, w - 6, h - 8, 22, 22));

                // IoBM Logo badge centered near top
                int logoSize = 84;
                Theme.paintIoBMBadge(g, (w - 4 - logoSize) / 2, 28, logoSize);

                // Title
                g.setFont(Theme.font(Font.BOLD, 24f));
                g.setColor(Color.WHITE);
                String title = "Campus Navigator";
                FontMetrics fm = g.getFontMetrics();
                g.drawString(title, (w - 4 - fm.stringWidth(title)) / 2, 142);

                // Subtitle
                g.setFont(Theme.font(Font.PLAIN, 13f));
                g.setColor(new Color(0xE9D88F));
                String sub = "Institute of Business Management (IoBM), Karachi";
                fm = g.getFontMetrics();
                g.drawString(sub, (w - 4 - fm.stringWidth(sub)) / 2, 166);

                // Status text
                g.setFont(Theme.font(Font.PLAIN, 11.5f));
                g.setColor(new Color(0xB8C7E0));
                String status = progress < 0.45f ? "Loading campus map & 3D engine..."
                        : progress < 0.85f ? "Initializing graph & search index..."
                        : "Ready!";
                fm = g.getFontMetrics();
                g.drawString(status, (w - 4 - fm.stringWidth(status)) / 2, 210);

                // Progress bar track
                int barW = 280, barH = 7;
                int bx = (w - 4 - barW) / 2, by = 226;
                g.setColor(new Color(255, 255, 255, 35));
                g.fill(new RoundRectangle2D.Float(bx, by, barW, barH, barH, barH));

                // Gold progress fill
                int fillW = Math.max(barH, (int) (barW * Math.min(1f, progress)));
                g.setPaint(new GradientPaint(bx, by, Theme.GOLD_BRIGHT, bx + fillW, by, Theme.GOLD));
                g.fill(new RoundRectangle2D.Float(bx, by, fillW, barH, barH, barH));

                g.dispose();
            }
        };
        content.setOpaque(false);
        content.setPreferredSize(new Dimension(460, 290));
        setContentPane(content);

        trySetOpacity(0f);
        setVisible(true);

        Timer timer = new Timer(20, null);
        timer.addActionListener(e -> {
            if (phase == 0) {
                opacity = Math.min(1f, opacity + 0.08f);
                progress = Math.min(0.45f, progress + 0.035f);
                trySetOpacity(opacity);
                if (opacity >= 1f) phase = 1;
            } else if (phase == 1) {
                progress = Math.min(1f, progress + 0.03f);
                holdTicks++;
                if (progress >= 1f && holdTicks >= 24) phase = 2;
            } else {
                opacity = Math.max(0f, opacity - 0.10f);
                trySetOpacity(opacity);
                if (opacity <= 0f) {
                    timer.stop();
                    dispose();
                    if (onFinished != null) onFinished.run();
                }
            }
            content.repaint();
        });
        timer.start();
    }

    private void trySetOpacity(float alpha) {
        try {
            setOpacity(Math.max(0f, Math.min(1f, alpha)));
        } catch (Exception ignored) {
            // Some window managers don't support per-window opacity; degrade gracefully.
        }
    }
}
