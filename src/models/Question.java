package models;

public class Question {
    private String questionId;
    private String type; // MCQ, TRUEFALSE, SHORT, FILLBLANK
    private String questionText;
    private String option1;
    private String option2;
    private String option3;
    private String option4;
    private String correctAnswer; // index 1-4 or text
    private int points;
    private String explanation;

    public Question() {}

    public Question(String questionId, String type, String questionText, String option1, String option2, String option3, String option4, String correctAnswer, int points, String explanation) {
        this.questionId = questionId;
        this.type = type;
        this.questionText = questionText;
        this.option1 = option1;
        this.option2 = option2;
        this.option3 = option3;
        this.option4 = option4;
        this.correctAnswer = correctAnswer;
        this.points = points;
        this.explanation = explanation;
    }

    public static Question fromString(String line) {
        String[] t = line.split("\\|", -1);
        Question q = new Question();
        q.setQuestionId(val(t, 0));
        q.setType(val(t, 1));
        q.setQuestionText(val(t, 2));
        q.setOption1(val(t, 3));
        q.setOption2(val(t, 4));
        q.setOption3(val(t, 5));
        q.setOption4(val(t, 6));
        q.setCorrectAnswer(val(t, 7));
        q.setPoints(parseInt(val(t, 8)));
        q.setExplanation(val(t, 9));
        return q;
    }

    public String toFileString() {
        return join(questionId, type, questionText, nonNull(option1), nonNull(option2), nonNull(option3), nonNull(option4), correctAnswer, String.valueOf(points), nonNull(explanation));
    }

    @Override
    public String toString() { return "Question{" + toFileString() + "}"; }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static int parseInt(String s) { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private static String nonNull(String s) { return s == null ? "" : s; }
    private static String join(String... parts) { StringBuilder sb = new StringBuilder(); for (int i=0;i<parts.length;i++){ if(i>0) sb.append('|'); sb.append(parts[i]==null?"":parts[i].trim()); } return sb.toString(); }

    public String getQuestionId() { return questionId; }
    public void setQuestionId(String questionId) { this.questionId = questionId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getOption1() { return option1; }
    public void setOption1(String option1) { this.option1 = option1; }
    public String getOption2() { return option2; }
    public void setOption2(String option2) { this.option2 = option2; }
    public String getOption3() { return option3; }
    public void setOption3(String option3) { this.option3 = option3; }
    public String getOption4() { return option4; }
    public void setOption4(String option4) { this.option4 = option4; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}


