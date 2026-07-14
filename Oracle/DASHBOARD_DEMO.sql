-- ═══════════════════════════════════════════════════════════════════════════
--  DASHBOARD_DEMO — Oracle 21c Setup
-- ═══════════════════════════════════════════════════════════════════════════

-- Tabelle anlegen
CREATE TABLE DASHBOARD_DEMO (
    id            NUMBER PRIMARY KEY,
    category      VARCHAR2(50)  NOT NULL,  -- Team: "Sales DE", "Enterprise", etc.
    value         NUMBER(12,2),            -- KPI-Wert: €, Tickets, %, etc.
    timestamp     DATE          NOT NULL,  -- Monat-Ende (z.B. 28.02.2024)
    status        VARCHAR2(10)  NOT NULL,  -- "ACTIVE" oder "CLOSED"
    metric_name   VARCHAR2(100),           -- Optional: "Revenue", "Tickets", "SLA%"
    created_at    DATE DEFAULT SYSDATE
);

-- Indizes für Filter-Performance
CREATE INDEX idx_dashboard_category  ON dashboard_demo(category);
CREATE INDEX idx_dashboard_timestamp ON dashboard_demo(timestamp);
CREATE INDEX idx_dashboard_status    ON dashboard_demo(status);

-- ═══════════════════════════════════════════════════════════════════════════
--  MUSTERDATEN: INSERT ALL (sauber, effizient)
-- ═══════════════════════════════════════════════════════════════════════════

INSERT ALL
  -- Sales DE: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (1,   'Sales DE', 320000,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (2,   'Sales DE', 345000,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (3,   'Sales DE', 380000,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (4,   'Sales DE', 410000,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (5,   'Sales DE', 450000,   TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (6,   'Sales DE', 480000,   TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (7,   'Sales DE', 520000,   TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (8,   'Sales DE', 495000,   TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (9,   'Sales DE', 510000,   TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (10,  'Sales DE', 540000,   TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (11,  'Sales DE', 580000,   TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (12,  'Sales DE', 620000,   TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')

  -- Sales FR: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (13,  'Sales FR', 210000,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (14,  'Sales FR', 235000,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (15,  'Sales FR', 260000,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (16,  'Sales FR', 280000,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (17,  'Sales FR', 305000,   TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (18,  'Sales FR', 325000,   TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (19,  'Sales FR', 350000,   TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (20,  'Sales FR', 335000,   TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (21,  'Sales FR', 360000,   TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (22,  'Sales FR', 380000,   TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (23,  'Sales FR', 410000,   TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (24,  'Sales FR', 440000,   TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')

  -- Enterprise Solutions: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (25,  'Enterprise Solutions', 850000,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (26,  'Enterprise Solutions', 920000,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (27,  'Enterprise Solutions', 880000,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (28,  'Enterprise Solutions', 950000,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (29,  'Enterprise Solutions', 1100000,  TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (30,  'Enterprise Solutions', 1050000,  TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (31,  'Enterprise Solutions', 1200000,  TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (32,  'Enterprise Solutions', 1150000,  TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (33,  'Enterprise Solutions', 1080000,  TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (34,  'Enterprise Solutions', 1220000,  TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (35,  'Enterprise Solutions', 1350000,  TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (36,  'Enterprise Solutions', 1400000,  TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'Revenue')

  -- Support Team: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (37,  'Support Team', 1850,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (38,  'Support Team', 1920,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (39,  'Support Team', 2100,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (40,  'Support Team', 2280,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (41,  'Support Team', 2450,   TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (42,  'Support Team', 2380,   TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (43,  'Support Team', 2650,   TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (44,  'Support Team', 2510,   TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (45,  'Support Team', 2420,   TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (46,  'Support Team', 2680,   TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (47,  'Support Team', 2790,   TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (48,  'Support Team', 2950,   TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'Tickets')

  -- Operations: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (49,  'Operations', 92.5,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (50,  'Operations', 94.2,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (51,  'Operations', 91.8,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (52,  'Operations', 95.1,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (53,  'Operations', 93.7,   TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (54,  'Operations', 96.3,   TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (55,  'Operations', 95.8,   TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (56,  'Operations', 94.9,   TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (57,  'Operations', 96.1,   TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (58,  'Operations', 97.2,   TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (59,  'Operations', 96.5,   TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (60,  'Operations', 97.8,   TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'SLA%')

  -- Product Marketing: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (61,  'Product Marketing', 8200,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (62,  'Product Marketing', 9100,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (63,  'Product Marketing', 9800,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (64,  'Product Marketing', 10500,  TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (65,  'Product Marketing', 11200,  TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (66,  'Product Marketing', 10800,  TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (67,  'Product Marketing', 11600,  TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (68,  'Product Marketing', 11000,  TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (69,  'Product Marketing', 11900,  TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (70,  'Product Marketing', 12800,  TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (71,  'Product Marketing', 13200,  TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (72,  'Product Marketing', 13900,  TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'Leads')

  -- HR / Recruiting: 2023 (CLOSED)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (73,  'HR / Recruiting', 12,   TO_DATE('28.01.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (74,  'HR / Recruiting', 15,   TO_DATE('28.02.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (75,  'HR / Recruiting', 18,   TO_DATE('31.03.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (76,  'HR / Recruiting', 14,   TO_DATE('30.04.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (77,  'HR / Recruiting', 16,   TO_DATE('31.05.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (78,  'HR / Recruiting', 13,   TO_DATE('30.06.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (79,  'HR / Recruiting', 19,   TO_DATE('31.07.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (80,  'HR / Recruiting', 17,   TO_DATE('31.08.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (81,  'HR / Recruiting', 20,   TO_DATE('30.09.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (82,  'HR / Recruiting', 22,   TO_DATE('31.10.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (83,  'HR / Recruiting', 26,   TO_DATE('30.11.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (84,  'HR / Recruiting', 28,   TO_DATE('31.12.2023', 'DD.MM.YYYY'), 'CLOSED', 'OpenReqs')

  -- ─────────────────────────────────────────────────────────────────────────
  -- 2024: Aktuelle Daten (ACTIVE) — Feb 2024 ist aktueller Monat
  -- ─────────────────────────────────────────────────────────────────────────

  -- Sales DE: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (85,  'Sales DE', 450000,   TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (86,  'Sales DE', 485000,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')

  -- Sales FR: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (87,  'Sales FR', 295000,   TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (88,  'Sales FR', 315000,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')

  -- Enterprise Solutions: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (89,  'Enterprise Solutions', 1180000, TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (90,  'Enterprise Solutions', 1320000, TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Revenue')

  -- Support Team: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (91,  'Support Team', 2200,   TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Tickets')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (92,  'Support Team', 2456,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Tickets')

  -- Operations: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (93,  'Operations', 96.8,   TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'SLA%')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (94,  'Operations', 97.5,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'SLA%')

  -- Product Marketing: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (95,  'Product Marketing', 9800,    TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Leads')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (96,  'Product Marketing', 12340,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'Leads')

  -- HR / Recruiting: 2024 (ACTIVE)
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (97,  'HR / Recruiting', 18,   TO_DATE('31.01.2024', 'DD.MM.YYYY'), 'ACTIVE', 'OpenReqs')
  INTO dashboard_demo (id, category, value, timestamp, status, metric_name) 
    VALUES (98,  'HR / Recruiting', 24,   TO_DATE('29.02.2024', 'DD.MM.YYYY'), 'ACTIVE', 'OpenReqs')

SELECT * FROM DUAL;

COMMIT;

-- ═══════════════════════════════════════════════════════════════════════════
--  Verifikation: Daten-Übersicht
-- ═══════════════════════════════════════════════════════════════════════════

SELECT COUNT(*) AS total_rows FROM dashboard_demo;
SELECT DISTINCT category FROM dashboard_demo ORDER BY category;
SELECT DISTINCT status FROM dashboard_demo;
SELECT MIN(timestamp) AS oldest, MAX(timestamp) AS newest FROM dashboard_demo;

-- Beispiel: Top Revenue im Februar 2024 (ACTIVE)
SELECT 
    category,
    value AS revenue,
    TO_CHAR(timestamp, 'YYYY-MM') AS month,
    status
FROM dashboard_demo
WHERE TO_CHAR(timestamp, 'YYYY-MM') = '2024-02'
  AND status = 'ACTIVE'
  AND metric_name = 'Revenue'
ORDER BY value DESC;
