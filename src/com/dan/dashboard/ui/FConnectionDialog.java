package com.dan.dashboard.ui;

import com.dan.dashboard.db.OracleDataHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.prefs.Preferences;

/**
 * FConnectionDialog — Glas-Login-Dialog für Oracle JDBC-Verbindung.
 *
 * <h2>Verhalten</h2>
 * <ul>
 *   <li>Zeigt URL, User und Passwort im ReagenzglasBar-Stil</li>
 *   <li>Letzte URL und User werden via {@link Preferences} gespeichert
 *       (Passwort niemals persistent)</li>
 *   <li>Verbindungstest läuft auf {@link SwingWorker} — kein EDT-Freeze</li>
 *   <li>Erfolgreich → {@link OracleDataHelper#setConnection(Connection)} + Dialog schließt</li>
 *   <li>Fehlgeschlagen → roter Fehlertext inline, Dialog bleibt offen</li>
 *   <li>Abbrechen → gibt {@code false} zurück; Aufrufer entscheidet ob Offline-Modus</li>
 * </ul>
 *
 * <h2>Nutzung</h2>
 * <pre>
 *   boolean connected = FConnectionDialog.showAndConnect(null);
 *   if (!connected) System.exit(0); // oder Offline-Modus
 * </pre>
 *
 * @author com.dan
 */
public class FConnectionDialog extends JDialog {

    // ── Farben ───────────────────────────────────────────────────────────────
    private static final Color TEAL       = new Color(0x00, 0xB5, 0xAD);
    private static final Color WINE       = new Color(0x8B, 0x00, 0x24);
    private static final Color BG         = new Color(0x0E, 0x10, 0x1A);
    private static final Color PANEL_BG   = new Color(0x14, 0x17, 0x24);
    private static final Color FIELD_BG   = new Color(0x1A, 0x1E, 0x2E);
    private static final Color FIELD_FG   = new Color(0xEA, 0xFB, 0xFF);
    private static final Color LABEL_FG   = new Color(0x80, 0xA8, 0xBB);
    private static final Color RIM        = new Color(0x00, 0xB5, 0xAD, 120);
    private static final Color RIM_FOCUS  = new Color(0x00, 0xB5, 0xAD, 220);
    private static final Color RIM_ERROR  = new Color(0x8B, 0x00, 0x24, 200);
    private static final Color ERROR_FG   = new Color(0xFF, 0x66, 0x66);
    private static final Color SUCCESS_FG = new Color(0x00, 0xCC, 0xAA);
    private static final Color DIM_FG     = new Color(0x50, 0x70, 0x80);

    // ── Preferences-Keys ─────────────────────────────────────────────────────
    private static final String PREF_NODE = "com/dan/dashboard";
    private static final String PREF_URL  = "db_url";
    private static final String PREF_USER = "db_user";

    // ── Standard-Werte ───────────────────────────────────────────────────────
    private static final String DEFAULT_URL =
            "jdbc:oracle:thin:@localhost:1521/pdborcl";

    // ── Felder ───────────────────────────────────────────────────────────────
    private final JTextField  urlField;
    private final JTextField  userField;
    private final JPasswordField passField;
    private final JLabel      statusLabel;
    private final FDialogButton btnConnect;
    private final FDialogButton btnCancel;
    private final JCheckBox   rememberCheck;

    // ── Ergebnis ─────────────────────────────────────────────────────────────
    private boolean connected = false;

    // ── Konstruktor ──────────────────────────────────────────────────────────

    private FConnectionDialog(Frame owner) {
        super(owner, "Datenbankverbindung", true); // modal
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));

        // Gespeicherte Werte laden
        Preferences prefs = Preferences.userRoot().node(PREF_NODE);
        String savedUrl  = prefs.get(PREF_URL,  DEFAULT_URL);
        String savedUser = prefs.get(PREF_USER, "");

        // ── Haupt-Panel ──────────────────────────────────────────────────────
        JPanel main = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                paintBackground(g);
            }
        };
        main.setOpaque(false);
        main.setPreferredSize(new Dimension(480, 400));

        // ── Titel-Label ──────────────────────────────────────────────────────
        JLabel titleLabel = new JLabel("F-Style KPI-Dashboard");
        titleLabel.setForeground(TEAL);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setBounds(32, 32, 420, 28);
        main.add(titleLabel);

        JLabel subLabel = new JLabel("Oracle 21c Verbindung einrichten");
        subLabel.setForeground(LABEL_FG);
        subLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLabel.setBounds(32, 60, 420, 18);
        main.add(subLabel);

        // Trennlinie gemalt — via separatem Panel
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(0x20, 0x35, 0x45));
        sep.setBounds(32, 86, 416, 2);
        main.add(sep);

        // ── Felder ───────────────────────────────────────────────────────────
        int y = 104;

        main.add(makeLabel("JDBC-URL"), makeFieldBounds(32, y, 416, 16));
        y += 20;
        urlField = makeTextField(savedUrl);
        urlField.setBounds(32, y, 416, 36);
        main.add(urlField);
        y += 44;

        // URL-Kurzwahl
        JPanel urlShortcuts = makeUrlShortcuts(urlField);
        urlShortcuts.setBounds(32, y, 416, 22);
        main.add(urlShortcuts);
        y += 32;

        main.add(makeLabel("Benutzer"), makeFieldBounds(32, y, 200, 16));
        main.add(makeLabel("Passwort"), makeFieldBounds(248, y, 200, 16));
        y += 20;

        userField = makeTextField(savedUser);
        userField.setBounds(32, y, 200, 36);
        main.add(userField);

        passField = new JPasswordField();
        styleField(passField);
        passField.setBounds(248, y, 200, 36);
        main.add(passField);
        y += 52;

        // ── Remember-Checkbox ────────────────────────────────────────────────
        rememberCheck = new JCheckBox("URL und Benutzer speichern");
        rememberCheck.setOpaque(false);
        rememberCheck.setForeground(DIM_FG);
        rememberCheck.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        rememberCheck.setSelected(!savedUser.isEmpty());
        rememberCheck.setBounds(32, y, 280, 22);
        main.add(rememberCheck);
        y += 36;

        // ── Status-Label ─────────────────────────────────────────────────────
        statusLabel = new JLabel(" ");
        statusLabel.setForeground(DIM_FG);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setBounds(32, y, 416, 18);
        main.add(statusLabel);
        y += 30;

        // ── Buttons ──────────────────────────────────────────────────────────
        btnCancel  = new FDialogButton("Abbrechen",
                new Color(0x2A, 0x2E, 0x44), new Color(0x50, 0x00, 0x18));
        btnConnect = new FDialogButton("Verbinden",
                new Color(0x00, 0x60, 0x5A), new Color(0x00, 0xB5, 0xAD));

        btnCancel.setBounds(32, y, 140, 38);
        btnConnect.setBounds(308, y, 140, 38);
        main.add(btnCancel);
        main.add(btnConnect);

        // ── Enter-Taste → Verbinden ──────────────────────────────────────────
        ActionListener connectAction = new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { doConnect(); }
        };
        btnConnect.addActionListener(connectAction);
        urlField.addActionListener(connectAction);
        userField.addActionListener(connectAction);
        passField.addActionListener(connectAction);

        btnCancel.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                connected = false;
                dispose();
            }
        });

        // Escape schließt
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        getRootPane().getActionMap().put("cancel", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                connected = false; dispose();
            }
        });

        // Default-Button
        getRootPane().setDefaultButton(btnConnect);

        setContentPane(main);
        pack();
        setLocationRelativeTo(owner);
    }

    // ── Öffentliche statische API ─────────────────────────────────────────────

    /**
     * Zeigt den Dialog modal an und kehrt zurück wenn der User
     * entweder verbunden hat oder abgebrochen hat.
     *
     * @param owner Parent-Frame (darf {@code null} sein)
     * @return {@code true} wenn Verbindung erfolgreich hergestellt
     */
    public static boolean showAndConnect(Frame owner) {
        // L&F vor Dialog-Anzeige setzen
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // ojdbc-Treiber laden
        try {
            Class.forName("oracle.jdbc.OracleDriver");
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null,
                    "ojdbc-Treiber nicht im Classpath.\n"
                    + "ojdbc11.jar oder ojdbc8.jar muss im Classpath liegen.\n\n"
                    + "Fehler: " + e.getMessage(),
                    "Treiber nicht gefunden", JOptionPane.ERROR_MESSAGE);
            return false;
        }

        FConnectionDialog dialog = new FConnectionDialog(owner);
        dialog.setVisible(true); // blockiert bis dispose()
        return dialog.connected;
    }

    // ── Verbindungs-Logik ─────────────────────────────────────────────────────

    private void doConnect() {
        String url  = urlField.getText().trim();
        String user = userField.getText().trim();
        char[] pass = passField.getPassword();

        // Validierung
        if (url.isEmpty()) {
            setStatus("JDBC-URL darf nicht leer sein.", false);
            urlField.requestFocus();
            return;
        }
        if (user.isEmpty()) {
            setStatus("Benutzername darf nicht leer sein.", false);
            userField.requestFocus();
            return;
        }

        // UI sperren während Verbindungsversuch
        setInputsEnabled(false);
        setStatus("Verbinde mit " + url + " …", null);

        final String finalUrl  = url;
        final String finalUser = user;
        final String finalPass = new String(pass);

        SwingWorker<Connection, Void> worker =
                new SwingWorker<Connection, Void>() {
                    @Override
                    protected Connection doInBackground() throws Exception {
                        return DriverManager.getConnection(
                                finalUrl, finalUser, finalPass);
                    }

                    @Override
                    protected void done() {
                        try {
                            Connection conn = get();
                            OracleDataHelper.setConnection(conn);

                            // Preferences speichern wenn gewünscht
                            if (rememberCheck.isSelected()) {
                                Preferences prefs = Preferences.userRoot()
                                        .node(PREF_NODE);
                                prefs.put(PREF_URL,  finalUrl);
                                prefs.put(PREF_USER, finalUser);
                            } else {
                                Preferences prefs = Preferences.userRoot()
                                        .node(PREF_NODE);
                                prefs.remove(PREF_URL);
                                prefs.remove(PREF_USER);
                            }

                            setStatus("Verbindung erfolgreich!", true);
                            connected = true;

                            // Kurz die Erfolgsmeldung zeigen, dann schließen
                            javax.swing.Timer closeTimer =
                                    new javax.swing.Timer(700, new ActionListener() {
                                        @Override
                                        public void actionPerformed(ActionEvent e) {
                                            dispose();
                                        }
                                    });
                            closeTimer.setRepeats(false);
                            closeTimer.start();

                        } catch (Exception ex) {
                            Throwable cause = ex.getCause() != null
                                    ? ex.getCause() : ex;
                            String msg = cause.getMessage();
                            if (msg != null && msg.length() > 100) {
                                msg = msg.substring(0, 97) + "…";
                            }
                            setStatus("Fehler: " + msg, false);
                            setInputsEnabled(true);
                            passField.requestFocus();
                        }
                    }
                };
        worker.execute();
    }

    // ── UI-Hilfsmethoden ──────────────────────────────────────────────────────

    private void setStatus(String msg, Boolean success) {
        statusLabel.setText(msg);
        if (success == null) {
            statusLabel.setForeground(DIM_FG);
        } else {
            statusLabel.setForeground(success ? SUCCESS_FG : ERROR_FG);
        }
    }

    private void setInputsEnabled(boolean enabled) {
        urlField.setEnabled(enabled);
        userField.setEnabled(enabled);
        passField.setEnabled(enabled);
        btnConnect.setEnabled(enabled);
        btnCancel.setEnabled(enabled);
        rememberCheck.setEnabled(enabled);
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    private void paintBackground(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            // Äußerer Schatten
            for (int i = 4; i >= 1; i--) {
                g2.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, 0.06f * i));
                g2.setColor(Color.BLACK);
                g2.fill(new RoundRectangle2D.Float(
                        i, i + 2, w - i * 2, h - i * 2, 18, 18));
            }
            g2.setComposite(AlphaComposite.SrcOver);

            // Körper
            g2.setColor(PANEL_BG);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));

            // Türkis-Shimmer oben
            g2.setPaint(new GradientPaint(0, 0,
                    new Color(0x00, 0xB5, 0xAD, 50),
                    0, 90f,
                    new Color(0x00, 0xB5, 0xAD, 0)));
            g2.fill(new RoundRectangle2D.Float(0, 0, w, 90, 16, 16));

            // Weinrot-Akzent unten
            g2.setPaint(new GradientPaint(0, h - 60f,
                    new Color(0x8B, 0x00, 0x24, 0),
                    0, h,
                    new Color(0x8B, 0x00, 0x24, 30)));
            g2.fill(new RoundRectangle2D.Float(0, h - 60f, w, 60, 16, 16));

            // Glasrand
            g2.setColor(RIM);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Float(0.6f, 0.6f, w - 1.2f, h - 1.2f, 16, 16));

            // Glanzstreifen links
            g2.setPaint(new GradientPaint(0, 0,
                    new Color(255, 255, 255, 35),
                    20, 0,
                    new Color(255, 255, 255, 0)));
            g2.fill(new RoundRectangle2D.Float(0, 0, 20, h, 16, 16));

        } finally {
            g2.dispose();
        }
    }

    // ── Factory-Methoden für Felder ───────────────────────────────────────────

    private JTextField makeTextField(String text) {
        JTextField f = new JTextField(text);
        styleField(f);
        return f;
    }

    private void styleField(JTextField f) {
        f.setBackground(FIELD_BG);
        f.setForeground(FIELD_FG);
        f.setCaretColor(TEAL);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(RIM, 1, true),
                new EmptyBorder(4, 10, 4, 10)));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(RIM_FOCUS, 1, true),
                        new EmptyBorder(4, 10, 4, 10)));
            }
            @Override public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(RIM, 1, true),
                        new EmptyBorder(4, 10, 4, 10)));
            }
        });
    }

    private static JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(LABEL_FG);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        return l;
    }

    private static Rectangle makeFieldBounds(int x, int y, int w, int h) {
        return new Rectangle(x, y, w, h);
    }

    private JPanel makeUrlShortcuts(final JTextField target) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);

        JLabel hint = new JLabel("Schnellwahl:");
        hint.setForeground(DIM_FG);
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        p.add(hint);

        String[][] presets = {
            { "XE",      "jdbc:oracle:thin:@localhost:1521/XE" },
            { "pdborcl", "jdbc:oracle:thin:@localhost:1521/pdborcl" },
            { "ORCLPDB1","jdbc:oracle:thin:@localhost:1521/ORCLPDB1" },
        };
        for (final String[] preset : presets) {
            JButton btn = new JButton(preset[0]);
            btn.setOpaque(false);
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(true);
            btn.setFocusPainted(false);
            btn.setForeground(TEAL);
            btn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            btn.setBorder(BorderFactory.createLineBorder(
                    new Color(0x00, 0xB5, 0xAD, 100), 1, true));
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(new ActionListener() {
                @Override public void actionPerformed(ActionEvent e) {
                    target.setText(preset[1]);
                }
            });
            p.add(btn);
        }
        return p;
    }

    // ── FDialogButton ─────────────────────────────────────────────────────────

    static final class FDialogButton extends JButton {

        private final Color colorDark;
        private final Color colorBright;
        private float   hoverP  = 0f;
        private boolean hovered = false;
        private boolean pressed = false;
        private final javax.swing.Timer anim;

        FDialogButton(String text, Color dark, Color bright) {
            super(text);
            this.colorDark   = dark;
            this.colorBright = bright;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(new Color(0xEA, 0xFB, 0xFF));
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            anim = new javax.swing.Timer(16, new ActionListener() {
                @Override public void actionPerformed(ActionEvent e) {
                    float target = hovered ? 1f : 0f;
                    hoverP += (target - hoverP) * 0.20f;
                    if (Math.abs(target - hoverP) < 0.004f) {
                        hoverP = target;
                        ((javax.swing.Timer) e.getSource()).stop();
                    }
                    repaint();
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) {
                    if (!isEnabled()) return;
                    hovered = true; if (!anim.isRunning()) anim.start();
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

                if (!isEnabled()) {
                    g2.setColor(new Color(0x20, 0x24, 0x34));
                    g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 10, 10));
                    g2.setColor(new Color(0x35, 0x40, 0x55));
                    g2.setStroke(new BasicStroke(0.8f));
                    g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 10, 10));
                } else {
                    // Schatten
                    if (hoverP > 0.01f) {
                        g2.setComposite(AlphaComposite.getInstance(
                                AlphaComposite.SRC_OVER, 0.35f * hoverP));
                        g2.setColor(Color.BLACK);
                        g2.fill(new RoundRectangle2D.Float(2, 3, w - 2, h - 1, 10, 10));
                        g2.setComposite(AlphaComposite.SrcOver);
                    }

                    // Hintergrund
                    float t = 0.30f + 0.55f * hoverP;
                    g2.setPaint(new GradientPaint(
                            ofs, ofs,
                            withAlpha(colorBright, (int)(255 * t)),
                            ofs, h - 2 + ofs,
                            withAlpha(colorDark, (int)(255 * (t + 0.1f)))));
                    g2.fill(new RoundRectangle2D.Float(
                            ofs, ofs, w - 2 - ofs, h - 2 - ofs, 10, 10));

                    // Glanzstreifen
                    g2.setPaint(new GradientPaint(0, 0,
                            new Color(255, 255, 255, (int)(65 * hoverP)),
                            0, h * 0.5f, new Color(255, 255, 255, 0)));
                    g2.fill(new RoundRectangle2D.Float(
                            ofs, ofs, w - 2 - ofs, h * 0.5f - ofs, 10, 10));

                    // Rand
                    g2.setColor(withAlpha(colorBright,
                            (int)(150 * (0.4f + 0.6f * hoverP))));
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.draw(new RoundRectangle2D.Float(
                            ofs + 0.5f, ofs + 0.5f,
                            w - 3 - ofs, h - 3 - ofs, 10, 10));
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

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(140, 38);
        }
    }
}
