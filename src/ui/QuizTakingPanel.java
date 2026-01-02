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
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QuizTakingPanel extends JPanel {
    private final FileHandler fileHandler = new FileHandler();

    private String quizId;
    private List<Question> questions = new ArrayList<>();
    private int currentIndex = 0;
    private final Map<String, String> answers = new HashMap<>();

    private final JLabel progressLabel = new JLabel("Question 0 of 0", SwingConstants.CENTER);
    private final JLabel timerLabel = new JLabel("", SwingConstants.RIGHT);
    private final JTextArea questionText = new JTextArea();
    private final JRadioButton opt1 = new JRadioButton();
    private final JRadioButton opt2 = new JRadioButton();
    private final JRadioButton opt3 = new JRadioButton();
    private final JRadioButton opt4 = new JRadioButton();
    private final javax.swing.ButtonGroup mcqGroup = new javax.swing.ButtonGroup();
    private final JTextField textAnswer = new JTextField();

    private final JButton prevBtn = new JButton("Previous");
    private final JButton nextBtn = new JButton("Next");
    private final JButton saveBtn = new JButton("Save Progress");
    private final JButton submitBtn = new JButton("Submit");

    private Timer timer;
    private int secondsRemaining = 0; // total seconds
    private boolean allowSaveProgress = true;
    private String attemptId;

    public QuizTakingPanel() {
        setLayout(new BorderLayout());

        JPanel top = new JPanel(new BorderLayout());
        progressLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        timerLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        top.add(progressLabel, BorderLayout.WEST);
        top.add(new JLabel("Quiz", SwingConstants.CENTER), BorderLayout.CENTER);
        top.add(timerLabel, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        questionText.setEditable(false);
        questionText.setLineWrap(true);
        questionText.setWrapStyleWord(true);

        JPanel center = new JPanel(new BorderLayout());
        center.add(new JScrollPane(questionText), BorderLayout.NORTH);

        JPanel mcqPanel = new JPanel(new GridLayout(0, 1));
        mcqGroup.add(opt1); mcqGroup.add(opt2); mcqGroup.add(opt3); mcqGroup.add(opt4);
        mcqPanel.add(opt1); mcqPanel.add(opt2); mcqPanel.add(opt3); mcqPanel.add(opt4);

        JPanel textPanel = new JPanel(new BorderLayout());
        textPanel.add(new JLabel("Your Answer:"), BorderLayout.NORTH);
        textPanel.add(textAnswer, BorderLayout.CENTER);

        JPanel answerPanel = new JPanel(new BorderLayout());
        answerPanel.add(mcqPanel, BorderLayout.NORTH);
        answerPanel.add(textPanel, BorderLayout.CENTER);
        center.add(answerPanel, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        bottom.add(prevBtn);
        bottom.add(nextBtn);
        bottom.add(saveBtn);
        bottom.add(submitBtn);
        add(bottom, BorderLayout.SOUTH);

        prevBtn.addActionListener(e -> showQuestion(currentIndex - 1));
        nextBtn.addActionListener(e -> showQuestion(currentIndex + 1));
        saveBtn.addActionListener(e -> saveProgress());
        submitBtn.addActionListener(e -> submit());
    }

    public void configure(String quizId, boolean allowSaveProgress) {
        this.quizId = quizId;
        this.allowSaveProgress = allowSaveProgress;
        this.saveBtn.setEnabled(allowSaveProgress);
        this.attemptId = getAttemptId();
        loadQuiz();
    }

    private void loadQuiz() {
        questions = fileHandler.loadQuestions(quizId);
        List<Quiz> list = fileHandler.loadQuizzes();
        Quiz qMeta = list.stream().filter(q -> q.getQuizId().equals(quizId)).findFirst().orElse(null);
        int minutes = qMeta != null ? qMeta.getTimeLimit() : 0; // minutes per spec
        secondsRemaining = minutes > 0 ? minutes * 60 : 0;
        setupTimer();
        currentIndex = 0;
        answers.clear();
        showQuestion(0);
    }

    private void setupTimer() {
        if (timer != null) timer.stop();
        if (secondsRemaining <= 0) {
            timerLabel.setText("");
            return;
        }
        timer = new Timer(1000, e -> {
            secondsRemaining--;
            timerLabel.setText(formatTime(secondsRemaining));
            if (secondsRemaining <= 0) {
                ((Timer) e.getSource()).stop();
                JOptionPane.showMessageDialog(this, "Time is up! Submitting your quiz.", "Time Up", JOptionPane.INFORMATION_MESSAGE);
                submit();
            }
        });
        timer.start();
        timerLabel.setText(formatTime(secondsRemaining));
    }

    private String formatTime(int totalSeconds) {
        int m = totalSeconds / 60;
        int s = totalSeconds % 60;
        return String.format("%02d:%02d", m, s);
    }

    private void showQuestion(int index) {
        if (index < 0 || index >= questions.size()) return;
        persistCurrentAnswer();
        currentIndex = index;
        Question q = questions.get(index);
        progressLabel.setText("Question " + (currentIndex + 1) + " of " + questions.size());
        questionText.setText(q.getQuestionText());

        String type = q.getType() == null ? "MCQ" : q.getType().toUpperCase();
        boolean isMcq = type.equals("MCQ") || type.equals("TRUEFALSE");
        opt1.setVisible(isMcq);
        opt2.setVisible(isMcq);
        opt3.setVisible(type.equals("MCQ"));
        opt4.setVisible(type.equals("MCQ"));
        textAnswer.setVisible(!isMcq || type.equals("SHORT") || type.equals("FILLBLANK"));

        if (type.equals("TRUEFALSE")) {
            opt1.setText("True");
            opt2.setText("False");
            opt3.setText("");
            opt4.setText("");
        } else {
            opt1.setText(nonNull(q.getOption1()));
            opt2.setText(nonNull(q.getOption2()));
            opt3.setText(nonNull(q.getOption3()));
            opt4.setText(nonNull(q.getOption4()));
        }
        mcqGroup.clearSelection();
        textAnswer.setText("");

        String prev = answers.get(q.getQuestionId());
        if (prev != null) {
            if (prev.matches("[1-4]")) {
                switch (prev) {
                    case "1": opt1.setSelected(true); break;
                    case "2": opt2.setSelected(true); break;
                    case "3": opt3.setSelected(true); break;
                    case "4": opt4.setSelected(true); break;
                }
            } else {
                textAnswer.setText(prev);
            }
        }
        prevBtn.setEnabled(currentIndex > 0);
        nextBtn.setEnabled(currentIndex < questions.size() - 1);
    }

    private void persistCurrentAnswer() {
        if (questions.isEmpty() || currentIndex < 0 || currentIndex >= questions.size()) return;
        Question q = questions.get(currentIndex);
        String type = q.getType() == null ? "MCQ" : q.getType().toUpperCase();
        if (type.equals("MCQ") || type.equals("TRUEFALSE")) {
            if (opt1.isSelected()) answers.put(q.getQuestionId(), "1");
            else if (opt2.isSelected()) answers.put(q.getQuestionId(), "2");
            else if (opt3.isSelected()) answers.put(q.getQuestionId(), "3");
            else if (opt4.isSelected()) answers.put(q.getQuestionId(), "4");
        } else {
            answers.put(q.getQuestionId(), textAnswer.getText().trim());
        }
    }

    private void saveProgress() {
        if (!allowSaveProgress) return;
        persistCurrentAnswer();
        Attempt a = new Attempt();
        a.setAttemptId(getAttemptId());
        a.setQuizId(quizId);
        User u = SessionManager.getCurrentUser();
        a.setStudentId(u != null ? u.getUserId() : "");
        a.setStatus("IN_PROGRESS");
        a.setScore(null);
        a.setMaxScore(null);
        a.setStartedAt(LocalDateTime.now());
        a.setUpdatedAt(LocalDateTime.now());
        a.setAnswers(new HashMap<>(answers));
        fileHandler.saveAttempt(a);
        JOptionPane.showMessageDialog(this, "Progress saved.", "Saved", JOptionPane.INFORMATION_MESSAGE);
    }

    private void submit() {
        // Stop the timer immediately when submitting
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        
        // Check attempt limit before submitting
        User current = SessionManager.getCurrentUser();
        if (current != null) {
            List<Quiz> quizzes = fileHandler.loadQuizzes();
            Quiz currentQuiz = quizzes.stream()
                    .filter(q -> q.getQuizId().equals(quizId))
                    .findFirst().orElse(null);
            
            if (currentQuiz != null) {
                List<ScoreRecord> scores = fileHandler.loadScores();
                long attemptCount = scores.stream()
                        .filter(s -> s.getQuizId().equals(quizId) && s.getStudentId().equals(current.getUserId()))
                        .count();
                
                if (attemptCount >= currentQuiz.getAttemptLimit()) {
                    JOptionPane.showMessageDialog(this, 
                        "You have reached the maximum number of attempts for this quiz.", 
                        "Attempt Limit Reached", 
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
        }
        
        persistCurrentAnswer();
        int score = 0;
        int maxScore = 0;
        for (Question q : questions) {
            int pts = q.getPoints();
            maxScore += pts;
            String type = q.getType() == null ? "MCQ" : q.getType().toUpperCase();
            String ans = answers.get(q.getQuestionId());
            if (ans == null) continue;
            boolean correct = false;
            if (type.equals("MCQ")) {
                if (ans.matches("[1-4]")) {
                    String chosen = indexToOption(q, Integer.parseInt(ans));
                    correct = equalsIgnoreCaseTrim(chosen, q.getCorrectAnswer()) || ans.trim().equals(q.getCorrectAnswer().trim());
                } else {
                    correct = equalsIgnoreCaseTrim(ans, q.getCorrectAnswer());
                }
            } else if (type.equals("TRUEFALSE")) {
                // Accept index or text
                String expected = q.getCorrectAnswer();
                if (ans.matches("[1-2]")) {
                    String chosen = ans.equals("1") ? "True" : "False";
                    correct = equalsIgnoreCaseTrim(chosen, expected) || ans.trim().equals(expected.trim());
                } else {
                    correct = equalsIgnoreCaseTrim(ans, expected);
                }
            } else if (type.equals("SHORT") || type.equals("FILLBLANK")) {
                correct = equalsIgnoreCaseTrim(ans, q.getCorrectAnswer());
            }
            if (correct) score += pts;
        }

        ScoreRecord s = new ScoreRecord();
        s.setAttemptId(getAttemptId());
        s.setQuizId(quizId);
        User u = SessionManager.getCurrentUser();
        s.setStudentId(u != null ? u.getUserId() : "");
        s.setScore(score);
        s.setMaxScore(maxScore);
        s.setPassFail(score * 100 >= 70 * (maxScore == 0 ? 1 : maxScore) ? "PASS" : "FAIL");
        s.setSubmittedAt(LocalDateTime.now());
        fileHandler.saveScore(s);

        JOptionPane.showMessageDialog(this, "Your score: " + score + "/" + maxScore, "Quiz Submitted", JOptionPane.INFORMATION_MESSAGE);
        // Optionally clear attempt file or mark finished
        Attempt a = new Attempt();
        a.setAttemptId(getAttemptId());
        a.setQuizId(quizId);
        a.setStudentId(u != null ? u.getUserId() : "");
        a.setStatus("SUBMITTED");
        a.setScore(score);
        a.setMaxScore(maxScore);
        a.setStartedAt(LocalDateTime.now());
        a.setUpdatedAt(LocalDateTime.now());
        a.setAnswers(new HashMap<>(answers));
        fileHandler.saveAttempt(a);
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

    private String getAttemptId() {
        if (attemptId == null) attemptId = "A" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return attemptId;
    }

    private String nonNull(String s) { return s == null ? "" : s; }
}


