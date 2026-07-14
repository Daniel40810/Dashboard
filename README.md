# F-Style KPI-Dashboard

ReagenzglasBar Laboratory Dark Look — Oracle 21c KPI-Dashboard  
Gebaut mit `com.dan` F-Style Swing-Komponentenbibliothek.

---

## Projektstruktur

```
dashboard/
├── src/
│   └── com/dan/dashboard/
│       ├── DashboardDemo.java          ← Einstiegspunkt (main)
│       ├── db/
│       │   └── OracleDataHelper.java   ← JDBC-Bridge + SwingWorker
│       ├── model/
│       │   └── DashboardRow.java       ← Immutables DTO
│       ├── sort/
│       │   └── DashboardRowComparator.java
│       ├── util/
│       │   └── DashboardDataHelper.java ← Aggregation, Filter
│       └── ui/
│           ├── FConnectionDialog.java   ← Login-Dialog
│           ├── FDashboardFrame.java     ← Haupt-Frame
│           ├── FDashboardFilterPanel.java
│           ├── FDashboardTablePanel.java
│           ├── FDashboardChartPanel.java
│           ├── FDashboardKpiPanel.java
│           ├── FDashboardExportButton.java
│           └── FDashboardDetailOverlay.java
├── lib/
│   ├── ojdbc11.jar          ← Oracle JDBC (JDK 11+) ODER
│   │   ojdbc8.jar           ← Oracle JDBC (JDK 8)
│   └── f-style-swing.jar    ← com.dan Komponentenbibliothek
├── sql/
│   └── dashboard_schema.sql ← Tabelle + INSERT ALL Musterdaten
├── build.xml                ← Ant-Build
└── README.md
```

---

## Voraussetzungen

| Was | Version |
|-----|---------|
| JDK | 8 oder höher |
| Apache Ant | 1.9+ |
| Oracle Database | 21c (oder 19c, 12c) |
| ojdbc | `ojdbc11.jar` für JDK 11+, `ojdbc8.jar` für JDK 8 |

---

## Setup

### 1. Datenbank vorbereiten

```sql
-- In SQL*Plus oder SQLcl als SYSDBA oder mit CREATE TABLE-Rechten:
@sql/dashboard_schema.sql
```

Das Script legt die Tabelle `dashboard_demo` an und fügt 98 Musterdatensätze ein (7 Teams × 12 Monate 2023 + 2024 ACTIVE).

### 2. JAR-Abhängigkeiten in lib/ ablegen

```
lib/
  ojdbc11.jar        -- aus Oracle Instant Client oder Maven Central
  f-style-swing.jar  -- com.dan Komponentenbibliothek
```

ojdbc11.jar herunterladen:
```
https://www.oracle.com/database/technologies/appdev/jdbc-downloads.html
```
oder via Maven:
```xml
<dependency>
    <groupId>com.oracle.database.jdbc</groupId>
    <artifactId>ojdbc11</artifactId>
    <version>21.9.0.0</version>
</dependency>
```

### 3. Bauen

```bash
ant all
```

Erzeugt `dist/dashboard.jar`.

### 4. Starten

```bash
java -jar dist/dashboard.jar
```

Beim Start erscheint der **Connection-Dialog** — URL, Benutzer und Passwort eingeben.

**Typische JDBC-URLs für Oracle 21c:**

| Setup | URL |
|-------|-----|
| Oracle XE lokal | `jdbc:oracle:thin:@localhost:1521/XE` |
| PDB (pdborcl) | `jdbc:oracle:thin:@localhost:1521/pdborcl` |
| SID (veraltet) | `jdbc:oracle:thin:@localhost:1521:ORCL` |
| Remote | `jdbc:oracle:thin:@hostname:1521/servicename` |

---

## Build-Targets

| Target | Beschreibung |
|--------|-------------|
| `ant all` | clean + compile + jar (Standard) |
| `ant compile` | Nur kompilieren |
| `ant jar` | Thin JAR (lib/ wird referenziert) |
| `ant fat-jar` | Fat JAR (alle Abhängigkeiten enthalten) |
| `ant run` | Bauen und direkt starten |
| `ant clean` | Build- und Dist-Ordner löschen |

### Thin JAR vs. Fat JAR

**Thin JAR** (`ant jar`, Standard):  
`dist/dashboard.jar` referenziert `../lib/*.jar` im Manifest.  
→ `dist/` und `lib/` müssen zusammen bleiben.

**Fat JAR** (`ant fat-jar`):  
`dist/dashboard-fat.jar` enthält alle Abhängigkeiten entpackt.  
→ Eine einzige Datei, überall startbar.  
→ Beachte Oracle JDBC-Lizenzbedingungen bei Weitergabe.

---

## Features

- **KPI-Cards** — Summe, Max, Durchschnitt, Anzahl mit Zähl-Animation
- **Filter** — Kategorie + Status (lokal, kein DB-Roundtrip)
- **Tabelle** — sortierbar per Spalten-Klick (DashboardRowComparator)
- **BarChart** — Umsatz aggregiert nach Kategorie, Hover-Tooltip
- **LineChart** — Trend nach Quartal, Reveal-Animation
- **Detail-Overlay** — Klick auf Tabellenzeile öffnet Glas-Card
- **CSV-Export** — gefilterte Daten als UTF-8-BOM-CSV (Excel-kompatibel)
- **Connection-Dialog** — URL/User/Pass mit Preferences-Speicherung

---

## Paket-Übersicht

| Paket | Inhalt |
|-------|--------|
| `com.dan.dashboard` | `DashboardDemo` (main) |
| `com.dan.dashboard.db` | `OracleDataHelper` — JDBC + SwingWorker |
| `com.dan.dashboard.model` | `DashboardRow` — immutables DTO |
| `com.dan.dashboard.sort` | `DashboardRowComparator` |
| `com.dan.dashboard.util` | `DashboardDataHelper` — Aggregation/Filter |
| `com.dan.dashboard.ui` | Alle UI-Klassen (Frame, Panels, Dialog) |
