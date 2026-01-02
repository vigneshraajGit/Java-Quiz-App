package models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Quiz {
    private String quizId;
    private String title;
    private String description;
    private int timeLimit; // minutes
    private int passingScore; // 0-100
    private int attemptLimit;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<String> assignedClassIds; // List of class IDs this quiz is assigned to

    public Quiz() {}

    public Quiz(String quizId, String title, String description, int timeLimit, int passingScore, int attemptLimit, LocalDate startDate, LocalDate endDate) {
        this.quizId = quizId;
        this.title = title;
        this.description = description;
        this.timeLimit = timeLimit;
        this.passingScore = passingScore;
        this.attemptLimit = attemptLimit;
        this.startDate = startDate;
        this.endDate = endDate;
        this.assignedClassIds = new ArrayList<>();
    }

    public static Quiz fromString(String line) {
        String[] t = line.split("\\|", -1);
        Quiz q = new Quiz();
        q.setQuizId(val(t, 0));
        q.setTitle(val(t, 1));
        q.setDescription(val(t, 2));
        q.setTimeLimit(parseInt(val(t, 3)));
        q.setPassingScore(parseInt(val(t, 4)));
        q.setAttemptLimit(parseInt(val(t, 5)));
        q.setStartDate(parseDate(val(t, 6)));
        q.setEndDate(parseDate(val(t, 7)));
        q.setAssignedClassIds(parseClassIds(val(t, 8)));
        return q;
    }

    public String toFileString() {
        return join(quizId, title, description,
                String.valueOf(timeLimit), String.valueOf(passingScore), String.valueOf(attemptLimit),
                startDate != null ? startDate.toString() : "",
                endDate != null ? endDate.toString() : "",
                classIdsToString(assignedClassIds));
    }

    @Override
    public String toString() { return "Quiz{" + toFileString() + "}"; }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static int parseInt(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private static LocalDate parseDate(String s) { if (s == null || s.trim().isEmpty()) return null; return LocalDate.parse(s.trim()); }
    private static List<String> parseClassIds(String s) {
        List<String> classIds = new ArrayList<>();
        if (s != null && !s.trim().isEmpty()) {
            String[] parts = s.split(",");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    classIds.add(trimmed);
                }
            }
        }
        return classIds;
    }
    private static String classIdsToString(List<String> classIds) {
        if (classIds == null || classIds.isEmpty()) return "";
        return String.join(",", classIds);
    }
    private static String join(String... parts) { StringBuilder sb = new StringBuilder(); for (int i=0;i<parts.length;i++){ if(i>0) sb.append('|'); sb.append(parts[i]==null?"":parts[i].trim()); } return sb.toString(); }

    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getTimeLimit() { return timeLimit; }
    public void setTimeLimit(int timeLimit) { this.timeLimit = timeLimit; }
    public int getPassingScore() { return passingScore; }
    public void setPassingScore(int passingScore) { this.passingScore = passingScore; }
    public int getAttemptLimit() { return attemptLimit; }
    public void setAttemptLimit(int attemptLimit) { this.attemptLimit = attemptLimit; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public List<String> getAssignedClassIds() { return assignedClassIds; }
    public void setAssignedClassIds(List<String> assignedClassIds) { this.assignedClassIds = assignedClassIds; }
}


