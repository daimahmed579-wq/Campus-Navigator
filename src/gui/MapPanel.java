package gui;

import core.Campus;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * 3D perspective campus map with distinct architectural building shapes,
 * Korangi Creek zone, trees, building rise-up animation, glowing route orb,
 * interactive click/hover tooltips, drag-to-move mode, compass, and mini-map.
 */
class MapPanel extends JPanel {
    private static final Color ROUTE_COLOR = Theme.GOLD;
    private static final Color VISITED_COLOR = Theme.VISITED;
    private static final Color SELECTED_COLOR = Theme.SUCCESS;

    private final Campus campus;
    private int[] route = new int[0];
    private int[] visited = new int[0];
    private int selected = -1;
    private int hovered = -1;

    // 3D camera with smooth interpolation
    private double yaw = 0.55, tilt = 0.92, zoom = 1.0;
    private double targetYaw = 0.55, targetTilt = 0.92, targetZoom = 1.0;
    private int lastX, lastY;
    private boolean draggingCamera = false;
    private int draggingPlaceId = -1;
    private boolean moveMode = false;

    // GUI-only coordinate overrides for drag-to-move (no backend changes)
    private final Map<Integer, double[]> customCoords = new HashMap<>();

    // Animations
    private double riseProgress = 0.0;
    private double routePhase = 0.0;
    private double waterPhase = 0.0;
    private final Timer animTimer;

    // Hit-testing & HUD geometry
    private Rectangle[] hitBoxes = new Rectangle[0];
    private Point[] screenCenters = new Point[0];
    private final Rectangle compassBounds = new Rectangle();
    private final Rectangle miniMapBounds = new Rectangle();
    private final List<Point> miniNodes = new ArrayList<>();
    private final List<Integer> miniNodeIds = new ArrayList<>();
    private Point mousePos = null;

    // Callbacks
    private IntConsumer onPlaceSelected;
    private Runnable onPlaceMoved;

    // Cached projection state
    private double cosY, sinY, sinT, cosT, scale, scrX, scrY;
    private double camDist = 1450.0;
    private double plateCx, plateCy;

    private enum BType { MOSQUE, LIBRARY, GATE, AUDITORIUM, CAFE, ACADEMIC }

    MapPanel(Campus campus) {
        this.campus = campus;
        setBackground(Theme.bg());
        setPreferredSize(new Dimension(760, 540));

        animTimer = new Timer(20, e -> {
            boolean needRepaint = false;
            if (riseProgress < 1.0) {
                riseProgress = Math.min(1.0, riseProgress + 0.032);
                needRepaint = true;
            }
            if (route.length >= 2) {
                routePhase = (routePhase + 0.012) % 1.0;
                needRepaint = true;
            }
            waterPhase = (waterPhase + 0.025) % (Math.PI * 2);

            double dy = targetYaw - yaw;
            double dt = targetTilt - tilt;
            double dz = targetZoom - zoom;
            if (Math.abs(dy) > 0.001 || Math.abs(dt) > 0.001 || Math.abs(dz) > 0.001) {
                yaw += dy * 0.22;
                tilt += dt * 0.22;
                zoom += dz * 0.22;
                needRepaint = true;
            }
            if (needRepaint) repaint();
        });
        animTimer.start();

        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastX = e.getX();
                lastY = e.getY();
                draggingCamera = false;
                draggingPlaceId = -1;

                if (moveMode) {
                    int hit = hitTestBuilding(e.getX(), e.getY());
                    if (hit >= 0) {
                        draggingPlaceId = hit;
                        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                        return;
                    }
                }
                draggingCamera = true;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                int dx = e.getX() - lastX;
                int dy = e.getY() - lastY;
                lastX = e.getX();
                lastY = e.getY();

                if (draggingPlaceId >= 0 && scale > 0.01) {
                    // Inverse project screen delta onto ground plane (u, v)
                    double s = Math.max(0.15, sinT);
                    double du = (dx * cosY + (dy / s) * sinY) / scale;
                    double dv = (-dx * sinY + (dy / s) * cosY) / scale;
                    double curX = effX(draggingPlaceId);
                    double curY = effY(draggingPlaceId);
                    customCoords.put(draggingPlaceId, new double[]{curX + du, curY + dv});
                    if (onPlaceMoved != null) onPlaceMoved.run();
                    repaint();
                    return;
                }

                if (draggingCamera) {
                    targetYaw += dx * 0.009;
                    targetTilt = Math.max(0.28, Math.min(1.42, targetTilt + dy * 0.007));
                    yaw = targetYaw;
                    tilt = targetTilt;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                draggingCamera = false;
                if (draggingPlaceId >= 0) {
                    draggingPlaceId = -1;
                    updateCursor(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mousePos = e.getPoint();
                int hit = hitTestBuilding(e.getX(), e.getY());
                if (hit != hovered) {
                    hovered = hit;
                    repaint();
                }
                updateCursor(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mousePos = null;
                if (hovered != -1) {
                    hovered = -1;
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (compassBounds.contains(e.getPoint())) {
                    resetCamera();
                    return;
                }
                if (miniMapBounds.contains(e.getPoint())) {
                    for (int idx = 0; idx < miniNodes.size(); idx++) {
                        Point p = miniNodes.get(idx);
                        if (p.distance(e.getPoint()) <= 9) {
                            int id = miniNodeIds.get(idx);
                            select(id);
                            if (onPlaceSelected != null) onPlaceSelected.accept(id);
                            return;
                        }
                    }
                    return;
                }
                int hit = hitTestBuilding(e.getX(), e.getY());
                if (hit >= 0) {
                    select(hit);
                    if (onPlaceSelected != null) onPlaceSelected.accept(hit);
                    return;
                }
                if (e.getClickCount() == 2) {
                    resetCamera();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = e.getWheelRotation() > 0 ? 0.90 : 1.11;
                targetZoom = Math.max(0.55, Math.min(3.2, targetZoom * factor));
                repaint();
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
        addMouseWheelListener(m);
    }

    // ---- public / package API (compatible with original) ----
    void showRoute(int[] ids) {
        route = ids != null ? ids : new int[0];
        visited = new int[0];
        routePhase = 0.0;
        repaint();
    }

    void showVisited(int[] ids) {
        visited = ids != null ? ids : new int[0];
        route = new int[0];
        repaint();
    }

    void select(int id) {
        selected = id;
        repaint();
    }

    void clearHighlights() {
        route = new int[0];
        visited = new int[0];
        selected = -1;
        repaint();
    }

    void triggerRiseAnimation() {
        riseProgress = 0.0;
        repaint();
    }

    void resetCamera() {
        targetYaw = 0.55;
        targetTilt = 0.92;
        targetZoom = 1.0;
        repaint();
    }

    void zoomBy(double factor) {
        targetZoom = Math.max(0.55, Math.min(3.2, targetZoom * factor));
        repaint();
    }

    void setMoveMode(boolean on) {
        this.moveMode = on;
        if (mousePos != null) updateCursor(mousePos.x, mousePos.y);
        repaint();
    }

    boolean isMoveMode() { return moveMode; }

    void resetCustomPositions() {
        customCoords.clear();
        repaint();
    }

    boolean hasCustomPositions() { return !customCoords.isEmpty(); }

    void setOnPlaceSelected(IntConsumer cb) { this.onPlaceSelected = cb; }
    void setOnPlaceMoved(Runnable cb) { this.onPlaceMoved = cb; }

    int[] getRoute() { return route; }

    private double effX(int id) {
        double[] c = customCoords.get(id);
        return c != null ? c[0] : campus.xOf(id);
    }

    private double effY(int id) {
        double[] c = customCoords.get(id);
        return c != null ? c[1] : campus.yOf(id);
    }

    private void updateCursor(int mx, int my) {
        if (compassBounds.contains(mx, my) || miniMapBounds.contains(mx, my)) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return;
        }
        int hit = hitTestBuilding(mx, my);
        if (hit >= 0) {
            setCursor(Cursor.getPredefinedCursor(moveMode ? Cursor.MOVE_CURSOR : Cursor.HAND_CURSOR));
        } else {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private int hitTestBuilding(int mx, int my) {
        for (int i = hitBoxes.length - 1; i >= 0; i--) {
            if (hitBoxes[i] != null && hitBoxes[i].contains(mx, my)) return i;
        }
        return -1;
    }

    // ---- 3D perspective projection ----
    private void setCamera(double fit) {
        cosY = Math.cos(yaw);
        sinY = Math.sin(yaw);
        sinT = Math.sin(tilt);
        cosT = Math.cos(tilt);
        scale = fit;
    }

    private double depth(double u, double v) { return u * sinY + v * cosY; }

    private double persp(double u, double v) {
        double d = depth(u, v) * cosT;
        return camDist / Math.max(250.0, camDist + d);
    }

    private int sx(double u, double v) {
        double p = persp(u, v);
        return (int) Math.round(scrX + (u * cosY - v * sinY) * scale * p);
    }

    private int sy(double u, double v, double z) {
        double p = persp(u, v);
        return (int) Math.round(scrY + (depth(u, v) * sinT - z * cosT) * scale * p);
    }

    private static Color shade(Color c, double f) {
        return new Color(
                Math.max(0, Math.min(255, (int) (c.getRed() * f))),
                Math.max(0, Math.min(255, (int) (c.getGreen() * f))),
                Math.max(0, Math.min(255, (int) (c.getBlue() * f))));
    }

    private Polygon poly(double[][] p, double z) {
        Polygon pg = new Polygon();
        for (double[] q : p) pg.addPoint(sx(q[0], q[1]), sy(q[0], q[1], z));
        return pg;
    }

    private void face(Graphics2D g2, double[] p1, double[] p2, double z1, double z2, Color c) {
        Polygon pg = new Polygon();
        pg.addPoint(sx(p1[0], p1[1]), sy(p1[0], p1[1], z1));
        pg.addPoint(sx(p2[0], p2[1]), sy(p2[0], p2[1], z1));
        pg.addPoint(sx(p2[0], p2[1]), sy(p2[0], p2[1], z2));
        pg.addPoint(sx(p1[0], p1[1]), sy(p1[0], p1[1], z2));
        g2.setColor(c);
        g2.fill(pg);
    }

    private void box(Graphics2D g2, double u, double v, double halfW, double halfD, double z0, double h, Color top, boolean outline) {
        double[][] c = {{u - halfW, v - halfD}, {u + halfW, v - halfD}, {u + halfW, v + halfD}, {u - halfW, v + halfD}};
        for (int i = 0; i < 4; i++) {
            double[] p1 = c[i], p2 = c[(i + 1) % 4];
            double nu = i == 0 ? 0 : i == 1 ? 1 : i == 2 ? 0 : -1;
            double nv = i == 0 ? -1 : i == 1 ? 0 : i == 2 ? 1 : 0;
            if (nu * sinY + nv * cosY < 0) continue;
            // Directional sun light from (0.65, -0.55)
            double dot = nu * 0.65 + nv * -0.55;
            double light = 0.66 + 0.24 * ((dot + 1.0) / 2.0);
            face(g2, p1, p2, z0, z0 + h, shade(top, Math.min(0.96, light)));
        }
        Polygon roof = poly(c, z0 + h);
        g2.setColor(top);
        g2.fill(roof);
        if (outline) {
            g2.setColor(new Color(255, 255, 255, 100));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(roof);
        }
    }

    private static BType classify(String name) {
        String s = name.toLowerCase();
        if (s.contains("mosque") || s.contains("masjid")) return BType.MOSQUE;
        if (s.contains("library") || s.contains("lib")) return BType.LIBRARY;
        if (s.contains("gate") || s.contains("entrance")) return BType.GATE;
        if (s.contains("auditorium") || s.contains("hall")) return BType.AUDITORIUM;
        if (s.contains("cafe") || s.contains("canteen") || s.contains("tuck")) return BType.CAFE;
        return BType.ACADEMIC;
    }

    private void drawBuildingShape(Graphics2D g2, int id, BType type, double u, double v, double h, Color fill) {
        switch (type) {
            case MOSQUE: {
                Color marble = (fill == Theme.NAVY) ? new Color(0xF5F1E6) : fill;
                box(g2, u, v, 15, 15, 0, h * 0.62, marble, true);
                // Octagonal/square upper drum
                box(g2, u, v, 9, 9, h * 0.62, h * 0.20, shade(marble, 0.94), true);
                // Golden dome
                int dx = sx(u, v), dy = sy(u, v, h * 0.82);
                int r = Math.max(7, (int) (10 * scale));
                g2.setPaint(new RadialGradientPaint(dx - r / 3f, dy - r / 2f, r * 1.3f,
                        new float[]{0f, 1f}, new Color[]{Theme.GOLD_BRIGHT, Theme.GOLD_DARK}));
                g2.fillOval(dx - r, dy - r - 2, r * 2, (int) (r * 1.65));
                // Minaret on corner
                box(g2, u + 13, v - 13, 3.2, 3.2, 0, h * 1.18, marble, false);
                int mx = sx(u + 13, v - 13), my = sy(u + 13, v - 13, h * 1.24);
                g2.setColor(Theme.GOLD_BRIGHT);
                g2.fillOval(mx - 3, my - 3, 6, 6);
                break;
            }
            case LIBRARY: {
                // Wide stepped academic pavilion with glass-blue facade
                Color baseCol = (fill == Theme.NAVY) ? new Color(0x1B4978) : fill;
                box(g2, u, v, 18, 12, 0, h * 0.45, baseCol, true);
                // Glass band
                box(g2, u, v, 17, 11, h * 0.45, h * 0.25, new Color(0x63A4E6), false);
                // Upper stepped roof
                box(g2, u, v, 14, 9, h * 0.70, h * 0.30, shade(baseCol, 1.08), true);
                g2.setColor(Theme.GOLD);
                g2.fill(poly(new double[][]{{u - 8, v - 2}, {u + 8, v - 2}, {u + 8, v + 2}, {u - 8, v + 2}}, h + 0.5));
                break;
            }
            case GATE: {
                // Twin pillars + overhead arch beam
                Color stone = (fill == Theme.NAVY) ? new Color(0x2D4B7A) : fill;
                box(g2, u - 10, v, 4.5, 5.5, 0, h * 0.92, stone, true);
                box(g2, u + 10, v, 4.5, 5.5, 0, h * 0.92, stone, true);
                box(g2, u, v, 15, 5.0, h * 0.72, h * 0.28, Theme.GOLD, true);
                break;
            }
            case AUDITORIUM: {
                box(g2, u, v, 17, 14, 0, h * 0.75, fill, true);
                box(g2, u, v, 12, 9, h * 0.75, h * 0.25, shade(fill, 1.12), true);
                break;
            }
            case CAFE: {
                Color warm = (fill == Theme.NAVY) ? new Color(0x28558A) : fill;
                box(g2, u, v, 14, 14, 0, h * 0.65, warm, true);
                // Striped canopy roof
                box(g2, u, v, 15.5, 15.5, h * 0.65, h * 0.16, Theme.GOLD, true);
                break;
            }
            default: {
                // Academic / Admin block with wing + gold roof marker
                box(g2, u, v, 13.5, 13.5, 0, h, fill, true);
                if (fill == Theme.NAVY) {
                    g2.setColor(Theme.GOLD);
                    g2.fill(poly(new double[][]{{u - 5, v - 5}, {u + 5, v - 5}, {u + 5, v + 5}, {u - 5, v + 5}}, h + 0.5));
                }
                break;
            }
        }
    }

    // ---- parking lot: from the Parking Entry towards Gate 3 ----
    private int placeId(String name) {
        for (int i = 0; i < campus.locationCount(); i++) {
            if (campus.isActive(i) && name.equalsIgnoreCase(campus.nameOf(i))) return i;
        }
        return -1;
    }

    /** {u, v} of Parking Entry and Gate 3 on the ground, or null if they are missing or in a strange order. */
    private double[] parkingEnds() {
        int pe = placeId("Parking Entry"), g3 = placeId("Gate 3");
        if (pe < 0 || g3 < 0) return null;
        double[] e = {effX(pe) - plateCx, effY(pe) - plateCy, effX(g3) - plateCx, effY(g3) - plateCy};
        return (e[2] > e[0] + 60) ? e : null;
    }

    /** v of the lot's lower edge at u: the Parking Entry to Gate 3 line, a little lower. */
    private static double lotEdge(double[] e, double u) {
        return e[1] + (e[3] - e[1]) / (e[2] - e[0]) * (u - e[0]) + 12;
    }

    /** Four trees in the parking lot, in {u, v, size}. */
    private List<double[]> parkingTrees(double gx0, double gy0) {
        List<double[]> out = new ArrayList<>();
        double[] e = parkingEnds();
        if (e == null) return out;
        double ur = e[2] + 30;
        out.add(new double[]{gx0 + 70, gy0 + 30, 14});
        out.add(new double[]{gx0 + 0.34 * (ur - gx0), gy0 + 40, 15});
        out.add(new double[]{gx0 + 0.62 * (ur - gx0), gy0 + 30, 13});
        out.add(new double[]{ur - 18, gy0 + 42, 14});
        return out;
    }

    private void drawParkingLot(Graphics2D g2, double gx0, double gy0) {
        double[] e = parkingEnds();
        if (e == null) return;
        boolean dark = Theme.isDark();
        double ur = e[2] + 30;
        double lowL = lotEdge(e, gx0), lowR = lotEdge(e, ur);
        double[][] lot = {{gx0, gy0}, {ur, gy0}, {ur, lowR}, {gx0, lowL}};

        // sandy ground
        g2.setPaint(new GradientPaint(sx(gx0, gy0), sy(gx0, gy0, 0), dark ? new Color(0x8B7C5C) : new Color(0xDCCBA2),
                sx(ur, lowR), sy(ur, lowR, 0), dark ? new Color(0x6F6248) : new Color(0xBBA57A)));
        g2.fill(poly(lot, 0));

        // sand speckles
        long seed = 11;
        for (int k = 0; k < 110; k++) {
            seed = (seed * 1103515245L + 12345L) & 0x7fffffffL;
            double fu = (seed % 1000) / 1000.0;
            seed = (seed * 1103515245L + 12345L) & 0x7fffffffL;
            double fv = (seed % 1000) / 1000.0;
            double u = gx0 + fu * (ur - gx0);
            double v = gy0 + fv * (lotEdge(e, u) - gy0);
            g2.setColor(k % 2 == 0 ? new Color(120, 95, 60, 60) : new Color(255, 246, 220, 80));
            int r = Math.max(1, (int) (1.5 * scale));
            g2.fillOval(sx(u, v) - r, sy(u, v, 0) - r, 2 * r, r + 1);
        }

        // kerb along the lower edge
        g2.setColor(dark ? new Color(0xB59F73) : new Color(0x9C8960));
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(sx(gx0, lowL), sy(gx0, lowL, 0), sx(ur, lowR), sy(ur, lowR, 0));

        // parked cars in two rows with white bay lines
        int[] palette = {0xC0392B, 0x2E86C1, 0xECF0F1, 0x2C3E50, 0xF1C40F, 0x7F8C8D, 0x27AE60, 0x8E44AD};
        List<double[]> trees = parkingTrees(gx0, gy0);
        int n = campus.locationCount();
        int k = 0;
        for (int row = 0; row < 2; row++) {
            double off = -(34 + 30 * row);
            for (double u = gx0 + 34; u < ur - 28; u += 36) {
                double v = lotEdge(e, u) + off;
                if (v < gy0 + 22) continue;
                boolean blocked = false;
                for (double[] t : trees) if (Math.hypot(t[0] - u, t[1] - v) < 30) blocked = true;
                for (int i = 0; i < n && !blocked; i++) {
                    if (campus.isActive(i) && Math.hypot(effX(i) - plateCx - u, effY(i) - plateCy - v) < 30) blocked = true;
                }
                if (blocked) continue;
                if ((k * 5 + row) % 4 == 3) { k++; continue; }          // leave some bays empty
                g2.setColor(new Color(255, 255, 255, dark ? 110 : 170));
                g2.setStroke(new BasicStroke(1.2f));
                for (int side = -1; side <= 1; side += 2) {
                    double bu = u + side * 11;
                    g2.drawLine(sx(bu, v - 8), sy(bu, v - 8, 0), sx(bu, v + 8), sy(bu, v + 8, 0));
                }
                Color body = new Color(palette[(k * 3 + row) % palette.length]);
                g2.setColor(new Color(5, 15, 35, dark ? 80 : 45));
                Polygon sh = poly(new double[][]{{u - 7, v - 3.4}, {u + 7, v - 3.4}, {u + 7, v + 3.4}, {u - 7, v + 3.4}}, 0);
                sh.translate(3, 3);
                g2.fill(sh);
                box(g2, u, v, 7, 3.4, 0, 3.4, body, false);
                box(g2, u - 0.5, v, 3.8, 2.8, 3.4, 2.2, new Color(0x9DB8CC), false);
                k++;
            }
        }
    }

    private void drawTree(Graphics2D g2, double u, double v, double size) {
        int bx = sx(u, v), by = sy(u, v, 0);
        int tx = sx(u, v), ty = sy(u, v, size * 1.4);
        // Shadow
        g2.setColor(new Color(11, 36, 71, 35));
        g2.fillOval(bx - (int) (size * scale * 0.6), by - 2, (int) (size * scale * 1.4), (int) (size * scale * 0.7));
        // Trunk
        g2.setColor(new Color(0x6D4C3D));
        g2.setStroke(new BasicStroke(Math.max(1.5f, (float) (2.2 * scale)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(bx, by, tx, ty);
        // Layered foliage
        int r = Math.max(5, (int) (size * 0.72 * scale));
        g2.setColor(Theme.isDark() ? new Color(0x1E6B47) : new Color(0x2E8B57));
        g2.fillOval(tx - r, ty - r, r * 2, (int) (r * 1.7));
        g2.setColor(Theme.isDark() ? new Color(0x2E8E5E) : new Color(0x43AA6F));
        g2.fillOval(tx - (int) (r * 0.7), ty - (int) (r * 1.15), (int) (r * 1.4), (int) (r * 1.3));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.aa(g2);

        // Sky / backdrop gradient
        if (Theme.isDark()) {
            g2.setPaint(new GradientPaint(0, 0, new Color(0x091122), 0, getHeight(), new Color(0x13203B)));
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(0xDCE7F6), 0, getHeight(), new Color(0xF6F9FD)));
        }
        g2.fillRect(0, 0, getWidth(), getHeight());

        int n = campus.locationCount();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        int active = 0;
        for (int i = 0; i < n; i++) {
            if (!campus.isActive(i)) continue;
            active++;
            double ex = effX(i), ey = effY(i);
            minX = Math.min(minX, ex);
            maxX = Math.max(maxX, ex);
            minY = Math.min(minY, ey);
            maxY = Math.max(maxY, ey);
        }
        if (active == 0) {
            g2.setColor(Theme.muted());
            g2.setFont(Theme.font(Font.PLAIN, 14f));
            g2.drawString("No places loaded.", 24, 36);
            g2.dispose();
            return;
        }

        plateCx = (minX + maxX) / 2.0;
        plateCy = (minY + maxY) / 2.0;
        double pad = 80;
        double gx0 = minX - plateCx - pad, gx1 = maxX - plateCx + pad;
        double gy0 = minY - plateCy - pad, gy1 = maxY - plateCy + pad;
        double[][] ground = {{gx0, gy0}, {gx1, gy0}, {gx1, gy1}, {gx0, gy1}};

        setCamera(1.0);
        scrX = 0;
        scrY = 0;
        double bx0 = 1e9, bx1 = -1e9, by0 = 1e9, by1 = -1e9;
        for (double[] q : ground) {
            for (double z : new double[]{0, 75}) {
                double x = sx(q[0], q[1]), y = sy(q[0], q[1], z);
                bx0 = Math.min(bx0, x);
                bx1 = Math.max(bx1, x);
                by0 = Math.min(by0, y);
                by1 = Math.max(by1, y);
            }
        }
        double fit = Math.min((getWidth() - 50) / Math.max(1, bx1 - bx0),
                (getHeight() - 70) / Math.max(1, by1 - by0)) * zoom;
        setCamera(fit);
        scrX = getWidth() / 2.0 - (bx0 + bx1) / 2.0 * fit;
        scrY = getHeight() / 2.0 + 14 - (by0 + by1) / 2.0 * fit;

        // Ground slab soft shadow & 3D thickness
        double th = 14;
        g2.setColor(new Color(5, 15, 35, Theme.isDark() ? 85 : 38));
        Polygon sh = poly(ground, -th - 4);
        sh.translate(12, 16);
        g2.fill(sh);

        for (int i = 0; i < 4; i++) {
            double[] p1 = ground[i], p2 = ground[(i + 1) % 4];
            double nu = i == 0 ? 0 : i == 1 ? 1 : i == 2 ? 0 : -1;
            double nv = i == 0 ? -1 : i == 1 ? 0 : i == 2 ? 1 : 0;
            if (nu * sinY + nv * cosY < 0) continue;
            face(g2, p1, p2, -th, 0, i % 2 == 0 ? Theme.NAVY_MID : Theme.NAVY);
        }

        Polygon top = poly(ground, 0);
        if (Theme.isDark()) {
            g2.setPaint(new GradientPaint(0, 0, new Color(0x16243E), getWidth(), getHeight(), new Color(0x0E192E)));
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(0xFFFFFF), getWidth(), getHeight(), new Color(0xE6EEF8)));
        }
        g2.fill(top);

        // Clip inside ground plate for creek zone & grid
        Shape oldClip = g2.getClip();
        g2.setClip(top);

        // Korangi Creek ground-colour zone along the bottom-east edge
        double creekStartV = gy1 - (gy1 - gy0) * 0.22;
        double[][] sandBank = {{gx0, creekStartV - 14}, {gx1, creekStartV - 26}, {gx1, gy1}, {gx0, gy1}};
        g2.setColor(Theme.isDark() ? new Color(0x28382F) : new Color(0xEAE6D3));
        g2.fill(poly(sandBank, 0));

        double[][] creekPoly = {{gx0, creekStartV}, {gx1, creekStartV - 12}, {gx1, gy1}, {gx0, gy1}};
        // Road outside Gates 5, 6 and 7: dark asphalt (it was blue and looked like water)
        g2.setPaint(new GradientPaint(
                sx(gx0, creekStartV), sy(gx0, creekStartV, 0),
                Theme.isDark() ? new Color(0x2B2F36) : new Color(0x3B4048),
                sx(gx1, gy1), sy(gx1, gy1, 0),
                Theme.isDark() ? new Color(0x16191E) : new Color(0x22262C)));
        g2.fill(poly(creekPoly, 0));

        // Kerb line along the pavement edge and a dashed centre line
        g2.setColor(new Color(255, 255, 255, Theme.isDark() ? 55 : 80));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawLine(sx(gx0, creekStartV + 3), sy(gx0, creekStartV + 3, 0), sx(gx1, creekStartV - 9), sy(gx1, creekStartV - 9, 0));
        g2.setColor(new Color(236, 230, 190, 175));
        g2.setStroke(new BasicStroke(2f));
        for (double du = gx0 + 24; du + 20 < gx1; du += 44) {
            double m1 = ((creekStartV - 12 * (du - gx0) / (gx1 - gx0)) + gy1) / 2;
            double m2 = ((creekStartV - 12 * (du + 20 - gx0) / (gx1 - gx0)) + gy1) / 2;
            g2.drawLine(sx(du, m1), sy(du, m1, 0), sx(du + 20, m2), sy(du + 20, m2, 0));
        }

        // Road label
        g2.setFont(Theme.font(Font.ITALIC, 10.5f));
        g2.setColor(new Color(255, 255, 255, 190));
        g2.drawString("Korangi Crossing Rd", sx(gx0 + 60, gy1 - 9), sy(gx0 + 60, gy1 - 9, 0));

        // Subtle coordinate grid
        g2.setColor(Theme.isDark() ? new Color(255, 255, 255, 14) : new Color(11, 36, 71, 16));
        g2.setStroke(new BasicStroke(1f));
        for (double u = Math.ceil(gx0 / 50) * 50; u <= gx1; u += 50)
            g2.drawLine(sx(u, gy0), sy(u, gy0, 0), sx(u, gy1), sy(u, gy1, 0));
        for (double v = Math.ceil(gy0 / 50) * 50; v <= gy1; v += 50)
            g2.drawLine(sx(gx0, v), sy(gx0, v, 0), sx(gx1, v), sy(gx1, v, 0));

        drawParkingLot(g2, gx0, gy0);

        g2.setClip(oldClip);
        g2.setColor(Theme.GOLD);
        g2.setStroke(new BasicStroke(2f));
        g2.draw(top);

        double[] U = new double[n], V = new double[n];
        for (int i = 0; i < n; i++) {
            U[i] = effX(i) - plateCx;
            V[i] = effY(i) - plateCy;
        }

        // Draw paths
        double[][] edges = campus.edges();
        for (int pass = 0; pass < 2; pass++) {
            for (int k = 0; k < edges.length; k++) {
                int a = (int) edges[k][0], b = (int) edges[k][1];
                boolean onRoute = isRouteEdge(a, b);
                if ((pass == 1) != onRoute) continue;
                int x1 = sx(U[a], V[a]), x2 = sx(U[b], V[b]);
                float wd = (float) (scale * (onRoute ? 7.5 : 5));
                float zr = onRoute ? 7 : 2;
                int y1 = sy(U[a], V[a], zr), y2 = sy(U[b], V[b], zr);
                int yb1 = sy(U[a], V[a], 0), yb2 = sy(U[b], V[b], 0);

                g2.setColor(new Color(5, 15, 35, 50));
                g2.setStroke(new BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x1 + 3, yb1 + 4, x2 + 3, yb2 + 4);
                if (onRoute) {
                    g2.setColor(new Color(242, 203, 78, 80));
                    g2.setStroke(new BasicStroke(wd * 2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x1, y1, x2, y2);
                }
                g2.setColor(onRoute ? Theme.GOLD_DARK : (Theme.isDark() ? new Color(0x3D547A) : new Color(0x7F90AD)));
                g2.setStroke(new BasicStroke(wd, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(x1, y1 + (onRoute ? 3 : 2), x2, y2 + (onRoute ? 3 : 2));
                g2.setColor(onRoute ? Theme.GOLD_BRIGHT : (Theme.isDark() ? new Color(0x5E7AA6) : new Color(0xB9C6DC)));
                g2.drawLine(x1, y1, x2, y2);
            }
        }

        // Animated glowing dot travelling along the route!
        if (route.length >= 2) {
            int segs = route.length - 1;
            double scaled = routePhase * segs;
            int idx = Math.min(segs - 1, (int) scaled);
            double frac = scaled - idx;
            int a = route[idx], b = route[idx + 1];
            double ou = U[a] + (U[b] - U[a]) * frac;
            double ov = V[a] + (V[b] - V[a]) * frac;
            int ox = sx(ou, ov);
            int oy = sy(ou, ov, 9);
            int haloR = Math.max(14, (int) (18 * scale));
            g2.setPaint(new RadialGradientPaint(ox, oy, haloR,
                    new float[]{0f, 0.4f, 1f},
                    new Color[]{new Color(255, 255, 255, 240), new Color(242, 203, 78, 170), new Color(242, 203, 78, 0)}));
            g2.fillOval(ox - haloR, oy - haloR, haloR * 2, haloR * 2);
            g2.setColor(Color.WHITE);
            g2.fillOval(ox - 5, oy - 5, 10, 10);
        }

        // Distance pills on roads
        Font small = Theme.font(Font.PLAIN, 10f);
        g2.setFont(small);
        for (int k = 0; k < edges.length; k++) {
            int a = (int) edges[k][0], b = (int) edges[k][1];
            boolean onRoute = isRouteEdge(a, b);
            int same = 0;
            for (int j = 0; j < k; j++) if ((int) edges[j][0] == a && (int) edges[j][1] == b) same++;
            String label = fmt(edges[k][2]) + "m";
            double mu = (U[a] + U[b]) / 2, mv = (V[a] + V[b]) / 2;
            int mx = sx(mu, mv), my = sy(mu, mv, onRoute ? 7 : 2) + same * 14;
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(label);
            g2.setColor(onRoute ? new Color(0xFFF6D6) : (Theme.isDark() ? new Color(19, 31, 56, 230) : new Color(255, 255, 255, 235)));
            g2.fillRoundRect(mx - tw / 2 - 4, my - 10, tw + 8, 15, 15, 15);
            g2.setColor(onRoute ? Theme.GOLD_DARK : Theme.border());
            g2.drawRoundRect(mx - tw / 2 - 4, my - 10, tw + 8, 15, 15, 15);
            g2.setColor(onRoute ? Theme.GOLD_DARK : Theme.muted());
            g2.drawString(label, mx - tw / 2, my + 1);
        }

        // Painter's algorithm for buildings & trees
        List<double[]> trees = new ArrayList<>();
        List<double[]> lotTrees = parkingTrees(gx0, gy0);
        for (int t = 0; t < 12; t++) {
            if (t % 2 == 0 && !lotTrees.isEmpty()) continue;   // the top strip is the parking lot now
            double tu = gx0 + 22 + ((t * 73) % (int) Math.max(40, gx1 - gx0 - 44));
            double tv = (t % 2 == 0) ? (gy0 + 18 + (t * 7) % 20) : (creekStartV - 24 - (t * 5) % 18);
            boolean tooClose = false;
            for (int i = 0; i < n; i++) {
                if (campus.isActive(i) && Math.hypot(U[i] - tu, V[i] - tv) < 34) {
                    tooClose = true;
                    break;
                }
            }
            if (!tooClose) trees.add(new double[]{tu, tv, 10 + (t % 3) * 3});
        }

        trees.addAll(lotTrees);

        // Depth-sort buildings + trees together
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, (p, q) -> Double.compare(depth(U[p], V[p]), depth(U[q], V[q])));

        for (double[] tr : trees) {
            if (depth(tr[0], tr[1]) < 0) drawTree(g2, tr[0], tr[1], tr[2]);
        }

        if (hitBoxes.length != n) hitBoxes = new Rectangle[n];
        if (screenCenters.length != n) screenCenters = new Point[n];

        Font nameFont = Theme.font(Font.BOLD, 11f);
        Font numFont = Theme.font(Font.BOLD, 11f);
        double[] topH = new double[n];

        for (int idx = 0; idx < n; idx++) {
            int i = order[idx];
            if (!campus.isActive(i)) continue;
            Color fill = Theme.NAVY;
            double targetH = 30;
            if (contains(visited, i)) { fill = VISITED_COLOR; targetH = 40; }
            if (contains(route, i)) { fill = ROUTE_COLOR; targetH = 50; }
            if (i == selected) { fill = SELECTED_COLOR; targetH = 58; }
            if (i == hovered && i != selected) { fill = fill.brighter(); }

            // Staggered ease-out rise-up animation
            double stagger = Math.max(0.0, Math.min(1.0, (riseProgress - idx * 0.03) / 0.72));
            double ease = 1.0 - Math.pow(1.0 - stagger, 3);
            double h = Math.max(3.0, targetH * ease);
            topH[i] = h;

            // Soft ground shadow
            double[][] fp = {{U[i] - 16, V[i] - 16}, {U[i] + 16, V[i] - 16}, {U[i] + 16, V[i] + 16}, {U[i] - 16, V[i] + 16}};
            g2.setColor(new Color(5, 15, 35, Theme.isDark() ? 80 : 38));
            Polygon sp = poly(fp, 0);
            sp.translate(7, 6);
            g2.fill(sp);

            // Highlight ring for selected / hovered / route
            if (i == selected || i == hovered || contains(route, i)) {
                g2.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), i == selected ? 95 : 65));
                Polygon ring = poly(new double[][]{{U[i] - 24, V[i] - 24}, {U[i] + 24, V[i] - 24},
                        {U[i] + 24, V[i] + 24}, {U[i] - 24, V[i] + 24}}, 0.5);
                g2.fill(ring);
            }

            drawBuildingShape(g2, i, classify(campus.nameOf(i)), U[i], V[i], h, fill);

            int cxp = sx(U[i], V[i]);
            int cyp = sy(U[i], V[i], h * 0.5);
            screenCenters[i] = new Point(cxp, cyp);
            int hitR = Math.max(18, (int) (20 * scale));
            hitBoxes[i] = new Rectangle(cxp - hitR, sy(U[i], V[i], h) - 10, hitR * 2, sy(U[i], V[i], 0) - sy(U[i], V[i], h) + 22);

            int order1 = indexOf(visited, i);
            if (order1 >= 0) {
                g2.setColor(Color.WHITE);
                g2.setFont(numFont);
                String num = String.valueOf(order1 + 1);
                g2.drawString(num, cxp - g2.getFontMetrics().stringWidth(num) / 2, sy(U[i], V[i], h) + 4);
            }
        }

        for (double[] tr : trees) {
            if (depth(tr[0], tr[1]) >= 0) drawTree(g2, tr[0], tr[1], tr[2]);
        }

        // Floating building name pills
        g2.setFont(nameFont);
        for (int idx = 0; idx < n; idx++) {
            int i = order[idx];
            if (!campus.isActive(i)) continue;
            String name = campus.nameOf(i);
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(name);
            int cxp = sx(U[i], V[i]);
            int by = sy(U[i], V[i], topH[i]) - 34;
            int bxp = cxp - tw / 2 - 7;
            g2.setColor(new Color(11, 36, 71, 90));
            g2.drawLine(cxp, by + 20, cxp, by + 28);
            g2.setColor(new Color(0, 0, 0, 35));
            g2.fillRoundRect(bxp, by + 2, tw + 14, 20, 20, 20);
            g2.setColor(i == selected ? SELECTED_COLOR : (i == hovered ? Theme.NAVY_LIGHT : Theme.NAVY));
            g2.fillRoundRect(bxp, by, tw + 14, 20, 20, 20);
            if (i == hovered || i == selected) {
                g2.setColor(Theme.GOLD_BRIGHT);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(bxp, by, tw + 14, 20, 20, 20);
            }
            g2.setColor(Color.WHITE);
            g2.drawString(name, cxp - tw / 2, by + 14);
        }

        // Legend card (bottom-left)
        drawLegend(g2);

        // Compass (top-right) & Mini-map (bottom-right)
        drawCompass(g2);
        drawMiniMap(g2, U, V, gx0, gx1, gy0, gy1);

        // Top hint
        String hint = moveMode
                ? "MOVE MODE: Drag any building to reposition  |  Click Move again to lock"
                : "Click building to select  |  Hover for connections  |  Drag to rotate  |  Scroll to zoom";
        g2.setFont(Theme.font(Font.PLAIN, 11f));
        g2.setColor(moveMode ? Theme.GOLD_DARK : Theme.muted());
        g2.drawString(hint, 14, 20);

        // Hover tooltip card
        if (hovered >= 0 && campus.isActive(hovered) && mousePos != null) {
            drawHoverTooltip(g2, hovered, mousePos.x, mousePos.y);
        }

        g2.dispose();
    }

    private void drawLegend(Graphics2D g2) {
        int lw = 285, lh = 82, lx = 14, ly = getHeight() - lh - 14;
        g2.setColor(new Color(0, 0, 0, 28));
        g2.fillRoundRect(lx, ly + 2, lw, lh, 14, 14);
        g2.setColor(Theme.isDark() ? new Color(19, 31, 56, 235) : new Color(255, 255, 255, 240));
        g2.fillRoundRect(lx, ly, lw, lh, 14, 14);
        g2.setColor(Theme.border());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(lx, ly, lw, lh, 14, 14);
        g2.setFont(Theme.font(Font.PLAIN, 11f));
        legendRow(g2, lx + 14, ly + 24, ROUTE_COLOR, "Route (BFS)");
        legendRow(g2, lx + 14, ly + 44, VISITED_COLOR, "Explored (DFS), number = visiting order");
        legendRow(g2, lx + 14, ly + 64, SELECTED_COLOR, "Selected place");
    }

    private void legendRow(Graphics2D g2, int x, int y, Color c, String text) {
        g2.setColor(c);
        g2.fillOval(x, y - 9, 11, 11);
        g2.setColor(Theme.text());
        g2.drawString(text, x + 18, y);
    }

    private void drawCompass(Graphics2D g2) {
        int size = 56, cx = getWidth() - size / 2 - 18, cy = 44;
        compassBounds.setBounds(cx - size / 2, cy - size / 2, size, size);

        g2.setColor(Theme.isDark() ? new Color(19, 31, 56, 225) : new Color(255, 255, 255, 230));
        g2.fillOval(cx - size / 2, cy - size / 2, size, size);
        g2.setColor(Theme.border());
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawOval(cx - size / 2, cy - size / 2, size, size);

        Graphics2D gc = (Graphics2D) g2.create();
        gc.translate(cx, cy);
        gc.rotate(-yaw);

        // North needle (red/gold)
        Polygon nPoly = new Polygon(new int[]{0, -6, 6}, new int[]{-19, 0, 0}, 3);
        gc.setColor(Theme.DANGER);
        gc.fill(nPoly);
        // South needle
        Polygon sPoly = new Polygon(new int[]{0, -6, 6}, new int[]{19, 0, 0}, 3);
        gc.setColor(Theme.muted());
        gc.fill(sPoly);

        gc.setFont(Theme.font(Font.BOLD, 9f));
        gc.setColor(Theme.text());
        gc.drawString("N", -3, -20);
        gc.dispose();
    }

    private void drawMiniMap(Graphics2D g2, double[] U, double[] V, double gx0, double gx1, double gy0, double gy1) {
        int mw = 152, mh = 112, mx = getWidth() - mw - 14, my = getHeight() - mh - 14;
        miniMapBounds.setBounds(mx, my, mw, mh);

        g2.setColor(new Color(0, 0, 0, 28));
        g2.fillRoundRect(mx, my + 2, mw, mh, 14, 14);
        g2.setColor(Theme.isDark() ? new Color(19, 31, 56, 232) : new Color(255, 255, 255, 235));
        g2.fillRoundRect(mx, my, mw, mh, 14, 14);
        g2.setColor(Theme.border());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(mx, my, mw, mh, 14, 14);

        g2.setFont(Theme.font(Font.BOLD, 9.5f));
        g2.setColor(Theme.muted());
        g2.drawString("MINI-MAP", mx + 10, my + 15);

        double spanU = Math.max(1, gx1 - gx0), spanV = Math.max(1, gy1 - gy0);
        int pad = 14, topOff = 22;
        double sxM = (mw - pad * 2) / spanU;
        double syM = (mh - pad - topOff) / spanV;

        double[][] edges = campus.edges();
        for (double[] e : edges) {
            int a = (int) e[0], b = (int) e[1];
            int x1 = mx + pad + (int) ((U[a] - gx0) * sxM);
            int y1 = my + topOff + (int) ((V[a] - gy0) * syM);
            int x2 = mx + pad + (int) ((U[b] - gx0) * sxM);
            int y2 = my + topOff + (int) ((V[b] - gy0) * syM);
            boolean onR = isRouteEdge(a, b);
            g2.setColor(onR ? Theme.GOLD : Theme.border());
            g2.setStroke(new BasicStroke(onR ? 2.2f : 1f));
            g2.drawLine(x1, y1, x2, y2);
        }

        miniNodes.clear();
        miniNodeIds.clear();
        for (int i = 0; i < U.length; i++) {
            if (!campus.isActive(i)) continue;
            int px = mx + pad + (int) ((U[i] - gx0) * sxM);
            int py = my + topOff + (int) ((V[i] - gy0) * syM);
            miniNodes.add(new Point(px, py));
            miniNodeIds.add(i);
            Color c = (i == selected) ? SELECTED_COLOR : (contains(route, i) ? ROUTE_COLOR : Theme.NAVY_LIGHT);
            g2.setColor(c);
            g2.fillOval(px - 4, py - 4, 8, 8);
        }
    }

    private void drawHoverTooltip(Graphics2D g2, int id, int mx, int my) {
        String title = campus.nameOf(id);
        List<String> conns = new ArrayList<>();
        for (double[] e : campus.edges()) {
            int a = (int) e[0], b = (int) e[1];
            if (a == id && campus.isActive(b)) conns.add("→ " + campus.nameOf(b) + " (" + fmt(e[2]) + " m)");
            else if (b == id && campus.isActive(a)) conns.add("→ " + campus.nameOf(a) + " (" + fmt(e[2]) + " m)");
        }
        String sub = conns.isEmpty() ? "No connected paths" : conns.size() + " connection" + (conns.size() > 1 ? "s:" : ":");

        Font tf = Theme.font(Font.BOLD, 12.5f);
        Font bf = Theme.font(Font.PLAIN, 11f);
        g2.setFont(tf);
        int maxW = g2.getFontMetrics().stringWidth(title);
        g2.setFont(bf);
        maxW = Math.max(maxW, g2.getFontMetrics().stringWidth(sub));
        int showCount = Math.min(5, conns.size());
        for (int i = 0; i < showCount; i++) {
            maxW = Math.max(maxW, g2.getFontMetrics().stringWidth(conns.get(i)));
        }
        if (conns.size() > showCount) {
            maxW = Math.max(maxW, g2.getFontMetrics().stringWidth("+" + (conns.size() - showCount) + " more..."));
        }

        int w = maxW + 24;
        int h = 46 + (showCount + (conns.size() > showCount ? 1 : 0)) * 15;
        int tx = Math.min(getWidth() - w - 12, mx + 16);
        int ty = Math.max(12, Math.min(getHeight() - h - 12, my - 10));

        g2.setColor(new Color(0, 0, 0, 45));
        g2.fill(new RoundRectangle2D.Float(tx + 2, ty + 3, w, h, 12, 12));
        g2.setColor(Theme.NAVY);
        g2.fill(new RoundRectangle2D.Float(tx, ty, w, h, 12, 12));
        g2.setColor(Theme.GOLD);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Float(tx, ty, w, h, 12, 12));

        g2.setFont(tf);
        g2.setColor(Color.WHITE);
        g2.drawString(title, tx + 12, ty + 20);
        g2.setFont(bf);
        g2.setColor(Theme.GOLD_BRIGHT);
        g2.drawString(sub, tx + 12, ty + 36);
        g2.setColor(new Color(0xDCE6F7));
        int lineY = ty + 52;
        for (int i = 0; i < showCount; i++) {
            g2.drawString(conns.get(i), tx + 12, lineY);
            lineY += 15;
        }
        if (conns.size() > showCount) {
            g2.setColor(new Color(0x9AB0D0));
            g2.drawString("+" + (conns.size() - showCount) + " more...", tx + 12, lineY);
        }
    }

    private boolean isRouteEdge(int a, int b) {
        for (int i = 0; i + 1 < route.length; i++) {
            if ((route[i] == a && route[i + 1] == b) || (route[i] == b && route[i + 1] == a)) return true;
        }
        return false;
    }

    private static boolean contains(int[] arr, int v) { return indexOf(arr, v) >= 0; }

    private static int indexOf(int[] arr, int v) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == v) return i;
        return -1;
    }

    private static String fmt(double d) {
        return (d == Math.rint(d)) ? String.valueOf((long) d) : String.format("%.1f", d);
    }
}
