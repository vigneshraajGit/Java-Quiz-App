package ui;

import models.ClassGroup;
import models.Question;
import models.Quiz;
import models.User;
import services.AuthService.SessionManager;
import services.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class QuizManagementPanel extends JPanel {
    private final FileHandler fileHandler = new FileHandler();
    private final DefaultTableModel tableModel;
    private final JTable table;

    public QuizManagementPanel() {
        setLayout(new BorderLayout());

        String[] cols = {"Quiz ID", "Title", "Description", "Time Limit", "Passing %", "Attempts", "Start", "End", "Assigned Classes"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnCreate = new JButton("Create Quiz");
        JButton btnEdit = new JButton("Edit Quiz");
        JButton btnDelete = new JButton("Delete Quiz");
        JButton btnEditQuestions = new JButton("Edit Questions");
		JButton btnViewAttempts = new JButton("View Attempts");
        actions.add(btnCreate);
        actions.add(btnEdit);
        actions.add(btnDelete);
        actions.add(btnEditQuestions);
		actions.add(btnViewAttempts);
        actions.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(actions, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        btnCreate.addActionListener(e -> onCreate());
        btnEdit.addActionListener(e -> onEdit());
        btnDelete.addActionListener(e -> onDelete());
        btnEditQuestions.addActionListener(e -> onEditQuestions());
		btnViewAttempts.addActionListener(e -> onViewAttempts());

        refreshTable();
    }

    private String getTeacherId() {
        User u = SessionManager.getCurrentUser();
        return u != null ? u.getUserId() : null;
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        List<Quiz> quizzes = fileHandler.loadQuizzes();
        for (Quiz q : quizzes) {
            String assignedClasses = q.getAssignedClassIds() != null ? 
                String.join(", ", q.getAssignedClassIds()) : "None";
            tableModel.addRow(new Object[]{
                    q.getQuizId(), q.getTitle(), q.getDescription(), q.getTimeLimit(),
                    q.getPassingScore(), q.getAttemptLimit(), q.getStartDate(), q.getEndDate(), assignedClasses
            });
        }
    }

    private void onCreate() {
        Quiz quiz = promptQuizMetadata(null);
        if (quiz == null) return;
        fileHandler.saveQuiz(quiz);
        refreshTable();
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a quiz to edit.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String quizId = (String) tableModel.getValueAt(row, 0);
        List<Quiz> all = fileHandler.loadQuizzes();
        Quiz existing = all.stream().filter(q -> q.getQuizId().equals(quizId)).findFirst().orElse(null);
        if (existing == null) return;
        Quiz updated = promptQuizMetadata(existing);
        if (updated == null) return;
        fileHandler.saveQuiz(updated);
        refreshTable();
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a quiz to delete.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String quizId = (String) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "Delete quiz " + quizId + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        // Deleting quiz: overwrite the quiz file as empty by removing it
        java.nio.file.Path path = java.nio.file.Paths.get("data", "quizzes", "quiz_" + quizId + ".txt");
        try {
            java.nio.file.Files.deleteIfExists(path);
            java.nio.file.Files.deleteIfExists(java.nio.file.Paths.get("data", "quizzes", "questions_" + quizId + ".txt"));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to delete quiz file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        refreshTable();
    }

    private void onEditQuestions() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a quiz to edit questions.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String quizId = (String) tableModel.getValueAt(row, 0);
        QuestionEditorPanel editor = new QuestionEditorPanel(quizId);
        javax.swing.JDialog dialog = new javax.swing.JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Edit Questions - " + quizId, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(editor);
        dialog.setSize(800, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void onViewAttempts() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a quiz to view attempts.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String quizId = (String) tableModel.getValueAt(row, 0);

        java.util.List<models.ScoreRecord> scores = fileHandler.loadScores();
        java.util.List<models.ScoreRecord> relevant = new java.util.ArrayList<>();
        for (models.ScoreRecord s : scores) { if (quizId.equals(s.getQuizId())) relevant.add(s); }

        java.util.List<models.User> users = fileHandler.loadUsers();
        java.util.Map<String, models.User> byId = new java.util.HashMap<>();
        for (models.User u : users) { if (u.getUserId()!=null) byId.put(u.getUserId(), u); }

        String[] cols = {"Attempt ID", "Student ID", "Username", "Full Name", "Score", "Max", "Result", "Submitted At"};
        javax.swing.table.DefaultTableModel tm = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (models.ScoreRecord s : relevant) {
            models.User u = byId.get(s.getStudentId());
            tm.addRow(new Object[]{
                    s.getAttemptId(),
                    s.getStudentId(),
                    u != null ? u.getUsername() : "-",
                    u != null ? u.getFullName() : "-",
                    s.getScore(),
                    s.getMaxScore(),
                    s.getPassFail(),
                    s.getSubmittedAt() != null ? s.getSubmittedAt().toString() : ""
            });
        }
        javax.swing.JTable jt = new javax.swing.JTable(tm);
        javax.swing.JScrollPane sp = new javax.swing.JScrollPane(jt);
        javax.swing.JDialog dlg = new javax.swing.JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Attempts - " + quizId, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setContentPane(sp);
        dlg.setSize(800, 450);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private Quiz promptQuizMetadata(Quiz existing) {
        JTextField title = new JTextField(existing != null ? existing.getTitle() : "");
        JTextField description = new JTextField(existing != null ? existing.getDescription() : "");
        JFormattedTextField timeLimit = new JFormattedTextField();
        timeLimit.setValue(existing != null ? existing.getTimeLimit() : 0);
        JFormattedTextField passing = new JFormattedTextField();
        passing.setValue(existing != null ? existing.getPassingScore() : 0);
        JFormattedTextField attempts = new JFormattedTextField();
        attempts.setValue(existing != null ? existing.getAttemptLimit() : 1);
        JTextField start = new JTextField(existing != null && existing.getStartDate()!=null ? existing.getStartDate().toString() : "2025-01-01");
        JTextField end = new JTextField(existing != null && existing.getEndDate()!=null ? existing.getEndDate().toString() : "2025-12-31");

        // Class assignment section
        List<ClassGroup> allClasses = fileHandler.loadClasses();
        String currentTeacherId = getTeacherId();
        List<ClassGroup> teacherClasses = allClasses.stream()
                .filter(c -> currentTeacherId != null && currentTeacherId.equals(c.getTeacherId()))
                .collect(Collectors.toList());
        
        JPanel classPanel = new JPanel(new java.awt.GridLayout(0, 1, 5, 5));
        classPanel.setBorder(BorderFactory.createTitledBorder("Assign to Classes"));
        
        List<JCheckBox> classCheckBoxes = new ArrayList<>();
        for (ClassGroup cg : teacherClasses) {
            JCheckBox cb = new JCheckBox(cg.getClassId() + " - " + cg.getClassName());
            if (existing != null && existing.getAssignedClassIds() != null) {
                cb.setSelected(existing.getAssignedClassIds().contains(cg.getClassId()));
            }
            classCheckBoxes.add(cb);
            classPanel.add(cb);
        }
        
        if (teacherClasses.isEmpty()) {
            classPanel.add(new JLabel("No classes found for this teacher."));
        }

        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Title:", SwingConstants.RIGHT)); panel.add(title);
        panel.add(new JLabel("Description:", SwingConstants.RIGHT)); panel.add(description);
        panel.add(new JLabel("Time Limit (minutes):", SwingConstants.RIGHT)); panel.add(timeLimit);
        panel.add(new JLabel("Passing Score (0-100):", SwingConstants.RIGHT)); panel.add(passing);
        panel.add(new JLabel("Attempt Limit:", SwingConstants.RIGHT)); panel.add(attempts);
        panel.add(new JLabel("Start Date (yyyy-MM-dd):", SwingConstants.RIGHT)); panel.add(start);
        panel.add(new JLabel("End Date (yyyy-MM-dd):", SwingConstants.RIGHT)); panel.add(end);
        panel.add(new JLabel("")); panel.add(classPanel);

        // Wrap the panel in a scroll pane
        JScrollPane scrollPane = new JScrollPane(panel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setPreferredSize(new java.awt.Dimension(500, 400));

        int res = JOptionPane.showConfirmDialog(this, scrollPane, existing == null ? "Create Quiz" : "Edit Quiz", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return null;

        String quizId = existing != null ? existing.getQuizId() : generateQuizId();
        Quiz q = new Quiz();
        q.setQuizId(quizId);
        q.setTitle(title.getText().trim());
        q.setDescription(description.getText().trim());
        q.setTimeLimit(parseInt(timeLimit.getText()));
        q.setPassingScore(parseInt(passing.getText()));
        q.setAttemptLimit(parseInt(attempts.getText()));
        q.setStartDate(LocalDate.parse(start.getText().trim()));
        q.setEndDate(LocalDate.parse(end.getText().trim()));
        
        // Set assigned classes
        List<String> selectedClassIds = new ArrayList<>();
        for (int i = 0; i < classCheckBoxes.size(); i++) {
            if (classCheckBoxes.get(i).isSelected()) {
                selectedClassIds.add(teacherClasses.get(i).getClassId());
            }
        }
        q.setAssignedClassIds(selectedClassIds);
        
        return q;
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private String generateQuizId() {
        // Generate compact unique ID (e.g., QZ101 style optional); using UUID short segment
        return "QZ" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}


