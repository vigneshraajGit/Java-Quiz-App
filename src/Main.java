import ui.LoginScreen;

import javax.swing.SwingUtilities;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        System.out.println("[Main] Starting application...");
        ensureDataFolders();
        System.out.println("[Main] Data folders ensured.");
        // Delegate to LoginScreen
        LoginScreen.main(args);
    }

    private static void ensureDataFolders() {
        Path base = Paths.get("data");
        Path quizzes = base.resolve("quizzes");
        Path attempts = base.resolve("attempts");
        try { Files.createDirectories(base); } catch (Exception e) { System.out.println("[Main] Failed to create data/: " + e.getMessage()); }
        try { Files.createDirectories(quizzes); } catch (Exception e) { System.out.println("[Main] Failed to create data/quizzes: " + e.getMessage()); }
        try { Files.createDirectories(attempts); } catch (Exception e) { System.out.println("[Main] Failed to create data/attempts: " + e.getMessage()); }
    }
}


