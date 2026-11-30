package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Restricted module landing view that identifies its mapped use cases. */
public class ModuleNoticeView extends JPanel {
    public ModuleNoticeView(String module, Role role) {
        super(new BorderLayout());
        add(new JLabel(module + " — " + role + ". Consulte los casos de uso y permisos.",
                JLabel.CENTER), BorderLayout.CENTER);
    }
}
