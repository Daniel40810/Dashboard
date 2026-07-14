package com.dan.dashboard.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * DashboardRow — universales, immutables Daten-Transfer-Objekt (DTO).
 *
 * <p>Kernprinzipien:</p>
 * <ul>
 *   <li>Immutable nach Konstruktion — alle Felder {@code final}.</li>
 *   <li>Keine Datenbank-Referenzen (kein {@code ResultSet}, kein JDBC-Typ).</li>
 *   <li>Thread-safe: mehrere UI-Komponenten lesen gleichzeitig, kein Lock nötig.</li>
 *   <li>Direkt nutzbar für {@code FTable}, {@code FBarChart}, {@code FLineChart},
 *       {@code FComboBox}-Filter, {@code FTree}-Hierarchien und Sortierung.</li>
 * </ul>
 *
 * <p>Abgeleitete Felder ({@code quarterNumber}, {@code displayName}, {@code valueFormatted})
 * werden einmalig im Konstruktor berechnet, damit die UI sie direkt verwenden kann
 * ohne eigene Transformationslogik.</p>
 *
 * @author com.dan
 */
public final class DashboardRow {

    // ── Kern-Felder (direkt aus Oracle) ──────────────────────────────────────

    /** Primärschlüssel aus der DB. Nie {@code null}. */
    public final long id;

    /** Kategorie-Label (z.B. "Sales", "Support", "Operations"). Nie {@code null}. */
    public final String category;

    /**
     * Numerischer Messwert. {@code null} bedeutet kein Wert (DB-NULL).
     * Charts ignorieren {@code null}-Werte beim Rendering.
     */
    public final Double value;

    /**
     * Zeitstempel. Bereits als {@code LocalDateTime} geliefert —
     * kein {@code java.sql.Timestamp} durchdringt diese Klasse.
     * Kann {@code null} sein, wenn DB-Feld leer.
     */
    public final LocalDateTime timestamp;

    /**
     * Status-Wert (z.B. "ACTIVE", "INACTIVE", "ARCHIVED").
     * Für Filter-Logik und FComboBox-Befüllung. Nie {@code null}.
     */
    public final String status;

    /**
     * Metrik-Name (z.B. "Revenue", "Tickets", "SLA%", "Leads", "OpenReqs").
     * Direkt aus der DB-Spalte {@code metric_name}. Kann leer sein.
     */
    public final String metricName;

    // ── Abgeleitete / angereicherte Felder ───────────────────────────────────

    /**
     * Quartal (1..4) des {@link #timestamp}. {@code null}, wenn kein Timestamp.
     * Direkt als X-Achsen-Key für {@code FLineChart} und {@code FBarChart} verwendbar.
     */
    public final Integer quarterNumber;

    /**
     * Jahr des {@link #timestamp}. {@code null}, wenn kein Timestamp.
     * Nützlich für Jahres-Filterung und Trend-Gruppierung.
     */
    public final Integer year;

    /**
     * Monatsnummer (1..12) des {@link #timestamp}. {@code null}, wenn kein Timestamp.
     */
    public final Integer month;

    /**
     * Anzeigename für UI-Labels: "{@code category} [{@code status}]".
     * Z.B. "Sales [ACTIVE]". Nie {@code null}.
     */
    public final String displayName;

    /**
     * Vorformatierter Wert als String für Tabellen-Zellen.
     * Z.B. "15.500,50" oder "–" für {@code null}-Werte.
     */
    public final String valueFormatted;

    /**
     * Kurz-Label für Charts: nur {@code category} ohne Status.
     * Identisch mit {@link #category} — explizit benannt für klarere Intent.
     */
    public final String chartLabel;

    // ── Formatierung ─────────────────────────────────────────────────────────

    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    /**
     * Timestamp als lesbare Zeichenkette ("15.01.2024 14:32").
     * Leer-String, wenn kein Timestamp.
     */
    public final String timestampDisplay;

    // ─────────────────────────────────────────────────────────────────────────
    //  Konstruktoren
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Haupt-Konstruktor. Alle abgeleiteten Felder werden hier einmalig berechnet.
     *
     * @param id         Primärschlüssel
     * @param category   Kategorie-Label (darf nicht {@code null} sein)
     * @param value      Messwert (darf {@code null} sein = kein Wert)
     * @param timestamp  Zeitstempel (darf {@code null} sein)
     * @param status     Status-Wert (darf nicht {@code null} sein)
     * @param metricName Metrik-Bezeichnung z.B. "Revenue", "Tickets" (darf leer sein)
     */
    public DashboardRow(long id,
                        String category,
                        Double value,
                        LocalDateTime timestamp,
                        String status,
                        String metricName) {
        // Pflichtfelder validieren
        if (category == null) throw new IllegalArgumentException("category darf nicht null sein");
        if (status   == null) throw new IllegalArgumentException("status darf nicht null sein");

        this.id         = id;
        this.category   = category;
        this.value      = value;
        this.timestamp  = timestamp;
        this.status     = status;
        this.metricName = (metricName != null) ? metricName : "";

        // Abgeleitete Zeit-Felder
        if (timestamp != null) {
            this.quarterNumber    = (timestamp.getMonthValue() - 1) / 3 + 1;
            this.year             = timestamp.getYear();
            this.month            = timestamp.getMonthValue();
            this.timestampDisplay = timestamp.format(DISPLAY_FORMATTER);
        } else {
            this.quarterNumber    = null;
            this.year             = null;
            this.month            = null;
            this.timestampDisplay = "";
        }

        // Abgeleitete Anzeige-Felder
        this.displayName    = category + " [" + status + "]";
        this.chartLabel     = category;
        this.valueFormatted = (value != null)
                ? String.format("%,.2f", value)
                : "\u2013"; // "–"
    }

    /**
     * Abwärtskompatibeler Konstruktor ohne {@code metricName}.
     * Setzt {@code metricName} auf Leer-String.
     */
    public DashboardRow(long id,
                        String category,
                        Double value,
                        LocalDateTime timestamp,
                        String status) {
        this(id, category, value, timestamp, status, "");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Convenience: Daten-Zugriff als Object-Array (für FTable)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Liefert die Felder als {@code Object[]}-Zeile für die Verwendung in
     * {@code DefaultTableModel} / {@code FTable}.
     *
     * <p>Reihenfolge: {@code [id, category, valueFormatted, timestampDisplay, status]}</p>
     */
    public Object[] toTableRow() {
        return new Object[] { id, category, valueFormatted, timestampDisplay, status };
    }

    /**
     * Spaltennamen, die zu {@link #toTableRow()} passen.
     * Statisch abrufbar ohne Instanz.
     */
    public static String[] columnNames() {
        return new String[] { "ID", "Kategorie", "Wert", "Zeitstempel", "Status" };
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Standard-Methoden
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public String toString() {
        return "DashboardRow{id=" + id
                + ", category='" + category + '\''
                + ", value=" + valueFormatted
                + ", Q" + quarterNumber
                + ", status='" + status + '\''
                + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DashboardRow)) return false;
        DashboardRow other = (DashboardRow) o;
        return this.id == other.id;
    }

    @Override
    public int hashCode() {
        return Long.valueOf(id).hashCode();
    }
}
