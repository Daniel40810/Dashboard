package com.dan.dashboard.ui;

import com.dan.dashboard.model.DashboardRow;
import com.dan.dashboard.sort.DashboardRowComparator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FDashboardTablePanel — Tabellen-Panel im ReagenzglasBar-Stil.
 *
 * <p>Zeigt eine Liste von {@link DashboardRow}-Objekten in einer
 * angepassten {@link JTable} an. Header-Klick sortiert via
 * {@link DashboardRowComparator}. Enthält einen eigenen Glas-Rahmen,
 * alternierende Zeilen und einen farbigen Status-Renderer.</p>
 *
 * @author com.dan
 */
public class FDashboardTablePanel extends JPanel {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL       = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE       = new Color(0x8B, 0x00, 0x24);
    private static final Color BG_DARK    = new Color(0x12, 0x14, 0x1E);
    private static final Color BG_ALT     = new Color(0x1A, 0x1D, 0x2A);
    private static final Color HEADER_BG  = new Color(0x0D, 0x2A, 0x30);
    private static final Color GRID_COLOR = new Color(0x25, 0x30, 0x45);
    private static final Color SEL_BG     = new Color(0x00, 0x50, 0x60, 180);
    private static final Color FG_MAIN    = new Color(0xCF, 0xE9, 0xF2);
    private static final Color FG_DIM     = new Color(0x80, 0xA0, 0xB0);
    private static final Color GLASS_RIM  = new Color(140, 200, 255, 80);
    private static final Color ACTIVE_FG  = new Color(0x00, 0xCC, 0xAA);
    private static final Color CLOSED_FG  = new Color(0xAA, 0x44, 0x44);

    // ── Instanz-Felder ───────────────────────────────────────────────────────
    private final JTable          table;
    private final DefaultTableModel tableModel;
    private final JScrollPane     scroll;
    private final JLabel          titleLabel;

    private List<DashboardRow>    currentData  = new ArrayList<>();
    private int                   sortColumn   = -1;
    private boolean               sortAscending = true;

    // ── Row-Click-Listener ────────────────────────────────────────────────────

    /** Callback wenn der User auf eine Tabellenzeile klickt. */
    public interface RowClickListener {
        void onRowClicked(DashboardRow row);
    }

    private final List<RowClickListener> rowClickListeners = new ArrayList<>();

    public void addRowClickListener(RowClickListener l) {
        if (l != null) rowClickListeners.add(l);
    }

    private void fireRowClicked(DashboardRow row) {
        for (RowClickListener l : rowClickListeners) l.onRowClicked(row);
    }

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardTablePanel() {
        setLayout(new BorderLayout(0, 0));
        setOpaque(false);

        // Titel
        titleLabel = new JLabel("  Datensätze");
        titleLabel.setForeground(TEAL);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleLabel.setBorder(new EmptyBorder(8, 10, 4, 0));
        add(titleLabel, BorderLayout.NORTH);

        // Table-Model: nicht editierbar
        tableModel = new DefaultTableModel(DashboardRow.columnNames(), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        styleTable();

        // Spalten-Klick → Sortierung
        table.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int col = table.getColumnModel().getColumnIndexAtX(e.getX());
                if (col < 0 || col >= 5) return;
                if (col == sortColumn) {
                    sortAscending = !sortAscending;
                } else {
                    sortColumn = col;
                    sortAscending = true;
                }
                applySortAndRefresh();
            }
        });

        // Zeilen-Klick → RowClickListener feuern
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0 || row >= currentData.size()) return;
                fireRowClicked(currentData.get(row));
            }
        });

        scroll = new JScrollPane(table);
        styleScrollPane();
        add(scroll, BorderLayout.CENTER);

        // Zeilen-Anzahl Label (SOUTH)
        JLabel countLabel = new JLabel(" ");
        countLabel.setName("countLabel");
        countLabel.setForeground(FG_DIM);
        countLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        countLabel.setBorder(new EmptyBorder(3, 10, 5, 0));
        add(countLabel, BorderLayout.SOUTH);
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /**
     * Setzt den anzuzeigenden Datensatz und aktualisiert die Tabelle.
     * Muss auf dem EDT aufgerufen werden.
     */
    public void setData(List<DashboardRow> rows) {
        currentData = (rows == null) ? new ArrayList<DashboardRow>() : new ArrayList<>(rows);
        applySortAndRefresh();
    }

    /** Gibt die aktuell angezeigte (und sortierte) Liste zurück. */
    public List<DashboardRow> getData() {
        return Collections.unmodifiableList(currentData);
    }

    /** Setzt den Panel-Titel. */
    public void setTitle(String title) {
        titleLabel.setText("  " + title);
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            // Glas-Panel
            g2.setColor(BG_DARK);
            g2.fill(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 12, 12));

            // Türkis-Shimmer oben
            g2.setPaint(new GradientPaint(0, 0,
                    new Color(0x00, 0xB5, 0xAD, 30),
                    0, 40f,
                    new Color(0x00, 0xB5, 0xAD, 0)));
            g2.fill(new RoundRectangle2D.Float(2, 2, w - 4, 40, 12, 12));

            // Glasrand
            g2.setColor(GLASS_RIM);
            g2.setStroke(new BasicStroke(1.0f));
            g2.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 12, 12));
        } finally {
            g2.dispose();
        }
    }

    // ── Private Hilfsmethoden ─────────────────────────────────────────────────

    private void applySortAndRefresh() {
        if (sortColumn >= 0 && sortColumn <= 4) {
            DashboardRowComparator cmp =
                    DashboardRowComparator.forColumn(sortColumn, sortAscending);
            Collections.sort(currentData, cmp);
        }
        rebuildTableModel();
        updateCountLabel();
    }

    private void rebuildTableModel() {
        tableModel.setRowCount(0);
        for (DashboardRow row : currentData) {
            tableModel.addRow(row.toTableRow());
        }
    }

    private void updateCountLabel() {
        Component south = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        if (south instanceof JLabel) {
            String sortInfo = sortColumn >= 0
                    ? "  ↕ " + DashboardRow.columnNames()[sortColumn]
                            + (sortAscending ? " ↑" : " ↓")
                    : "";
            ((JLabel) south).setText(
                    "  " + currentData.size() + " Einträge" + sortInfo);
        }
    }

    private void styleTable() {
        table.setBackground(BG_DARK);
        table.setForeground(FG_MAIN);
        table.setSelectionBackground(SEL_BG);
        table.setSelectionForeground(Color.WHITE);
        table.setGridColor(GRID_COLOR);
        table.setRowHeight(26);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setShowVerticalLines(true);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(1, 1));

        // Header
        JTableHeader header = table.getTableHeader();
        header.setBackground(HEADER_BG);
        header.setForeground(TEAL);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 32));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TEAL));

        // Spalten-Breiten
        table.getColumnModel().getColumn(0).setPreferredWidth(45);   // ID
        table.getColumnModel().getColumn(1).setPreferredWidth(140);  // Kategorie
        table.getColumnModel().getColumn(2).setPreferredWidth(90);   // Wert
        table.getColumnModel().getColumn(3).setPreferredWidth(120);  // Timestamp
        table.getColumnModel().getColumn(4).setPreferredWidth(70);   // Status

        // Renderer: alternierend + Status-Farbgebung
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                if (!selected) {
                    setBackground(row % 2 == 0 ? BG_DARK : BG_ALT);
                    // Status-Spalte einfärben
                    if (col == 4) {
                        String v = value == null ? "" : value.toString();
                        setForeground("ACTIVE".equals(v) ? ACTIVE_FG : CLOSED_FG);
                    } else {
                        setForeground(col == 0 ? FG_DIM : FG_MAIN);
                    }
                } else {
                    setBackground(SEL_BG);
                    setForeground(Color.WHITE);
                }
                setBorder(new EmptyBorder(0, 8, 0, 4));
                return this;
            }
        };
        for (int i = 0; i < 5; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        // Wert-Spalte rechtsbündig
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focus, row, col);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setBackground(selected ? SEL_BG : (row % 2 == 0 ? BG_DARK : BG_ALT));
                setForeground(selected ? Color.WHITE : new Color(0xA0, 0xD8, 0xFF));
                setBorder(new EmptyBorder(0, 4, 0, 8));
                return this;
            }
        };
        table.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
    }

    private void styleScrollPane() {
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setBackground(BG_DARK);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 6, 6, 6));
        scroll.setBackground(BG_DARK);

        // Scrollbar-Styling
        scroll.getVerticalScrollBar().setBackground(BG_DARK);
        scroll.getHorizontalScrollBar().setBackground(BG_DARK);
    }
}
