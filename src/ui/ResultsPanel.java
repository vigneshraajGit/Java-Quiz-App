package ui;

import models.Attempt;
import models.Question;
import models.Quiz;
import models.ScoreRecord;
import models.User;
import services.AuthService.SessionManager;
import services.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ResultsPanel extends JPanel {
    private final FileHandler fileHandler = new FileHandler();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Attempt ID", "Quiz Title", "Score", "Status", "Date"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final Map<String, String> quizIdToTitle = new HashMap<>();
    private Runnable onViewQuizzesCallback;

    public ResultsPanel() {
        setLayout(new BorderLayout());
        add(new JLabel("Your Past Attempts", SwingConstants.CENTER), BorderLayout.NORTH);
        table.removeColumn(table.getColumnModel().getColumn(0)); // hide Attempt ID
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton viewBtn = new JButton("View Details");
        JButton refreshBtn = new JButton("Refresh");
        JButton viewQuizzesBtn = new JButton("View Quizzes");
        actions.add(viewQuizzesBtn);
        actions.add(refreshBtn);
        actions.add(viewBtn);
        add(actions, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> refresh());
        viewBtn.addActionListener(e -> onViewDetails());
        viewQuizzesBtn.addActionListener(e -> {
            if (onViewQuizzesCallback != null) {
                onViewQuizzesCallback.run();
            }
        });

        refresh();
    }

    public void setOnViewQuizzesCallback(Runnable callback) {
        this.onViewQuizzesCallback = callback;
    }

    public void refresh() {
        model.setRowCount(0);
        // Build title map
        quizIdToTitle.clear();
        for (Quiz q : fileHandler.loadQuizzes()) {
            quizIdToTitle.put(q.getQuizId(), q.getTitle());
        }
        User current = SessionManager.getCurrentUser();
        if (current == null) return;
        String studentId = current.getUserId();
        List<ScoreRecord> scores = fileHandler.loadScores().stream()
                .filter(s -> Objects.equals(studentId, s.getStudentId()))
                .collect(Collectors.toList());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (ScoreRecord s : scores) {
            String title = quizIdToTitle.getOrDefault(s.getQuizId(), s.getQuizId());
            String score = s.getScore() + "/" + s.getMaxScore();
            String date = s.getSubmittedAt() != null ? s.getSubmittedAt().format(fmt) : "";
            model.addRow(new Object[]{s.getAttemptId(), title, score, s.getPassFail(), date});
        }
    }

    private void onViewDetails() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an attempt first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        // Because we hid column 0, use the model index
        int modelRow = table.convertRowIndexToModel(row);
        String attemptId = String.valueOf(model.getValueAt(modelRow, 0));

        Attempt attempt = fileHandler.loadAttempts().stream()
                .filter(a -> Objects.equals(attemptId, a.getAttemptId()))
                .findFirst().orElse(null);
        if (attempt == null) {
            JOptionPane.showMessageDialog(this, "Attempt details not found.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String quizId = attempt.getQuizId();
        List<Question> questions = fileHandler.loadQuestions(quizId);
        Map<String, String> answers = attempt.getAnswers() == null ? new HashMap<>() : attempt.getAnswers();

        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);

        StringBuilder sb = new StringBuilder();
        sb.append("Quiz: ").append(quizIdToTitle.getOrDefault(quizId, quizId)).append("\n");
        sb.append("Attempt: ").append(attemptId).append("\n\n");
        int idx = 1;
        for (Question q : questions) {
            sb.append(idx++).append(". ").append(q.getQuestionText()).append("\n");
            String studentAns = answers.get(q.getQuestionId());
            if (studentAns == null) studentAns = "(no answer)";
            sb.append("Your answer: ").append(studentAns).append("\n");
            sb.append("Correct answer: ").append(q.getCorrectAnswer()).append("\n");
            if (q.getExplanation() != null && !q.getExplanation().trim().isEmpty()) {
                sb.append("Explanation: ").append(q.getExplanation()).append("\n");
            }
            sb.append("\n");
        }
        area.setText(sb.toString());

        JDialog dlg = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Attempt Details", JDialog.ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JScrollPane(area), BorderLayout.CENTER);
        JButton close = new JButton("Close");
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(close);
        content.add(bottom, BorderLayout.SOUTH);
        close.addActionListener(e -> dlg.dispose());
        dlg.setContentPane(content);
        dlg.setSize(700, 500);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }
}


