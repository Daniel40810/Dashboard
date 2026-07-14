package com.dan.dashboard.ui;

import com.dan.dashboard.db.OracleDataHelper;
import com.dan.dashboard.model.DashboardRow;
import com.dan.dashboard.util.DashboardDataHelper;
import com.dan.fframe.FFrame;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * FDashboardFrame v2 — Haupt-Frame des KPI-Dashboards.
 *
 * <p>Neu gegenüber v1:</p>
 * <ul>
 *   <li>{@link FDashboardKpiPanel} (NORTH-TOP): vier animierte KPI-Cards</li>
 *   <li>{@link FDashboardExportButton} im Filter-Strip: CSV-Export</li>
 *   <li>{@link FDashboardDetailOverlay}: Zeilen-Detail-Popup per Tabellenklick</li>
 * </ul>
 *
 * <p>Layout:</p>
 * <pre>
 *   DFrame
 *   └─ componentPane [BorderLayout]
 *      ├─ NORTH  topPanel [BorderLayout]
 *      │          ├─ NORTH  FDashboardKpiPanel     (4 KPI-Cards)
 *      │          └─ SOUTH  FDashboardFilterPanel  (Filter-Strip)
 *      ├─ CENTER JSplitPane
 *      │    ├─ LEFT  FDashboardTablePanel
 *      │    └─ RIGHT FDashboardChartPanel
 *      └─ SOUTH  FDashboardStatusBar
 *
 *   layeredPane (JLayeredPane des DFrame)
 *   └─ POPUP_LAYER  FDashboardDetailOverlay
 * </pre>
 *
 * @author com.dan
 */
public class FDashboardFrame {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL    = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE    = new Color(0x8B, 0x00, 0x24);
    private static final Color PANE_BG = new Color(0x0E, 0x10, 0x1A);

    // ── Swing-Komponenten ────────────────────────────────────────────────────
    private final FFrame                   frame;
    private final FDashboardKpiPanel       kpiPanel;
    private final FDashboardFilterPanel    filterPanel;
    private final FDashboardTablePanel     tablePanel;
    private final FDashboardChartPanel     chartPanel;
    private final FDashboardExportButton   exportButton;
    private final FDashboardDetailOverlay  detailOverlay;
    private final JSplitPane               splitPane;
    private final FDashboardStatusBar      statusBar;

    // ── Daten-Cache ──────────────────────────────────────────────────────────
    private List<DashboardRow> allData = Collections.emptyList();

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardFrame() {
        frame = new FFrame("F-Style KPI-Dashboard");
        frame.setPreferredFrameSize(new Dimension(1320, 900));
        frame.setComponentPaneColor(PANE_BG);
        frame.setTaskbarColors(TEAL, WINE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // ── Komponenten ──────────────────────────────────────────────────────
        kpiPanel      = new FDashboardKpiPanel();
        filterPanel   = new FDashboardFilterPanel();
        exportButton  = new FDashboardExportButton(frame);
        tablePanel    = new FDashboardTablePanel();
        chartPanel    = new FDashboardChartPanel();
        statusBar     = new FDashboardStatusBar();
        detailOverlay = new FDashboardDetailOverlay();

        tablePanel.setTitle("KPI-Datensätze");

        // Export-Button in Filter-Strip einbauen
        filterPanel.addExportButton(exportButton);

        // ── SplitPane ────────────────────────────────────────────────────────
        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                tablePanel, chartPanel);
        splitPane.setOpaque(false);
        splitPane.setDividerLocation(0.55);
        splitPane.setResizeWeight(0.55);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        styleSplitPane();

        // ── NORTH: KPI + Filter übereinander ────────────────────────────────
        JPanel topPanel = new JPanel(new BorderLayout(0, 6));
        topPanel.setOpaque(false);
        topPanel.add(kpiPanel,    BorderLayout.NORTH);
        topPanel.add(filterPanel, BorderLayout.SOUTH);

        // ── Layout in ComponentPane ──────────────────────────────────────────
        JPanel content = frame.getComponentPane();
        content.setLayout(new BorderLayout(0, 6));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(topPanel,  BorderLayout.NORTH);
        content.add(splitPane, BorderLayout.CENTER);
        content.add(statusBar, BorderLayout.SOUTH);

        // ── Detail-Overlay auf LayeredPane ───────────────────────────────────
        frame.getLayeredPane().add(detailOverlay, JLayeredPane.POPUP_LAYER);

        // Overlay muss so groß sein wie der gesamte Frame
        frame.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                detailOverlay.setBounds(0, 0,
                        frame.getWidth(), frame.getHeight());
            }
        });

        // ── Tabellen-Klick → DetailOverlay ───────────────────────────────────
        tablePanel.addRowClickListener(row ->
                detailOverlay.showForRow(row, tablePanel));

        // ── Filter-Listener ──────────────────────────────────────────────────
        filterPanel.addFilterListener(new FDashboardFilterPanel.FilterListener() {
            @Override
            public void onFilterChanged(String category, String status) {
                detailOverlay.dismiss();
                applyLocalFilter(category, status);
            }
            @Override
            public void onRefreshRequested() {
                detailOverlay.dismiss();
                loadDataFromDB();
            }
            @Override
            public void onResetRequested() {
                detailOverlay.dismiss();
                applyLocalFilter(null, null);
            }
        });
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /** Zeigt den Frame und startet den ersten DB-Ladevorgang. */
    public void show() {
        frame.setVisible(true);
        // Nach setVisible: Overlay-Größe initialisieren
        detailOverlay.setBounds(0, 0, frame.getWidth(), frame.getHeight());
        loadDataFromDB();
    }

    public FFrame getFrame() { return frame; }

    // ── Daten laden ──────────────────────────────────────────────────────────

    private void loadDataFromDB() {
        statusBar.setStatus("Lade Daten aus Oracle…", StatusType.LOADING);
        tablePanel.setData(Collections.<DashboardRow>emptyList());
        kpiPanel.setData(Collections.<DashboardRow>emptyList());
        exportButton.setData(null);

        OracleDataHelper.loadAsync(null, new OracleDataHelper.LoadCallback() {
            @Override
            public void onSuccess(List<DashboardRow> data) {
                allData = data;
                filterPanel.populateFromData(data);
                applyLocalFilter(
                        filterPanel.getSelectedCategory(),
                        filterPanel.getSelectedStatus());
                statusBar.setStatus(
                        data.size() + " Datensätze geladen", StatusType.OK);
            }
            @Override
            public void onError(Exception error) {
                statusBar.setStatus(
                        "Fehler: " + error.getMessage(), StatusType.ERROR);
                JOptionPane.showMessageDialog(frame,
                        "Datenbankfehler:\n" + error.getMessage(),
                        "Fehler", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * Lokaler Filter + alle UI-Komponenten aktualisieren.
     * Kein DB-Roundtrip.
     */
    private void applyLocalFilter(String category, String status) {
        List<DashboardRow> filtered =
                DashboardDataHelper.filter(allData, category, status);

        // Tabelle
        tablePanel.setData(filtered);

        // KPI-Cards — zählen hoch mit Animation
        kpiPanel.setData(filtered);

        // Charts
        Map<String, Double> barData =
                DashboardDataHelper.aggregateByCategory(filtered);
        chartPanel.setBarData(barData);

        Map<Integer, Double> lineData =
                DashboardDataHelper.aggregateByQuarter(filtered);
        chartPanel.setLineData(lineData);

        // Export-Button mit aktuellen Daten versorgen
        exportButton.setData(filtered);

        // Status
        String catLabel = category != null ? category : "Alle";
        String stLabel  = status   != null ? status   : "Alle";
        statusBar.setStatus(
                filtered.size() + " Einträge  |  Kategorie: "
                + catLabel + "  |  Status: " + stLabel, StatusType.OK);
    }

    // ── SplitPane-Styling ────────────────────────────────────────────────────

    private void styleSplitPane() {
        splitPane.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setColor(new Color(0x00, 0xB5, 0xAD, 55));
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        g2.dispose();
                    }
                };
            }
        });
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Status-Bar (intern)
    // ══════════════════════════════════════════════════════════════════════════

    enum StatusType { OK, LOADING, ERROR }

    static final class FDashboardStatusBar extends JPanel {

        private static final Color TEAL = new Color(0x00, 0xB5, 0xAD);
        private static final Color WINE = new Color(0x8B, 0x00, 0x24);
        private static final Color BG   = new Color(0x10, 0x13, 0x1E);
        private static final Color RIM  = new Color(140, 200, 255, 55);

        private final JLabel statusLabel;
        private final JLabel dotLabel;

        FDashboardStatusBar() {
            setOpaque(false);
            setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
            setPreferredSize(new Dimension(0, 28));

            dotLabel = new JLabel("●");
            dotLabel.setForeground(TEAL);
            dotLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));

            statusLabel = new JLabel("Bereit");
            statusLabel.setForeground(new Color(0xCF, 0xE9, 0xF2));
            statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

            add(dotLabel);
            add(statusLabel);
        }

        void setStatus(String msg, StatusType type) {
            statusLabel.setText(msg);
            switch (type) {
                case OK:      dotLabel.setForeground(TEAL);                        break;
                case LOADING: dotLabel.setForeground(new Color(0xCC, 0xAA, 0x00)); break;
                case ERROR:   dotLabel.setForeground(WINE);                        break;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(BG);
            g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);
            g2.setColor(RIM);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(2, 2, w - 4, h - 4, 8, 8);
            g2.dispose();
        }
    }
}
