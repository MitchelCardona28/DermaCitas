/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.dermacitas;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.view.LoginView;
import com.mycompany.dermacitas.view.SwingStyle;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;

/** DermaCitas application entry point. */
public class Dermacitas {

    /** Starts the Swing application. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatLightLaf.setup();
            SwingStyle.configureDefaults();
            Runtime.getRuntime().addShutdownHook(new Thread(
                    ConnectionFactory::close, "dermacitas-db-pool-shutdown"));
            new LoginView().setVisible(true);
        });
    }
}
