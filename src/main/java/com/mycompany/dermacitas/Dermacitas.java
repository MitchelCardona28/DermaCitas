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
            new LoginView().setVisible(true);
        });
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
