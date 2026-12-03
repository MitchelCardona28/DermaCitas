/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.dermacitas;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.view.LoginView;
import com.mycompany.dermacitas.view.SwingStyle;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;

/** DermaCitas application entry point. */
public class Dermacitas {

    /** Starts the Swing application. */
    public static void main(String[] args) {
        // FlatLaf must be installed before any Swing component is created so
        // that every window inherits the modern look & feel.
        configureLookAndFeel();
        SwingUtilities.invokeLater(() -> {
            Runtime.getRuntime().addShutdownHook(new Thread(
                    ConnectionFactory::close, "dermacitas-db-pool-shutdown"));
            try {
                new LoginView().setVisible(true);
            } catch (RuntimeException | LinkageError failure) {
                // ConnectionFactory resolves db.url/user/password lazily on the
                // first query. A missing or invalid configuration surfaces as
                // an ExceptionInInitializerError, which inside invokeLater would
                // only reach stderr: the user would see no window and no reason
                // (RNF-09). Report it in a dialog instead of dying silently.
                reportStartupFailure(failure);
            }
        });
    }

    /**
     * Shows a modal explanation when the window cannot be built at startup.
     *
     * @param failure error that prevented the login window from opening
     */
    private static void reportStartupFailure(Throwable failure) {
        Throwable cause = failure instanceof ExceptionInInitializerError error
                && error.getCause() != null ? error.getCause() : failure;
        String detail = cause.getMessage() == null
                ? cause.getClass().getSimpleName() : cause.getMessage();
        javax.swing.JOptionPane.showMessageDialog(null,
                "No fue posible iniciar DermaCitas.\n\n"
                        + "Verifique src/main/resources/db.properties "
                        + "(db.url, db.user, db.password) o las variables de entorno "
                        + "DERMACITAS_DB_URL, DERMACITAS_DB_USER y "
                        + "DERMACITAS_DB_PASSWORD.\n\nDetalle: " + detail,
                "Error de inicio", javax.swing.JOptionPane.ERROR_MESSAGE);
    }

    /** Installs FlatLaf with HiDPI support and the DermaCitas theme defaults. */
    private static void configureLookAndFeel() {
        System.setProperty("flatlaf.useWindowDecorations",
                System.getProperty("flatlaf.useWindowDecorations", "true"));
        System.setProperty("flatlaf.menuBarEmbedded",
                System.getProperty("flatlaf.menuBarEmbedded", "true"));
        try {
            FlatLaf.registerCustomDefaultsSource("com.mycompany.dermacitas.theme");
        } catch (RuntimeException ignored) {
            // No custom .properties theme on the classpath: FlatLaf defaults
            // plus SwingStyle.configureDefaults() are sufficient.
        }
        FlatLightLaf.setup();
        FlatLaf.setGlobalExtraDefaults(
                java.util.Map.of("Component.focusColor", "#0F766E"));
        SwingStyle.configureDefaults();
    }
}
