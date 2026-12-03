package sdams;

import java.awt.*;
import java.io.*;
import javax.swing.*;
import sdams.model.*;
import sdams.util.*;

/**
 * The one login window for every role. Checks the user ID, password and ACTIVE
 * status in users.txt, then opens that role's own menu.
 * This is the only window that exits the program.
 */
public class LoginFrame extends JFrame {

    private final JTextField txtUserID = new JTextField(15);
    private final JPasswordField pwdPassword = new JPasswordField(15);

    public LoginFrame() {
        super("SDAMS - Login");

        // header: charcoal bar with white text
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setBackground(new Color(0x2B2B2B));
        header.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        JLabel lblTitle = new JLabel("SDAMS");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblTitle.setForeground(Color.WHITE);
        JLabel lblSubtitle = new JLabel("Self Defence Academy Management System");
        lblSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblSubtitle.setForeground(Color.WHITE);
        header.add(lblTitle);
        header.add(lblSubtitle);

        // form: label on the left, input on the right
        JPanel form = new JPanel(new GridLayout(2, 2, 10, 10));
        form.setBackground(Color.WHITE);
        form.add(new JLabel("User ID:"));
        form.add(txtUserID);
        form.add(new JLabel("Password:"));
        form.add(pwdPassword);

        JButton btnLogin = new JButton("Login");
        JButton btnClear = new JButton("Clear");
        JButton btnExit = new JButton("Exit");
        btnLogin.addActionListener(e -> login());
        btnClear.addActionListener(e -> clear());
        btnExit.addActionListener(e -> System.exit(0));
        getRootPane().setDefaultButton(btnLogin);   // Enter key also logs in

        JPanel buttons = new JPanel(new FlowLayout());
        buttons.setBackground(Color.WHITE);
        buttons.add(btnLogin);
        buttons.add(btnClear);
        buttons.add(btnExit);

        JPanel body = new JPanel(new BorderLayout(10, 15));
        body.setBackground(Color.WHITE);
        body.setBorder(BorderFactory.createEmptyBorder(25, 40, 15, 40));
        body.add(form, BorderLayout.NORTH);
        body.add(buttons, BorderLayout.SOUTH);
        setFonts(body);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        setSize(420, 320);
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void login() {
        String userID = txtUserID.getText().trim();
        String password = new String(pwdPassword.getPassword());
        if (Validator.isEmpty(userID) || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.");
            return;
        }

        try {
            for (String line : FileHandler.readLines("users.txt")) {
                String[] f = line.split("\\|");
                if (f[0].equals(userID) && f[1].equals(password)) {
                    if (UserStatus.valueOf(f[8]) != UserStatus.ACTIVE) {
                        JOptionPane.showMessageDialog(this, "This account is inactive.");
                        return;
                    }
                    User user = User.fromFileLine(line);
                    JFrame menu = (user == null) ? null : user.createMenuFrame();
                    if (menu == null) {
                        JOptionPane.showMessageDialog(this, "The menu for this role is not ready yet.");
                        return;
                    }
                    dispose();
                    menu.setVisible(true);
                    return;
                }
            }
            JOptionPane.showMessageDialog(this, "Wrong user ID or password.",
                    "Login Failed", JOptionPane.ERROR_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not read users.txt.");
        }
    }

    private void clear() {
        txtUserID.setText("");
        pwdPassword.setText("");
        txtUserID.requestFocus();
    }

    /** Sets SansSerif 14 on a panel and everything inside it. */
    private void setFonts(Component component) {
        component.setFont(new Font("SansSerif", Font.PLAIN, 14));
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                setFonts(child);
            }
        }
    }
}
