package gui;

import app.Benchmark;
import core.Campus;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

/**
 * Dashboard tab: campus graph statistics (most connected place, longest path,
 * network length) and an interactive Speed Test chart for Benchmark.run().
 */
class DashboardPanel extends JPanel {
    private final Campus campus;
    private final Consumer<String> toast;

    private final JLabel placesVal = new JLabel("-");
    private final JLabel placesSub = new JLabel(" ");
    private final JLabel hubVal = new JLabel("-");
    private final JLabel hubSub = new JLabel(" ");
    private final JLabel diameterVal = new JLabel("-");
    private final JLabel diameterSub = new JLabel(" ");
    private final JLabel networkVal = new JLabel("-");
    private final JLabel networkSub = new JLabel(" ");

    private final JPanel hubsListPanel = new JPanel();
    private final SpeedChartPanel chartPanel = new SpeedChartPanel();
    private final JTextArea rawBenchmarkArea = new JTextArea(5, 40);
    private final JButton runBtn = Theme.button("Run Speed Test (1K / 10K / 50K)", Theme.Kind.GOLD, Theme.Glyph.SPEED);

    DashboardPanel(Campus campus, Consumer<String> toast) {
        this.campus = campus;
        this.toast = toast;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));

        // 1. KPI Grid
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 14));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        kpiGrid.add(kpiCard("CAMPUS NODES & PATHS", placesVal, placesSub, Theme.NAVY_LIGHT));
        kpiGrid.add(kpiCard("MOST CONNECTED PLACE", hubVal, hubSub, Theme.GOLD_DARK));
        kpiGrid.add(kpiCard("LONGEST SHORTEST PATH", diameterVal, diameterSub, Theme.SUCCESS));
        kpiGrid.add(kpiCard("TOTAL NETWORK LENGTH", networkVal, networkSub, Theme.VISITED));
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(kpiGrid);
        root.add(Box.createVerticalStrut(16));

        // 2. Bottom Split: Top Connected Hubs + Speed Test Chart
        JPanel split = new JPanel(new GridLayout(1, 2, 16, 16));
        split.setOpaque(false);
        split.setAlignmentX(Component.LEFT_ALIGNMENT);

        Theme.Card hubsCard = new Theme.Card();
        hubsCard.add(Theme.sectionTitle("TOP CONNECTED PLACES (DEGREE)"));
        hubsListPanel.setLayout(new BoxLayout(hubsListPanel, BoxLayout.Y_AXIS));
        hubsListPanel.setOpaque(false);
        hubsCard.add(hubsListPanel);
        hubsCard.add(Box.createVerticalGlue());
        split.add(hubsCard);

        Theme.Card benchCard = new Theme.Card();
        JPanel benchTop = new JPanel(new BorderLayout(10, 0));
        benchTop.setOpaque(false);
        benchTop.setAlignmentX(Component.LEFT_ALIGNMENT);
        benchTop.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        benchTop.add(Theme.sectionTitle("SEARCH SPEED TEST CHART"), BorderLayout.WEST);
        runBtn.addActionListener(e -> runBenchmark());
        benchTop.add(runBtn, BorderLayout.EAST);
        benchCard.add(benchTop);
        benchCard.add(Box.createVerticalStrut(8));

        chartPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartPanel.setPreferredSize(new Dimension(420, 230));
        benchCard.add(chartPanel);
        benchCard.add(Box.createVerticalStrut(8));

        rawBenchmarkArea.setEditable(false);
        rawBenchmarkArea.setFont(Theme.mono());
        rawBenchmarkArea.setText("Click 'Run Speed Test' to benchmark Linear, Binary & Hash lookup at 1,000 / 10,000 / 50,000 items.");
        rawBenchmarkArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane rawSp = new JScrollPane(rawBenchmarkArea);
        rawSp.setAlignmentX(Component.LEFT_ALIGNMENT);
        rawSp.setPreferredSize(new Dimension(420, 95));
        Theme.styleScroll(rawSp);
        benchCard.add(rawSp);
        split.add(benchCard);

        root.add(split);

        JScrollPane sp = new JScrollPane(root);
        sp.setBorder(null);
        sp.getViewport().setOpaque(false);
        sp.setOpaque(false);
        Theme.styleScroll(sp);
        add(sp, BorderLayout.CENTER);
        refreshStats();
    }

    void refreshTheme() {
        setBackground(Theme.bg());
        rawBenchmarkArea.setBackground(Theme.outputBg());
        rawBenchmarkArea.setForeground(new Color(0xE6ECF7));
        refreshStats();
        repaint();
    }

    private Theme.Card kpiCard(String title, JLabel val, JLabel sub, Color accent) {
        Theme.Card c = new Theme.Card();
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 10.5f));
        t.setForeground(Theme.muted());
        t.setAlignmentX(Component.LEFT_ALIGNMENT);

        val.setFont(Theme.font(Font.BOLD, 22f));
        val.setForeground(accent);
        val.setAlignmentX(Component.LEFT_ALIGNMENT);

        sub.setFont(Theme.font(Font.PLAIN, 11.5f));
        sub.setForeground(Theme.muted());
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        c.add(t);
        c.add(Box.createVerticalStrut(6));
        c.add(val);
        c.add(Box.createVerticalStrut(4));
        c.add(sub);
        return c;
    }

    void refreshStats() {
        int n = campus.locationCount();
        double[][] edges = campus.edges();
        int active = campus.placeCount();
        int pathCount = campus.pathCount();

        placesVal.setText(active + " places");
        placesSub.setText(pathCount + " bidirectional paths");

        int[] deg = new int[n];
        double totalLen = 0;
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());

        for (double[] e : edges) {
            int a = (int) e[0], b = (int) e[1];
            if (a >= 0 && a < n && b >= 0 && b < n && campus.isActive(a) && campus.isActive(b)) {
                deg[a]++;
                deg[b]++;
                totalLen += e[2];
                adj.get(a).add(new int[]{b, (int) Math.round(e[2] * 100)});
                adj.get(b).add(new int[]{a, (int) Math.round(e[2] * 100)});
            }
        }

        // Most connected place
        int bestNode = -1, bestDeg = -1;
        for (int i = 0; i < n; i++) {
            if (campus.isActive(i) && deg[i] > bestDeg) {
                bestDeg = deg[i];
                bestNode = i;
            }
        }
        if (bestNode >= 0) {
            hubVal.setText(campus.nameOf(bestNode));
            hubSub.setText(bestDeg + " direct connections");
        } else {
            hubVal.setText("-");
            hubSub.setText("No active places");
        }

        // Longest shortest path (BFS hop diameter + distance)
        int maxHops = -1, diamA = -1, diamB = -1;
        double diamDist = 0;
        for (int s = 0; s < n; s++) {
            if (!campus.isActive(s)) continue;
            int[] distHops = new int[n];
            double[] distM = new double[n];
            Arrays.fill(distHops, -1);
            Queue<Integer> q = new LinkedList<>();
            distHops[s] = 0;
            q.add(s);
            while (!q.isEmpty()) {
                int u = q.poll();
                if (distHops[u] > maxHops || (distHops[u] == maxHops && distM[u] > diamDist)) {
                    maxHops = distHops[u];
                    diamA = s;
                    diamB = u;
                    diamDist = distM[u];
                }
                for (int[] nb : adj.get(u)) {
                    int v = nb[0];
                    if (distHops[v] == -1) {
                        distHops[v] = distHops[u] + 1;
                        distM[v] = distM[u] + nb[1] / 100.0;
                        q.add(v);
                    }
                }
            }
        }
        if (diamA >= 0 && diamB >= 0 && maxHops > 0) {
            diameterVal.setText(maxHops + " hops (" + Math.round(diamDist) + " m)");
            diameterSub.setText(campus.nameOf(diamA) + " → " + campus.nameOf(diamB));
        } else {
            diameterVal.setText("-");
            diameterSub.setText("Not enough connected nodes");
        }

        double avg = edges.length > 0 ? totalLen / edges.length : 0;
        networkVal.setText(Math.round(totalLen) + " m");
        networkSub.setText(String.format("Avg path: %.1f m", avg));

        // Populate top hubs bar list
        hubsListPanel.removeAll();
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Integer.compare(deg[b], deg[a]));
        int shown = 0;
        int maxD = Math.max(1, bestDeg);
        for (int id : idx) {
            if (!campus.isActive(id)) continue;
            if (shown++ >= 6) break;
            hubsListPanel.add(hubRow(campus.nameOf(id), deg[id], maxD));
            hubsListPanel.add(Box.createVerticalStrut(8));
        }
        hubsListPanel.revalidate();
        hubsListPanel.repaint();
    }

    private JPanel hubRow(String name, int degree, int maxDeg) {
        JPanel p = new JPanel(new BorderLayout(8, 2)) {
            @Override
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                int barY = getHeight() - 7;
                int barW = getWidth() - 4;
                g.setColor(Theme.rowAlt());
                g.fill(new RoundRectangle2D.Float(2, barY, barW, 6, 6, 6));
                int fill = (int) (barW * (degree / (double) maxDeg));
                g.setColor(Theme.GOLD);
                g.fill(new RoundRectangle2D.Float(2, barY, Math.max(6, fill), 6, 6, 6));
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        p.setBorder(BorderFactory.createEmptyBorder(0, 2, 10, 2));

        JLabel nl = new JLabel(name);
        nl.setFont(Theme.BODY_BOLD);
        nl.setForeground(Theme.text());
        JLabel dl = new JLabel(degree + " links");
        dl.setFont(Theme.font(Font.PLAIN, 12f));
        dl.setForeground(Theme.muted());
        p.add(nl, BorderLayout.WEST);
        p.add(dl, BorderLayout.EAST);
        return p;
    }

    private void runBenchmark() {
        runBtn.setEnabled(false);
        rawBenchmarkArea.setText("Running speed test (1,000 / 10,000 / 50,000)... please wait.");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return Benchmark.run();
            }

            @Override
            protected void done() {
                runBtn.setEnabled(true);
                try {
                    String res = get();
                    rawBenchmarkArea.setText(res);
                    rawBenchmarkArea.setCaretPosition(0);
                    chartPanel.parseAndSet(res);
                    toast.accept("Speed test complete!");
                } catch (Exception ex) {
                    rawBenchmarkArea.setText("Speed test failed: " + ex.getMessage());
                    toast.accept("Speed test failed.");
                }
            }
        }.execute();
    }

    /** Custom Java2D grouped bar chart for Linear / Binary / Hash lookup timings. */
    private static class SpeedChartPanel extends JPanel {
        private final String[] sizes = {"1,000", "10,000", "50,000"};
        private final double[][] times = new double[3][3]; // [sizeIdx][algo: 0=Linear,1=Binary,2=Hash]
        private boolean hasData = false;

        SpeedChartPanel() {
            setOpaque(false);
        }

        void parseAndSet(String text) {
            for (double[] row : times) Arrays.fill(row, 0);
            hasData = false;
            String[] lines = text.split("\\R");
            int currentSize = -1;
            Pattern numPat = Pattern.compile("(\\d+(?:\\.\\d+)?)");
            for (String line : lines) {
                String lo = line.toLowerCase();
                if (lo.contains("1,000") || lo.contains("1000")) currentSize = 0;
                else if (lo.contains("10,000") || lo.contains("10000")) currentSize = 1;
                else if (lo.contains("50,000") || lo.contains("50000")) currentSize = 2;

                if (currentSize >= 0) {
                    int algo = -1;
                    if (lo.contains("linear")) algo = 0;
                    else if (lo.contains("binary")) algo = 1;
                    else if (lo.contains("hash")) algo = 2;
                    if (algo >= 0) {
                        Matcher m = numPat.matcher(line);
                        double lastNum = 0;
                        while (m.find()) {
                            lastNum = Double.parseDouble(m.group(1));
                        }
                        if (lastNum > 0) {
                            times[currentSize][algo] = lastNum;
                            hasData = true;
                        }
                    }
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            Theme.aa(g);
            int w = getWidth(), h = getHeight();

            g.setColor(Theme.rowAlt());
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));

            if (!hasData) {
                g.setFont(Theme.BODY);
                g.setColor(Theme.muted());
                String msg = "No speed test data yet — click Run Speed Test above.";
                FontMetrics fm = g.getFontMetrics();
                g.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
                g.dispose();
                return;
            }

            int padL = 48, padR = 16, padT = 32, padB = 34;
            int plotW = Math.max(40, w - padL - padR);
            int plotH = Math.max(40, h - padT - padB);

            double maxVal = 0.001;
            for (double[] row : times) for (double v : row) maxVal = Math.max(maxVal, v);

            // Grid lines
            g.setFont(Theme.font(Font.PLAIN, 10f));
            for (int i = 0; i <= 4; i++) {
                int gy = padT + plotH - (int) (plotH * (i / 4.0));
                g.setColor(Theme.border());
                g.drawLine(padL, gy, padL + plotW, gy);
                g.setColor(Theme.muted());
                g.drawString(String.format("%.1f", maxVal * i / 4.0), 6, gy + 4);
            }

            Color[] cols = {Theme.DANGER, Theme.VISITED, Theme.SUCCESS};
            String[] names = {"Linear", "Binary", "Hash"};

            // Legend
            int lx = padL;
            for (int a = 0; a < 3; a++) {
                g.setColor(cols[a]);
                g.fillRoundRect(lx, 10, 10, 10, 4, 4);
                g.setColor(Theme.text());
                g.drawString(names[a], lx + 14, 19);
                lx += 70;
            }

            // Grouped bars
            int groupW = plotW / 3;
            int barW = Math.max(10, Math.min(26, (groupW - 28) / 3));
            for (int s = 0; s < 3; s++) {
                int gx = padL + s * groupW + (groupW - barW * 3 - 8) / 2;
                for (int a = 0; a < 3; a++) {
                    double v = times[s][a];
                    int bh = (int) Math.round((v / maxVal) * plotH);
                    int bx = gx + a * (barW + 4);
                    int by = padT + plotH - bh;
                    g.setColor(cols[a]);
                    g.fill(new RoundRectangle2D.Float(bx, by, barW, Math.max(2, bh), 4, 4));
                }
                g.setColor(Theme.text());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(sizes[s], padL + s * groupW + (groupW - fm.stringWidth(sizes[s])) / 2, padT + plotH + 18);
            }
            g.dispose();
        }
    }
}
