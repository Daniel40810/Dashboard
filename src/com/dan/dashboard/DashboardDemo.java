package com.dan.dashboard;

import com.dan.dashboard.ui.FConnectionDialog;
import com.dan.dashboard.ui.FDashboardFrame;

import javax.swing.*;

/**
 * DashboardDemo — Einstiegspunkt für das F-Style KPI-Dashboard.
 *
 * <p>Ablauf:</p>
 * <ol>
 *   <li>L&amp;F setzen</li>
 *   <li>{@link FConnectionDialog#showAndConnect(java.awt.Frame)} zeigen</li>
 *   <li>Bei Erfolg → {@link FDashboardFrame} öffnen</li>
 *   <li>Bei Abbruch → Programm beenden</li>
 * </ol>
 *
 * @author com.dan
 */
public class DashboardDemo {

    public static void main(String[] args) {
        // L&F vor allem anderen setzen
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Connection-Dialog auf dem EDT zeigen (er ist modal — blockiert bis Ergebnis)
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                boolean connected = FConnectionDialog.showAndConnect(null);

                if (!connected) {
                    // Benutzer hat abgebrochen oder Treiber fehlt
                    System.exit(0);
                    return;
                }

                // Verbindung steht — Dashboard öffnen
                FDashboardFrame dashboard = new FDashboardFrame();
                dashboard.show();
            }
        });
    }
}
