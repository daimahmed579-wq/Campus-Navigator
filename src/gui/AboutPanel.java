package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * About & Help tab explaining IoBM Campus Navigator, algorithms, 3D controls,
 * and keyboard shortcuts.
 */
class AboutPanel extends JPanel {

    private final JPanel root = new JPanel();

    AboutPanel() {
        setLayout(new BorderLayout());
        setOpaque(false);

        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));

        buildContent();

        JScrollPane sp = new JScrollPane(root);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        Theme.styleScroll(sp);
        add(sp, BorderLayout.CENTER);
    }

    void refreshTheme() {
        root.removeAll();
        buildContent();
        root.revalidate();
        root.repaint();
    }

    private void buildContent() {
        boolean dark = Theme.isDark();
        Color primaryText = dark ? Color.WHITE : Theme.text();
        Color goldAccent = dark ? Theme.GOLD : Theme.GOLD_DARK;
        Color secondaryAccent = dark ? new Color(0x8CD0FF) : Theme.NAVY_LIGHT;

        Theme.Card intro = new Theme.Card();
        intro.setAlignmentX(Component.LEFT_ALIGNMENT);
        intro.add(Theme.sectionTitle("ABOUT IOBM CAMPUS NAVIGATOR"));
        intro.add(body("Campus Navigator is an interactive 3D campus wayfinding and data-structures visualizer "
                + "built for the Institute of Business Management (IoBM), Korangi Creek, Karachi."));
        intro.add(Box.createVerticalStrut(6));
        intro.add(body("It demonstrates Breadth-First Search (BFS) for shortest-hop routing, Depth-First Search (DFS) "
                + "for campus exploration, Insertion Sort for A–Z ordering, and Hash Table vs Linear/Binary Search "
                + "performance benchmarking."));
        root.add(intro);
        root.add(Box.createVerticalStrut(14));

        Theme.Card credits = new Theme.Card();
        credits.setAlignmentX(Component.LEFT_ALIGNMENT);
        credits.add(Theme.sectionTitle("PROJECT CREDITS & TEAM"));

        JLabel titleLbl = new JLabel("Campus Navigator");
        titleLbl.setFont(Theme.font(Font.BOLD, 21f));
        titleLbl.setForeground(goldAccent);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        credits.add(titleLbl);
        credits.add(Box.createVerticalStrut(2));

        JLabel sub1Lbl = new JLabel("Designed & Developed by the First Batch of Computer Engineering Students");
        sub1Lbl.setFont(Theme.font(Font.BOLD, 13f));
        sub1Lbl.setForeground(primaryText);
        sub1Lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        credits.add(sub1Lbl);

        JLabel sub2Lbl = new JLabel("3rd Semester, CCSIS, IoBM — 2029");
        sub2Lbl.setFont(Theme.font(Font.BOLD, 12.5f));
        sub2Lbl.setForeground(secondaryAccent);
        sub2Lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        credits.add(sub2Lbl);
        credits.add(Box.createVerticalStrut(10));

        JPanel metaGrid = new JPanel(new GridLayout(1, 2, 16, 8));
        metaGrid.setOpaque(false);
        metaGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel teamCol = new JPanel();
        teamCol.setLayout(new BoxLayout(teamCol, BoxLayout.Y_AXIS));
        teamCol.setOpaque(false);
        JLabel teamHead = new JLabel("Team Members:");
        teamHead.setFont(Theme.font(Font.BOLD, 12.5f));
        teamHead.setForeground(goldAccent);
        teamHead.setAlignmentX(Component.LEFT_ALIGNMENT);
        teamCol.add(teamHead);
        teamCol.add(Box.createVerticalStrut(4));
        for (String member : new String[] {
                "1. Shan Abbas Zaidi",
                "2. Arham Thara",
                "3. Daim Ahmed Khan",
                "4. Dhanesh Kumar"
        }) {
            JLabel mLbl = new JLabel(member);
            mLbl.setFont(Theme.BODY_BOLD);
            mLbl.setForeground(primaryText);
            mLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            teamCol.add(mLbl);
            teamCol.add(Box.createVerticalStrut(2));
        }
        metaGrid.add(teamCol);

        JPanel infoCol = new JPanel();
        infoCol.setLayout(new BoxLayout(infoCol, BoxLayout.Y_AXIS));
        infoCol.setOpaque(false);
        infoCol.add(metaLine("Inaugurated on: ", "5/12/26", goldAccent, primaryText));
        infoCol.add(Box.createVerticalStrut(6));
        infoCol.add(metaLine("Project Guide: ", "Miss Hamna Zahid", secondaryAccent, primaryText));
        metaGrid.add(infoCol);

        credits.add(metaGrid);
        root.add(credits);
        root.add(Box.createVerticalStrut(14));

        JPanel twoCol = new JPanel(new GridLayout(1, 2, 16, 16));
        twoCol.setOpaque(false);
        twoCol.setAlignmentX(Component.LEFT_ALIGNMENT);

        Theme.Card controls = new Theme.Card();
        controls.add(Theme.sectionTitle("3D MAP CONTROLS & FEATURES"));
        controls.add(row("Rotate / Tilt", "Drag anywhere on the map"));
        controls.add(row("Zoom In / Out", "Mouse wheel or + / - buttons"));
        controls.add(row("Reset Camera", "Double-click empty map or click Compass"));
        controls.add(row("Select Building", "Single-click any building or mini-map dot"));
        controls.add(row("Hover Tooltip", "Move cursor over a building to see links"));
        controls.add(row("Drag-to-Move", "Toggle 'Move Places' and drag a building"));
        controls.add(row("Export Route", "Use Export PNG or Export PDF in map toolbar"));
        twoCol.add(controls);

        Theme.Card shortcuts = new Theme.Card();
        shortcuts.add(Theme.sectionTitle("KEYBOARD SHORTCUTS"));
        shortcuts.add(row("Ctrl + F", "Focus autocomplete search box"));
        shortcuts.add(row("Ctrl + R", "Find shortest route (BFS)"));
        shortcuts.add(row("Ctrl + E", "Explore campus from start (DFS)"));
        shortcuts.add(row("Ctrl + M", "Toggle Move Places (drag-to-move)"));
        shortcuts.add(row("Ctrl + T", "Toggle Light / Dark theme"));
        shortcuts.add(row("Ctrl + Z", "Undo last campus edit"));
        shortcuts.add(row("Ctrl + S", "Save campus data to file"));
        shortcuts.add(row("Ctrl + 1 / 2 / 3", "Switch Map / Dashboard / About tabs"));
        twoCol.add(shortcuts);

        root.add(twoCol);
    }

    private JPanel metaLine(String label, String value, Color labelColor, Color valueColor) {
        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 12.5f));
        l.setForeground(labelColor);
        JLabel v = new JLabel(value);
        v.setFont(Theme.BODY_BOLD);
        v.setForeground(valueColor);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private JLabel body(String text) {
        String hex = Theme.isDark() ? "#FFFFFF" : "#1E293B";
        JLabel l = new JLabel("<html><body style='width:680px; color:" + hex + ";'>" + text + "</body></html>");
        l.setFont(Theme.BODY);
        l.setForeground(Theme.isDark() ? Color.WHITE : Theme.text());
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JPanel row(String key, String desc) {
        Color keyColor = Theme.isDark() ? Theme.GOLD : Theme.sectionFg();
        Color descColor = Theme.isDark() ? Color.WHITE : Theme.text();
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        p.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        JLabel k = new JLabel(key);
        k.setFont(Theme.font(Font.BOLD, 12f));
        k.setForeground(keyColor);
        k.setPreferredSize(new Dimension(135, 22));
        JLabel d = new JLabel(desc);
        d.setFont(Theme.BODY);
        d.setForeground(descColor);
        p.add(k, BorderLayout.WEST);
        p.add(d, BorderLayout.CENTER);
        return p;
    }
}