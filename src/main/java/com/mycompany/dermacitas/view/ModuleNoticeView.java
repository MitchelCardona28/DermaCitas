package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.JPanel;

/**
 * Restricted module landing view that identifies its mapped use cases.
 *
 * <p>
 * Fallback shown when a permitted module has no dedicated screen: a muted
 * empty-state card prevents blank pages without extra navigation.
 * </p>
 */
public class ModuleNoticeView extends JPanel {

    /** Builds the restricted module notice. */
    public ModuleNoticeView(String module, Role role) {
        super(new BorderLayout(0, SwingStyle.GAP));
        add(SwingStyle.pageHeader(module, "Módulo accesible para " + role + "."),
                BorderLayout.NORTH);

        JPanel empty = SwingStyle.emptyState("Sin contenido configurado",
                "Este módulo no tiene pantalla asociada todavía.");
        empty.setPreferredSize(new Dimension(0, 240));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(empty);
        add(center, BorderLayout.CENTER);
        SwingStyle.apply(this);
    }
}
