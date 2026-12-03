package sdams;

import javax.swing.*;

/**
 * Starts SDAMS by opening the login window.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
