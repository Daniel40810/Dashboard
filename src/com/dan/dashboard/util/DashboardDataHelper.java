package com.dan.dashboard.util;

import com.dan.dashboard.model.DashboardRow;

import java.util.*;

/**
 * DashboardDataHelper — statische Aggregations- und Gruppen-Utility.
 *
 * <p>Alle Methoden sind zustandslos und arbeiten auf
 * {@code List<DashboardRow>}. Kein DB-Zugriff, kein Swing — reine
 * Datentransformation für FBarChart, FLineChart und FTable.</p>
 *
 * @author com.dan
 */
public final class DashboardDataHelper {

    // ── Chart-Aggregationen ──────────────────────────────────────────────────

    /**
     * Summiert {@code value} pro {@code category}.
     * Reihenfolge: alphabetisch nach Kategorie.
     * {@code null}-Werte werden übersprungen.
     *
     * @return LinkedHashMap (Einfügereihenfolge = alphabetisch sortiert)
     */
    public static Map<String, Double> aggregateByCategory(List<DashboardRow> rows) {
        Map<String, Double> result = new TreeMap<>();
        for (DashboardRow row : rows) {
            if (row.value == null || row.category == null || row.category.isEmpty()) continue;
            Double existing = result.get(row.category);
            result.put(row.category,
                    existing == null ? row.value : existing + row.value);
        }
        return result;
    }

    /**
     * Summiert {@code value} pro Quartal (1–4).
     * Nur Zeilen mit gesetztem {@code quarterNumber} fließen ein.
     * Reihenfolge: Q1 → Q4.
     *
     * @return TreeMap mit Keys 1–4
     */
    public static Map<Integer, Double> aggregateByQuarter(List<DashboardRow> rows) {
        Map<Integer, Double> result = new TreeMap<>();
        for (DashboardRow row : rows) {
            if (row.value == null || row.quarterNumber == null) continue;
            Double existing = result.get(row.quarterNumber);
            result.put(row.quarterNumber,
                    existing == null ? row.value : existing + row.value);
        }
        return result;
    }

    /**
     * Summiert {@code value} pro Jahr.
     * Reihenfolge: aufsteigend nach Jahr.
     *
     * @return TreeMap mit Jahreszahlen als Keys
     */
    public static Map<Integer, Double> aggregateByYear(List<DashboardRow> rows) {
        Map<Integer, Double> result = new TreeMap<>();
        for (DashboardRow row : rows) {
            if (row.value == null || row.year == null) continue;
            Double existing = result.get(row.year);
            result.put(row.year,
                    existing == null ? row.value : existing + row.value);
        }
        return result;
    }

    /**
     * Summiert {@code value} pro Monat (1–12).
     * Nützlich für Monats-Trend innerhalb eines Jahres.
     *
     * @return TreeMap mit Monatsnummern 1–12 als Keys
     */
    public static Map<Integer, Double> aggregateByMonth(List<DashboardRow> rows) {
        Map<Integer, Double> result = new TreeMap<>();
        for (DashboardRow row : rows) {
            if (row.value == null || row.month == null) continue;
            Double existing = result.get(row.month);
            result.put(row.month,
                    existing == null ? row.value : existing + row.value);
        }
        return result;
    }

    // ── Gruppen-Hilfsmethoden ────────────────────────────────────────────────

    /**
     * Gruppiert Rows nach Kategorie.
     *
     * @return LinkedHashMap: category → Liste aller passenden Rows
     */
    public static Map<String, List<DashboardRow>> groupByCategory(List<DashboardRow> rows) {
        Map<String, List<DashboardRow>> result = new LinkedHashMap<>();
        for (DashboardRow row : rows) {
            if (row.category == null || row.category.isEmpty()) continue;
            List<DashboardRow> group = result.get(row.category);
            if (group == null) {
                group = new ArrayList<>();
                result.put(row.category, group);
            }
            group.add(row);
        }
        return result;
    }

    /**
     * Gruppiert Rows nach Status ("ACTIVE" / "CLOSED").
     *
     * @return Map: status → Liste der Rows
     */
    public static Map<String, List<DashboardRow>> groupByStatus(List<DashboardRow> rows) {
        Map<String, List<DashboardRow>> result = new LinkedHashMap<>();
        for (DashboardRow row : rows) {
            if (row.status == null || row.status.isEmpty()) continue;
            List<DashboardRow> group = result.get(row.status);
            if (group == null) {
                group = new ArrayList<>();
                result.put(row.status, group);
            }
            group.add(row);
        }
        return result;
    }

    // ── Filter-Hilfsmethoden ─────────────────────────────────────────────────

    /**
     * Filtert Rows nach Kategorie. Leerer String oder null → kein Filter.
     */
    public static List<DashboardRow> filterByCategory(List<DashboardRow> rows,
                                                       String category) {
        if (category == null || category.isEmpty()) return rows;
        List<DashboardRow> result = new ArrayList<>();
        for (DashboardRow row : rows) {
            if (category.equals(row.category)) result.add(row);
        }
        return result;
    }

    /**
     * Filtert Rows nach Status. Leerer String oder null → kein Filter.
     */
    public static List<DashboardRow> filterByStatus(List<DashboardRow> rows,
                                                     String status) {
        if (status == null || status.isEmpty()) return rows;
        List<DashboardRow> result = new ArrayList<>();
        for (DashboardRow row : rows) {
            if (status.equals(row.status)) result.add(row);
        }
        return result;
    }

    /**
     * Kombinierter Filter: Kategorie UND Status.
     * Null oder leer = kein Filter für diese Dimension.
     */
    public static List<DashboardRow> filter(List<DashboardRow> rows,
                                            String category,
                                            String status) {
        List<DashboardRow> result = new ArrayList<>();
        for (DashboardRow row : rows) {
            boolean catMatch = (category == null || category.isEmpty()
                    || category.equals(row.category));
            boolean stMatch  = (status == null || status.isEmpty()
                    || status.equals(row.status));
            if (catMatch && stMatch) result.add(row);
        }
        return result;
    }

    // ── Statistik ────────────────────────────────────────────────────────────

    /** Summe aller value-Felder (null-sicher). */
    public static double sum(List<DashboardRow> rows) {
        double total = 0.0;
        for (DashboardRow row : rows) {
            if (row.value != null) total += row.value;
        }
        return total;
    }

    /** Maximaler value (Double.MIN_VALUE wenn leer). */
    public static double max(List<DashboardRow> rows) {
        double m = Double.MIN_VALUE;
        for (DashboardRow row : rows) {
            if (row.value != null && row.value > m) m = row.value;
        }
        return m;
    }

    /** Anzahl Rows mit nicht-null value. */
    public static int countWithValue(List<DashboardRow> rows) {
        int n = 0;
        for (DashboardRow row : rows) {
            if (row.value != null) n++;
        }
        return n;
    }

    /** Durchschnitt der value-Felder (0.0 wenn leer). */
    public static double average(List<DashboardRow> rows) {
        int n = countWithValue(rows);
        return n == 0 ? 0.0 : sum(rows) / n;
    }

    // ── Monatsnamen ──────────────────────────────────────────────────────────

    /** Gibt den deutschen Monatsnamen für einen Monat (1–12) zurück. */
    public static String monthName(int month) {
        switch (month) {
            case 1:  return "Jan";
            case 2:  return "Feb";
            case 3:  return "Mär";
            case 4:  return "Apr";
            case 5:  return "Mai";
            case 6:  return "Jun";
            case 7:  return "Jul";
            case 8:  return "Aug";
            case 9:  return "Sep";
            case 10: return "Okt";
            case 11: return "Nov";
            case 12: return "Dez";
            default: return "?";
        }
    }

    /** Gibt Quartal-Label zurück: "Q1" … "Q4". */
    public static String quarterLabel(int quarter) {
        return "Q" + quarter;
    }

    // Utility-Klasse — kein Konstruktor
    private DashboardDataHelper() {}
}
