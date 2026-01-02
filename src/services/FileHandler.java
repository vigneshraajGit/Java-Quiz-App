package services;

import models.Attempt;
import models.ClassGroup;
import models.Question;
import models.Quiz;
import models.ScoreRecord;
import models.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class FileHandler {
    private static final String BASE_DIR = "data";
    private static final Path USERS_FILE = Paths.get(BASE_DIR, "users.txt");
    private static final Path CLASSES_FILE = Paths.get(BASE_DIR, "classes.txt");
    private static final Path SCORES_FILE = Paths.get(BASE_DIR, "scores.txt");
    private static final Path QUIZZES_DIR = Paths.get(BASE_DIR, "quizzes");
    private static final Path ATTEMPTS_DIR = Paths.get(BASE_DIR, "attempts");

    // ---------- Public API ----------

    public List<User> loadUsers() {
        List<User> users = new ArrayList<>();
        for (String line : readFilteredLines(USERS_FILE)) {
            try {
                users.add(User.fromString(line));
            } catch (Exception ex) {
                System.err.println("[users] Failed to parse line: " + line + " - " + ex.getMessage());
            }
        }
        return users;
    }

    public void saveUser(User u) {
        if (u == null) return;
        appendRecord(USERS_FILE, u.toFileString());
    }

    public List<ClassGroup> loadClasses() {
        List<ClassGroup> classes = new ArrayList<>();
        for (String line : readFilteredLines(CLASSES_FILE)) {
            try {
                classes.add(ClassGroup.fromString(line));
            } catch (Exception ex) {
                System.err.println("[classes] Failed to parse line: " + line + " - " + ex.getMessage());
            }
        }
        return classes;
    }

    public void saveClass(ClassGroup c) {
        if (c == null) return;
        appendRecord(CLASSES_FILE, c.toFileString());
    }

    public List<Quiz> loadQuizzes() {
        List<Quiz> quizzes = new ArrayList<>();
        ensureDir(QUIZZES_DIR);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(QUIZZES_DIR, path -> {
            String name = path.getFileName().toString();
            return Files.isRegularFile(path) && name.startsWith("quiz_") && name.endsWith(".txt");
        })) {
            for (Path file : stream) {
                for (String line : readFilteredLines(file)) {
                    try {
                        quizzes.add(Quiz.fromString(line));
                    } catch (Exception ex) {
                        System.err.println("[quizzes] Failed to parse line in " + file + ": " + line + " - " + ex.getMessage());
                    }
                }
            }
        } catch (IOException ex) {
            System.err.println("[quizzes] Failed to list quizzes dir: " + QUIZZES_DIR + " - " + ex.getMessage());
        }
        // Sort by quizId for deterministic order
        quizzes.sort(Comparator.comparing(Quiz::getQuizId));
        return quizzes;
    }

    public void saveQuiz(Quiz q) {
        if (q == null) return;
        ensureDir(QUIZZES_DIR);
        Path file = QUIZZES_DIR.resolve(makeQuizFileName(q.getQuizId()));
        List<String> lines = Collections.singletonList(q.toFileString());
        writeAtomic(file, lines);
    }

    public List<Question> loadQuestions(String quizId) {
        if (quizId == null || quizId.isEmpty()) return Collections.emptyList();
        ensureDir(QUIZZES_DIR);
        Path file = QUIZZES_DIR.resolve(makeQuestionsFileName(quizId));
        List<Question> questions = new ArrayList<>();
        for (String line : readFilteredLines(file)) {
            try {
                questions.add(Question.fromString(line));
            } catch (Exception ex) {
                System.err.println("[questions] Failed to parse line in " + file + ": " + line + " - " + ex.getMessage());
            }
        }
        return questions;
    }

    public void saveQuestions(String quizId, List<Question> questions) {
        if (quizId == null || quizId.isEmpty()) return;
        ensureDir(QUIZZES_DIR);
        Path file = QUIZZES_DIR.resolve(makeQuestionsFileName(quizId));
        List<String> lines = (questions == null ? Collections.<String>emptyList() :
                questions.stream().map(Question::toFileString).collect(Collectors.toList()));
        writeAtomic(file, lines);
    }

    public List<ScoreRecord> loadScores() {
        List<ScoreRecord> scores = new ArrayList<>();
        for (String line : readFilteredLines(SCORES_FILE)) {
            try {
                scores.add(ScoreRecord.fromString(line));
            } catch (Exception ex) {
                System.err.println("[scores] Failed to parse line: " + line + " - " + ex.getMessage());
            }
        }
        return scores;
    }

    public void saveScore(ScoreRecord s) {
        if (s == null) return;
        appendRecord(SCORES_FILE, s.toFileString());
    }

    public List<Attempt> loadAttempts() {
        List<Attempt> attempts = new ArrayList<>();
        ensureDir(ATTEMPTS_DIR);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(ATTEMPTS_DIR, path -> {
            String name = path.getFileName().toString();
            return Files.isRegularFile(path) && name.startsWith("attempt_") && name.endsWith(".txt");
        })) {
            for (Path file : stream) {
                List<String> lines = readFilteredLines(file);
                for (String line : lines) {
                    try {
                        attempts.add(Attempt.fromString(line));
                    } catch (Exception ex) {
                        System.err.println("[attempts] Failed to parse line in " + file + ": " + line + " - " + ex.getMessage());
                    }
                }
            }
        } catch (IOException ex) {
            System.err.println("[attempts] Failed to list attempts dir: " + ATTEMPTS_DIR + " - " + ex.getMessage());
        }
        // Sort by attemptId for deterministic order
        attempts.sort(Comparator.comparing(Attempt::getAttemptId));
        return attempts;
    }

    public void saveAttempt(Attempt a) {
        if (a == null) return;
        ensureDir(ATTEMPTS_DIR);
        Path file = ATTEMPTS_DIR.resolve(makeAttemptFileName(a.getAttemptId()));
        List<String> lines = Collections.singletonList(a.toFileString());
        writeAtomic(file, lines);
    }

    // ---------- Helpers ----------

    private static String makeQuizFileName(String quizId) {
        return "quiz_" + quizId + ".txt";
    }

    private static String makeQuestionsFileName(String quizId) {
        return "questions_" + quizId + ".txt";
    }

    private static String makeAttemptFileName(String attemptId) {
        return "attempt_" + attemptId + ".txt";
    }

    private static void ensureDir(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            System.err.println("Failed to create directory: " + dir + " - " + ex.getMessage());
        }
    }

    private static void ensureParentDir(Path file) {
        Path parent = file.getParent();
        if (parent != null) {
            ensureDir(parent);
        }
    }

    private static List<String> readFilteredLines(Path file) {
        List<String> lines = new ArrayList<>();
        if (file == null) return lines;
        if (!Files.exists(file)) return lines;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String raw;
            while ((raw = reader.readLine()) != null) {
                String line = raw.trim();
                if (line.isEmpty()) continue;
                if (line.startsWith("#")) continue;
                lines.add(line);
            }
        } catch (IOException ex) {
            System.err.println("Failed to read file: " + file + " - " + ex.getMessage());
        }
        return lines;
    }

    private static void writeAtomic(Path file, List<String> lines) {
        ensureParentDir(file);
        Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            if (lines != null) {
                for (String line : lines) {
                    writer.write(line == null ? "" : line.trim());
                    writer.newLine();
                }
            }
        } catch (IOException ex) {
            System.err.println("Failed to write temp file: " + tmp + " - " + ex.getMessage());
            return;
        }
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicEx) {
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException replaceEx) {
                System.err.println("Failed to replace file: " + file + " - " + replaceEx.getMessage());
            }
        }
    }

    private static void appendRecord(Path file, String line) {
        List<String> lines = readFilteredLines(file);
        if (line != null) {
            lines.add(line.trim());
        }
        writeAtomic(file, lines);
    }
}


