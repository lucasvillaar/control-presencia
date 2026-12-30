package es.ulpgc.is2.presencia.frontend.clockin;

import es.ulpgc.is2.presencia.frontend.clockin.infrastructure.http.HttpClockInGateway;
import es.ulpgc.is2.presencia.frontend.clockin.infrastructure.ui.ClockInPanel;
import es.ulpgc.is2.presencia.frontend.shared.infrastructure.BackendClient;

import javax.swing.*;
import java.awt.*;

/** Opens the window used to clock in and out. */
public class ClockInApplication {
    public static final String DEFAULT_BACKEND_URL = "http://localhost:8080";

    public static void main(String[] args) {
        String backendUrl = args.length > 0 ? args[0] : DEFAULT_BACKEND_URL;

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default look and feel is good enough
            }
            open(new ClockInPanel(new HttpClockInGateway(new BackendClient(backendUrl))));
        });
    }

    private static void open(ClockInPanel panel) {
        JFrame frame = new JFrame("Fichaje — Control de presencia");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel);
        frame.setMinimumSize(new Dimension(620, 260));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        panel.loadPeople();
    }
}
