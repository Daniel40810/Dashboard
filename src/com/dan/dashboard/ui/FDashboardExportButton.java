package com.dan.dashboard.ui;

import com.dan.dashboard.model.DashboardRow;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.List;

/**
 * FDashboardExportButton — CSV-Export der aktuell gefilterten {@link DashboardRow}-Liste.
 *
 * <p>Öffnet einen {@link JFileChooser}, schreibt UTF-8-BOM-CSV (Excel-kompatibel)
 * und zeigt Erfolg/Fehler als {@link JOptionPane}. Alle Felder aus
 * {@link DashboardRow#toTableRow()} werden exportiert plus die Spalte
 * {@code metric_name} falls gewünscht.</p>
 *
 * <p>Nutzung:</p>
 * <pre>
 *   FDashboardExportButton exportBtn = new FDashboardExportButton(parentFrame);
 *   filterPanel.add(exportBtn);
 *
 *   // Bei Filter-Änderung:
 *   exportBtn.setData(filteredRows);
 * </pre>
 *
 * @author com.dan
 */
public class FDashboardExportButton extends JButton {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color COLOR_TOP = new Color(0x20, 0x70, 0x50);
    private static final Color COLOR_BOT = new Color(0x00, 0x40, 0x28);
    private static final Color RIM       = new Color(0x00, 0xCC, 0x88, 180);

    // ── Zustand ──────────────────────────────────────────────────────────────
    private List<DashboardRow> currentData = null;
    private final Component    parentFrame;
    private float hoverP  = 0f;
    private boolean hovered  = false;
    private boolean pressed  = false;
    private final javax.swing.Timer hoverAnim;

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardExportButton(Component parent) {
        super("↓  Export CSV");
        this.parentFrame = parent;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(new Color(0xC0, 0xF0, 0xD8));
        setFont(new Font("Segoe UI", Font.BOLD, 12));
        setPreferredSize(new Dimension(120, 28));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setEnabled(false); // erst aktiv wenn Daten vorhanden

        hoverAnim = new javax.swing.Timer(16, e -> {
            float target = hovered ? 1f : 0f;
            hoverP += (target - hoverP) * 0.18f;
            if (Math.abs(target - hoverP) < 0.004f) {
                hoverP = target;
                ((javax.swing.Timer) e.getSource()).stop();
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!isEnabled()) return;
                hovered = true;
                if (!hoverAnim.isRunning()) hoverAnim.start();
            }
            @Override public void mouseExited(MouseEvent e) {
                hovered = false;
                if (!hoverAnim.isRunning()) hoverAnim.start();
            }
            @Override public void mousePressed(MouseEvent e) { pressed = true;  repaint(); }
            @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
        });

        addActionListener(e -> doExport());
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /**
     * Setzt die zu exportierende Datenliste.
     * Aktiviert den Button automatisch wenn die Liste nicht leer ist.
     */
    public void setData(List<DashboardRow> rows) {
        this.currentData = rows;
        boolean hasData = (rows != null && !rows.isEmpty());
        setEnabled(hasData);
        setForeground(hasData
                ? new Color(0xC0, 0xF0, 0xD8)
                : new Color(0x50, 0x70, 0x60));
    }

    // ── Export-Logik ─────────────────────────────────────────────────────────

    private void doExport() {
        if (currentData == null || currentData.isEmpty()) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("CSV exportieren");
        chooser.setSelectedFile(new File("dashboard_export.csv"));
        chooser.setFileFilter(
                new FileNameExtensionFilter("CSV-Dateien (*.csv)", "csv"));

        int result = chooser.showSaveDialog(parentFrame);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getAbsolutePath() + ".csv");
        }

        final File exportFile = file;

        // Export auf Hintergrund-Thread — Datei-I/O nicht auf EDT
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                writecsv(exportFile, currentData);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get(); // Exception weiterwerfen falls vorhanden
                    JOptionPane.showMessageDialog(
                            parentFrame,
                            currentData.size() + " Datensätze exportiert nach:\n"
                                    + exportFile.getAbsolutePath(),
                            "Export erfolgreich",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            parentFrame,
                            "Export fehlgeschlagen:\n" + ex.getMessage(),
                            "Export-Fehler",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    /**
     * Schreibt CSV mit UTF-8-BOM (Excel öffnet Umlaute korrekt).
     * Trennzeichen: Semikolon (deutscher Excel-Standard).
     */
    private static void writecsv(File file, List<DashboardRow> rows) throws Exception {
        BufferedWriter bw = null;
        try {
            FileOutputStream fos = new FileOutputStream(file);
            // UTF-8 BOM für Excel-Kompatibilität
            fos.write(new byte[]{(byte)0xEF, (byte)0xBB, (byte)0xBF});
            bw = new BufferedWriter(new OutputStreamWriter(fos, "UTF-8"));

            // Header
            String[] cols = DashboardRow.columnNames();
            StringBuilder header = new StringBuilder();
            for (int i = 0; i < cols.length; i++) {
                if (i > 0) header.append(';');
                header.append(csvEscape(cols[i]));
            }
            bw.write(header.toString());
            bw.newLine();

            // Datenzeilen
            for (DashboardRow row : rows) {
                Object[] cells = row.toTableRow();
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < cells.length; i++) {
                    if (i > 0) line.append(';');
                    line.append(csvEscape(cells[i] == null ? "" : cells[i].toString()));
                }
                bw.write(line.toString());
                bw.newLine();
            }
            bw.flush();
        } finally {
            if (bw != null) {
                try { bw.close(); } catch (Exception ignored) {}
            }
        }
    }

    /** Umschließt Felder mit Anführungszeichen wenn nötig, escaped interne Zeichen. */
    private static String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(";") || value.contains("\"")
                || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int ofs = pressed ? 1 : 0;

            if (isEnabled()) {
                // Schatten
                if (hoverP > 0.01f) {
                    g2.setComposite(AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER, 0.3f * hoverP));
                    g2.setColor(Color.BLACK);
                    g2.fill(new RoundRectangle2D.Float(2, 3, w - 2, h - 2, 10, 10));
                    g2.setComposite(AlphaComposite.SrcOver);
                }

                // Hintergrund
                float alpha = 0.30f + 0.55f * hoverP;
                Color top = withAlpha(COLOR_TOP, (int)(255 * alpha));
                Color bot = withAlpha(COLOR_BOT, (int)(255 * alpha));
                g2.setPaint(new GradientPaint(ofs, ofs, top, ofs, h - 2 + ofs, bot));
                g2.fill(new RoundRectangle2D.Float(
                        ofs, ofs, w - 2 - ofs, h - 2 - ofs, 10, 10));

                // Glanz
                g2.setPaint(new GradientPaint(0, 0,
                        new Color(255, 255, 255, (int)(60 * hoverP)),
                        0, h / 2f, new Color(255, 255, 255, 0)));
                g2.fill(new RoundRectangle2D.Float(
                        ofs, ofs, w - 2 - ofs, h / 2f - ofs, 10, 10));

                // Rand
                g2.setColor(withAlpha(RIM, (int)(120 + 80 * hoverP)));
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new RoundRectangle2D.Float(
                        ofs + 0.5f, ofs + 0.5f, w - 3 - ofs, h - 3 - ofs, 10, 10));
            } else {
                // Disabled-Zustand: ausgeblendet
                g2.setColor(new Color(0x1A, 0x1E, 0x2C));
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 10, 10));
                g2.setColor(new Color(0x30, 0x40, 0x38));
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 10, 10));
            }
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
