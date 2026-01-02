package ui;

import services.AuthService.SessionManager;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;

public class TeacherDashboard extends JFrame {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);

    public TeacherDashboard() {
        setTitle("Teacher Dashboard - Quiz Management System");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        String teacherName = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getFullName() : "Teacher";
        JLabel welcome = new JLabel("Welcome, " + teacherName, SwingConstants.CENTER);

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        JButton btnClasses = new JButton("Manage Classes");
        JButton btnQuizzes = new JButton("Manage Quizzes");
        JButton btnAnalytics = new JButton("View Analytics");
        JButton btnLogout = new JButton("Logout");
        topBar.add(btnClasses);
        topBar.add(btnQuizzes);
        topBar.add(btnAnalytics);
        topBar.add(btnLogout);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(welcome, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);
        add(topBar, BorderLayout.SOUTH);
        
        JScrollPane scrollPane = new JScrollPane(cardPanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        add(scrollPane, BorderLayout.CENTER);

        ClassManagementPanel classesPanel = new ClassManagementPanel();
        QuizManagementPanel quizzesPanel = new QuizManagementPanel();
        AnalyticsPanel analyticsPanel = new AnalyticsPanel();

        cardPanel.add(new PlaceholderPanel("Select an action below."), "home");
        cardPanel.add(classesPanel, "classes");
        cardPanel.add(quizzesPanel, "quizzes");
        cardPanel.add(analyticsPanel, "analytics");
        cardLayout.show(cardPanel, "home");

        btnClasses.addActionListener(e -> cardLayout.show(cardPanel, "classes"));
        btnQuizzes.addActionListener(e -> cardLayout.show(cardPanel, "quizzes"));
        btnAnalytics.addActionListener(e -> cardLayout.show(cardPanel, "analytics"));
        btnLogout.addActionListener(e -> {
            SessionManager.logout();
            dispose();
        });
    }

    static class PlaceholderPanel extends JPanel {
        PlaceholderPanel(String text) {
            setLayout(new BorderLayout());
            add(new JLabel(text, SwingConstants.CENTER), BorderLayout.CENTER);
        }
    }

    // Removed placeholder inner panels in favor of concrete implementations
}


