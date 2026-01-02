package models;

import java.time.LocalDateTime;

public class ScoreRecord {
    private String attemptId;
    private String quizId;
    private String studentId;
    private int score;
    private int maxScore;
    private String passFail; // PASS or FAIL
    private LocalDateTime submittedAt;

    public ScoreRecord() {}

    public ScoreRecord(String attemptId, String quizId, String studentId, int score, int maxScore, String passFail, LocalDateTime submittedAt) {
        this.attemptId = attemptId;
        this.quizId = quizId;
        this.studentId = studentId;
        this.score = score;
        this.maxScore = maxScore;
        this.passFail = passFail;
        this.submittedAt = submittedAt;
    }

    public static ScoreRecord fromString(String line) {
        String[] t = line.split("\\|", -1);
        ScoreRecord s = new ScoreRecord();
        s.setAttemptId(val(t, 0));
        s.setQuizId(val(t, 1));
        s.setStudentId(val(t, 2));
        s.setScore(parseInt(val(t, 3)));
        s.setMaxScore(parseInt(val(t, 4)));
        s.setPassFail(val(t, 5));
        s.setSubmittedAt(parseDateTime(val(t, 6)));
        return s;
    }

    public String toFileString() {
        return join(attemptId, quizId, studentId, String.valueOf(score), String.valueOf(maxScore), passFail, submittedAt != null ? submittedAt.toString() : "");
    }

    @Override
    public String toString() { return "ScoreRecord{" + toFileString() + "}"; }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static int parseInt(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private static LocalDateTime parseDateTime(String s) { if (s==null || s.trim().isEmpty()) return null; return LocalDateTime.parse(s.trim()); }
    private static String join(String... parts) { StringBuilder sb = new StringBuilder(); for (int i=0;i<parts.length;i++){ if(i>0) sb.append('|'); sb.append(parts[i]==null?"":parts[i].trim()); } return sb.toString(); }

    public String getAttemptId() { return attemptId; }
    public void setAttemptId(String attemptId) { this.attemptId = attemptId; }
    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getMaxScore() { return maxScore; }
    public void setMaxScore(int maxScore) { this.maxScore = maxScore; }
    public String getPassFail() { return passFail; }
    public void setPassFail(String passFail) { this.passFail = passFail; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}


