package com.dan.dashboard.ui;

import com.dan.dashboard.model.DashboardRow;
import com.dan.dashboard.util.DashboardDataHelper;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * FDashboardKpiPanel — vier animierte KPI-Summary-Cards im ReagenzglasBar-Stil.
 *
 * <p>Cards von links nach rechts:</p>
 * <ol>
 *   <li>Gesamtsumme der Values</li>
 *   <li>Höchstwert + Kategorie</li>
 *   <li>Durchschnitt pro Eintrag</li>
 *   <li>Anzahl Datensätze</li>
 * </ol>
 *
 * <p>Jede Card hat eine Reveal-Animation: der angezeigte Wert zählt von 0
 * auf den Zielwert hoch (16 ms Timer, exponentielles Easing).
 * Aktualisierung via {@link #setData(List)}.</p>
 *
 * @author com.dan
 */
public class FDashboardKpiPanel extends JPanel {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL      = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE      = new Color(0x8B, 0x00, 0x24);
    private static final Color BG        = new Color(0x12, 0x14, 0x1E);
    private static final Color CARD_BG   = new Color(0x17, 0x1A, 0x28);
    private static final Color LABEL_FG  = new Color(0x80, 0xA8, 0xBB);
    private static final Color VALUE_FG  = new Color(0xEA, 0xFB, 0xFF);
    private static final Color SUB_FG    = new Color(0x60, 0x85, 0x95);
    private static final Color RIM       = new Color(140, 200, 255, 70);

    // ── Die vier Cards ───────────────────────────────────────────────────────
    private final KpiCard cardSum;
    private final KpiCard cardMax;
    private final KpiCard cardAvg;
    private final KpiCard cardCount;

    // ── Konstruktor ──────────────────────────────────────────────────────────

    public FDashboardKpiPanel() {
        setOpaque(false);
        setLayout(new GridLayout(1, 4, 8, 0));
        setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        cardSum   = new KpiCard(TEAL,                    "Gesamtsumme", "Revenue");
        cardMax   = new KpiCard(new Color(0x00, 0x88, 0xCC), "Höchstwert",  "");
        cardAvg   = new KpiCard(new Color(0x60, 0x50, 0xC0), "Durchschnitt","pro Eintrag");
        cardCount = new KpiCard(WINE,                    "Einträge",    "geladen");

        add(cardSum);
        add(cardMax);
        add(cardAvg);
        add(cardCount);
    }

    // ── Öffentliche API ──────────────────────────────────────────────────────

    /**
     * Aktualisiert alle vier Cards mit neuen Daten.
     * Muss auf dem EDT aufgerufen werden.
     * Löst die Zähl-Animation aus.
     */
    public void setData(List<DashboardRow> rows) {
        if (rows == null || rows.isEmpty()) {
            cardSum.setValue(0, "–", "keine Daten");
            cardMax.setValue(0, "–", "–");
            cardAvg.setValue(0, "–", "–");
            cardCount.setValue(0, "0", "Einträge");
            return;
        }

        double sum   = DashboardDataHelper.sum(rows);
        double max   = DashboardDataHelper.max(rows);
        double avg   = DashboardDataHelper.average(rows);
        int    count = rows.size();

        // Kategorie mit höchstem Einzelwert ermitteln
        String maxCategory = "";
        for (DashboardRow row : rows) {
            if (row.value != null && row.value == max) {
                maxCategory = row.category;
                break;
            }
        }

        // Metric-Label aus den Daten ableiten (dominant metric_name)
        String metricLabel = dominantMetric(rows);

        cardSum.setValue(sum,   formatValue(sum),   metricLabel);
        cardMax.setValue(max,   formatValue(max),   maxCategory);
        cardAvg.setValue(avg,   formatValue(avg),   "pro Eintrag");
        cardCount.setValue(count, String.valueOf(count), "Datensätze");
    }

    // ── Hilfsmethoden ────────────────────────────────────────────────────────

    /** Häufigster {@code metricName} in der Liste — für das Sum-Card-Label. */
    private static String dominantMetric(List<DashboardRow> rows) {
        java.util.Map<String, Integer> freq = new java.util.HashMap<String, Integer>();
        for (DashboardRow row : rows) {
            if (row.metricName == null || row.metricName.isEmpty()) continue;
            Integer count = freq.get(row.metricName);
            freq.put(row.metricName, count == null ? 1 : count + 1);
        }
        if (freq.isEmpty()) return "gesamt";

        String best = "gesamt";
        int bestCount = 0;
        for (java.util.Map.Entry<String, Integer> e : freq.entrySet()) {
            if (e.getValue() > bestCount) {
                bestCount = e.getValue();
                best = e.getKey();
            }
        }
        // Bei mehreren unterschiedlichen Metriken (gemischter Filter) Hinweis geben
        return (freq.size() > 1) ? best + " u.a." : best;
    }

    static String formatValue(double v) {
        if (v >= 1_000_000_000) return String.format("%.2fB", v / 1_000_000_000);
        if (v >= 1_000_000)     return String.format("%.2fM", v / 1_000_000);
        if (v >= 1_000)         return String.format("%.1fK", v / 1_000);
        return String.format("%.1f", v);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  KpiCard — einzelne animierte Kachel
    // ══════════════════════════════════════════════════════════════════════════

    static final class KpiCard extends JPanel {

        private final Color accentColor;
        private String label;
        private String displayValue = "–";
        private String subLabel     = "";

        // Animations-Zähler
        private double animCurrent = 0.0;
        private double animTarget  = 0.0;
        private String animTargetStr = "–";
        private String animSubLabel  = "";
        private final javax.swing.Timer anim;

        // Hover
        private float hoverP = 0f;
        private boolean hovered = false;
        private final javax.swing.Timer hoverAnim;

        KpiCard(Color accent, String label, String initialSubLabel) {
            this.accentColor = accent;
            this.label       = label;
            this.subLabel    = initialSubLabel;
            setOpaque(false);
            setPreferredSize(new Dimension(0, 80));

            // Zähl-Animation
            anim = new javax.swing.Timer(16, e -> {
                double diff = animTarget - animCurrent;
                if (Math.abs(diff) > Math.max(0.01, Math.abs(animTarget) * 0.002)) {
                    animCurrent += diff * 0.12;
                    displayValue = formatValue(animCurrent);
                } else {
                    animCurrent  = animTarget;
                    displayValue = animTargetStr;
                    this.subLabel = animSubLabel;
                    ((javax.swing.Timer) e.getSource()).stop();
                }
                repaint();
            });

            // Hover-Animation
            hoverAnim = new javax.swing.Timer(16, e -> {
                float target = hovered ? 1f : 0f;
                hoverP += (target - hoverP) * 0.18f;
                if (Math.abs(target - hoverP) < 0.004f) {
                    hoverP = target;
                    ((javax.swing.Timer) e.getSource()).stop();
                }
                repaint();
            });

            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovered = true;
                    if (!hoverAnim.isRunning()) hoverAnim.start();
                }
                @Override public void mouseExited(java.awt.event.MouseEvent e) {
                    hovered = false;
                    if (!hoverAnim.isRunning()) hoverAnim.start();
                }
            });
        }

        /** Startet Zähl-Animation zum neuen Wert. */
        void setValue(double numericTarget, String formattedTarget, String sub) {
            this.animTarget    = numericTarget;
            this.animTargetStr = formattedTarget;
            this.animSubLabel  = sub;
            this.animCurrent   = 0.0;
            this.displayValue  = "0";
            if (!anim.isRunning()) anim.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth(), h = getHeight();

                // ── Hintergrund ──────────────────────────────────────────────
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12, 12));

                // Hover-Glow
                if (hoverP > 0.01f) {
                    Color glowColor = withAlpha(accentColor, (int)(30 * hoverP));
                    g2.setColor(glowColor);
                    g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12, 12));
                }

                // Accent-Shimmer oben
                g2.setPaint(new GradientPaint(
                        0, 0, withAlpha(accentColor, (int)(55 + 25 * hoverP)),
                        0, h * 0.45f, withAlpha(accentColor, 0)));
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h * 0.45f, 12, 12));

                // ── Akzent-Balken links ──────────────────────────────────────
                int barH = (int)(h * 0.55f * (0.3f + 0.7f * hoverP));
                int barY = (h - barH) / 2;
                g2.setColor(accentColor);
                g2.fill(new RoundRectangle2D.Float(0, barY, 3, barH, 2, 2));

                // ── Glasrand ─────────────────────────────────────────────────
                Color rimColor = withAlpha(accentColor,
                        (int)(60 + 80 * hoverP));
                g2.setColor(rimColor);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 12, 12));

                // ── Texte ────────────────────────────────────────────────────
                int padL = 14;

                // Label (oben, klein)
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g2.setColor(LABEL_FG);
                g2.drawString(label, padL, 18);

                // Wert (mittig, groß)
                g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
                g2.setColor(hoverP > 0.2f
                        ? blend(VALUE_FG, accentColor.brighter(), hoverP * 0.4f)
                        : VALUE_FG);
                g2.drawString(displayValue, padL, h / 2 + 9);

                // Sub-Label (unten, gedimmt)
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2.setColor(SUB_FG);
                g2.drawString(subLabel, padL, h - 8);

                // Kleines Accent-Icon rechts oben (Raute)
                int ix = w - 18, iy = 12;
                int is = 5;
                int[] xp = {ix, ix + is, ix, ix - is};
                int[] yp = {iy - is, iy, iy + is, iy};
                g2.setColor(withAlpha(accentColor, (int)(120 + 80 * hoverP)));
                g2.fillPolygon(xp, yp, 4);

            } finally {
                g2.dispose();
            }
        }

        // ── Util ─────────────────────────────────────────────────────────────

        private static Color withAlpha(Color c, int a) {
            a = Math.max(0, Math.min(255, a));
            return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
        }

        private static Color blend(Color a, Color b, float t) {
            t = Math.max(0f, Math.min(1f, t));
            return new Color(
                    (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                    (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
        }

        private static String formatValue(double v) {
            if (v >= 1_000_000_000) return String.format("%.2fB", v / 1_000_000_000);
            if (v >= 1_000_000)     return String.format("%.2fM", v / 1_000_000);
            if (v >= 1_000)         return String.format("%.1fK", v / 1_000);
            return String.format("%.1f", v);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(160, 80);
        }
    }
}
