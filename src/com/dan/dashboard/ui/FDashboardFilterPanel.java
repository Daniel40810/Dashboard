package com.dan.dashboard.ui;

import com.dan.dashboard.model.DashboardRow;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * FDashboardFilterPanel — Filter-Strip für das Dashboard (NORTH-Bereich).
 *
 * @author com.dan
 */
public class FDashboardFilterPanel extends JPanel {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL      = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE      = new Color(0x8B, 0x00, 0x24);
    private static final Color PANEL_BG  = new Color(0x1A, 0x1D, 0x2A);
    private static final Color LABEL_FG  = new Color(0xCF, 0xE9, 0xF2);
    private static final Color GLASS_RIM = new Color(140, 200, 255, 100);
    private static final Color COMBO_BG  = new Color(0x1E, 0x22, 0x32);
    private static final Color COMBO_FG  = new Color(0xEA, 0xFB, 0xFF);

    // ── Callback-Interface ───────────────────────────────────────────────────

    public interface FilterListener {
        void onFilterChanged(String category, String status);
        void onRefreshRequested();
        void onResetRequested();
    }

    // ── Zustand ──────────────────────────────────────────────────────────────

    private final JComboBox<String>     categoryCombo;
    private final JComboBox<String>     statusCombo;
    private final FStripButton          btnRefresh;
    private final FStripButton          btnReset;
    private final List<FilterListener>  listeners = new ArrayList<FilterListener>();

    private static final String ALL_CATEGORIES = "Alle Kategorien";
    private static final String ALL_STATUSES   = "Alle Status";

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardFilterPanel() {
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        setBorder(new EmptyBorder(4, 8, 4, 8));

        add(makeLabel("Kategorie:"));
        categoryCombo = makeCombo(new String[]{ ALL_CATEGORIES });
        add(categoryCombo);

        add(Box.createHorizontalStrut(10));
        add(makeLabel("Status:"));
        statusCombo = makeCombo(new String[]{ ALL_STATUSES, "ACTIVE", "CLOSED" });
        add(statusCombo);

        add(Box.createHorizontalStrut(16));
        btnRefresh = new FStripButton("⟳  Refresh", TEAL, WINE);
        add(btnRefresh);
        btnReset = new FStripButton("✕  Reset",
                new Color(0x2A, 0x2E, 0x44), new Color(0x8B, 0x00, 0x24));
        add(btnReset);

        // Listener verdrahten
        categoryCombo.addItemListener(new ItemListener() {
            @Override public void itemStateChanged(ItemEvent e) {
                if (e.getStateChange() == ItemEvent.SELECTED) fireFilterChanged();
            }
        });
        statusCombo.addItemListener(new ItemListener() {
            @Override public void itemStateChanged(ItemEvent e) {
                if (e.getStateChange() == ItemEvent.SELECTED) fireFilterChanged();
            }
        });
        btnRefresh.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { fireRefreshRequested(); }
        });
        btnReset.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                categoryCombo.setSelectedIndex(0);
                statusCombo.setSelectedIndex(0);
                fireResetRequested();
            }
        });
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /** Fügt Export-Button am rechten Ende ein. */
    public void addExportButton(JButton btn) {
        add(Box.createHorizontalStrut(8));
        add(btn);
    }

    /**
     * Befüllt die Kategorie-Combo aus den geladenen Rows.
     * null- und Leer-Kategorien werden übersprungen.
     */
    public void populateFromData(List<DashboardRow> rows) {
        // Merke aktuelle Selektion VOR dem Model-Tausch
        String currentCat = getSelectedCategory(); // kann null sein — das ist OK

        // Kategorien sammeln (TreeSet: alphabetisch, kein null)
        TreeSet<String> cats = new TreeSet<String>();
        if (rows != null) {
            for (DashboardRow row : rows) {
                if (row.category != null && !row.category.isEmpty()) {
                    cats.add(row.category);
                }
            }
        }

        // Combo neu befüllen
        DefaultComboBoxModel<String> model = new DefaultComboBoxModel<String>();
        model.addElement(ALL_CATEGORIES);
        for (String cat : cats) model.addElement(cat);

        // ItemListener kurz stumm schalten während des Model-Tauschs
        categoryCombo.setModel(model);

        // Vorherige Selektion wiederherstellen — NUR wenn nicht null und enthalten
        if (currentCat != null && cats.contains(currentCat)) {
            categoryCombo.setSelectedItem(currentCat);
        }
        // Sonst bleibt Index 0 (ALL_CATEGORIES) — das ist korrekt
    }

    /** Aktuell gewählte Kategorie — {@code null} wenn "Alle Kategorien". */
    public String getSelectedCategory() {
        Object sel = categoryCombo.getSelectedItem();
        if (sel == null) return null;
        String s = sel.toString();
        return ALL_CATEGORIES.equals(s) ? null : s;
    }

    /** Aktuell gewählter Status — {@code null} wenn "Alle Status". */
    public String getSelectedStatus() {
        Object sel = statusCombo.getSelectedItem();
        if (sel == null) return null;
        String s = sel.toString();
        return ALL_STATUSES.equals(s) ? null : s;
    }

    public void addFilterListener(FilterListener l) { if (l != null) listeners.add(l); }
    public void removeFilterListener(FilterListener l) { listeners.remove(l); }

    /** Setzt beide Combos auf "Alle" zurück, ohne Listener zu feuern. */
    public void resetSilent() {
        categoryCombo.setSelectedIndex(0);
        statusCombo.setSelectedIndex(0);
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(PANEL_BG);
            g2.fill(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 10, 10));
            g2.setPaint(new GradientPaint(0, 0,
                    new Color(0x00, 0xB5, 0xAD, 40), 0, h / 2f,
                    new Color(0x00, 0xB5, 0xAD, 0)));
            g2.fill(new RoundRectangle2D.Float(2, 2, w - 4, h / 2f, 10, 10));
            g2.setColor(GLASS_RIM);
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 10, 10));
        } finally {
            g2.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.height = Math.max(54, d.height);
        return d;
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private void fireFilterChanged() {
        String cat = getSelectedCategory();
        String st  = getSelectedStatus();
        for (FilterListener l : listeners) l.onFilterChanged(cat, st);
    }
    private void fireRefreshRequested() {
        for (FilterListener l : listeners) l.onRefreshRequested();
    }
    private void fireResetRequested() {
        for (FilterListener l : listeners) l.onResetRequested();
    }

    private static JLabel makeLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(LABEL_FG);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return lbl;
    }

    private static JComboBox<String> makeCombo(String[] items) {
        JComboBox<String> combo = new JComboBox<String>(items);
        combo.setBackground(COMBO_BG);
        combo.setForeground(COMBO_FG);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setPreferredSize(new Dimension(170, 28));
        combo.setBorder(BorderFactory.createLineBorder(GLASS_RIM, 1));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list,
                    Object value, int idx, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, value, idx, sel, focus);
                setBackground(sel ? new Color(0x00, 0x50, 0x60) : COMBO_BG);
                setForeground(COMBO_FG);
                setBorder(new EmptyBorder(2, 8, 2, 4));
                return this;
            }
        });
        return combo;
    }

    // ── FStripButton ─────────────────────────────────────────────────────────

    static final class FStripButton extends JButton {

        private final Color colorTop;
        private final Color colorBot;
        private float   hoverP  = 0f;
        private boolean hovered = false;
        private boolean pressed = false;
        private final javax.swing.Timer anim;

        FStripButton(String text, Color top, Color bot) {
            super(text);
            this.colorTop = top;
            this.colorBot = bot;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(new Color(0xEA, 0xFB, 0xFF));
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setPreferredSize(new Dimension(110, 28));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            anim = new javax.swing.Timer(16, new ActionListener() {
                @Override public void actionPerformed(ActionEvent e) {
                    float target = hovered ? 1f : 0f;
                    hoverP += (target - hoverP) * 0.18f;
                    if (Math.abs(target - hoverP) < 0.004f) {
                        hoverP = target;
                        ((javax.swing.Timer) e.getSource()).stop();
                    }
                    repaint();
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    hovered = true;  if (!anim.isRunning()) anim.start();
                }
                @Override public void mouseExited(MouseEvent e) {
                    hovered = false; if (!anim.isRunning()) anim.start();
                }
                @Override public void mousePressed(MouseEvent e)  { pressed = true;  repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                int ofs = pressed ? 1 : 0;
                if (hoverP > 0.01f) {
                    g2.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, 0.3f * hoverP));
                    g2.setColor(Color.BLACK);
                    g2.fill(new RoundRectangle2D.Float(2, 3, w - 2, h - 2, 10, 10));
                    g2.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, 1f));
                }
                float alpha = 0.35f + 0.55f * hoverP;
                g2.setPaint(new GradientPaint(ofs, ofs,
                        withAlpha(colorTop, (int)(255 * alpha)),
                        ofs, h - 2 + ofs,
                        withAlpha(colorBot, (int)(255 * alpha))));
                g2.fill(new RoundRectangle2D.Float(
                        ofs, ofs, w - 2 - ofs, h - 2 - ofs, 10, 10));
                if (hoverP > 0.05f) {
                    g2.setPaint(new GradientPaint(0, 0,
                            new Color(255, 255, 255, (int)(70 * hoverP)),
                            0, h / 2f, new Color(255, 255, 255, 0)));
                    g2.fill(new RoundRectangle2D.Float(
                            ofs, ofs, w - 2 - ofs, h / 2f - ofs, 10, 10));
                }
                g2.setColor(withAlpha(colorTop, (int)(180 * (0.3f + 0.7f * hoverP))));
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new RoundRectangle2D.Float(
                        ofs + 0.5f, ofs + 0.5f, w - 3 - ofs, h - 3 - ofs, 10, 10));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        private static Color withAlpha(Color c, int a) {
            a = Math.max(0, Math.min(255, a));
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
        }
    }
}
