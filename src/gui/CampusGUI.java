package gui;

import app.Benchmark;
import core.Campus;
import core.RouteResult;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * The graphical interface. Separate GUI layer: calls core.Campus and app.Benchmark
 * without modifying any backend logic.
 */
public class CampusGUI extends JFrame {

    private final Campus campus = new Campus();
    private final MapPanel map = new MapPanel(campus);
    private final JComboBox<String> fromBox = new JComboBox<>();
    private final JComboBox<String> toBox = new JComboBox<>();
    private final JTextField lookupField = new JTextField();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> placeList = new JList<>(listModel);
    private final JTextArea output = new JTextArea(6, 40);
    private final JLabel countLabel = new JLabel();
    private boolean refreshing = false;

    // Navigation tabs & views
    private final CardLayout viewCards = new CardLayout();
    private final JPanel mainCardsPanel = new JPanel(viewCards);
    private DashboardPanel dashboardPanel;
    private AboutPanel aboutPanel;
    private final JButton[] navBtns = new JButton[3];
    private int activeTab = 0;

    // Route step cards
    private final JPanel stepCardsStrip = new JPanel();
    private final JLabel routeSummaryBanner = new JLabel("Select From & To and click Find route (BFS) to see step-by-step directions.");
    private final JScrollPane stepCardsScroll = new JScrollPane(stepCardsStrip);
    private final List<String> lastRouteSteps = new ArrayList<>();
    private String lastRouteSummary = "";

    // Toolbar & theme controls
    private Theme.RoundButton themeBtn;
    private Theme.RoundButton moveModeBtn;
    private JButton resetPosBtn;
    private JScrollPane sidebarScroll;
    private JPanel mapToolbar;
    private JPanel outputPanel;
    private JLabel resultsHead;

    // Autocomplete popup
    private final JPopupMenu autoPopup = new JPopupMenu();
    private final DefaultListModel<String> autoModel = new DefaultListModel<>();
    private final JList<String> autoList = new JList<>(autoModel);

    // Non-blocking toast overlay
    private final ToastGlassPane toastPane = new ToastGlassPane();
    private enum ToastKind { INFO, SUCCESS, ERROR }

    public CampusGUI() {
        super("Campus Navigator - IoBM");
        setIconImage(Theme.createAppIcon(64));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                campus.save(Campus.DEFAULT_FILE);
                dispose();
                System.exit(0);
            }
        });

        setGlassPane(toastPane);
        toastPane.setVisible(false);

        getContentPane().setBackground(Theme.bg());
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);

        // Build Map tab view
        JPanel mapView = new JPanel(new BorderLayout());
        mapView.setOpaque(false);
        sidebarScroll = buildSidebar();
        mapView.add(sidebarScroll, BorderLayout.WEST);

        JPanel centerArea = new JPanel(new BorderLayout());
        centerArea.setOpaque(false);
        mapToolbar = buildMapToolbar();
        centerArea.add(mapToolbar, BorderLayout.NORTH);
        centerArea.add(map, BorderLayout.CENTER);
        mapView.add(centerArea, BorderLayout.CENTER);

        outputPanel = buildOutput();
        mapView.add(outputPanel, BorderLayout.SOUTH);

        dashboardPanel = new DashboardPanel(campus, msg -> showToast(msg, ToastKind.INFO));
        aboutPanel = new AboutPanel();

        mainCardsPanel.setOpaque(false);
        mainCardsPanel.add(mapView, "MAP");
        mainCardsPanel.add(dashboardPanel, "DASHBOARD");
        mainCardsPanel.add(aboutPanel, "ABOUT");
        add(mainCardsPanel, BorderLayout.CENTER);

        // Map interactions
        map.setOnPlaceSelected(id -> {
            String name = campus.nameOf(id);
            refreshing = true;
            placeList.setSelectedValue(name, true);
            refreshing = false;
            showToast("Selected: " + name, ToastKind.INFO);
        });
        map.setOnPlaceMoved(() -> resetPosBtn.setVisible(map.hasCustomPositions()));

        setupAutocomplete();
        setupShortcuts();

        String msg = campus.load(Campus.DEFAULT_FILE);
        output.setText(msg);
        refreshAll();
        map.triggerRiseAnimation();

        setMinimumSize(new Dimension(1120, 740));
        pack();
        setLocationRelativeTo(null);
        showToast("Welcome to IoBM Campus Navigator!", ToastKind.SUCCESS);
    }

    // ------------------------------------------------------------------ header
    private JComponent buildHeader() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                g.setPaint(new GradientPaint(0, 0, Theme.NAVY, getWidth(), 0, Theme.NAVY_LIGHT));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.GOLD);
                g.fillRect(0, getHeight() - 3, getWidth(), 3);
                Theme.paintIoBMBadge(g, 18, (getHeight() - 3 - 46) / 2, 46);
                g.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(100, 70));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setBorder(BorderFactory.createEmptyBorder(14, 78, 0, 12));
        JLabel t = new JLabel("Campus Navigator");
        t.setFont(Theme.TITLE);
        t.setForeground(Color.WHITE);
        JLabel s = new JLabel("Institute of Business Management (IoBM), Karachi");
        s.setFont(Theme.SUBTITLE);
        s.setForeground(new Color(0xE9D88F));
        text.add(t);
        text.add(s);
        bar.add(text, BorderLayout.WEST);

        // Center nav tabs
        JPanel navWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 17));
        navWrap.setOpaque(false);
        String[] labels = {"Map", "Dashboard", "About & Help"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            JButton b = navButton(labels[i], i == 0);
            b.addActionListener(e -> switchTab(idx));
            navBtns[i] = b;
            navWrap.add(b);
        }
        bar.add(navWrap, BorderLayout.CENTER);

        // Right controls: places pill + Dark/Light toggle
        countLabel.setFont(Theme.font(Font.BOLD, 12f));
        countLabel.setForeground(Color.WHITE);
        countLabel.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        JPanel pill = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                Theme.paintPill(g, 0, 0, getWidth() - 1, getHeight() - 1,
                        new Color(255, 255, 255, 28), new Color(255, 255, 255, 70));
                g.dispose();
            }
        };
        pill.setOpaque(false);
        pill.add(countLabel);

        themeBtn = new Theme.RoundButton("Dark Mode", Theme.Kind.SECONDARY, Theme.Glyph.MOON);
        themeBtn.setPreferredSize(new Dimension(126, 34));
        themeBtn.addActionListener(e -> toggleTheme());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 16));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(0, 0, 3, 16));
        right.add(pill);
        right.add(themeBtn);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JButton navButton(String text, boolean active) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                boolean sel = Boolean.TRUE.equals(getClientProperty("active"));
                boolean over = getModel().isRollover();
                Color bg = sel ? Theme.GOLD : (over ? new Color(255, 255, 255, 45) : new Color(255, 255, 255, 22));
                g.setColor(bg);
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                g.setColor(sel ? Theme.NAVY : Color.WHITE);
                g.setFont(getFont());
                FontMetrics fm = g.getFontMetrics();
                g.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g.dispose();
            }
        };
        b.putClientProperty("active", active);
        b.setFont(Theme.BODY_BOLD);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(118, 34));
        return b;
    }

    private void switchTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < navBtns.length; i++) {
            navBtns[i].putClientProperty("active", i == idx);
            navBtns[i].repaint();
        }
        if (idx == 0) viewCards.show(mainCardsPanel, "MAP");
        else if (idx == 1) {
            dashboardPanel.refreshStats();
            viewCards.show(mainCardsPanel, "DASHBOARD");
        } else {
            aboutPanel.refreshTheme();
            viewCards.show(mainCardsPanel, "ABOUT");
        }
    }

    private void toggleTheme() {
        Theme.toggleDark();
        themeBtn.setText(Theme.isDark() ? "Light Mode" : "Dark Mode");
        themeBtn.setGlyph(Theme.isDark() ? Theme.Glyph.SUN : Theme.Glyph.MOON);
        getContentPane().setBackground(Theme.bg());
        sidebarScroll.getViewport().setBackground(Theme.bg());
        sidebarScroll.getViewport().getView().setBackground(Theme.bg());
        sidebarScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.border()));
        mapToolbar.setBackground(Theme.card());
        mapToolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()));
        output.setBackground(Theme.outputBg());
        resultsHead.setBackground(Theme.NAVY);
        stepCardsStrip.setBackground(Theme.bg());
        stepCardsScroll.getViewport().setBackground(Theme.bg());
        routeSummaryBanner.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());
        Theme.styleCombo(fromBox);
        Theme.styleCombo(toBox);
        Theme.styleField(lookupField);
        Theme.styleList(placeList);
        Theme.refreshTree(this);
        routeSummaryBanner.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());
        dashboardPanel.refreshTheme();
        aboutPanel.refreshTheme();
        map.repaint();
        showToast(Theme.isDark() ? "Dark theme enabled" : "Light theme enabled", ToastKind.INFO);
    }

    // ------------------------------------------------------------------ map toolbar
    private JPanel buildMapToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bar.setBackground(Theme.card());
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.border()));

        moveModeBtn = new Theme.RoundButton("Move Places: OFF", Theme.Kind.SECONDARY, Theme.Glyph.MOVE);
        moveModeBtn.setPreferredSize(new Dimension(170, 32));
        moveModeBtn.addActionListener(e -> toggleMoveMode());

        resetPosBtn = Theme.button("Reset Layout", Theme.Kind.SECONDARY, Theme.Glyph.UNDO);
        resetPosBtn.setPreferredSize(new Dimension(132, 32));
        resetPosBtn.setVisible(false);
        resetPosBtn.addActionListener(e -> {
            map.resetCustomPositions();
            resetPosBtn.setVisible(false);
            showToast("Building positions reset to default", ToastKind.INFO);
        });

        JButton resetCamBtn = Theme.button("Reset 3D View", Theme.Kind.SECONDARY, Theme.Glyph.RELOAD);
        resetCamBtn.setPreferredSize(new Dimension(142, 32));
        resetCamBtn.addActionListener(e -> map.resetCamera());

        JButton zoomInBtn = Theme.button("+", Theme.Kind.SECONDARY, Theme.Glyph.NONE);
        zoomInBtn.setPreferredSize(new Dimension(40, 32));
        zoomInBtn.setToolTipText("Zoom In");
        zoomInBtn.addActionListener(e -> map.zoomBy(1.18));

        JButton zoomOutBtn = Theme.button("-", Theme.Kind.SECONDARY, Theme.Glyph.NONE);
        zoomOutBtn.setPreferredSize(new Dimension(40, 32));
        zoomOutBtn.setToolTipText("Zoom Out");
        zoomOutBtn.addActionListener(e -> map.zoomBy(0.85));

        JButton exportPngBtn = Theme.button("Export PNG", Theme.Kind.SECONDARY, Theme.Glyph.EXPORT);
        exportPngBtn.setPreferredSize(new Dimension(126, 32));
        exportPngBtn.addActionListener(e -> RouteExporter.exportPNG(map, lastRouteSummary, this,
                m -> showToast(m, m.contains("failed") ? ToastKind.ERROR : ToastKind.SUCCESS)));

        JButton exportPdfBtn = Theme.button("Export PDF", Theme.Kind.PRIMARY, Theme.Glyph.EXPORT);
        exportPdfBtn.setPreferredSize(new Dimension(126, 32));
        exportPdfBtn.addActionListener(e -> RouteExporter.exportPDF(map, lastRouteSummary, lastRouteSteps, this,
                m -> showToast(m, m.contains("failed") ? ToastKind.ERROR : ToastKind.SUCCESS)));

        bar.add(moveModeBtn);
        bar.add(resetPosBtn);
        bar.add(resetCamBtn);
        bar.add(zoomInBtn);
        bar.add(zoomOutBtn);
        bar.add(Box.createHorizontalStrut(8));
        bar.add(exportPngBtn);
        bar.add(exportPdfBtn);
        return bar;
    }

    private void toggleMoveMode() {
        boolean next = !map.isMoveMode();
        map.setMoveMode(next);
        moveModeBtn.setText(next ? "Move Places: ON" : "Move Places: OFF");
        showToast(next ? "Move Mode ON: Drag any building to reposition it" : "Move Mode OFF: Drag rotates 3D camera",
                ToastKind.INFO);
    }

    // ------------------------------------------------------------------ sidebar
    private JScrollPane buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Theme.bg());
        side.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        Theme.styleCombo(fromBox);
        Theme.styleCombo(toBox);
        Theme.styleField(lookupField);

        Theme.Card route = card("FIND A ROUTE");
        route.add(fill(fromBox));
        route.add(Box.createVerticalStrut(6));
        route.add(fill(toBox));
        route.add(Box.createVerticalStrut(10));
        route.add(button("Find route (BFS)", Theme.Kind.GOLD, Theme.Glyph.ROUTE, e -> findRoute()));
        route.add(Box.createVerticalStrut(6));
        route.add(button("Explore from first place (DFS)", Theme.Kind.PRIMARY, Theme.Glyph.EXPLORE, e -> explore()));
        addCard(side, route);

        Theme.Card find = card("FIND A PLACE (AUTOCOMPLETE)");
        lookupField.putClientProperty("JTextField.placeholderText", "Type place name...");
        find.add(fill(lookupField));
        find.add(Box.createVerticalStrut(10));
        find.add(button("Lookup (hash table)", Theme.Kind.PRIMARY, Theme.Glyph.SEARCH, e -> lookup()));
        find.add(Box.createVerticalStrut(6));
        find.add(button("Compare linear / binary / hash", Theme.Kind.SECONDARY, Theme.Glyph.COMPARE, e -> compare()));
        addCard(side, find);

        Theme.Card places = card("PLACES A TO Z (INSERTION SORT)");
        Theme.styleList(placeList);
        placeList.setVisibleRowCount(6);
        placeList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || refreshing) return;
            String name = placeList.getSelectedValue();
            if (name != null) map.select(campus.idOf(name));
        });
        JScrollPane listScroll = new JScrollPane(placeList);
        listScroll.setBorder(BorderFactory.createLineBorder(Theme.border(), 1, true));
        Theme.styleScroll(listScroll);
        listScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        listScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 155));
        places.add(listScroll);
        addCard(side, places);

        Theme.Card edit = card("EDIT THE CAMPUS");
        edit.add(button("Add place", Theme.Kind.SECONDARY, Theme.Glyph.PLUS, e -> addPlace()));
        edit.add(Box.createVerticalStrut(6));
        edit.add(button("Add path", Theme.Kind.SECONDARY, Theme.Glyph.LINK, e -> addPath()));
        edit.add(Box.createVerticalStrut(6));
        edit.add(button("Delete path", Theme.Kind.SECONDARY, Theme.Glyph.UNLINK, e -> deletePath()));
        edit.add(Box.createVerticalStrut(6));
        edit.add(button("Delete place", Theme.Kind.SECONDARY, Theme.Glyph.TRASH, e -> deletePlace()));
        edit.add(Box.createVerticalStrut(6));
        edit.add(button("Undo last change", Theme.Kind.DANGER, Theme.Glyph.UNDO, e -> undo()));
        addCard(side, edit);

        Theme.Card data = card("DATA AND TESTS");
        data.add(button("Save to file", Theme.Kind.SECONDARY, Theme.Glyph.SAVE, e -> {
            String res = campus.save(Campus.DEFAULT_FILE);
            show(res);
            showToast(res, ToastKind.SUCCESS);
        }));
        data.add(Box.createVerticalStrut(6));
        data.add(button("Reload from file", Theme.Kind.SECONDARY, Theme.Glyph.RELOAD, e -> reload()));
        data.add(Box.createVerticalStrut(6));
        data.add(button("Speed test (1K / 10K / 50K)", Theme.Kind.SECONDARY, Theme.Glyph.SPEED, e -> speedTest()));
        side.add(data);

        JScrollPane sp = new JScrollPane(side);
        sp.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.border()));
        sp.getViewport().setBackground(Theme.bg());
        Theme.styleScroll(sp);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setPreferredSize(new Dimension(330, 560));
        return sp;
    }

    // ------------------------------------------------------------------ bottom results + step cards
    private JPanel buildOutput() {
        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);

        resultsHead = new JLabel("ROUTE STEPS & RESULTS");
        resultsHead.setFont(Theme.SECTION);
        resultsHead.setForeground(Theme.GOLD);
        resultsHead.setOpaque(true);
        resultsHead.setBackground(Theme.NAVY);
        resultsHead.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        container.add(resultsHead, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);

        // Step cards strip
        JPanel stepsWrap = new JPanel(new BorderLayout());
        stepsWrap.setOpaque(false);
        routeSummaryBanner.setFont(Theme.BODY_BOLD);
        routeSummaryBanner.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());
        routeSummaryBanner.setBorder(BorderFactory.createEmptyBorder(8, 16, 4, 16));
        stepsWrap.add(routeSummaryBanner, BorderLayout.NORTH);

        stepCardsStrip.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 6));
        stepCardsStrip.setBackground(Theme.bg());
        stepCardsScroll.setBorder(null);
        stepCardsScroll.setPreferredSize(new Dimension(600, 62));
        stepCardsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        Theme.styleScroll(stepCardsScroll);
        stepsWrap.add(stepCardsScroll, BorderLayout.CENTER);
        body.add(stepsWrap, BorderLayout.NORTH);

        // Classic details log below
        output.setEditable(false);
        output.setFont(Theme.mono());
        output.setBackground(Theme.outputBg());
        output.setForeground(new Color(0xE6ECF7));
        output.setCaretColor(Color.WHITE);
        output.setSelectionColor(Theme.NAVY_LIGHT);
        output.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        JScrollPane sp = new JScrollPane(output);
        sp.setBorder(null);
        sp.setPreferredSize(new Dimension(600, 96));
        Theme.styleScroll(sp);
        body.add(sp, BorderLayout.CENTER);

        container.add(body, BorderLayout.CENTER);
        return container;
    }

    private void updateRouteStepCards(RouteResult r) {
        stepCardsStrip.removeAll();
        lastRouteSteps.clear();
        if (r == null || !r.found || r.path == null || r.path.length == 0) {
            lastRouteSummary = "";
            routeSummaryBanner.setText("No active route. Choose From & To and click Find route (BFS).");
            stepCardsStrip.revalidate();
            stepCardsStrip.repaint();
            return;
        }

        double[][] edges = campus.edges();
        double totalMeters = 0;
        StringBuilder pathStr = new StringBuilder();
        for (int i = 0; i < r.path.length; i++) {
            String name = campus.nameOf(r.path[i]);
            if (i > 0) pathStr.append(" → ");
            pathStr.append(name);

            double segDist = 0;
            if (i + 1 < r.path.length) {
                int a = r.path[i], b = r.path[i + 1];
                for (double[] e : edges) {
                    if (((int) e[0] == a && (int) e[1] == b) || ((int) e[0] == b && (int) e[1] == a)) {
                        segDist = e[2];
                        break;
                    }
                }
                totalMeters += segDist;
            }
            String stepText = (i + 1) + ". " + name + (i + 1 < r.path.length ? " (" + fmtDist(segDist) + " m)" : " (Destination)");
            lastRouteSteps.add(stepText);

            final int nodeId = r.path[i];
            boolean isStart = (i == 0), isEnd = (i == r.path.length - 1);
            stepCardsStrip.add(stepCard(i + 1, name, isStart, isEnd, nodeId));
            if (i + 1 < r.path.length) {
                JLabel arrow = new JLabel("→ " + fmtDist(segDist) + " m →");
                arrow.setFont(Theme.font(Font.BOLD, 11.5f));
                arrow.setForeground(Theme.isDark() ? Theme.GOLD : Theme.GOLD_DARK);
                stepCardsStrip.add(arrow);
            }
        }

        int mins = Math.max(1, (int) Math.round(totalMeters / 80.0));
        lastRouteSummary = pathStr + ", " + fmtDist(totalMeters) + " m, about " + mins + " min walk";
        routeSummaryBanner.setText(lastRouteSummary);
        stepCardsStrip.revalidate();
        stepCardsStrip.repaint();
    }

    private JPanel stepCard(int num, String name, boolean isStart, boolean isEnd, int nodeId) {
        Color badgeBg = isStart ? Theme.SUCCESS : (isEnd ? Theme.GOLD : Theme.NAVY);
        Color badgeFg = isEnd ? Theme.NAVY : Color.WHITE;
        JPanel card = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 5)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                g.setColor(Theme.card());
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
                g.setColor(isEnd ? Theme.GOLD : Theme.border());
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 14, 14));
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setToolTipText("Click to highlight " + name + " on map");

        JLabel numLbl = new JLabel(String.valueOf(num)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                g.setColor(badgeBg);
                g.fillOval(0, 0, getWidth(), getHeight());
                g.dispose();
                super.paintComponent(g0);
            }
        };
        numLbl.setHorizontalAlignment(JLabel.CENTER);
        numLbl.setPreferredSize(new Dimension(22, 22));
        numLbl.setFont(Theme.font(Font.BOLD, 11f));
        numLbl.setForeground(badgeFg);

        JLabel nameLbl = new JLabel(name);
        nameLbl.setFont(Theme.BODY_BOLD);
        nameLbl.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());

        card.add(numLbl);
        card.add(nameLbl);
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                map.select(nodeId);
                showToast("Highlighted: " + name, ToastKind.INFO);
            }
        });
        return card;
    }

    // ------------------------------------------------------------------ autocomplete
    private void setupAutocomplete() {
        autoPopup.setFocusable(false);
        autoList.setFont(Theme.BODY);
        autoList.setSelectionBackground(Theme.NAVY);
        autoList.setSelectionForeground(Color.WHITE);
        JScrollPane sp = new JScrollPane(autoList);
        sp.setBorder(BorderFactory.createLineBorder(Theme.border()));
        autoPopup.add(sp);

        autoList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                pickAutocomplete();
            }
        });

        lookupField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateAuto(); }
            @Override public void removeUpdate(DocumentEvent e) { updateAuto(); }
            @Override public void changedUpdate(DocumentEvent e) { updateAuto(); }
        });

        lookupField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DOWN && autoPopup.isVisible()) {
                    int idx = Math.min(autoModel.size() - 1, autoList.getSelectedIndex() + 1);
                    autoList.setSelectedIndex(idx);
                    autoList.ensureIndexIsVisible(idx);
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_UP && autoPopup.isVisible()) {
                    int idx = Math.max(0, autoList.getSelectedIndex() - 1);
                    autoList.setSelectedIndex(idx);
                    autoList.ensureIndexIsVisible(idx);
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    if (autoPopup.isVisible() && autoList.getSelectedIndex() >= 0) {
                        pickAutocomplete();
                    } else {
                        lookup();
                    }
                    autoPopup.setVisible(false);
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    autoPopup.setVisible(false);
                }
            }
        });
    }

    private void updateAuto() {
        String q = lookupField.getText().trim().toLowerCase();
        autoModel.clear();
        if (q.isEmpty()) {
            autoPopup.setVisible(false);
            return;
        }
        for (String name : campus.sortedNames()) {
            if (name.toLowerCase().contains(q)) autoModel.addElement(name);
        }
        if (autoModel.isEmpty()) {
            autoPopup.setVisible(false);
            return;
        }
        autoList.setSelectedIndex(0);
        int rows = Math.min(6, autoModel.size());
        autoPopup.setPopupSize(Math.max(220, lookupField.getWidth()), rows * 26 + 8);
        autoPopup.show(lookupField, 0, lookupField.getHeight());
    }

    private void pickAutocomplete() {
        String sel = autoList.getSelectedValue();
        if (sel != null) {
            lookupField.setText(sel);
            autoPopup.setVisible(false);
            lookup();
        }
    }

    // ------------------------------------------------------------------ keyboard shortcuts
    private void setupShortcuts() {
        JComponent root = getRootPane();
        bind(root, "ctrl F", "focusSearch", () -> {
            switchTab(0);
            lookupField.requestFocusInWindow();
            lookupField.selectAll();
        });
        bind(root, "ctrl R", "findRoute", () -> { switchTab(0); findRoute(); });
        bind(root, "ctrl E", "explore", () -> { switchTab(0); explore(); });
        bind(root, "ctrl M", "toggleMove", () -> { switchTab(0); toggleMoveMode(); });
        bind(root, "ctrl T", "toggleTheme", this::toggleTheme);
        bind(root, "ctrl Z", "undo", this::undo);
        bind(root, "ctrl S", "save", () -> {
            String res = campus.save(Campus.DEFAULT_FILE);
            show(res);
            showToast(res, ToastKind.SUCCESS);
        });
        bind(root, "ctrl 1", "tab1", () -> switchTab(0));
        bind(root, "ctrl 2", "tab2", () -> switchTab(1));
        bind(root, "ctrl 3", "tab3", () -> switchTab(2));
    }

    private void bind(JComponent c, String stroke, String key, Runnable action) {
        c.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), key);
        c.getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
    }

    // ------------------------------------------------------------------ helpers
    private Theme.Card card(String title) {
        Theme.Card c = new Theme.Card();
        c.add(Theme.sectionTitle(title));
        return c;
    }

    private void addCard(JPanel side, Theme.Card c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(c);
        side.add(Box.createVerticalStrut(12));
    }

    private JButton button(String text, Theme.Kind kind, Theme.Glyph glyph, ActionListener action) {
        JButton b = Theme.button(text, kind, glyph);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        b.addActionListener(action);
        return b;
    }

    private Component fill(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        c.setPreferredSize(new Dimension(200, 34));
        return c;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 4));
        p.setBackground(Theme.card());
        return p;
    }

    private JLabel formLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY_BOLD);
        l.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());
        return l;
    }

    // ------------------------------------------------------------------ actions
    private void findRoute() {
        String from = (String) fromBox.getSelectedItem();
        String to = (String) toBox.getSelectedItem();
        if (from == null || to == null) {
            showToast("Choose both places first.", ToastKind.ERROR);
            return;
        }
        RouteResult r = campus.route(from, to);
        if (r.found) {
            map.showRoute(r.path);
            updateRouteStepCards(r);
            showToast("Route found: " + lastRouteSummary, ToastKind.SUCCESS);
        } else {
            map.clearHighlights();
            updateRouteStepCards(null);
            showToast("No route found between " + from + " and " + to, ToastKind.ERROR);
        }
        show(campus.describe(r) + "\n\n" + campus.report());
    }

    private void explore() {
        String from = (String) fromBox.getSelectedItem();
        if (from == null) {
            showToast("Choose the first place (the start).", ToastKind.ERROR);
            return;
        }
        int[] order = campus.explore(from);
        if (order == null) {
            showToast("Unknown place: " + from, ToastKind.ERROR);
            return;
        }
        map.showVisited(order);
        updateRouteStepCards(null);
        StringBuilder sb = new StringBuilder("DFS order from " + from + ":\n");
        for (int i = 0; i < order.length; i++) sb.append(i + 1).append(". ").append(campus.nameOf(order[i])).append("\n");
        show(sb + "\n" + campus.report());
        showToast("Explored " + order.length + " connected places from " + from, ToastKind.INFO);
    }

    private void lookup() {
        String name = lookupField.getText();
        if (name.trim().isEmpty()) {
            showToast("Type a place name first.", ToastKind.ERROR);
            return;
        }
        int id = campus.lookup(name);
        if (id >= 0) {
            String foundName = campus.nameOf(id);
            map.clearHighlights();
            updateRouteStepCards(null);
            map.select(id);
            refreshing = true;
            placeList.setSelectedValue(foundName, true);
            toBox.setSelectedItem(foundName);
            refreshing = false;
            show("Found: " + foundName + " (id " + id + ")\n\n" + campus.report());
            showToast("Found: " + foundName + " (set as destination)", ToastKind.SUCCESS);
        } else {
            map.clearHighlights();
            updateRouteStepCards(null);
            show("Not found: " + name.trim() + "\n\n" + campus.report());
            showToast("Place not found: " + name.trim(), ToastKind.ERROR);
        }
    }

    private void compare() {
        String name = lookupField.getText();
        if (name.trim().isEmpty()) {
            showToast("Type a place name first.", ToastKind.ERROR);
            return;
        }
        show(campus.compareLookups(name));
        showToast("Lookup comparison updated in Results", ToastKind.INFO);
    }

    private void addPlace() {
        JTextField nameField = new JTextField();
        Theme.styleField(nameField);
        JPanel p = formPanel();
        p.add(formLabel("Name of the new place:"));
        p.add(nameField);
        if (JOptionPane.showConfirmDialog(this, p, "Add place", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String name = nameField.getText();
        String err = campus.addLocation(name);
        finish(err, "Place added: " + name.trim());
    }

    private void addPath() {
        if (campus.placeCount() < 2) {
            showToast("You need at least two places.", ToastKind.ERROR);
            return;
        }
        JComboBox<String> a = new JComboBox<>(campus.sortedNames());
        JComboBox<String> b = new JComboBox<>(campus.sortedNames());
        JTextField dist = new JTextField();
        Theme.styleCombo(a); Theme.styleCombo(b); Theme.styleField(dist);
        JPanel p = formPanel();
        p.add(formLabel("From:")); p.add(a);
        p.add(formLabel("To:")); p.add(b);
        p.add(formLabel("Distance in metres:")); p.add(dist);
        if (JOptionPane.showConfirmDialog(this, p, "Add path", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        double d;
        try {
            d = Double.parseDouble(dist.getText().trim());
        } catch (NumberFormatException ex) {
            showToast("Distance must be a number, e.g. 45.5", ToastKind.ERROR);
            return;
        }
        finish(campus.addPath((String) a.getSelectedItem(), (String) b.getSelectedItem(), d), "Path added.");
    }

    private void deletePath() {
        if (campus.placeCount() < 2) {
            showToast("You need at least two places.", ToastKind.ERROR);
            return;
        }
        JComboBox<String> a = new JComboBox<>(campus.sortedNames());
        JComboBox<String> b = new JComboBox<>(campus.sortedNames());
        Theme.styleCombo(a); Theme.styleCombo(b);
        JPanel p = formPanel();
        p.add(formLabel("Delete a path between:")); p.add(a);
        p.add(formLabel("and:")); p.add(b);
        if (JOptionPane.showConfirmDialog(this, p, "Delete path", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        finish(campus.removePath((String) a.getSelectedItem(), (String) b.getSelectedItem()), "Path deleted.");
    }

    private void deletePlace() {
        String[] names = campus.sortedNames();
        if (names.length == 0) {
            showToast("There are no places.", ToastKind.ERROR);
            return;
        }
        JComboBox<String> box = new JComboBox<>(names);
        Theme.styleCombo(box);
        JPanel p = formPanel();
        p.add(formLabel("Place to delete (its paths are deleted too):"));
        p.add(box);
        if (JOptionPane.showConfirmDialog(this, p, "Delete place", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String choice = (String) box.getSelectedItem();
        finish(campus.removeLocation(choice), "Place deleted: " + choice);
    }

    private void undo() {
        String msg = campus.undo();
        map.clearHighlights();
        updateRouteStepCards(null);
        refreshAll();
        show(msg);
        showToast(msg, ToastKind.INFO);
    }

    private void reload() {
        String msg = campus.load(Campus.DEFAULT_FILE);
        map.clearHighlights();
        updateRouteStepCards(null);
        refreshAll();
        map.triggerRiseAnimation();
        show(msg);
        showToast("Campus reloaded from file", ToastKind.SUCCESS);
    }

    private void speedTest() {
        show("Running the speed test (a few seconds)...");
        showToast("Running speed test...", ToastKind.INFO);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() { return Benchmark.run(); }

            @Override
            protected void done() {
                try {
                    show(get());
                    showToast("Speed test complete!", ToastKind.SUCCESS);
                } catch (Exception ex) {
                    show("Speed test failed: " + ex.getMessage());
                    showToast("Speed test failed", ToastKind.ERROR);
                }
            }
        }.execute();
    }

    private void finish(String err, String okMessage) {
        if (err != null) {
            show(err);
            showToast(err, ToastKind.ERROR);
            return;
        }
        map.clearHighlights();
        updateRouteStepCards(null);
        refreshAll();
        show(okMessage);
        showToast(okMessage, ToastKind.SUCCESS);
    }

    private void show(String text) {
        output.setText(text);
        output.setCaretPosition(0);
    }

    private void refreshAll() {
        refreshing = true;
        String oldFrom = (String) fromBox.getSelectedItem();
        String oldTo = (String) toBox.getSelectedItem();
        String[] names = campus.sortedNames();
        fromBox.removeAllItems();
        toBox.removeAllItems();
        listModel.clear();
        for (String n : names) {
            fromBox.addItem(n);
            toBox.addItem(n);
            listModel.addElement(n);
        }
        if (oldFrom != null && campus.idOf(oldFrom) >= 0) fromBox.setSelectedItem(oldFrom);
        if (oldTo != null && campus.idOf(oldTo) >= 0) toBox.setSelectedItem(oldTo);
        else if (names.length > 1) toBox.setSelectedIndex(1);
        countLabel.setText(campus.placeCount() + " places, " + campus.pathCount() + " paths");
        refreshing = false;
        if (dashboardPanel != null && activeTab == 1) dashboardPanel.refreshStats();
        map.repaint();
    }

    private static String fmtDist(double d) {
        return (d == Math.rint(d)) ? String.valueOf((long) d) : String.format("%.1f", d);
    }

    // ------------------------------------------------------------------ Toast overlay
    private void showToast(String message, ToastKind kind) {
        toastPane.display(message, kind);
    }

    private static class ToastGlassPane extends JComponent {
        private String msg = "";
        private ToastKind kind = ToastKind.INFO;
        private float alpha = 0f;
        private int hold = 0;
        private final Timer timer;

        ToastGlassPane() {
            setOpaque(false);
            timer = new Timer(25, e -> {
                if (hold > 0) {
                    hold--;
                } else {
                    alpha -= 0.08f;
                    if (alpha <= 0f) {
                        alpha = 0f;
                        ((Timer) e.getSource()).stop();
                        setVisible(false);
                    }
                }
                repaint();
            });
        }

        void display(String message, ToastKind kind) {
            this.msg = message;
            this.kind = kind;
            this.alpha = 1f;
            this.hold = 85; // ~2.1 seconds
            setVisible(true);
            timer.restart();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            if (alpha <= 0.01f || msg == null || msg.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0.create();
            Theme.aa(g);
            Theme.setAlpha(g, alpha);
            g.setFont(Theme.BODY_BOLD);
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(msg);
            int w = Math.min(getWidth() - 40, tw + 36);
            int h = 38;
            int x = (getWidth() - w) / 2;
            int y = getHeight() - h - 22;

            Color bg = kind == ToastKind.SUCCESS ? Theme.SUCCESS
                    : (kind == ToastKind.ERROR ? Theme.DANGER : Theme.NAVY);

            g.setColor(new Color(0, 0, 0, 55));
            g.fill(new RoundRectangle2D.Float(x + 1, y + 3, w, h, h, h));
            g.setColor(bg);
            g.fill(new RoundRectangle2D.Float(x, y, w, h, h, h));
            g.setColor(new Color(255, 255, 255, 90));
            g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, h, h));

            g.setColor(Color.WHITE);
            g.drawString(msg, x + (w - tw) / 2, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ main
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            Theme.install();
        } catch (Exception ignored) { }

        SwingUtilities.invokeLater(() -> new SplashScreen(() -> {
            CampusGUI gui = new CampusGUI();
            gui.setVisible(true);
        }));
    }
}
