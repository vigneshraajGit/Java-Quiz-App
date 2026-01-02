package ui;

import models.User;
import services.AuthService;
import services.FileHandler;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LoginScreen extends JFrame {
    private final AuthService authService = new AuthService();
    private final FileHandler fileHandler = new FileHandler();

    public LoginScreen() {
        setTitle("Login - Quiz Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 220);
        setLocationRelativeTo(null);

        JLabel title = new JLabel("Quiz Management System", SwingConstants.CENTER);
        add(title, BorderLayout.NORTH);

        JPanel landing = new JPanel(new GridLayout(1, 2, 12, 12));
        landing.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JButton teacherBtn = new JButton("Teacher Login");
        JButton studentBtn = new JButton("Student Login");
        landing.add(teacherBtn);
        landing.add(studentBtn);
        add(landing, BorderLayout.CENTER);

        teacherBtn.addActionListener(e -> promptAndLogin("teacher"));
        studentBtn.addActionListener(e -> promptAndLogin("student"));

        seedDefaultAdmin();
    }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> new LoginScreen().setVisible(true));
    }

    private void promptAndLogin(String expectedRole) {
        JTextField u = new JTextField();
        JPasswordField p = new JPasswordField();
        JButton showPasswordBtn = new JButton("👁");
        showPasswordBtn.setToolTipText("Show/Hide Password");
        
        JPanel passwordPanel = new JPanel(new BorderLayout());
        passwordPanel.add(p, BorderLayout.CENTER);
        passwordPanel.add(showPasswordBtn, BorderLayout.EAST);
        
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 6));
        form.add(new JLabel("Username:", SwingConstants.RIGHT)); form.add(u);
        form.add(new JLabel("Password:", SwingConstants.RIGHT)); form.add(passwordPanel);
        
        // Password visibility toggle
        showPasswordBtn.addActionListener(new ActionListener() {
            private boolean isPasswordVisible = false;
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isPasswordVisible) {
                    p.setEchoChar('*');
                    showPasswordBtn.setText("👁");
                } else {
                    p.setEchoChar((char) 0);
                    showPasswordBtn.setText("🙈");
                }
                isPasswordVisible = !isPasswordVisible;
            }
        });
        
        int res = JOptionPane.showConfirmDialog(this, form, expectedRole.equals("teacher") ? "Teacher Login" : "Student Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        User user = authService.login(u.getText().trim(), new String(p.getPassword()));
        if (user == null) {
            JOptionPane.showMessageDialog(this, "Invalid credentials.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!expectedRole.equalsIgnoreCase(user.getRole())) {
            JOptionPane.showMessageDialog(this, "Please use the correct login option for your role.", "Wrong Role", JOptionPane.WARNING_MESSAGE);
            return;
        }
        dispose();
        if ("teacher".equalsIgnoreCase(user.getRole())) new TeacherDashboard().setVisible(true);
        else new StudentDashboard().setVisible(true);
    }

    private void seedDefaultAdmin() {
        try {
            boolean exists = fileHandler.loadUsers().stream().anyMatch(u -> "admin".equalsIgnoreCase(u.getUsername()));
            if (!exists) {
                User admin = new User(null, "teacher", "admin", "admin-crt", "Administrator", "admin@example.com");
                authService.registerTeacher(admin);
                System.out.println("[LoginScreen] Seeded default admin (admin/admin-crt)");
            }
        } catch (Exception e) {
            System.err.println("[LoginScreen] Failed to seed admin: " + e.getMessage());
        }
    }
}


