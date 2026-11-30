/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.dermacitas;

import com.mycompany.dermacitas.view.LoginView;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** DermaCitas application entry point. */
public class Dermacitas {

    /** Starts the Swing application. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException exception) {
                // Use the platform-independent Swing look and feel.
            }
            new LoginView().setVisible(true);
        });
    }
}
