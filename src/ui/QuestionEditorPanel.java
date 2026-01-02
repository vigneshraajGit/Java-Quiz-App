package ui;

import models.Question;
import services.FileHandler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class QuestionEditorPanel extends JPanel {
    private final String quizId;
    private final FileHandler fileHandler = new FileHandler();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextArea previewArea = new JTextArea();

    public QuestionEditorPanel(String quizId) {
        this.quizId = quizId;
        setLayout(new BorderLayout());

        String[] cols = {"ID", "Type", "Question", "Option1", "Option2", "Option3", "Option4", "Answer", "Points", "Explanation"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);

        JPanel actions = new JPanel(new GridLayout(1, 0, 8, 8));
        JButton btnAdd = new JButton("Add Question");
        JButton btnEdit = new JButton("Edit Question");
        JButton btnDelete = new JButton("Delete Question");
        actions.add(btnAdd);
        actions.add(btnEdit);
        actions.add(btnDelete);
        actions.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        previewArea.setEditable(false);
        previewArea.setLineWrap(true);
        previewArea.setWrapStyleWord(true);
        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBorder(BorderFactory.createTitledBorder("Preview"));
        previewPanel.add(new JScrollPane(previewArea), BorderLayout.CENTER);

        add(new JLabel("Questions for " + quizId, SwingConstants.CENTER), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(actions, BorderLayout.WEST);
        add(previewPanel, BorderLayout.SOUTH);

        btnAdd.addActionListener(e -> onAdd());
        btnEdit.addActionListener(e -> onEdit());
        btnDelete.addActionListener(e -> onDelete());
        table.getSelectionModel().addListSelectionListener(e -> updatePreview());

        refresh();
    }

    private void refresh() {
        tableModel.setRowCount(0);
        for (Question q : fileHandler.loadQuestions(quizId)) {
            tableModel.addRow(new Object[]{q.getQuestionId(), q.getType(), q.getQuestionText(), q.getOption1(), q.getOption2(), q.getOption3(), q.getOption4(), q.getCorrectAnswer(), q.getPoints(), q.getExplanation()});
        }
        updatePreview();
    }

    private void updatePreview() {
        int row = table.getSelectedRow();
        if (row < 0) { previewArea.setText(""); return; }
        String type = String.valueOf(tableModel.getValueAt(row, 1));
        String question = String.valueOf(tableModel.getValueAt(row, 2));
        String o1 = val(row, 3), o2 = val(row, 4), o3 = val(row, 5), o4 = val(row, 6);
        String ans = String.valueOf(tableModel.getValueAt(row, 7));
        String explanation = val(row, 9);
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(type).append("] ").append(question).append("\n");
        switch (type.toUpperCase()) {
            case "MCQ":
                sb.append("1) ").append(o1).append("\n");
                sb.append("2) ").append(o2).append("\n");
                sb.append("3) ").append(o3).append("\n");
                sb.append("4) ").append(o4).append("\n");
                sb.append("Answer: ").append(ans).append(" (index 1-4 or text)");
                break;
            case "TRUEFALSE":
                sb.append("True / False\n");
                sb.append("Answer: ").append(ans);
                break;
            case "SHORT":
            case "FILLBLANK":
                sb.append("Answer: ").append(ans);
                break;
            default:
                sb.append("Answer: ").append(ans);
        }
        if (explanation != null && !explanation.trim().isEmpty()) {
            sb.append("\n\nExplanation: ").append(explanation);
        }
        previewArea.setText(sb.toString());
    }

    private String val(int row, int col) {
        Object v = tableModel.getValueAt(row, col);
        return v == null ? "" : String.valueOf(v);
    }

    private void onAdd() {
        Question q = promptQuestion(null);
        if (q == null) return;
        List<Question> list = new ArrayList<>(fileHandler.loadQuestions(quizId));
        list.add(q);
        fileHandler.saveQuestions(quizId, list);
        refresh();
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a question to edit.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String qid = (String) tableModel.getValueAt(row, 0);
        List<Question> list = new ArrayList<>(fileHandler.loadQuestions(quizId));
        Question existing = list.stream().filter(x -> x.getQuestionId().equals(qid)).findFirst().orElse(null);
        if (existing == null) return;
        Question updated = promptQuestion(existing);
        if (updated == null) return;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getQuestionId().equals(qid)) { list.set(i, updated); break; }
        }
        fileHandler.saveQuestions(quizId, list);
        refresh();
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a question to delete.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String qid = (String) tableModel.getValueAt(row, 0);
        List<Question> list = fileHandler.loadQuestions(quizId).stream()
                .filter(x -> !x.getQuestionId().equals(qid))
                .collect(Collectors.toList());
        fileHandler.saveQuestions(quizId, list);
        refresh();
    }

    private Question promptQuestion(Question existing) {
        JTextField id = new JTextField(existing != null ? existing.getQuestionId() : "Q" + System.currentTimeMillis());
        String[] types = new String[]{"MCQ", "TRUEFALSE", "SHORT", "FILLBLANK"};
        JComboBox<String> type = new JComboBox<>(types);
        if (existing != null && existing.getType() != null) type.setSelectedItem(existing.getType().toUpperCase());
        JTextField text = new JTextField(existing != null ? existing.getQuestionText() : "");
        JTextField o1 = new JTextField(existing != null ? nonNull(existing.getOption1()) : "");
        JTextField o2 = new JTextField(existing != null ? nonNull(existing.getOption2()) : "");
        JTextField o3 = new JTextField(existing != null ? nonNull(existing.getOption3()) : "");
        JTextField o4 = new JTextField(existing != null ? nonNull(existing.getOption4()) : "");
        JTextField ans = new JTextField(existing != null ? nonNull(existing.getCorrectAnswer()) : "");
        JTextField pts = new JTextField(existing != null ? String.valueOf(existing.getPoints()) : "1");
        JTextArea explanation = new JTextArea(existing != null ? nonNull(existing.getExplanation()) : "");
        explanation.setRows(3);
        explanation.setLineWrap(true);
        explanation.setWrapStyleWord(true);

        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("ID:", SwingConstants.RIGHT)); panel.add(id);
        panel.add(new JLabel("Type:", SwingConstants.RIGHT)); panel.add(type);
        panel.add(new JLabel("Question:", SwingConstants.RIGHT)); panel.add(text);
        panel.add(new JLabel("Option1:", SwingConstants.RIGHT)); panel.add(o1);
        panel.add(new JLabel("Option2:", SwingConstants.RIGHT)); panel.add(o2);
        panel.add(new JLabel("Option3:", SwingConstants.RIGHT)); panel.add(o3);
        panel.add(new JLabel("Option4:", SwingConstants.RIGHT)); panel.add(o4);
        panel.add(new JLabel("Correct Answer:", SwingConstants.RIGHT)); panel.add(ans);
        panel.add(new JLabel("Points:", SwingConstants.RIGHT)); panel.add(pts);
        panel.add(new JLabel("Explanation:", SwingConstants.RIGHT)); panel.add(new JScrollPane(explanation));

        int res = JOptionPane.showConfirmDialog(this, panel, existing == null ? "Add Question" : "Edit Question", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return null;

        String t = String.valueOf(type.getSelectedItem());
        if ("TRUEFALSE".equalsIgnoreCase(t)) {
            if (ans.getText().trim().isEmpty()) ans.setText("True");
            o1.setText("True");
            o2.setText("False");
            o3.setText("");
            o4.setText("");
        }
        // For MCQ, allow answer as index 1-4 or direct text (store as typed)

        Question q = new Question();
        q.setQuestionId(id.getText().trim());
        q.setType(t);
        q.setQuestionText(text.getText().trim());
        q.setOption1(o1.getText().trim());
        q.setOption2(o2.getText().trim());
        q.setOption3(o3.getText().trim());
        q.setOption4(o4.getText().trim());
        q.setCorrectAnswer(ans.getText().trim());
        q.setExplanation(explanation.getText().trim());
        try { q.setPoints(Integer.parseInt(pts.getText().trim())); } catch (Exception ignored) { q.setPoints(1); }
        return q;
    }

    private String nonNull(String s) { return s == null ? "" : s; }
}


