package com.dan.dashboard.sort;

import com.dan.dashboard.model.DashboardRow;
import java.util.Comparator;

/**
 * DashboardRowComparator — typsichere, mehrstufige Sortierung für {@link DashboardRow}.
 *
 * <p>Verwendung mit {@code FTable} und {@code java.util.Collections.sort()}:</p>
 * <pre>
 *   // Aufsteigend nach Kategorie, dann nach Wert absteigend
 *   Comparator&lt;DashboardRow&gt; cmp = DashboardRowComparator
 *       .by(DashboardRowComparator.Field.CATEGORY)
 *       .thenBy(DashboardRowComparator.Field.VALUE, false);
 *
 *   List&lt;DashboardRow&gt; sorted = new ArrayList&lt;&gt;(rows);
 *   Collections.sort(sorted, cmp);
 *   fTable.setData(sorted);
 * </pre>
 *
 * <p>Alle Vergleiche sind {@code null}-sicher:
 * {@code null}-Werte landen immer am Ende, egal ob auf- oder absteigend.</p>
 *
 * @author com.dan
 */
public final class DashboardRowComparator implements Comparator<DashboardRow> {

    // ─────────────────────────────────────────────────────────────────────────
    //  Sortierbares Feld
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Alle sortierbaren Felder von {@link DashboardRow}.
     * Werden als Spalten-Auswahl im FTable-Header-Klick-Handler genutzt.
     */
    public enum Field {
        ID              ("ID"),
        CATEGORY        ("Kategorie"),
        VALUE           ("Wert"),
        TIMESTAMP       ("Zeitstempel"),
        STATUS          ("Status"),
        QUARTER         ("Quartal"),
        YEAR            ("Jahr"),
        DISPLAY_NAME    ("Anzeigename"),
        VALUE_FORMATTED ("Wert (formatiert)");

        /** Anzeigename für UI (z.B. ComboBox-Einträge). */
        public final String label;

        Field(String label) {
            this.label = label;
        }

        /**
         * Liefert den Rohwert des Feldes aus einer {@link DashboardRow}.
         * Gibt {@code null} zurück, wenn das Feld keinen Wert hat.
         */
        @SuppressWarnings("unchecked")
        public Comparable<Object> extract(DashboardRow row) {
            switch (this) {
                case ID:              return (Comparable<Object>)(Comparable<?>) row.id;
                case CATEGORY:        return (Comparable<Object>)(Comparable<?>) row.category;
                case VALUE:           return (Comparable<Object>)(Comparable<?>) row.value;
                case TIMESTAMP:       return (Comparable<Object>)(Comparable<?>) row.timestamp;
                case STATUS:          return (Comparable<Object>)(Comparable<?>) row.status;
                case QUARTER:         return (Comparable<Object>)(Comparable<?>) row.quarterNumber;
                case YEAR:            return (Comparable<Object>)(Comparable<?>) row.year;
                case DISPLAY_NAME:    return (Comparable<Object>)(Comparable<?>) row.displayName;
                case VALUE_FORMATTED: return (Comparable<Object>)(Comparable<?>) row.valueFormatted;
                default:              return null;
            }
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Zustand
    // ─────────────────────────────────────────────────────────────────────────

    private final Field   field;
    private final boolean ascending;
    private final DashboardRowComparator next; // verkettete Stufe

    // ─────────────────────────────────────────────────────────────────────────
    //  Konstruktoren (privat — Einstieg über Factory-Methoden)
    // ─────────────────────────────────────────────────────────────────────────

    private DashboardRowComparator(Field field, boolean ascending,
                                   DashboardRowComparator next) {
        this.field     = field;
        this.ascending = ascending;
        this.next      = next;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Factory / Builder API
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Startet einen neuen Comparator nach {@code field}, aufsteigend.
     *
     * @param field Primäres Sortierfeld
     */
    public static DashboardRowComparator by(Field field) {
        return by(field, true);
    }

    /**
     * Startet einen neuen Comparator nach {@code field}.
     *
     * @param field     Primäres Sortierfeld
     * @param ascending {@code true} = aufsteigend, {@code false} = absteigend
     */
    public static DashboardRowComparator by(Field field, boolean ascending) {
        if (field == null) throw new IllegalArgumentException("field darf nicht null sein");
        return new DashboardRowComparator(field, ascending, null);
    }

    /**
     * Fügt eine weitere Sortierstufe hinzu (Tiebreaker).
     * Die neue Stufe wird nur bei Gleichstand in den vorherigen Stufen angewandt.
     *
     * @param field     Weiteres Sortierfeld
     * @param ascending Richtung
     * @return Neuer Comparator mit dieser Kette
     */
    public DashboardRowComparator thenBy(Field field, boolean ascending) {
        return new DashboardRowComparator(this.field, this.ascending,
                new DashboardRowComparator(field, ascending, this.next));
    }

    /**
     * Convenience: thenBy aufsteigend.
     */
    public DashboardRowComparator thenBy(Field field) {
        return thenBy(field, true);
    }

    /**
     * Kehrt die Richtung des primären Feldes um.
     * Nützlich für Header-Klick-Toggle in FTable.
     */
    public DashboardRowComparator reversed() {
        return new DashboardRowComparator(field, !ascending, next);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Vorbereitete Standard-Comparatoren (statische Presets)
    // ─────────────────────────────────────────────────────────────────────────

    /** Aufsteigend nach ID (Standardreihenfolge aus DB). */
    public static final DashboardRowComparator BY_ID_ASC =
            by(Field.ID, true);

    /** Absteigend nach ID (neueste zuerst). */
    public static final DashboardRowComparator BY_ID_DESC =
            by(Field.ID, false);

    /** Aufsteigend nach Kategorie, dann nach Wert absteigend. */
    public static final DashboardRowComparator BY_CATEGORY_THEN_VALUE =
            by(Field.CATEGORY).thenBy(Field.VALUE, false);

    /** Absteigend nach Wert (Top-Werte zuerst). */
    public static final DashboardRowComparator BY_VALUE_DESC =
            by(Field.VALUE, false);

    /** Aufsteigend nach Zeitstempel (älteste zuerst). */
    public static final DashboardRowComparator BY_TIMESTAMP_ASC =
            by(Field.TIMESTAMP, true);

    /** Absteigend nach Zeitstempel (neueste zuerst). */
    public static final DashboardRowComparator BY_TIMESTAMP_DESC =
            by(Field.TIMESTAMP, false);

    /** Aufsteigend nach Status, dann nach Kategorie. */
    public static final DashboardRowComparator BY_STATUS_THEN_CATEGORY =
            by(Field.STATUS).thenBy(Field.CATEGORY);

    /** Aufsteigend nach Quartal, dann absteigend nach Wert. */
    public static final DashboardRowComparator BY_QUARTER_THEN_VALUE =
            by(Field.QUARTER).thenBy(Field.VALUE, false);

    // ─────────────────────────────────────────────────────────────────────────
    //  Comparator.compare()
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public int compare(DashboardRow a, DashboardRow b) {
        int result = compareField(a, b, field, ascending);
        if (result != 0 || next == null) return result;
        return next.compare(a, b);
    }

    /**
     * Null-sicherer Einzelfeld-Vergleich.
     * {@code null}-Werte kommen immer ans Ende, unabhängig von der Richtung.
     */
    @SuppressWarnings("unchecked")
    private static int compareField(DashboardRow a, DashboardRow b,
                                    Field field, boolean ascending) {
        Comparable<Object> va = field.extract(a);
        Comparable<Object> vb = field.extract(b);

        if (va == null && vb == null) return 0;
        if (va == null) return  1; // null immer ans Ende
        if (vb == null) return -1; // null immer ans Ende

        int cmp = va.compareTo(vb);
        return ascending ? cmp : -cmp;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Hilfsmethode: Comparator aus Spalten-Index (für FTable-Header-Klick)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Liefert einen Comparator passend zum Spalten-Index aus
     * {@link com.dan.dashboard.model.DashboardRow#columnNames()}.
     *
     * <p>Mapping:</p>
     * <ul>
     *   <li>0 → ID</li>
     *   <li>1 → CATEGORY</li>
     *   <li>2 → VALUE</li>
     *   <li>3 → TIMESTAMP</li>
     *   <li>4 → STATUS</li>
     * </ul>
     *
     * @param columnIndex  Spalten-Index aus FTable (0-basiert)
     * @param ascending    Sortierrichtung
     * @return passender {@code DashboardRowComparator}
     * @throws IllegalArgumentException bei unbekanntem Spalten-Index
     */
    public static DashboardRowComparator forColumn(int columnIndex, boolean ascending) {
        switch (columnIndex) {
            case 0: return by(Field.ID,        ascending);
            case 1: return by(Field.CATEGORY,  ascending);
            case 2: return by(Field.VALUE,      ascending);
            case 3: return by(Field.TIMESTAMP,  ascending);
            case 4: return by(Field.STATUS,     ascending);
            default:
                throw new IllegalArgumentException(
                        "Unbekannter Spalten-Index: " + columnIndex);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  toString
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("DashboardRowComparator[")
                .append(field.label)
                .append(ascending ? " ASC" : " DESC");
        DashboardRowComparator tail = next;
        while (tail != null) {
            sb.append(" → ").append(tail.field.label)
              .append(tail.ascending ? " ASC" : " DESC");
            tail = tail.next;
        }
        sb.append(']');
        return sb.toString();
    }
}
