package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import javax.swing.JPanel;

/** Restricted module landing view that identifies its mapped use cases. */
public class ModuleNoticeView extends JPanel {
    public ModuleNoticeView(String module, Role role) {
        super(new BorderLayout());
        add(SwingStyle.title(module + " — " + role), BorderLayout.CENTER);
        SwingStyle.apply(this);
    }
}
