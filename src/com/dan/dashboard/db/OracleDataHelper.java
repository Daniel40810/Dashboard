package com.dan.dashboard.db;

import com.dan.dashboard.model.DashboardRow;
import com.dan.dashboard.sort.DashboardRowComparator;

import javax.swing.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutionException;

/**
 * OracleDataHelper — Bridge zwischen Oracle 21c und {@link DashboardRow}.
 *
 * <p>Verantwortlichkeiten:</p>
 * <ul>
 *   <li>Verbindungs-Management (statische {@link Connection}, austauschbar).</li>
 *   <li>SQL → {@link DashboardRow}-Konvertierung (Typ-Mapping, {@code null}-Handling).</li>
 *   <li>Synchrone Abfragemethoden (für manuellen SwingWorker-Einsatz).</li>
 *   <li>Asynchrone SwingWorker-Wrapper: Abfrage im Hintergrund, Callback auf EDT.</li>
 *   <li>Hilfsmethoden für Filter-Daten ({@code DISTINCT}-Abfragen für FComboBox).</li>
 * </ul>
 *
 * <h2>Schnellstart</h2>
 * <pre>
 *   // 1. Verbindung setzen (einmalig beim App-Start)
 *   Connection conn = DriverManager.getConnection(url, user, pass);
 *   OracleDataHelper.setConnection(conn);
 *
 *   // 2. Asynchron laden und im Callback die UI aktualisieren
 *   OracleDataHelper.loadAsync(null, data -> {
 *       fTable.setData(data);
 *       fBarChart.setData(DashboardDataHelper.aggregateByCategory(data));
 *   }, err -> {
 *       JOptionPane.showMessageDialog(frame, "Fehler: " + err.getMessage());
 *   });
 * </pre>
 *
 * @author com.dan
 */
public final class OracleDataHelper {

    // ─────────────────────────────────────────────────────────────────────────
    //  Datenbank-Konfiguration
    // ─────────────────────────────────────────────────────────────────────────

    private static Connection connection;

    /**
     * Setzt die aktive {@link Connection} (einmalig beim App-Start).
     * Alle nachfolgenden Methoden verwenden diese Verbindung.
     */
    public static void setConnection(Connection conn) {
        OracleDataHelper.connection = conn;
    }

    /** Gibt die aktuelle Verbindung zurück. Kann {@code null} sein, wenn nicht gesetzt. */
    public static Connection getConnection() {
        return connection;
    }

    /**
     * Gibt {@code true} zurück, wenn eine Verbindung gesetzt wurde und offen ist.
     */
    public static boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SQL-Konstanten
    // ─────────────────────────────────────────────────────────────────────────

    private static final String TABLE = "dashboard_demo";

    private static final String SELECT_ALL =
            "SELECT id, category, value, timestamp, status, metric_name FROM " + TABLE;

    private static final String ORDER_BY_DEFAULT = " ORDER BY timestamp DESC";

    // ─────────────────────────────────────────────────────────────────────────
    //  Synchrone Abfragemethoden (nur auf Hintergrund-Thread aufrufen!)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Lädt alle Datensätze, optional mit WHERE-Klausel.
     *
     * <p><strong>Achtung:</strong> Blockiert den aufrufenden Thread. Nur im
     * {@code doInBackground()} eines {@code SwingWorker} aufrufen, nie auf dem EDT!</p>
     *
     * @param whereClause WHERE-Bedingung ohne "WHERE" (z.B. {@code "status = 'ACTIVE'"})
     *                    oder {@code null} für alle Datensätze.
     * @return Unveränderliche Liste der Ergebniszeilen
     * @throws SQLException bei Datenbankfehler
     * @throws IllegalStateException wenn keine Verbindung gesetzt
     */
    public static List<DashboardRow> loadData(String whereClause) throws SQLException {
        requireConnection();
        StringBuilder sql = new StringBuilder(SELECT_ALL);
        if (whereClause != null && !whereClause.trim().isEmpty()) {
            sql.append(" WHERE ").append(whereClause);
        }
        sql.append(ORDER_BY_DEFAULT);

        List<DashboardRow> rows = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(mapRow(rs));
            }
        }
        return Collections.unmodifiableList(rows);
    }

    /**
     * Lädt Datensätze gefiltert nach Status.
     *
     * @param status  Z.B. "ACTIVE", "INACTIVE", "ARCHIVED"
     * @throws SQLException bei Datenbankfehler
     */
    public static List<DashboardRow> loadByStatus(String status) throws SQLException {
        requireConnection();
        String sql = SELECT_ALL + " WHERE status = ? " + ORDER_BY_DEFAULT;
        return queryWithParam(sql, status);
    }

    /**
     * Lädt Datensätze gefiltert nach Kategorie.
     *
     * @param category  Z.B. "Sales", "Support", "Operations"
     * @throws SQLException bei Datenbankfehler
     */
    public static List<DashboardRow> loadByCategory(String category) throws SQLException {
        requireConnection();
        String sql = SELECT_ALL + " WHERE category = ? " + ORDER_BY_DEFAULT;
        return queryWithParam(sql, category);
    }

    /**
     * Lädt Datensätze gefiltert nach Kategorie UND Status.
     *
     * @param category Kategorie-Filter (null = kein Filter)
     * @param status   Status-Filter (null = kein Filter)
     * @throws SQLException bei Datenbankfehler
     */
    public static List<DashboardRow> loadFiltered(String category,
                                                   String status) throws SQLException {
        requireConnection();
        StringBuilder where = new StringBuilder();
        List<String> params = new ArrayList<>();

        if (category != null && !category.isEmpty()) {
            where.append("category = ?");
            params.add(category);
        }
        if (status != null && !status.isEmpty()) {
            if (where.length() > 0) where.append(" AND ");
            where.append("status = ?");
            params.add(status);
        }
        return loadData(where.length() > 0 ? where.toString() : null);
    }

    /**
     * Lädt alle Datensätze eines bestimmten Jahres.
     *
     * @param year  Vierstellige Jahreszahl (z.B. 2024)
     * @throws SQLException bei Datenbankfehler
     */
    public static List<DashboardRow> loadByYear(int year) throws SQLException {
        requireConnection();
        String sql = SELECT_ALL
                + " WHERE EXTRACT(YEAR FROM timestamp) = ?"
                + ORDER_BY_DEFAULT;
        return queryWithParam(sql, String.valueOf(year));
    }

    /**
     * Lädt einen einzelnen Datensatz per ID.
     *
     * @return {@code null}, wenn kein Datensatz mit dieser ID existiert
     * @throws SQLException bei Datenbankfehler
     */
    public static DashboardRow loadById(long id) throws SQLException {
        requireConnection();
        String sql = SELECT_ALL + " WHERE id = ?";
        List<DashboardRow> result = queryWithParam(sql, String.valueOf(id));
        return result.isEmpty() ? null : result.get(0);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Filter-Daten für FComboBox (DISTINCT-Abfragen)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Gibt alle unterschiedlichen Kategorien zurück — für FComboBox-Befüllung.
     *
     * @return Alphabetisch sortierte, unveränderliche Liste
     * @throws SQLException bei Datenbankfehler
     */
    public static List<String> getDistinctCategories() throws SQLException {
        requireConnection();
        return queryDistinct("SELECT DISTINCT category FROM " + TABLE
                + " ORDER BY category");
    }

    /**
     * Gibt alle unterschiedlichen Status-Werte zurück — für FComboBox-Befüllung.
     *
     * @return Alphabetisch sortierte, unveränderliche Liste
     * @throws SQLException bei Datenbankfehler
     */
    public static List<String> getDistinctStatuses() throws SQLException {
        requireConnection();
        return queryDistinct("SELECT DISTINCT status FROM " + TABLE
                + " ORDER BY status");
    }

    /**
     * Gibt alle vorhandenen Jahre zurück — für Jahres-Filter.
     *
     * @return Sortierte Liste (neueste zuerst)
     * @throws SQLException bei Datenbankfehler
     */
    public static List<Integer> getDistinctYears() throws SQLException {
        requireConnection();
        String sql = "SELECT DISTINCT EXTRACT(YEAR FROM timestamp) AS yr "
                + "FROM " + TABLE + " ORDER BY yr DESC";
        List<Integer> years = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                years.add(rs.getInt(1));
            }
        }
        return Collections.unmodifiableList(years);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SwingWorker-Wrapper (asynchron, EDT-safe)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Callback-Interface für asynchrone Lade-Operationen.
     *
     * <p>Alle Methoden werden auf dem <strong>Event Dispatch Thread (EDT)</strong>
     * aufgerufen — direkte Swing-Zugriffe sind sicher.</p>
     */
    public interface LoadCallback {
        /**
         * Wird aufgerufen, wenn die Daten erfolgreich geladen wurden.
         *
         * @param data Unveränderliche Liste der Ergebniszeilen
         */
        void onSuccess(List<DashboardRow> data);

        /**
         * Wird aufgerufen, wenn ein Fehler aufgetreten ist.
         *
         * @param error Der aufgetretene Fehler
         */
        void onError(Exception error);
    }

    /**
     * Lädt Daten asynchron (Hintergrund-Thread) und ruft {@code callback} auf dem EDT auf.
     *
     * <p>Die UI bleibt während der Abfrage vollständig reaktionsfähig.</p>
     *
     * @param whereClause WHERE-Bedingung oder {@code null} für alle Datensätze
     * @param callback    Callback für Erfolg oder Fehler
     * @return Der gestartete {@code SwingWorker} (kann via {@code cancel(true)} abgebrochen werden)
     */
    public static SwingWorker<List<DashboardRow>, Void> loadAsync(
            final String whereClause,
            final LoadCallback callback) {

        SwingWorker<List<DashboardRow>, Void> worker =
                new SwingWorker<List<DashboardRow>, Void>() {

                    @Override
                    protected List<DashboardRow> doInBackground() throws Exception {
                        // Läuft NICHT auf dem EDT — DB-Zugriff sicher
                        return loadData(whereClause);
                    }

                    @Override
                    protected void done() {
                        // Läuft auf dem EDT — Swing-Zugriffe sicher
                        if (isCancelled()) return;
                        try {
                            callback.onSuccess(get());
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            callback.onError(e);
                        } catch (ExecutionException e) {
                            Throwable cause = e.getCause();
                            callback.onError(cause instanceof Exception
                                    ? (Exception) cause
                                    : e);
                        }
                    }
                };

        worker.execute();
        return worker;
    }

    /**
     * Lädt Daten nach Kategorie asynchron.
     *
     * @param category Kategorie-Filter
     * @param callback Callback für Erfolg oder Fehler
     * @return Der gestartete {@code SwingWorker}
     */
    public static SwingWorker<List<DashboardRow>, Void> loadByCategoryAsync(
            final String category,
            final LoadCallback callback) {
        return loadAsync("category = '" + escapeSql(category) + "'", callback);
    }

    /**
     * Lädt Daten nach Status asynchron.
     *
     * @param status   Status-Filter
     * @param callback Callback für Erfolg oder Fehler
     * @return Der gestartete {@code SwingWorker}
     */
    public static SwingWorker<List<DashboardRow>, Void> loadByStatusAsync(
            final String status,
            final LoadCallback callback) {
        return loadAsync("status = '" + escapeSql(status) + "'", callback);
    }

    /**
     * Lädt Daten nach Kategorie UND Status asynchron.
     *
     * @param category  Kategorie-Filter (null = kein Filter)
     * @param status    Status-Filter (null = kein Filter)
     * @param callback  Callback für Erfolg oder Fehler
     * @return Der gestartete {@code SwingWorker}
     */
    public static SwingWorker<List<DashboardRow>, Void> loadFilteredAsync(
            final String category,
            final String status,
            final LoadCallback callback) {

        StringBuilder where = new StringBuilder();
        if (category != null && !category.isEmpty()) {
            where.append("category = '").append(escapeSql(category)).append("'");
        }
        if (status != null && !status.isEmpty()) {
            if (where.length() > 0) where.append(" AND ");
            where.append("status = '").append(escapeSql(status)).append("'");
        }
        return loadAsync(where.length() > 0 ? where.toString() : null, callback);
    }

    /**
     * Lädt Daten und sortiert sie direkt nach dem Laden.
     *
     * @param whereClause WHERE-Bedingung oder {@code null}
     * @param comparator  Sortierung via {@link DashboardRowComparator}
     * @param callback    Callback für Erfolg oder Fehler
     * @return Der gestartete {@code SwingWorker}
     */
    public static SwingWorker<List<DashboardRow>, Void> loadSortedAsync(
            final String whereClause,
            final DashboardRowComparator comparator,
            final LoadCallback callback) {

        SwingWorker<List<DashboardRow>, Void> worker =
                new SwingWorker<List<DashboardRow>, Void>() {

                    @Override
                    protected List<DashboardRow> doInBackground() throws Exception {
                        List<DashboardRow> data = new ArrayList<>(loadData(whereClause));
                        if (comparator != null) {
                            Collections.sort(data, comparator);
                        }
                        return Collections.unmodifiableList(data);
                    }

                    @Override
                    protected void done() {
                        if (isCancelled()) return;
                        try {
                            callback.onSuccess(get());
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            callback.onError(e);
                        } catch (ExecutionException e) {
                            Throwable cause = e.getCause();
                            callback.onError(cause instanceof Exception
                                    ? (Exception) cause
                                    : e);
                        }
                    }
                };

        worker.execute();
        return worker;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  ResultSet → DashboardRow Mapping
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Wandelt eine ResultSet-Zeile in eine {@link DashboardRow} um.
     * Alle Typ-Konvertierungen und {@code null}-Behandlungen hier — nie außerhalb.
     */
    private static DashboardRow mapRow(ResultSet rs) throws SQLException {
        long   id       = rs.getLong("id");
        String category = rs.getString("category");
        double rawValue = rs.getDouble("value");
        Double value    = rs.wasNull() ? null : rawValue;

        Timestamp sqlTs       = rs.getTimestamp("timestamp");
        LocalDateTime ts      = (sqlTs != null) ? sqlTs.toLocalDateTime() : null;

        String status     = rs.getString("status");
        String metricName = rs.getString("metric_name");

        // Pflichtfelder normalisieren
        if (category   == null) category   = "";
        if (status     == null) status     = "";
        if (metricName == null) metricName = "";

        return new DashboardRow(id, category, value, ts, status, metricName);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Interne Hilfsmethoden
    // ─────────────────────────────────────────────────────────────────────────

    private static List<DashboardRow> queryWithParam(String sql,
                                                      String param) throws SQLException {
        List<DashboardRow> rows = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
            }
        }
        return Collections.unmodifiableList(rows);
    }

    private static List<String> queryDistinct(String sql) throws SQLException {
        List<String> result = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String v = rs.getString(1);
                if (v != null) result.add(v);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static void requireConnection() {
        if (connection == null) {
            throw new IllegalStateException(
                    "Keine Datenbankverbindung gesetzt. "
                    + "OracleDataHelper.setConnection(conn) vor dem ersten Aufruf aufrufen.");
        }
    }

    /**
     * Minimale SQL-Escaping-Hilfe: einfache Anführungszeichen verdoppeln.
     * Für alle sicherheitskritischen Werte besser {@code PreparedStatement} nutzen.
     */
    private static String escapeSql(String value) {
        if (value == null) return "";
        return value.replace("'", "''");
    }

    // Kein öffentlicher Konstruktor — reine Utility-Klasse
    private OracleDataHelper() {}
}
