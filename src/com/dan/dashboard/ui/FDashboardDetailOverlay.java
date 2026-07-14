package com.dan.dashboard.ui;

import com.dan.dashboard.model.DashboardRow;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * FDashboardDetailOverlay — Glas-Detail-Card für angeklickte Tabellenzeilen.
 *
 * <h2>Animations-Architektur (kein setVisible-Override)</h2>
 * <p>Die Klasse überschreibt NICHT {@code setVisible()}. Der Sichtbarkeits-
 * Lebenszyklus wird ausschließlich über zwei Zustände gesteuert:</p>
 * <ul>
 *   <li>{@code visible == true}: Overlay wird per {@link #showForRow} eingeblendet.
 *       Der Frame ruft einmalig {@code super.setVisible(true)} und danach nie mehr.</li>
 *   <li>{@code visible == false}: {@link #dismiss()} startet die Ausblend-Animation.
 *       Erst wenn {@code animAlpha < 0.02f} ruft der Timer-Callback einmalig
 *       {@code super.setVisible(false)} und stoppt sich selbst.</li>
 * </ul>
 * <p>Dadurch gibt es keine Rekursion und keinen NPE durch vorzeitige
 * {@code setVisible}-Aufrufe im Konstruktor.</p>
 *
 * <h2>Integration</h2>
 * <pre>
 *   // Im Frame-Konstruktor (einmalig):
 *   FDashboardDetailOverlay overlay = new FDashboardDetailOverlay();
 *   frame.getLayeredPane().add(overlay, JLayeredPane.POPUP_LAYER);
 *   // KEIN setVisible(false) hier nötig — Overlay startet unsichtbar (alpha=0)
 *
 *   // Bei Tabellenzeilen-Klick:
 *   overlay.showForRow(row, tablePanel);
 *
 *   // Schließen (z.B. bei Filter-Änderung):
 *   overlay.dismiss();
 * </pre>
 *
 * @author com.dan
 */
public class FDashboardDetailOverlay extends JPanel {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL      = new Color(0x00, 0xB5, 0xAD);
    private static final Color PANEL_BG  = new Color(0x0E, 0x14, 0x22, 230);
    private static final Color RIM       = new Color(0x00, 0xB5, 0xAD, 160);
    private static final Color LABEL_FG  = new Color(0x70, 0xA0, 0xB8);
    private static final Color VALUE_FG  = new Color(0xEA, 0xFB, 0xFF);
    private static final Color ACTIVE_FG = new Color(0x00, 0xCC, 0xAA);
    private static final Color CLOSED_FG = new Color(0xCC, 0x55, 0x55);
    private static final Color SEP       = new Color(0x20, 0x35, 0x45);

    // ── Card-Größe ───────────────────────────────────────────────────────────
    private static final int CARD_W = 340;
    private static final int CARD_H = 295;

    // ── Animations-State ─────────────────────────────────────────────────────
    // Beide Felder werden ausschließlich im Timer-Callback und auf dem EDT geändert.
    private float   animAlpha = 0f;   // 0 = unsichtbar, 1 = voll sichtbar
    private float   animScale = 0.88f;
    private boolean animIn    = false; // true = einblenden, false = ausblenden

    // Gespeicherte Card-Position (für paintComponent und Hit-Test)
    private int cardX = 0;
    private int cardY = 0;

    // ── Daten ────────────────────────────────────────────────────────────────
    private DashboardRow currentRow = null;

    // ── Timer ────────────────────────────────────────────────────────────────
    // Wird im Konstruktor erstellt und läuft on-demand.
    private final javax.swing.Timer animTimer;

    // ── Schließen-Button ─────────────────────────────────────────────────────
    private final JButton btnClose;

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardDetailOverlay() {
        // Kein setOpaque(true) — wir malen den Backdrop selbst.
        super.setOpaque(false);
        setLayout(null);

        // ── Timer anlegen ────────────────────────────────────────────────────
        // Der Timer läuft nur wenn tatsächlich animiert wird.
        // Im Callback wird NIEMALS hide()/dismiss() oder setVisible() aufgerufen —
        // nur direkt super.setVisible(false) wenn Alpha < Schwellwert.
        animTimer = new javax.swing.Timer(14, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (animIn) {
                    // Einblenden
                    animAlpha += (1f - animAlpha) * 0.22f;
                    animScale += (1f - animScale) * 0.22f;
                    if (animAlpha >= 0.97f) {
                        animAlpha = 1f;
                        animScale = 1f;
                        animTimer.stop();
                    }
                } else {
                    // Ausblenden
                    animAlpha += (0f - animAlpha) * 0.28f;
                    animScale += (0.88f - animScale) * 0.28f;
                    if (animAlpha <= 0.02f) {
                        animAlpha = 0f;
                        animScale = 0.88f;
                        animTimer.stop();
                        // Erst jetzt — nach vollständiger Animation — unsichtbar machen
                        FDashboardDetailOverlay.super.setVisible(false);
                        return; // kein repaint mehr nötig
                    }
                }
                repaint();
            }
        });

        // ── Schließen-Button ─────────────────────────────────────────────────
        btnClose = new JButton("✕");
        btnClose.setOpaque(false);
        btnClose.setContentAreaFilled(false);
        btnClose.setBorderPainted(false);
        btnClose.setFocusPainted(false);
        btnClose.setForeground(new Color(0x80, 0xA0, 0xB0));
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnClose.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { dismiss(); }
        });
        add(btnClose);

        // ── Escape-Taste ─────────────────────────────────────────────────────
        getInputMap(WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "dismiss");
        getActionMap().put("dismiss", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { dismiss(); }
        });

        // ── Klick auf Backdrop schließt ───────────────────────────────────────
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!isPointOnCard(e.getPoint())) {
                    dismiss();
                }
            }
        });

        // Overlay startet vollständig unsichtbar.
        // super.setVisible(false) wird bewusst aufgerufen — KEIN Override vorhanden,
        // daher keine Rekursionsgefahr.
        super.setVisible(false);
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /**
     * Zeigt das Overlay für die gegebene Zeile an.
     * Berechnet die Position zentriert über {@code anchor}.
     *
     * @param row    Anzuzeigende Datenzeile — darf nicht {@code null} sein
     * @param anchor Komponente über der das Overlay erscheinen soll
     */
    public void showForRow(DashboardRow row, Component anchor) {
        if (row == null) return;
        currentRow = row;

        // Position im LayeredPane berechnen
        if (anchor != null && getParent() != null) {
            Point loc = SwingUtilities.convertPoint(anchor, 0, 0, getParent());
            cardX = loc.x + (anchor.getWidth()  - CARD_W) / 2;
            cardY = loc.y + (anchor.getHeight() - CARD_H) / 2;
            int maxX = getParent().getWidth()  - CARD_W - 10;
            int maxY = getParent().getHeight() - CARD_H - 10;
            cardX = Math.max(10, Math.min(maxX, cardX));
            cardY = Math.max(10, Math.min(maxY, cardY));
            setBounds(0, 0, getParent().getWidth(), getParent().getHeight());
        }

        // Schließen-Button positionieren
        btnClose.setBounds(cardX + CARD_W - 32, cardY + 8, 24, 24);

        // Animation starten
        animIn    = true;
        animAlpha = 0f;
        animScale = 0.88f;

        // Sichtbar machen VOR dem Timer-Start
        super.setVisible(true);
        requestFocusInWindow();

        if (!animTimer.isRunning()) animTimer.start();
    }

    /**
     * Blendet das Overlay aus. Der Timer ruft am Ende
     * {@code super.setVisible(false)} auf.
     */
    public void dismiss() {
        if (!super.isVisible()) return; // bereits unsichtbar — nichts tun
        animIn = false;
        if (!animTimer.isRunning()) animTimer.start();
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        // Wenn Alpha praktisch null — nichts malen
        if (animAlpha < 0.01f || currentRow == null) return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int pw = getWidth(), ph = getHeight();

            // ── Backdrop ─────────────────────────────────────────────────────
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, Math.min(1f, animAlpha * 0.6f)));
            g2.setColor(new Color(0x05, 0x07, 0x10));
            g2.fillRect(0, 0, pw, ph);
            g2.setComposite(AlphaComposite.SrcOver);

            // ── Scale-Transform um Card-Mittelpunkt ───────────────────────────
            double cx = cardX + CARD_W / 2.0;
            double cy = cardY + CARD_H / 2.0;
            g2.translate(cx, cy);
            g2.scale(animScale, animScale);
            g2.translate(-cx, -cy);

            // Alpha für Card-Inhalt
            g2.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER, Math.min(1f, animAlpha)));

            // ── Schatten ─────────────────────────────────────────────────────
            g2.setColor(new Color(0, 0, 0, (int)(100 * animAlpha)));
            g2.fill(new RoundRectangle2D.Float(
                    cardX + 4, cardY + 6, CARD_W, CARD_H, 16, 16));

            // ── Card-Körper ───────────────────────────────────────────────────
            g2.setColor(PANEL_BG);
            g2.fill(new RoundRectangle2D.Float(
                    cardX, cardY, CARD_W, CARD_H, 16, 16));

            // Türkis-Shimmer oben
            g2.setPaint(new GradientPaint(
                    cardX, cardY,     new Color(0x00, 0xB5, 0xAD, 50),
                    cardX, cardY + 60, new Color(0x00, 0xB5, 0xAD, 0)));
            g2.fill(new RoundRectangle2D.Float(
                    cardX, cardY, CARD_W, 60, 16, 16));

            // Rand
            g2.setColor(RIM);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Float(
                    cardX, cardY, CARD_W, CARD_H, 16, 16));

            // ── Titel ─────────────────────────────────────────────────────────
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g2.setColor(TEAL);
            g2.drawString("Datensatz #" + currentRow.id, cardX + 16, cardY + 26);

            g2.setColor(SEP);
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawLine(cardX + 12, cardY + 36,
                    cardX + CARD_W - 12, cardY + 36);

            // ── Felder ────────────────────────────────────────────────────────
            paintField(g2, cardX, cardY + 52,  "Kategorie",   currentRow.category);
            paintField(g2, cardX, cardY + 87,  "Wert",        currentRow.valueFormatted);
            paintField(g2, cardX, cardY + 122, "Zeitstempel", currentRow.timestampDisplay);
            paintField(g2, cardX, cardY + 157,
                    "Quartal",
                    currentRow.quarterNumber != null
                            ? "Q" + currentRow.quarterNumber : "–");
            paintField(g2, cardX, cardY + 192,
                    "Metrik",
                    currentRow.metricName != null && !currentRow.metricName.isEmpty()
                            ? currentRow.metricName : "–");

            // Status farbig
            paintFieldColored(g2, cardX, cardY + 227,
                    "Status", currentRow.status,
                    "ACTIVE".equals(currentRow.status) ? ACTIVE_FG : CLOSED_FG);

            // ── Footer ────────────────────────────────────────────────────────
            g2.setColor(SEP);
            g2.drawLine(cardX + 12, cardY + CARD_H - 36,
                    cardX + CARD_W - 12, cardY + CARD_H - 36);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.setColor(LABEL_FG);
            g2.drawString(currentRow.displayName,
                    cardX + 16, cardY + CARD_H - 16);

        } finally {
            g2.dispose();
        }
    }

    // ── Feld-Zeichner ────────────────────────────────────────────────────────

    private void paintField(Graphics2D g2, int ox, int y,
                            String label, String value) {
        paintFieldColored(g2, ox, y, label, value, VALUE_FG);
    }

    private void paintFieldColored(Graphics2D g2, int ox, int y,
                                   String label, String value, Color fg) {
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.setColor(LABEL_FG);
        g2.drawString(label, ox + 16, y);

        g2.setColor(SEP);
        g2.setStroke(new BasicStroke(0.6f));
        g2.drawLine(ox + 16, y + 4, ox + CARD_W - 16, y + 4);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(fg);
        String display = (value == null || value.isEmpty()) ? "–" : value;
        g2.drawString(display, ox + 16, y + 19);
    }

    // ── Hit-Test ─────────────────────────────────────────────────────────────

    private boolean isPointOnCard(Point p) {
        return p.x >= cardX && p.x <= cardX + CARD_W
                && p.y >= cardY && p.y <= cardY + CARD_H;
    }
}
