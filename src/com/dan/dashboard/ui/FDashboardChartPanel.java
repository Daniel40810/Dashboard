package com.dan.dashboard.ui;

import com.dan.dashboard.util.DashboardDataHelper;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * FDashboardChartPanel — drei Charts in der rechten Dashboard-Spalte.
 *
 * <ul>
 *   <li>Oben:  {@link FBarChartView}  — Balken pro Kategorie</li>
 *   <li>Mitte: {@link FLineChartView} — Trend pro Quartal</li>
 *   <li>Unten: {@link FPieChartView}  — Anteile in % pro Kategorie</li>
 * </ul>
 *
 * @author com.dan
 */
public class FDashboardChartPanel extends JPanel {

    private final FBarChartView  barChart;
    private final FLineChartView lineChart;
    private final FPieChartView  pieChart;

    public FDashboardChartPanel() {
        setLayout(new GridLayout(3, 1, 0, 6));
        setOpaque(false);

        barChart  = new FBarChartView();
        lineChart = new FLineChartView();
        pieChart  = new FPieChartView();

        add(barChart);
        add(lineChart);
        add(pieChart);
    }

    public void setBarData(Map<String, Double> data) {
        barChart.setData(data);
        pieChart.setData(data);   // Pie bekommt dieselbe Aggregation
    }

    public void setLineData(Map<Integer, Double> data) {
        lineChart.setData(data);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Gemeinsame Farbkonstanten
    // ══════════════════════════════════════════════════════════════════════════

    static final Color TEAL      = new Color(0x00, 0xB5, 0xAD);
    static final Color WINE      = new Color(0x8B, 0x00, 0x24);
    static final Color PANEL_BG  = new Color(0x16, 0x19, 0x26);
    static final Color GRID_CLR  = new Color(0x22, 0x2C, 0x3E);
    static final Color LABEL_FG  = new Color(0xCF, 0xE9, 0xF2);
    static final Color DIM_FG    = new Color(0x60, 0x80, 0x90);
    static final Color GLASS_RIM = new Color(140, 200, 255, 70);

    static final Color[] PALETTE = {
        new Color(0x00, 0xB5, 0xAD),  // Türkis
        new Color(0x8B, 0x00, 0x24),  // Weinrot
        new Color(0x00, 0x80, 0xC8),  // Blau
        new Color(0xC0, 0x60, 0x00),  // Orange
        new Color(0x40, 0x90, 0x40),  // Grün
        new Color(0x80, 0x30, 0xA0),  // Violett
        new Color(0xA0, 0x20, 0x60),  // Pink
    };

    static void drawPanelBackground(Graphics2D g2, int w, int h) {
        g2.setColor(PANEL_BG);
        g2.fill(new RoundRectangle2D.Float(2, 2, w + 4, h - 4, 12, 12));
        g2.setColor(GLASS_RIM);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(2, 2, w - 4, h - 4, 12, 12));
    }

    static void drawEmpty(Graphics2D g2, int w, int h, String msg) {
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2.setColor(DIM_FG);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2 + 4);
    }

    static void drawTitle(Graphics2D g2, String title) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(TEAL);
        g2.drawString(title, 65, 19);
    }

    static String fmtValue(double v) {
        if (v >= 1_000_000) return String.format("%.1fM", v / 1_000_000);
        if (v >= 1_000)     return String.format("%.0fK", v / 1_000);
        return String.format("%.1f", v);
    }

    static Color withAlpha(Color c, int a) {
        a = Math.max(0, Math.min(255, a));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FBarChartView
    // ══════════════════════════════════════════════════════════════════════════

    static final class FBarChartView extends JPanel {

        private Map<String, Double>  data     = new LinkedHashMap<String, Double>();
        private final double[]       animP;
        private double[]             targets;
        private String               hoveredKey = null;
        private final javax.swing.Timer anim;

        FBarChartView() {
            animP   = new double[20];
            targets = new double[20];
            setOpaque(false);

            anim = new javax.swing.Timer(16, e -> {
                boolean busy = false;
                for (int i = 0; i < targets.length; i++) {
                    double d = targets[i] - animP[i];
                    if (Math.abs(d) > 0.004) { animP[i] += d * 0.10; busy = true; }
                    else animP[i] = targets[i];
                }
                repaint();
                if (!busy) ((javax.swing.Timer) e.getSource()).stop();
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hoveredKey = hitTest(e.getX(), e.getY());
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) {
                    hoveredKey = null; repaint();
                }
            });
        }

        void setData(Map<String, Double> d) {
            data = (d == null) ? new LinkedHashMap<String, Double>() : new LinkedHashMap<String, Double>(d);
            Arrays.fill(animP,   0.0);
            Arrays.fill(targets, 0.0);
            int i = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                if (i >= targets.length) break;
                targets[i++] = 1.0;
            }
            if (!anim.isRunning()) anim.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                drawPanelBackground(g2, w, h);
                drawTitle(g2, "Umsatz nach Kategorie");

                if (data.isEmpty()) { drawEmpty(g2, w, h, "Keine Daten"); return; }

                int padL = 8, padR = 34, padT = 28, padB = 40;
                int cw = w - padL - padR, ch = h - padT - padB;
                if (cw < 10 || ch < 10) return;

                List<String> keys   = new ArrayList<String>(data.keySet());
                List<Double> vals   = new ArrayList<Double>(data.values());
                double maxV = 0;
                for (Double v : vals) if (v != null && v > maxV) maxV = v;
                if (maxV <= 0) { drawEmpty(g2, w, h, "Alle Werte 0"); return; }

                int n     = keys.size();
                int gap   = Math.max(2, cw / (n * 6));
                int barW  = Math.max(4, (cw - gap * (n + 1)) / n);
                int startX = padL + (cw - (barW * n + gap * (n - 1))) / 2;

                // Grid
                g2.setStroke(new BasicStroke(0.5f));
                for (int s = 1; s <= 4; s++) {
                    int gy = padT + ch - ch * s / 4;
                    g2.setColor(GRID_CLR);
                    g2.drawLine(padL, gy, padL + cw, gy);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                    g2.setColor(DIM_FG);
                    g2.drawString(fmtValue(maxV * s / 4), padL + cw + 2, gy + 4);
                }

                for (int i = 0; i < n; i++) {
                    double val  = vals.get(i) == null ? 0 : vals.get(i);
                    double prog = i < animP.length ? animP[i] : 1.0;
                    int bh = (int)(ch * val * prog / maxV);
                    int bx = startX + i * (barW + gap);
                    int by = padT + ch - bh;
                    Color base = PALETTE[i % PALETTE.length];
                    boolean hov = keys.get(i).equals(hoveredKey);

                    // Schatten
                    g2.setColor(new Color(0, 0, 0, 55));
                    g2.fill(new RoundRectangle2D.Float(bx + 2, by + 2, barW, bh, 4, 4));

                    // Balken
                    Color bright = hov ? base.brighter() : base;
                    Color dark   = new Color((int)(base.getRed()*0.35), (int)(base.getGreen()*0.35), (int)(base.getBlue()*0.35));
                    g2.setPaint(new GradientPaint(bx, by, bright, bx, by + bh, dark));
                    g2.fill(new RoundRectangle2D.Float(bx, by, barW, bh, 4, 4));

                    // Glanz
                    g2.setPaint(new GradientPaint(bx, by, new Color(255,255,255, hov?80:45), bx + barW*0.4f, by, new Color(255,255,255,0)));
                    g2.fill(new RoundRectangle2D.Float(bx, by, barW * 0.4f, Math.min(bh, 18), 4, 4));

                    // Wert
                    if (bh > 16) {
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                        String lbl = fmtValue(val);
                        FontMetrics fm = g2.getFontMetrics();
                        int lx = bx + (barW - fm.stringWidth(lbl)) / 2;
                        g2.setColor(Color.WHITE);
                        g2.drawString(lbl, lx, by - 2);
                    }

                    // X-Label
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                    String short_ = abbrev(keys.get(i), 7);
                    FontMetrics fm2 = g2.getFontMetrics();
                    int lx2 = bx + (barW - fm2.stringWidth(short_)) / 2;
                    g2.setColor(hov ? Color.WHITE : LABEL_FG);
                    g2.drawString(short_, lx2, padT + ch + 13);

                    // Hover-Tooltip
                    if (hov) {
                        String t1 = keys.get(i), t2 = fmtValue(val);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                        FontMetrics fm3 = g2.getFontMetrics();
                        int tw = Math.max(fm3.stringWidth(t1), fm3.stringWidth(t2)) + 14;
                        int tx = Math.max(4, Math.min(w - tw - 4, bx + barW/2 - tw/2));
                        int ty = Math.max(26, by - 36);
                        g2.setColor(new Color(0x08,0x14,0x20,215));
                        g2.fill(new RoundRectangle2D.Float(tx, ty, tw, 32, 6, 6));
                        g2.setColor(TEAL); g2.setStroke(new BasicStroke(0.8f));
                        g2.draw(new RoundRectangle2D.Float(tx, ty, tw, 32, 6, 6));
                        g2.setColor(Color.WHITE);  g2.drawString(t1, tx+7, ty+13);
                        g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                        g2.setColor(TEAL); g2.drawString(t2, tx+7, ty+26);
                    }
                }
            } finally { g2.dispose(); }
        }

        private String hitTest(int mx, int my) {
            if (data.isEmpty()) return null;
            int w = getWidth(), padL = 8, padR = 34, padT = 28, padB = 40;
            int cw = w - padL - padR, ch = getHeight() - padT - padB;
            List<String> keys = new ArrayList<String>(data.keySet());
            int n    = keys.size();
            int gap  = Math.max(2, cw / (n * 6));
            int barW = Math.max(4, (cw - gap * (n - 1)) / n);
            int startX = padL + (cw - (barW * n + gap * (n - 1))) / 2;
            for (int i = 0; i < n; i++) {
                int bx = startX + i * (barW + gap);
                if (mx >= bx && mx <= bx + barW && my >= padT && my <= padT + ch)
                    return keys.get(i);
            }
            return null;
        }

        private static String abbrev(String s, int max) {
            if (s == null || s.length() <= max) return s == null ? "" : s;
            int sp = s.indexOf(' ');
            return sp > 0 ? s.substring(0, sp) : s.substring(0, max - 1) + "…";
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FLineChartView
    // ══════════════════════════════════════════════════════════════════════════

    static final class FLineChartView extends JPanel {

        private static final Color LINE_CLR  = new Color(0x00, 0xCC, 0xAA);
        private static final Color FILL_TOP  = new Color(0x00, 0xB5, 0xAD, 75);
        private static final Color FILL_BOT  = new Color(0x00, 0xB5, 0xAD, 0);

        private Map<Integer, Double> data = new TreeMap<Integer, Double>();
        private double animP = 0.0;
        private final javax.swing.Timer anim;

        FLineChartView() {
            setOpaque(false);
            anim = new javax.swing.Timer(16, e -> {
                double d = 1.0 - animP;
                if (Math.abs(d) > 0.004) { animP += d * 0.08; }
                else { animP = 1.0; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });
        }

        void setData(Map<Integer, Double> d) {
            data = (d == null) ? new TreeMap<Integer, Double>() : new TreeMap<Integer, Double>(d);
            animP = 0.0;
            if (!anim.isRunning()) anim.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                drawPanelBackground(g2, w, h);
                drawTitle(g2, "Trend nach Quartal");

                if (data.isEmpty()) { drawEmpty(g2, w, h, "Keine Trend-Daten"); return; }

                int padL = 12, padR = 20, padT = 26, padB = 30;
                int cw = w - padL - padR, ch = h - padT - padB;
                if (cw < 10 || ch < 10) return;

                List<Integer> keys = new ArrayList<Integer>(data.keySet());
                List<Double>  vals = new ArrayList<Double>(data.values());
                int n = keys.size();
                double maxV = 0;
                for (Double v : vals) if (v != null && v > maxV) maxV = v;
                if (maxV <= 0) { drawEmpty(g2, w, h, "Alle Werte 0"); return; }

                float[] px = new float[n], py = new float[n];
                float step = n > 1 ? (float) cw / (n - 1) : cw;
                for (int i = 0; i < n; i++) {
                    px[i] = padL + (n > 1 ? i * step : cw / 2f);
                    py[i] = padT + ch - (float)(ch * (vals.get(i) == null ? 0 : vals.get(i)) / maxV);
                }

                // Clip für Animation
                Shape oldClip = g2.getClip();
                g2.clip(new Rectangle2D.Float(0, 0, (float)(padL + cw * animP), h));

                // Fläche
                if (n > 1) {
                    Path2D fill = new Path2D.Float();
                    fill.moveTo(px[0], padT + ch);
                    for (int i = 0; i < n; i++) fill.lineTo(px[i], py[i]);
                    fill.lineTo(px[n-1], padT + ch);
                    fill.closePath();
                    g2.setPaint(new GradientPaint(0, padT, FILL_TOP, 0, padT + ch, FILL_BOT));
                    g2.fill(fill);

                    // Linie
                    g2.setColor(LINE_CLR);
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int i = 0; i < n-1; i++)
                        g2.drawLine((int)px[i], (int)py[i], (int)px[i+1], (int)py[i+1]);
                }

                // Punkte
                for (int i = 0; i < n; i++) {
                    g2.setColor(new Color(0x00,0xCC,0xAA,55));
                    g2.fill(new Ellipse2D.Float(px[i]-6, py[i]-6, 12, 12));
                    g2.setColor(LINE_CLR);
                    g2.fill(new Ellipse2D.Float(px[i]-3, py[i]-3, 6, 6));
                    g2.setColor(Color.WHITE);
                    g2.fill(new Ellipse2D.Float(px[i]-1.5f, py[i]-1.5f, 3, 3));
                }

                g2.setClip(oldClip);

                // Labels
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                for (int i = 0; i < n; i++) {
                    String lbl = DashboardDataHelper.quarterLabel(keys.get(i));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(LABEL_FG);
                    g2.drawString(lbl, (int)(px[i] - fm.stringWidth(lbl)/2f), padT + ch + 14);
                    if (animP > 0.6) {
                        String vl = fmtValue(vals.get(i) == null ? 0 : vals.get(i));
                        g2.setColor(DIM_FG);
                        g2.drawString(vl, (int)(px[i] - fm.stringWidth(vl)/2f), (int)(py[i]-6));
                    }
                }
            } finally { g2.dispose(); }
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  FPieChartView — Tortendiagramm mit Anteilen in %
    // ══════════════════════════════════════════════════════════════════════════

    static final class FPieChartView extends JPanel {

        private Map<String, Double> data = new LinkedHashMap<String, Double>();
        private double  animP    = 0.0;  // 0 → 1 Reveal
        private int     hovered  = -1;   // Index des gehoverten Segments
        private final javax.swing.Timer anim;

        FPieChartView() {
            setOpaque(false);

            anim = new javax.swing.Timer(16, e -> {
                double d = 1.0 - animP;
                if (Math.abs(d) > 0.004) { animP += d * 0.09; }
                else { animP = 1.0; ((javax.swing.Timer) e.getSource()).stop(); }
                repaint();
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) {
                    hovered = hitSegment(e.getX(), e.getY());
                    repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseExited(MouseEvent e) {
                    hovered = -1; repaint();
                }
            });
        }

        void setData(Map<String, Double> d) {
            data  = (d == null) ? new LinkedHashMap<String, Double>()
                                : new LinkedHashMap<String, Double>(d);
            animP = 0.0;
            hovered = -1;
            if (!anim.isRunning()) anim.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                drawPanelBackground(g2, w, h);
                drawTitle(g2, "Anteile nach Kategorie");

                if (data.isEmpty()) { drawEmpty(g2, w, h, "Keine Daten"); return; }

                // Gesamt berechnen
                double total = 0;
                List<String> keys = new ArrayList<String>(data.keySet());
                List<Double> vals = new ArrayList<Double>(data.values());
                for (Double v : vals) if (v != null && v > 0) total += v;
                if (total <= 0) { drawEmpty(g2, w, h, "Alle Werte 0"); return; }

                int n = keys.size();

                // Layout: Torte links, Legende rechts
                int legendW = 110;
                int padT = 26, padB = 10, padL = 8;
                int chartZoneW = w - legendW - padL - 8;
                int diameter   = Math.min(chartZoneW, h - padT - padB) - 8;
                diameter = Math.max(20, diameter);
                int cx = padL + chartZoneW / 2;
                int cy = padT + (h - padT - padB) / 2;
                int r  = diameter / 2;

                // Segmente zeichnen
                double startAngle = -90.0;
                double sweepTotal = 360.0 * animP;
                double[] startAngles = new double[n];
                double[] sweepAngles = new double[n];

                for (int i = 0; i < n; i++) {
                    double v = vals.get(i) == null ? 0 : vals.get(i);
                    if (v <= 0) { startAngles[i] = startAngle; sweepAngles[i] = 0; continue; }
                    double sweep = 360.0 * v / total;
                    startAngles[i] = startAngle;
                    sweepAngles[i] = Math.min(sweep, sweepTotal - (startAngle - (-90.0)));
                    if (sweepAngles[i] < 0) sweepAngles[i] = 0;
                    startAngle += sweep;
                }

                for (int i = n - 1; i >= 0; i--) {
                    if (sweepAngles[i] <= 0) continue;
                    Color base = PALETTE[i % PALETTE.length];
                    boolean hov = (i == hovered);

                    // Hover-Offset: Segment leicht herausschieben
                    int ox = 0, oy = 0;
                    if (hov) {
                        double midA = Math.toRadians(startAngles[i] + sweepAngles[i] / 2.0);
                        ox = (int)(Math.cos(midA) * 6);
                        oy = (int)(Math.sin(midA) * 6);
                    }

                    // Schatten
                    g2.setColor(new Color(0, 0, 0, 50));
                    g2.fill(new Arc2D.Float(cx - r + ox + 2, cy - r + oy + 3,
                            diameter, diameter,
                            (float)-startAngles[i], (float)-sweepAngles[i],
                            Arc2D.PIE));

                    // Segment
                    Color fill = hov ? base.brighter() : base;
                    g2.setColor(fill);
                    g2.fill(new Arc2D.Float(cx - r + ox, cy - r + oy,
                            diameter, diameter,
                            (float)-startAngles[i], (float)-sweepAngles[i],
                            Arc2D.PIE));

                    // Rand
                    g2.setColor(new Color(0, 0, 0, 80));
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.draw(new Arc2D.Float(cx - r + ox, cy - r + oy,
                            diameter, diameter,
                            (float)-startAngles[i], (float)-sweepAngles[i],
                            Arc2D.PIE));
                }

                // Mittelloch (Donut-Effekt)
                int hole = (int)(r * 0.42);
                g2.setColor(PANEL_BG);
                g2.fill(new Ellipse2D.Float(cx - hole, cy - hole, hole*2, hole*2));
                g2.setColor(GLASS_RIM);
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(new Ellipse2D.Float(cx - hole, cy - hole, hole*2, hole*2));

                // Mittelbeschriftung: Hover-Segment oder Gesamt
                if (hovered >= 0 && hovered < n && sweepAngles[hovered] > 0) {
                    double v   = vals.get(hovered) == null ? 0 : vals.get(hovered);
                    double pct = v / total * 100.0;
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                    g2.setColor(Color.WHITE);
                    String s = String.format("%.1f%%", pct);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(s, cx - fm.stringWidth(s)/2, cy + 4);
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                    g2.setColor(DIM_FG);
                    String cat = abbrev(keys.get(hovered), 10);
                    fm = g2.getFontMetrics();
                    g2.drawString(cat, cx - fm.stringWidth(cat)/2, cy + 15);
                } else if (animP >= 1.0) {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    g2.setColor(DIM_FG);
                    String s = n + " Kat.";
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(s, cx - fm.stringWidth(s)/2, cy + 4);
                }

                // Legende rechts
                int lx = cx + r + 12;
                int ly = padT + 6;
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                for (int i = 0; i < n; i++) {
                    if (sweepAngles[i] <= 0 && animP < 1.0) continue;
                    double v   = vals.get(i) == null ? 0 : vals.get(i);
                    double pct = total > 0 ? v / total * 100.0 : 0;
                    Color base = PALETTE[i % PALETTE.length];
                    boolean hov = (i == hovered);

                    // Farbkästchen
                    g2.setColor(hov ? base.brighter() : base);
                    g2.fill(new RoundRectangle2D.Float(lx, ly + 1, 8, 8, 3, 3));

                    // Text
                    g2.setColor(hov ? Color.WHITE : LABEL_FG);
                    String cat = abbrev(keys.get(i), 9);
                    g2.drawString(cat, lx + 12, ly + 9);

                    // Prozentwert
                    g2.setColor(hov ? TEAL : DIM_FG);
                    String pctStr = String.format("%.1f%%", pct * animP);
                    g2.drawString(pctStr, lx + 12, ly + 18);

                    ly += 26;
                    if (ly > h - 14) break; // Legende passt nicht mehr
                }

            } finally { g2.dispose(); }
        }

        /** Gibt den Segment-Index unter dem Mauszeiger zurück, oder -1. */
        private int hitSegment(int mx, int my) {
            if (data.isEmpty() || animP < 0.5) return -1;
            int w = getWidth(), h = getHeight();
            int legendW = 110, padT = 26, padB = 10, padL = 8;
            int chartZoneW = w - legendW - padL - 8;
            int diameter   = Math.min(chartZoneW, h - padT - padB) - 8;
            diameter = Math.max(20, diameter);
            int cx = padL + chartZoneW / 2;
            int cy = padT + (h - padT - padB) / 2;
            int r  = diameter / 2;

            double dx = mx - cx, dy = my - cy;
            double dist = Math.sqrt(dx*dx + dy*dy);
            if (dist > r || dist < r * 0.15) return -1;

            double angle = Math.toDegrees(Math.atan2(dy, dx));
            // Normalisieren: -90° ist oben, im Uhrzeigersinn
            angle = (angle + 90 + 360) % 360;

            double total = 0;
            List<Double> vals = new ArrayList<Double>(data.values());
            for (Double v : vals) if (v != null && v > 0) total += v;
            if (total <= 0) return -1;

            double acc = 0;
            List<String> keys = new ArrayList<String>(data.keySet());
            for (int i = 0; i < keys.size(); i++) {
                double v = vals.get(i) == null ? 0 : vals.get(i);
                if (v <= 0) continue;
                double sweep = 360.0 * v / total;
                if (angle >= acc && angle < acc + sweep) return i;
                acc += sweep;
            }
            return -1;
        }

        private static String abbrev(String s, int max) {
            if (s == null || s.length() <= max) return s == null ? "" : s;
            int sp = s.indexOf(' ');
            return sp > 0 ? s.substring(0, Math.min(sp, max)) : s.substring(0, max-1) + "…";
        }
    }
}
