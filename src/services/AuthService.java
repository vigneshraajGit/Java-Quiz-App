package services;

import models.User;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class AuthService {
    private static final String BASE_DIR = "data";
    private static final Path USERS_FILE = Paths.get(BASE_DIR, "users.txt");

    private final FileHandler fileHandler = new FileHandler();

    public User login(String username, String password) {
        if (username == null || password == null) {
            System.out.println("[login] Failed: username or password is null");
            return null;
        }
        List<User> users = fileHandler.loadUsers();
        for (User u : users) {
            if (username.equals(u.getUsername()) && password.equals(u.getPassword())) {
                System.out.println("[login] Success for user: " + username);
                SessionManager.login(u);
                return u;
            }
        }
        System.out.println("[login] Failed for user: " + username);
        return null;
    }

    public boolean registerTeacher(User user) {
        if (user == null) return false;
        if (!"teacher".equalsIgnoreCase(user.getRole())) {
            System.err.println("[registerTeacher] Role must be 'teacher'");
            return false;
        }
        List<User> users = fileHandler.loadUsers();
        if (users.stream().anyMatch(u -> Objects.equals(u.getUsername(), user.getUsername()))) {
            System.err.println("[registerTeacher] Username already exists: " + user.getUsername());
            return false;
        }
        if (user.getUserId() == null || user.getUserId().isEmpty()) {
            user.setUserId(generateNextUserId(users));
        }
        fileHandler.saveUser(user);
        System.out.println("[registerTeacher] Registered teacher: " + user.getUsername());
        return true;
    }

    public boolean registerStudent(User user, int teacherId) {
        if (user == null) return false;
        // Enforce that only a logged-in teacher can register a student
        User current = SessionManager.getCurrentUser();
        if (current == null || current.getRole() == null || !current.getRole().equalsIgnoreCase("teacher")) {
            System.err.println("[registerStudent] Permission denied: only teachers can register students");
            return false;
        }
        if (!"student".equalsIgnoreCase(user.getRole())) {
            System.err.println("[registerStudent] Role must be 'student'");
            return false;
        }
        List<User> users = fileHandler.loadUsers();
        if (users.stream().anyMatch(u -> Objects.equals(u.getUsername(), user.getUsername()))) {
            System.err.println("[registerStudent] Username already exists: " + user.getUsername());
            return false;
        }
        if (user.getUserId() == null || user.getUserId().isEmpty()) {
            user.setUserId(generateNextUserId(users));
        }
        // teacherId parameter acknowledged but not stored (users.txt has no teacher link field)
        fileHandler.saveUser(user);
        System.out.println("[registerStudent] Registered student: " + user.getUsername() + " by teacherId=" + teacherId);
        return true;
    }

    public boolean changePassword(String username, String newPassword) {
        if (username == null || newPassword == null) return false;
        List<User> users = new ArrayList<>(fileHandler.loadUsers());
        Optional<User> match = users.stream().filter(u -> username.equals(u.getUsername())).findFirst();
        if (!match.isPresent()) {
            System.err.println("[changePassword] User not found: " + username);
            return false;
        }
        match.get().setPassword(newPassword);
        boolean ok = writeUsersAtomic(users);
        if (ok) {
            System.out.println("[changePassword] Password updated for: " + username);
        }
        return ok;
    }

    private String generateNextUserId(List<User> users) {
        int max = users.stream()
                .map(User::getUserId)
                .filter(id -> id != null && id.matches("U\\d+"))
                .map(id -> Integer.parseInt(id.substring(1)))
                .max(Comparator.naturalOrder())
                .orElse(0);
        int next = max + 1;
        if (next < 10) return "U00" + next;
        if (next < 100) return "U0" + next;
        return "U" + next;
    }

    private boolean writeUsersAtomic(List<User> users) {
        Path tmp = USERS_FILE.resolveSibling(USERS_FILE.getFileName().toString() + ".tmp");
        try {
            Files.createDirectories(USERS_FILE.getParent());
        } catch (IOException e) {
            System.err.println("[writeUsersAtomic] Failed to ensure data dir: " + e.getMessage());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            for (User u : users) {
                writer.write(u.toFileString());
                writer.newLine();
            }
        } catch (IOException ex) {
            System.err.println("[writeUsersAtomic] Failed to write temp users: " + ex.getMessage());
            return false;
        }
        try {
            Files.move(tmp, USERS_FILE, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicEx) {
            try {
                Files.move(tmp, USERS_FILE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException replaceEx) {
                System.err.println("[writeUsersAtomic] Failed to replace users file: " + replaceEx.getMessage());
                return false;
            }
        }
        return true;
    }

    public static class SessionManager {
        private static User currentUser;

        public static void login(User u) {
            currentUser = u;
        }

        public static void logout() {
            currentUser = null;
        }

        public static User getCurrentUser() {
            return currentUser;
        }
    }
}


