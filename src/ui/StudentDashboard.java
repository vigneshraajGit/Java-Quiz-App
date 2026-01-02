package ui;

import models.ClassGroup;
import models.Quiz;
import models.ScoreRecord;
import models.User;
import services.AuthService.SessionManager;
import services.FileHandler;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class StudentDashboard extends JFrame {
    private final FileHandler fileHandler = new FileHandler();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardPanel = new JPanel(cardLayout);
    private final DefaultTableModel quizTableModel = new DefaultTableModel(new String[]{"Quiz ID", "Title", "Description", "Attempts", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable quizTable = new JTable(quizTableModel);

    public StudentDashboard() {
        setTitle("Student Dashboard - Quiz Management System");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        User current = SessionManager.getCurrentUser();
        String name = current != null ? current.getFullName() : "Student";
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(new JLabel("Welcome, " + name, SwingConstants.CENTER), BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnTake = new JButton("Take Quiz");
        JButton btnResults = new JButton("View Results");
        JButton btnLogout = new JButton("Logout");
        actions.add(btnTake);
        actions.add(btnResults);
        actions.add(btnLogout);
        add(actions, BorderLayout.SOUTH);
        
        // Add selection listener to enable/disable Take Quiz button
        quizTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateTakeQuizButtonState(btnTake);
            }
        });

        JPanel quizListPanel = new JPanel(new BorderLayout());
        quizListPanel.add(new JScrollPane(quizTable), BorderLayout.CENTER);
        cardPanel.add(quizListPanel, "list");

        QuizTakingPanel takingPanel = new QuizTakingPanel();
        ResultsPanel resultsPanel = new ResultsPanel();
        resultsPanel.setOnViewQuizzesCallback(() -> backToList());
        cardPanel.add(takingPanel, "take");
        cardPanel.add(resultsPanel, "results");
        
        JScrollPane scrollPane = new JScrollPane(cardPanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        add(scrollPane, BorderLayout.CENTER);
        cardLayout.show(cardPanel, "list");

        btnTake.addActionListener(e -> onTakeQuiz(takingPanel));
        btnResults.addActionListener(e -> cardLayout.show(cardPanel, "results"));
        btnLogout.addActionListener(e -> { SessionManager.logout(); dispose(); });

        refreshQuizList();
        updateTakeQuizButtonState(btnTake); // Initialize button state
    }

    private void backToList() {
        cardLayout.show(cardPanel, "list");
        refreshQuizList();
    }

    private void refreshQuizList() {
        quizTableModel.setRowCount(0);
        User current = SessionManager.getCurrentUser();
        if (current == null) return;
        String studentId = current.getUserId();

        List<ClassGroup> classes = fileHandler.loadClasses();
        Set<String> teacherIds = classes.stream()
                .filter(c -> c.getStudentIds() != null && c.getStudentIds().contains(studentId))
                .map(ClassGroup::getTeacherId)
                .collect(Collectors.toSet());

        List<Quiz> allQuizzes = fileHandler.loadQuizzes();
        List<Quiz> available = new ArrayList<>();
        for (Quiz q : allQuizzes) {
            // Check if quiz is assigned to any of the student's classes
            boolean isAssigned = false;
            if (q.getAssignedClassIds() != null && !q.getAssignedClassIds().isEmpty()) {
                for (String classId : q.getAssignedClassIds()) {
                    if (classes.stream().anyMatch(c -> c.getClassId().equals(classId) && 
                        c.getStudentIds() != null && c.getStudentIds().contains(studentId))) {
                        isAssigned = true;
                        break;
                    }
                }
            } else {
                // If no classes assigned, make it available to all students (backward compatibility)
                isAssigned = true;
            }
            
            if (isAssigned) {
                available.add(q);
            }
        }
        
        // Load scores to check attempt counts
        List<ScoreRecord> scores = fileHandler.loadScores();
        
        for (Quiz q : available) {
            // Count attempts for this student and quiz
            long attemptCount = scores.stream()
                    .filter(s -> s.getQuizId().equals(q.getQuizId()) && s.getStudentId().equals(studentId))
                    .count();
            
            String status;
            if (attemptCount >= q.getAttemptLimit()) {
                status = "Limit Reached";
            } else if (attemptCount > 0) {
                status = "Available (" + attemptCount + "/" + q.getAttemptLimit() + ")";
            } else {
                status = "Available";
            }
            
            quizTableModel.addRow(new Object[]{
                q.getQuizId(), 
                q.getTitle(), 
                q.getDescription(),
                attemptCount + "/" + q.getAttemptLimit(),
                status
            });
        }
    }

    private void updateTakeQuizButtonState(JButton btnTake) {
        int row = quizTable.getSelectedRow();
        if (row < 0) {
            btnTake.setEnabled(false);
            return;
        }
        
        String status = String.valueOf(quizTableModel.getValueAt(row, 4)); // Status column
        boolean canTake = !status.equals("Limit Reached");
        btnTake.setEnabled(canTake);
        
        if (!canTake) {
            btnTake.setToolTipText("You have reached the maximum number of attempts for this quiz.");
        } else {
            btnTake.setToolTipText("Take this quiz");
        }
    }

    private void onTakeQuiz(QuizTakingPanel takingPanel) {
        int row = quizTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a quiz to take.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String quizId = String.valueOf(quizTableModel.getValueAt(row, 0));
        
        // Check attempt limit
        User current = SessionManager.getCurrentUser();
        if (current == null) return;
        String studentId = current.getUserId();
        
        // Get quiz metadata to check attempt limit
        List<Quiz> quizzes = fileHandler.loadQuizzes();
        Quiz selectedQuiz = quizzes.stream()
                .filter(q -> q.getQuizId().equals(quizId))
                .findFirst().orElse(null);
        
        if (selectedQuiz == null) {
            JOptionPane.showMessageDialog(this, "Quiz not found.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Count existing attempts for this student and quiz
        List<ScoreRecord> scores = fileHandler.loadScores();
        long attemptCount = scores.stream()
                .filter(s -> s.getQuizId().equals(quizId) && s.getStudentId().equals(studentId))
                .count();
        
        if (attemptCount >= selectedQuiz.getAttemptLimit()) {
            JOptionPane.showMessageDialog(this, 
                "You have reached the maximum number of attempts (" + selectedQuiz.getAttemptLimit() + ") for this quiz.", 
                "Attempt Limit Reached", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        takingPanel.configure(quizId, true);
        cardLayout.show(cardPanel, "take");
    }

    // Removed inner QuizTakingPanel and ResultsPanel; using standalone classes
}


