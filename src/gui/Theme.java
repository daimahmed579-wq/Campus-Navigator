package gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * GUI-only design system: light/dark theme tokens, IoBM logo/icon loader,
 * typography, and custom Swing components. Touches no backend logic.
 */
final class Theme {
    private Theme() { }

    // ---- core brand colours ----
    static final Color NAVY = new Color(0x0B2447);
    static final Color NAVY_MID = new Color(0x143665);
    static final Color NAVY_LIGHT = new Color(0x1F4A8A);
    static final Color GOLD = new Color(0xC9A227);
    static final Color GOLD_DARK = new Color(0xA8851A);
    static final Color GOLD_BRIGHT = new Color(0xF2CB4E);
    static final Color DANGER = new Color(0xC0392B);
    static final Color SUCCESS = new Color(0x1E9E6A);
    static final Color VISITED = new Color(0x2F6FDE);

    // ---- dynamic theme state ----
    private static boolean dark = false;

    static boolean isDark() { return dark; }
    static void setDark(boolean d) { dark = d; install(); }
    static void toggleDark() { setDark(!dark); }

    static Color bg() { return dark ? new Color(0x0B1324) : new Color(0xF2F5FA); }
    static Color card() { return dark ? new Color(0x131F38) : Color.WHITE; }
    static Color border() { return dark ? new Color(0x253759) : new Color(0xD9E0EC); }
    static Color text() { return dark ? new Color(0xE8EEF8) : new Color(0x1B2A41); }
    static Color muted() { return dark ? new Color(0x8FA3C4) : new Color(0x6B7A90); }
    static Color rowAlt() { return dark ? new Color(0x182745) : new Color(0xF6F8FC); }
    static Color inputBg() { return dark ? new Color(0x0F192E) : Color.WHITE; }
    static Color secondaryHover() { return dark ? new Color(0x1D2E50) : new Color(0xEAF0FA); }
    static Color secondaryPress() { return dark ? new Color(0x263B66) : new Color(0xDCE5F4); }
    static Color sectionFg() { return dark ? GOLD_BRIGHT : NAVY; }
    static Color outputBg() { return dark ? new Color(0x080F1D) : new Color(0x0F1E38); }

    // ---- typography ----
    private static final String FAMILY = pickFamily();
    static Font font(int style, float size) { return new Font(FAMILY, style, 1).deriveFont(style, size); }
    static final Font TITLE = font(Font.BOLD, 21f);
    static final Font SUBTITLE = font(Font.PLAIN, 12f);
    static final Font SECTION = font(Font.BOLD, 11f);
    static final Font BODY = font(Font.PLAIN, 13f);
    static final Font BODY_BOLD = font(Font.BOLD, 13f);

    private static String pickFamily() {
        String[] wanted = {"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Ubuntu", "Noto Sans", "Dialog"};
        java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : wanted) if (have.contains(f)) return f;
        return "SansSerif";
    }

    static Font mono() {
        String[] wanted = {"Cascadia Mono", "Consolas", "Menlo", "DejaVu Sans Mono"};
        java.util.Set<String> have = new java.util.HashSet<>(java.util.Arrays.asList(
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : wanted) if (have.contains(f)) return new Font(f, Font.PLAIN, 12);
        return new Font(Font.MONOSPACED, Font.PLAIN, 12);
    }

    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    static void install() {
        UIManager.put("Panel.background", bg());
        UIManager.put("OptionPane.background", card());
        UIManager.put("OptionPane.messageForeground", text());
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY_BOLD);
        UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(16, 18, 12, 18));
        UIManager.put("OptionPane.buttonAreaBorder", BorderFactory.createEmptyBorder(8, 0, 0, 0));
        UIManager.put("Label.font", BODY);
        UIManager.put("Label.foreground", text());
        UIManager.put("Button.font", BODY_BOLD);
        UIManager.put("Button.background", NAVY);
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.select", NAVY_LIGHT);
        UIManager.put("Button.focus", GOLD);
        UIManager.put("TextField.font", BODY);
        UIManager.put("TextField.background", inputBg());
        UIManager.put("TextField.foreground", text());
        UIManager.put("TextField.selectionBackground", NAVY_LIGHT);
        UIManager.put("TextField.selectionForeground", Color.WHITE);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("ComboBox.selectionBackground", NAVY);
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("List.font", BODY);
        UIManager.put("ToolTip.background", NAVY);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12f));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 8, 5, 8));
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
    }

    /** Recursively refreshes theme colours on standard Swing containers. */
    static void refreshTree(Component c) {
        if (c instanceof JTextField) {
            JTextField f = (JTextField) c;
            f.setBackground(inputBg());
            f.setForeground(text());
            f.setCaretColor(dark ? GOLD_BRIGHT : NAVY);
            f.setBorder(fieldBorder(f.hasFocus()));
        } else if (c instanceof JComboBox) {
            c.setBackground(inputBg());
            c.setForeground(text());
        } else if (c instanceof JList) {
            c.setBackground(card());
            c.setForeground(text());
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                refreshTree(child);
            }
        }
        c.repaint();
    }

    // ------------------------------------------------------------------ IoBM Logo & App Icon
    private static BufferedImage cachedLogo;
    private static boolean logoSearched = false;

    /**
     * Loads the official IoBM logo if placed at src/gui/iobm_logo.png (or classpath /gui/iobm_logo.png).
     * Falls back gracefully to null so the drawn crest renders cleanly.
     */
    static BufferedImage loadIoBMLogo() {
        if (logoSearched) return cachedLogo;
        logoSearched = true;
        String[] cpPaths = {"/gui/iobm_logo.png", "/iobm_logo.png"};
        for (String p : cpPaths) {
            try (InputStream is = Theme.class.getResourceAsStream(p)) {
                if (is != null) {
                    cachedLogo = ImageIO.read(is);
                    if (cachedLogo != null) return cachedLogo;
                }
            } catch (Exception ignored) { }
        }
        String[] filePaths = {"src/gui/iobm_logo.png", "iobm_logo.png", "resources/iobm_logo.png"};
        for (String p : filePaths) {
            try {
                File f = new File(p);
                if (f.exists()) {
                    cachedLogo = ImageIO.read(f);
                    if (cachedLogo != null) return cachedLogo;
                }
            } catch (Exception ignored) { }
        }
        return null;
    }

    private static final java.util.Map<Integer, BufferedImage> LOGO_CACHE = new java.util.HashMap<>();

    /** The logo scaled to fit a size x size box, same shape (never stretched), sharp (stepwise bicubic). */
    static BufferedImage scaledLogo(BufferedImage src, int size) {
        BufferedImage hit = LOGO_CACHE.get(size);
        if (hit != null) return hit;
        double ratio = Math.min((double) size / src.getWidth(), (double) size / src.getHeight());
        int tw = Math.max(1, (int) Math.round(src.getWidth() * ratio));
        int th = Math.max(1, (int) Math.round(src.getHeight() * ratio));
        BufferedImage cur = src;
        int w = cur.getWidth(), h = cur.getHeight();
        while (w / 2 >= tw && h / 2 >= th) {                 // halve step by step, so thin lines stay crisp
            w /= 2;
            h /= 2;
            cur = stepScale(cur, w, h);
        }
        cur = stepScale(cur, tw, th);
        LOGO_CACHE.put(size, cur);
        return cur;
    }

    private static BufferedImage stepScale(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    /** Draws the IoBM logo (real PNG if available, otherwise a crisp vector crest) inside a circle. */
    static void paintIoBMBadge(Graphics2D g0, int x, int y, int d) {
        Graphics2D g = (Graphics2D) g0.create();
        aa(g);
        BufferedImage logo = loadIoBMLogo();
        if (logo != null) {
            g.setColor(Color.WHITE);
            g.fillOval(x, y, d, d);
            int box = d - 4;
            BufferedImage img = scaledLogo(logo, box);
            Shape old = g.getClip();
            g.setClip(new Ellipse2D.Float(x + 2, y + 2, box, box));
            g.drawImage(img, x + 2 + (box - img.getWidth()) / 2, y + 2 + (box - img.getHeight()) / 2, null);
            g.setClip(old);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(x, y, d, d);
        } else {
            // Crisp vector IoBM shield/crest fallback
            g.setPaint(new GradientPaint(x, y, GOLD_BRIGHT, x + d, y + d, GOLD_DARK));
            g.fillOval(x, y, d, d);
            g.setColor(NAVY);
            g.fillOval(x + 3, y + 3, d - 6, d - 6);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(x + 5, y + 5, d - 10, d - 10);
            g.setFont(font(Font.BOLD, Math.max(11f, d * 0.30f)));
            String m = "IoBM";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(m, x + (d - fm.stringWidth(m)) / 2, y + (d - fm.getHeight()) / 2 + fm.getAscent());
        }
        g.dispose();
    }

    /** Generates a crisp application window / taskbar icon. */
    static Image createAppIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        aa(g);
        g.setPaint(new GradientPaint(0, 0, NAVY, size, size, NAVY_LIGHT));
        g.fill(new RoundRectangle2D.Float(2, 2, size - 4, size - 4, size * 0.28f, size * 0.28f));
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(Math.max(2f, size * 0.04f)));
        g.draw(new RoundRectangle2D.Float(2, 2, size - 4, size - 4, size * 0.28f, size * 0.28f));

        BufferedImage logo = loadIoBMLogo();
        if (logo != null) {
            int pad = (int) (size * 0.14);
            Shape old = g.getClip();
            g.setClip(new Ellipse2D.Float(pad, pad, size - 2 * pad, size - 2 * pad));
            g.setColor(Color.WHITE);
            g.fillOval(pad, pad, size - 2 * pad, size - 2 * pad);
            BufferedImage lg = scaledLogo(logo, size - 2 * pad);
            g.drawImage(lg, pad + (size - 2 * pad - lg.getWidth()) / 2, pad + (size - 2 * pad - lg.getHeight()) / 2, null);
            g.setClip(old);
        } else {
            // Compass + IoBM motif
            int cx = size / 2, cy = size / 2;
            int r = (int) (size * 0.30);
            Path2D north = new Path2D.Float();
            north.moveTo(cx, cy - r);
            north.lineTo(cx + r * 0.38, cy);
            north.lineTo(cx - r * 0.38, cy);
            north.closePath();
            g.setColor(GOLD_BRIGHT);
            g.fill(north);

            Path2D south = new Path2D.Float();
            south.moveTo(cx, cy + r);
            south.lineTo(cx + r * 0.38, cy);
            south.lineTo(cx - r * 0.38, cy);
            south.closePath();
            g.setColor(Color.WHITE);
            g.fill(south);

            g.setColor(NAVY);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
        g.dispose();
        return img;
    }

    // ------------------------------------------------------------------ components
    enum Kind { PRIMARY, GOLD, SECONDARY, DANGER }
    enum Glyph { NONE, ROUTE, EXPLORE, SEARCH, COMPARE, PLUS, LINK, UNLINK, TRASH, UNDO, SAVE, RELOAD, SPEED, EXPORT, MOVE, SUN, MOON }

    /** Rounded button with hover / pressed states and a small vector icon. */
    static class RoundButton extends JButton {
        private final Kind kind;
        private Glyph glyph;

        RoundButton(String text, Kind kind, Glyph glyph) {
            super(text);
            this.kind = kind;
            this.glyph = glyph;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(BODY_BOLD);
            setHorizontalAlignment(LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(0, 0, 0, 0));
            setBorder(BorderFactory.createEmptyBorder(9, glyph == Glyph.NONE ? 14 : 38, 9, 14));
        }

        void setGlyph(Glyph glyph) {
            this.glyph = glyph;
            setBorder(BorderFactory.createEmptyBorder(9, glyph == Glyph.NONE ? 14 : 38, 9, 14));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            boolean down = getModel().isPressed();
            boolean over = getModel().isRollover();
            Color bg, fg, line = null;
            switch (kind) {
                case GOLD:
                    bg = down ? GOLD_DARK.darker() : over ? GOLD_DARK : GOLD;
                    fg = NAVY;
                    break;
                case SECONDARY:
                    bg = down ? secondaryPress() : over ? secondaryHover() : card();
                    fg = dark ? text() : NAVY;
                    line = border();
                    break;
                case DANGER:
                    bg = down ? DANGER.darker().darker() : over ? DANGER.darker() : card();
                    fg = over || down ? Color.WHITE : DANGER;
                    line = over || down ? null : (dark ? new Color(0x6E2C27) : new Color(0xEBC4BF));
                    break;
                default:
                    bg = down ? NAVY.darker() : over ? NAVY_LIGHT : NAVY;
                    fg = Color.WHITE;
            }
            int w = getWidth(), h = getHeight();
            if (kind == Kind.PRIMARY || kind == Kind.GOLD) {
                g.setColor(new Color(0, 0, 0, over ? 48 : 26));
                g.fill(new RoundRectangle2D.Float(1, 3, w - 2, h - 3, 12, 12));
            }
            int off = down ? 1 : 0;
            g.setColor(bg);
            g.fill(new RoundRectangle2D.Float(0, off, w - 1, h - 3, 12, 12));
            if (line != null) {
                g.setColor(line);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(0.5f, off + 0.5f, w - 2, h - 4, 12, 12));
            }
            if (glyph != Glyph.NONE) drawGlyph(g, glyph, 14, (h - 3) / 2 - 8 + off, 16, fg);
            g.setFont(getFont());
            g.setColor(isEnabled() ? fg : muted());
            FontMetrics fm = g.getFontMetrics();
            Insets in = getInsets();
            int ty = off + (h - 3 - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(getText(), in.left, ty);
            g.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, 38);
        }
    }

    static void drawGlyph(Graphics2D g0, Glyph gl, int x, int y, int s, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.setColor(c);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (gl) {
            case ROUTE:
                g.drawOval(1, 10, 4, 4);
                g.fillOval(11, 1, 5, 5);
                g.draw(new java.awt.geom.CubicCurve2D.Float(5, 12, 14, 12, 2, 5, 11, 4));
                break;
            case EXPLORE:
                g.fillOval(6, 1, 5, 5);
                g.fillOval(1, 11, 5, 5);
                g.fillOval(11, 11, 5, 5);
                g.drawLine(8, 6, 4, 11);
                g.drawLine(9, 6, 13, 11);
                break;
            case SEARCH:
                g.drawOval(1, 1, 9, 9);
                g.drawLine(9, 9, 15, 15);
                break;
            case COMPARE:
                g.drawLine(3, 14, 3, 8);
                g.drawLine(8, 14, 8, 2);
                g.drawLine(13, 14, 13, 6);
                break;
            case PLUS:
                g.drawLine(8, 2, 8, 14);
                g.drawLine(2, 8, 14, 8);
                break;
            case LINK:
                g.drawLine(2, 14, 14, 2);
                g.fillOval(0, 11, 5, 5);
                g.fillOval(11, 0, 5, 5);
                break;
            case UNLINK:
                g.drawLine(2, 14, 6, 10);
                g.drawLine(10, 6, 14, 2);
                g.fillOval(0, 11, 5, 5);
                g.fillOval(11, 0, 5, 5);
                break;
            case TRASH:
                g.drawLine(2, 4, 14, 4);
                g.drawRect(4, 5, 8, 9);
                g.drawLine(6, 2, 10, 2);
                break;
            case UNDO:
                g.draw(new java.awt.geom.Arc2D.Float(2, 4, 12, 10, 30, 240, java.awt.geom.Arc2D.OPEN));
                g.drawLine(2, 2, 2, 7);
                g.drawLine(2, 7, 7, 7);
                break;
            case SAVE:
                g.drawRect(2, 2, 12, 12);
                g.drawRect(5, 2, 6, 4);
                g.drawLine(5, 10, 11, 10);
                break;
            case RELOAD:
                g.draw(new java.awt.geom.Arc2D.Float(2, 2, 12, 12, 40, 280, java.awt.geom.Arc2D.OPEN));
                g.drawLine(13, 1, 13, 5);
                g.drawLine(13, 5, 9, 5);
                break;
            case SPEED:
                g.draw(new java.awt.geom.Arc2D.Float(1, 2, 14, 14, 0, 180, java.awt.geom.Arc2D.OPEN));
                g.drawLine(8, 9, 12, 5);
                break;
            case EXPORT:
                g.drawLine(8, 2, 8, 10);
                g.drawLine(5, 5, 8, 2);
                g.drawLine(11, 5, 8, 2);
                g.drawLine(3, 10, 3, 14);
                g.drawLine(3, 14, 13, 14);
                g.drawLine(13, 14, 13, 10);
                break;
            case MOVE:
                g.drawLine(8, 1, 8, 15);
                g.drawLine(1, 8, 15, 8);
                g.drawLine(6, 3, 8, 1);
                g.drawLine(10, 3, 8, 1);
                g.drawLine(6, 13, 8, 15);
                g.drawLine(10, 13, 8, 15);
                break;
            case SUN:
                g.drawOval(5, 5, 6, 6);
                g.drawLine(8, 1, 8, 3);
                g.drawLine(8, 13, 8, 15);
                g.drawLine(1, 8, 3, 8);
                g.drawLine(13, 8, 15, 8);
                break;
            case MOON:
                g.draw(new java.awt.geom.Arc2D.Float(3, 2, 11, 12, 60, 220, java.awt.geom.Arc2D.OPEN));
                break;
            default:
        }
        g.dispose();
    }

    /** Rounded card with hairline border; children laid out top to bottom. */
    static class Card extends JPanel {
        Card() {
            setOpaque(false);
            setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(dark ? new Color(0, 0, 0, 50) : new Color(11, 36, 71, 14));
            g.fill(new RoundRectangle2D.Float(1, 3, getWidth() - 2, getHeight() - 3, 16, 16));
            g.setColor(card());
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 3, 16, 16));
            g.setColor(border());
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 4, 16, 16));
            g.dispose();
        }
    }

    /** Section title with a small gold marker. */
    static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g0) {
                setForeground(sectionFg());
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                g.setColor(GOLD);
                g.fill(new RoundRectangle2D.Float(0, 2, 4, getHeight() - 8, 4, 4));
                g.dispose();
                super.paintComponent(g0);
            }
        };
        l.setFont(SECTION);
        l.setForeground(sectionFg());
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    static JButton button(String text, Kind kind, Glyph glyph) { return new RoundButton(text, kind, glyph); }

    // ------------------------------------------------------------------ inputs
    private static Border fieldBorder(boolean focus) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(focus ? (dark ? GOLD : NAVY_LIGHT) : border(), focus ? 2 : 1, true),
                BorderFactory.createEmptyBorder(focus ? 4 : 5, focus ? 8 : 9, focus ? 4 : 5, focus ? 8 : 9));
    }

    static void styleField(JTextField f) {
        f.setFont(BODY);
        f.setForeground(text());
        f.setBackground(inputBg());
        f.setCaretColor(dark ? GOLD_BRIGHT : NAVY);
        f.setBorder(fieldBorder(false));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.setBorder(fieldBorder(true)); }
            @Override public void focusLost(FocusEvent e) { f.setBorder(fieldBorder(false)); }
        });
    }

    static void styleCombo(JComboBox<String> c) {
        c.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        aa(g);
                        g.setColor(dark ? GOLD_BRIGHT : NAVY);
                        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        Path2D p = new Path2D.Float();
                        p.moveTo(cx - 4, cy - 2);
                        p.lineTo(cx, cy + 2);
                        p.lineTo(cx + 4, cy - 2);
                        g.draw(p);
                        g.dispose();
                    }
                };
                b.setContentAreaFilled(false);
                b.setBorder(BorderFactory.createEmptyBorder());
                b.setFocusPainted(false);
                b.setPreferredSize(new Dimension(26, 20));
                return b;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                g.setColor(inputBg());
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            public void paintCurrentValue(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                Object v = comboBox.getSelectedItem();
                if (v == null) return;
                g.setColor(text());
                g.setFont(BODY);
                ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(v.toString(), bounds.x + 8, bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent());
            }
        });
        c.setFont(BODY);
        c.setBackground(inputBg());
        c.setForeground(text());
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border(), 1, true), BorderFactory.createEmptyBorder(3, 4, 3, 2)));
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, sel, focus);
                l.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
                l.setFont(BODY);
                if (sel && index >= 0) { l.setBackground(NAVY); l.setForeground(Color.WHITE); }
                else { l.setBackground(inputBg()); l.setForeground(text()); }
                return l;
            }
        });
    }

    static void styleList(JList<String> list) {
        list.setFont(BODY);
        list.setFixedCellHeight(28);
        list.setSelectionBackground(NAVY_LIGHT);
        list.setSelectionForeground(Color.WHITE);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean focus) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, false);
                c.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (sel) { c.setBackground(NAVY_LIGHT); c.setForeground(Color.WHITE); }
                else { c.setBackground(i % 2 == 0 ? card() : rowAlt()); c.setForeground(text()); }
                return c;
            }
        });
    }

    /** Thin, modern scroll bars. */
    static void styleScroll(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new SlimScrollUI());
        sp.getHorizontalScrollBar().setUI(new SlimScrollUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(9, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 9));
        sp.getVerticalScrollBar().setUnitIncrement(14);
    }

    private static class SlimScrollUI extends BasicScrollBarUI {
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        @Override protected void paintTrack(Graphics g, JComponent c, java.awt.Rectangle r) { }
        @Override
        protected void paintThumb(Graphics g0, JComponent c, java.awt.Rectangle r) {
            if (r.isEmpty() || !((JScrollBar) c).isEnabled()) return;
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(isThumbRollover() ? new Color(0x8FA0BA) : (dark ? new Color(0x374D75) : new Color(0xB4C0D3)));
            g.fill(new RoundRectangle2D.Float(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 8, 8));
            g.dispose();
        }
    }

    /** Helper to paint a translucent pill background. */
    static void paintPill(Graphics2D g, int x, int y, int w, int h, Color bg, Color line) {
        g.setColor(bg);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
        if (line != null) {
            g.setColor(line);
            g.setStroke(new BasicStroke(1f));
            g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, h, h));
        }
    }

    static void setAlpha(Graphics2D g, float alpha) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
    }
}
