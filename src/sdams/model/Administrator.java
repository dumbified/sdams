package sdams.model;

import javax.swing.JFrame;
import sdams.admin.ui.AdministratorFrame;

/** Administrator role opened by the shared login factory. */
public final class Administrator extends User {
    public Administrator(String userID, String password, String name) {
        super(userID, password, name);
    }

    @Override
    public JFrame createMenuFrame() {
        return new AdministratorFrame();
    }
}
