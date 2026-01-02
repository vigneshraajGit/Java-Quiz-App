package models;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class Attempt {
    private String attemptId;
    private String quizId;
    private String studentId;
    private String status; // IN_PROGRESS, SUBMITTED
    private Integer score; // nullable when in progress
    private Integer maxScore;
    private LocalDateTime startedAt;
    private LocalDateTime updatedAt;
    private Map<String, String> answers; // qId -> answer (index 1-4 or text)

    public Attempt() {}

    public Attempt(String attemptId, String quizId, String studentId, String status, Integer score, Integer maxScore, LocalDateTime startedAt, LocalDateTime updatedAt, Map<String, String> answers) {
        this.attemptId = attemptId;
        this.quizId = quizId;
        this.studentId = studentId;
        this.status = status;
        this.score = score;
        this.maxScore = maxScore;
        this.startedAt = startedAt;
        this.updatedAt = updatedAt;
        this.answers = answers;
    }

    public static Attempt fromString(String line) {
        String[] t = line.split("\\|", -1);
        Attempt a = new Attempt();
        a.setAttemptId(val(t, 0));
        a.setQuizId(val(t, 1));
        a.setStudentId(val(t, 2));
        a.setStatus(val(t, 3));
        a.setScore(parseInteger(val(t, 4)));
        a.setMaxScore(parseInteger(val(t, 5)));
        a.setStartedAt(parseDateTime(val(t, 6)));
        a.setUpdatedAt(parseDateTime(val(t, 7)));
        a.setAnswers(parseAnswers(val(t, 8)));
        return a;
    }

    public String toFileString() {
        return join(attemptId, quizId, studentId, status,
                score == null ? "" : String.valueOf(score),
                maxScore == null ? "" : String.valueOf(maxScore),
                startedAt != null ? startedAt.toString() : "",
                updatedAt != null ? updatedAt.toString() : "",
                formatAnswers(answers));
    }

    @Override
    public String toString() { return "Attempt{" + toFileString() + "}"; }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static Integer parseInteger(String s) { try { return s==null||s.isEmpty()? null : Integer.parseInt(s.trim()); } catch (Exception e) { return null; } }
    private static LocalDateTime parseDateTime(String s) { if (s==null || s.trim().isEmpty()) return null; return LocalDateTime.parse(s.trim()); }

    private static Map<String,String> parseAnswers(String s) {
        Map<String,String> map = new LinkedHashMap<>();
        if (s == null || s.trim().isEmpty()) return map;
        String[] pairs = s.split(";");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0].trim(), kv[1].trim());
        }
        return map;
    }

    private static String formatAnswers(Map<String,String> map) {
        if (map == null || map.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String,String> e : map.entrySet()) {
            if (!first) sb.append(';');
            first = false;
            sb.append(e.getKey()).append('=').append(e.getValue()==null?"":e.getValue());
        }
        return sb.toString();
    }

    private static String join(String... parts) { StringBuilder sb = new StringBuilder(); for (int i=0;i<parts.length;i++){ if(i>0) sb.append('|'); sb.append(parts[i]==null?"":parts[i].trim()); } return sb.toString(); }

    public String getAttemptId() { return attemptId; }
    public void setAttemptId(String attemptId) { this.attemptId = attemptId; }
    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public Integer getMaxScore() { return maxScore; }
    public void setMaxScore(Integer maxScore) { this.maxScore = maxScore; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Map<String, String> getAnswers() { return answers; }
    public void setAnswers(Map<String, String> answers) { this.answers = answers; }
}


