package ui;

import models.Attempt;
import models.Question;
import models.Quiz;
import models.ScoreRecord;
import services.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class AnalyticsPanel extends JPanel {
    private final FileHandler fileHandler = new FileHandler();
    private final JComboBox<String> quizDropdown = new JComboBox<>();
    private final JLabel quizTitleLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel avgScoreLabel = new JLabel("Average: -", SwingConstants.LEFT);
    private final JLabel maxScoreLabel = new JLabel("Highest: -", SwingConstants.LEFT);
    private final JLabel attemptsLabel = new JLabel("Attempts: -", SwingConstants.LEFT);
    private final DefaultTableModel questionStatsModel = new DefaultTableModel(new String[]{"Question ID", "Correct %"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable questionStatsTable = new JTable(questionStatsModel);

    public AnalyticsPanel() {
        setLayout(new BorderLayout());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        top.add(new JLabel("Quiz:") );
        top.add(quizDropdown);
        JButton refreshBtn = new JButton("Refresh");
        JButton exportBtn = new JButton("Export Report");
        top.add(refreshBtn);
        top.add(exportBtn);
        
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(top, BorderLayout.NORTH);
        topPanel.add(quizTitleLabel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        stats.setBorder(BorderFactory.createTitledBorder("Summary"));
        stats.add(avgScoreLabel);
        stats.add(maxScoreLabel);
        stats.add(attemptsLabel);
        add(stats, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("Per-question Correctness"));
        bottom.add(new JScrollPane(questionStatsTable), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> computeAndRender());
        exportBtn.addActionListener(e -> exportReport());
        quizDropdown.addActionListener(e -> computeAndRender());

        loadQuizzesIntoDropdown();
        computeAndRender();
    }

    private void loadQuizzesIntoDropdown() {
        quizDropdown.removeAllItems();
        for (Quiz q : fileHandler.loadQuizzes()) {
            String displayText = q.getQuizId() + " - " + q.getTitle();
            quizDropdown.addItem(displayText);
        }
    }

    private Optional<String> selectedQuizId() {
        Object sel = quizDropdown.getSelectedItem();
        if (sel == null) return Optional.empty();
        String displayText = sel.toString();
        // Extract quiz ID from "QuizID - Title" format
        int dashIndex = displayText.indexOf(" - ");
        if (dashIndex > 0) {
            return Optional.of(displayText.substring(0, dashIndex));
        }
        return Optional.of(displayText);
    }

    private void computeAndRender() {
        Optional<String> sel = selectedQuizId();
        if (sel.isEmpty()) {
            quizTitleLabel.setText("");
            avgScoreLabel.setText("Average: -");
            maxScoreLabel.setText("Highest: -");
            attemptsLabel.setText("Attempts: -");
            questionStatsModel.setRowCount(0);
            return;
        }
        String quizId = sel.get();
        
        // Update quiz title display
        Quiz quiz = fileHandler.loadQuizzes().stream()
                .filter(q -> q.getQuizId().equals(quizId))
                .findFirst().orElse(null);
        if (quiz != null) {
            quizTitleLabel.setText("Quiz: " + quiz.getTitle());
        } else {
            quizTitleLabel.setText("Quiz: " + quizId);
        }

        List<ScoreRecord> scores = fileHandler.loadScores().stream()
                .filter(s -> quizId.equals(s.getQuizId()))
                .collect(Collectors.toList());

        double avg = 0.0;
        int max = 0;
        int count = scores.size();
        int totalMax = 0;
        for (ScoreRecord s : scores) {
            avg += s.getScore();
            max = Math.max(max, s.getScore());
            totalMax = Math.max(totalMax, s.getMaxScore());
        }
        if (count > 0) avg /= count;
        DecimalFormat df = new DecimalFormat("0.00");
        avgScoreLabel.setText("Average: " + df.format(avg) + "/" + totalMax);
        maxScoreLabel.setText("Highest: " + max + "/" + totalMax);
        attemptsLabel.setText("Attempts: " + count);

        // Per-question correctness uses attempts if available
        Map<String, Integer> correct = new HashMap<>();
        Map<String, Integer> seen = new HashMap<>();
        List<Question> questions = fileHandler.loadQuestions(quizId);

        for (Attempt a : fileHandler.loadAttempts()) {
            if (!quizId.equals(a.getQuizId())) continue;
            Map<String, String> answers = a.getAnswers();
            if (answers == null) continue;
            for (Question q : questions) {
                String qid = q.getQuestionId();
                String userAns = answers.get(qid);
                if (userAns == null) continue;
                seen.put(qid, seen.getOrDefault(qid, 0) + 1);
                boolean isCorrect;
                String correctAns = q.getCorrectAnswer();
                if (q.getType() != null && q.getType().equalsIgnoreCase("MCQ")) {
                    // Support index 1-4 or direct text match
                    if (userAns.matches("[1-4]")) {
                        String chosen = indexToOption(q, Integer.parseInt(userAns));
                        isCorrect = equalsIgnoreCaseTrim(chosen, correctAns) || userAns.trim().equals(correctAns.trim());
                    } else {
                        isCorrect = equalsIgnoreCaseTrim(userAns, correctAns);
                    }
                } else {
                    isCorrect = equalsIgnoreCaseTrim(userAns, correctAns);
                }
                if (isCorrect) correct.put(qid, correct.getOrDefault(qid, 0) + 1);
            }
        }

        questionStatsModel.setRowCount(0);
        for (Question q : questions) {
            int s = seen.getOrDefault(q.getQuestionId(), 0);
            int c = correct.getOrDefault(q.getQuestionId(), 0);
            String pct = s == 0 ? "-" : (new DecimalFormat("0.0").format(c * 100.0 / s) + "%");
            questionStatsModel.addRow(new Object[]{q.getQuestionId(), pct});
        }
    }

    private boolean equalsIgnoreCaseTrim(String a, String b) {
        if (a == null || b == null) return false;
        return a.trim().equalsIgnoreCase(b.trim());
    }

    private String indexToOption(Question q, int idx) {
        switch (idx) {
            case 1: return q.getOption1();
            case 2: return q.getOption2();
            case 3: return q.getOption3();
            case 4: return q.getOption4();
            default: return "";
        }
    }

    private void exportReport() {
        Optional<String> sel = selectedQuizId();
        if (sel.isEmpty()) return;
        String quizId = sel.get();
        
        // Get quiz details
        Quiz quiz = fileHandler.loadQuizzes().stream()
                .filter(q -> q.getQuizId().equals(quizId))
                .findFirst().orElse(null);
        
        StringBuilder report = new StringBuilder();
        report.append("=".repeat(60)).append("\n");
        report.append("QUIZ ANALYTICS REPORT\n");
        report.append("=".repeat(60)).append("\n\n");
        
        if (quiz != null) {
            report.append("Quiz ID: ").append(quiz.getQuizId()).append("\n");
            report.append("Quiz Title: ").append(quiz.getTitle()).append("\n");
            report.append("Description: ").append(quiz.getDescription()).append("\n");
            report.append("Time Limit: ").append(quiz.getTimeLimit()).append(" minutes\n");
            report.append("Passing Score: ").append(quiz.getPassingScore()).append("%\n");
            report.append("Attempt Limit: ").append(quiz.getAttemptLimit()).append("\n");
            if (quiz.getStartDate() != null) {
                report.append("Start Date: ").append(quiz.getStartDate()).append("\n");
            }
            if (quiz.getEndDate() != null) {
                report.append("End Date: ").append(quiz.getEndDate()).append("\n");
            }
        } else {
            report.append("Quiz ID: ").append(quizId).append("\n");
        }
        
        report.append("\n").append("-".repeat(40)).append("\n");
        report.append("PERFORMANCE SUMMARY\n");
        report.append("-".repeat(40)).append("\n");
        report.append(avgScoreLabel.getText()).append("\n");
        report.append(maxScoreLabel.getText()).append("\n");
        report.append(attemptsLabel.getText()).append("\n\n");
        
        report.append("-".repeat(40)).append("\n");
        report.append("PER-QUESTION ANALYSIS\n");
        report.append("-".repeat(40)).append("\n");
        for (int i = 0; i < questionStatsModel.getRowCount(); i++) {
            report.append("Question ").append(questionStatsModel.getValueAt(i, 0))
                    .append(": ").append(questionStatsModel.getValueAt(i, 1)).append("\n");
        }
        
        report.append("\n").append("=".repeat(60)).append("\n");
        report.append("Report generated on: ").append(java.time.LocalDateTime.now()).append("\n");
        report.append("=".repeat(60)).append("\n");

        Path file = Paths.get("data", "analytics_" + quizId + ".txt");
        Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            writer.write(report.toString());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to write report: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicEx) {
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException replaceEx) {
                JOptionPane.showMessageDialog(this, "Failed to save report: " + replaceEx.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        JOptionPane.showMessageDialog(this, "Exported: " + file.toString(), "Info", JOptionPane.INFORMATION_MESSAGE);
    }
}


