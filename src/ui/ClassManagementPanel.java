package ui;

import models.ClassGroup;
import models.User;
import services.AuthService.SessionManager;
import services.FileHandler;
import services.AuthService;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JButton;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class ClassManagementPanel extends JPanel {
    private final FileHandler fileHandler = new FileHandler();
    private final AuthService authService = new AuthService();
    private final DefaultTableModel tableModel;
    private final JTable table;

    public ClassManagementPanel() {
        setLayout(new BorderLayout());

        String[] cols = {"Class ID", "Class Name", "Teacher ID", "Student IDs"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnCreate = new JButton("Create Class");
        JButton btnEdit = new JButton("Edit Class");
        JButton btnDelete = new JButton("Delete Class");
		// Removed Add Student button
        JButton btnRegisterStudent = new JButton("Register Student");
        JButton btnEditStudent = new JButton("Edit Student");
        JButton btnRemoveStudent = new JButton("Remove Student");
		JButton btnViewStudents = new JButton("View Students");
		JButton btnRefresh = new JButton("Refresh");
        actions.add(btnCreate);
        actions.add(btnEdit);
        actions.add(btnDelete);
		actions.add(btnViewStudents);
        actions.add(btnRegisterStudent);
        actions.add(btnEditStudent);
        actions.add(btnRemoveStudent);
		actions.add(btnRefresh);
        actions.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(actions, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        btnCreate.addActionListener(e -> onCreate());
        btnEdit.addActionListener(e -> onEdit());
        btnDelete.addActionListener(e -> onDelete());
		btnViewStudents.addActionListener(e -> onViewStudents());
        btnRegisterStudent.addActionListener(e -> onRegisterStudent());
        btnEditStudent.addActionListener(e -> onEditStudent());
        btnRemoveStudent.addActionListener(e -> onRemoveStudent());
		btnRefresh.addActionListener(e -> refreshTable());

        refreshTable();
    }

    private String getCurrentTeacherId() {
        User u = SessionManager.getCurrentUser();
        return (u != null ? u.getUserId() : null);
    }

 private void refreshTable() {
	tableModel.setRowCount(0);
	List<ClassGroup> list = fileHandler.loadClasses();
	for (ClassGroup c : list) {
		String students = String.join(",", c.getStudentIds() == null ? new ArrayList<>() : c.getStudentIds());
		tableModel.addRow(new Object[]{c.getClassId(), c.getClassName(), c.getTeacherId(), students});
	}
}

    private List<ClassGroup> loadAllClasses() {
        return new ArrayList<>(fileHandler.loadClasses());
    }

    private void onCreate() {
        String teacherId = getCurrentTeacherId();
        if (teacherId == null) {
            JOptionPane.showMessageDialog(this, "No teacher logged in.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String classId = JOptionPane.showInputDialog(this, "Enter Class ID (e.g., C103):", "Create Class", JOptionPane.QUESTION_MESSAGE);
        if (classId == null || classId.trim().isEmpty()) return;
        String className = JOptionPane.showInputDialog(this, "Enter Class Name:", "Create Class", JOptionPane.QUESTION_MESSAGE);
        if (className == null || className.trim().isEmpty()) return;

        List<ClassGroup> all = loadAllClasses();
        boolean exists = all.stream().anyMatch(c -> classId.equals(c.getClassId()));
        if (exists) {
            JOptionPane.showMessageDialog(this, "Class ID already exists.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        ClassGroup cg = new ClassGroup(classId.trim(), className.trim(), teacherId, new ArrayList<>());
        all.add(cg);
        if (writeClassesAtomic(all)) {
            refreshTable();
        }
    }

    private void onEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class to edit.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);
        String currentName = (String) tableModel.getValueAt(row, 1);
        String newName = JOptionPane.showInputDialog(this, "Edit Class Name:", currentName);
        if (newName == null || newName.trim().isEmpty()) return;

        List<ClassGroup> all = loadAllClasses();
        for (ClassGroup c : all) {
            if (classId.equals(c.getClassId())) {
                c.setClassName(newName.trim());
                break;
            }
        }
        if (writeClassesAtomic(all)) {
            refreshTable();
        }
    }

    private void onDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class to delete.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(this, "Delete class " + classId + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        List<ClassGroup> all = loadAllClasses();
        all = all.stream().filter(c -> !classId.equals(c.getClassId())).collect(Collectors.toList());
        if (writeClassesAtomic(all)) {
            refreshTable();
        }
    }

    private void onViewStudents() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);
        List<ClassGroup> all = loadAllClasses();
        ClassGroup selected = null;
        for (ClassGroup c : all) {
            if (classId.equals(c.getClassId())) { selected = c; break; }
        }
        if (selected == null) return;
        List<String> ids = selected.getStudentIds() == null ? new ArrayList<>() : selected.getStudentIds();
        List<models.User> users = new ArrayList<>(new services.FileHandler().loadUsers());
        java.util.Map<String, models.User> byId = new java.util.HashMap<>();
        for (models.User u : users) { if (u.getUserId()!=null) byId.put(u.getUserId(), u); }

        String[] cols = {"Student ID", "Username", "Full Name", "Email"};
        javax.swing.table.DefaultTableModel tm = new javax.swing.table.DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (String sid : ids) {
            models.User u = byId.get(sid);
            if (u != null && "student".equalsIgnoreCase(u.getRole())) {
                tm.addRow(new Object[]{u.getUserId(), u.getUsername(), u.getFullName(), u.getEmail()});
            } else {
                // If user record missing, still show ID
                tm.addRow(new Object[]{sid, "-", "-", "-"});
            }
        }
        javax.swing.JTable jt = new javax.swing.JTable(tm);
        javax.swing.JScrollPane sp = new javax.swing.JScrollPane(jt);
        javax.swing.JDialog dlg = new javax.swing.JDialog(javax.swing.SwingUtilities.getWindowAncestor(this), "Enrolled Students - " + classId, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dlg.setContentPane(sp);
        dlg.setSize(600, 400);
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private void onEditStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);
        
        // Show students in this class for selection
        List<ClassGroup> all = loadAllClasses();
        ClassGroup selected = null;
        for (ClassGroup c : all) {
            if (classId.equals(c.getClassId())) { selected = c; break; }
        }
        if (selected == null) return;
        
        List<String> studentIds = selected.getStudentIds() == null ? new ArrayList<>() : selected.getStudentIds();
        if (studentIds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No students in this class.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Load student details
        List<models.User> users = new ArrayList<>(new services.FileHandler().loadUsers());
        java.util.Map<String, models.User> byId = new java.util.HashMap<>();
        for (models.User u : users) { if (u.getUserId() != null) byId.put(u.getUserId(), u); }
        
        // Create student selection dialog
        String[] studentNames = new String[studentIds.size()];
        for (int i = 0; i < studentIds.size(); i++) {
            models.User u = byId.get(studentIds.get(i));
            if (u != null) {
                studentNames[i] = u.getFullName() + " (" + u.getUsername() + ")";
            } else {
                studentNames[i] = "Unknown (" + studentIds.get(i) + ")";
            }
        }
        
        String selectedStudent = (String) JOptionPane.showInputDialog(this, 
            "Select student to edit:", "Edit Student", 
            JOptionPane.QUESTION_MESSAGE, null, studentNames, studentNames[0]);
        
        if (selectedStudent == null) return;
        
        // Find the selected student
        int studentIndex = -1;
        for (int i = 0; i < studentNames.length; i++) {
            if (studentNames[i].equals(selectedStudent)) {
                studentIndex = i;
                break;
            }
        }
        
        if (studentIndex == -1) return;
        String studentId = studentIds.get(studentIndex);
        models.User student = byId.get(studentId);
        
        if (student == null) {
            JOptionPane.showMessageDialog(this, "Student not found.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Edit student dialog
        javax.swing.JTextField u = new javax.swing.JTextField(student.getUsername());
        javax.swing.JPasswordField p = new javax.swing.JPasswordField(student.getPassword());
        javax.swing.JTextField full = new javax.swing.JTextField(student.getFullName());
        javax.swing.JButton showPasswordBtn = new javax.swing.JButton("👁");
        showPasswordBtn.setToolTipText("Show/Hide Password");
        
        javax.swing.JPanel passwordPanel = new javax.swing.JPanel(new java.awt.BorderLayout());
        passwordPanel.add(p, java.awt.BorderLayout.CENTER);
        passwordPanel.add(showPasswordBtn, java.awt.BorderLayout.EAST);
        
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Username:", SwingConstants.RIGHT)); panel.add(u);
        panel.add(new JLabel("Password:", SwingConstants.RIGHT)); panel.add(passwordPanel);
        panel.add(new JLabel("Full Name:", SwingConstants.RIGHT)); panel.add(full);
        
        // Password visibility toggle
        showPasswordBtn.addActionListener(new java.awt.event.ActionListener() {
            private boolean isPasswordVisible = false;
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (isPasswordVisible) {
                    p.setEchoChar('*');
                    showPasswordBtn.setText("👁");
                } else {
                    p.setEchoChar((char) 0);
                    showPasswordBtn.setText("🙈");
                }
                isPasswordVisible = !isPasswordVisible;
            }
        });
        
        int res = JOptionPane.showConfirmDialog(this, panel, "Edit Student", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;
        
        // Update student details
        student.setUsername(u.getText().trim());
        student.setPassword(new String(p.getPassword()));
        student.setFullName(full.getText().trim());
        
        // Save updated user
        List<models.User> allUsers = new ArrayList<>(new services.FileHandler().loadUsers());
        for (int i = 0; i < allUsers.size(); i++) {
            if (allUsers.get(i).getUserId().equals(studentId)) {
                allUsers.set(i, student);
                break;
            }
        }
        
        // Write users back to file
        services.FileHandler fh = new services.FileHandler();
        for (models.User user : allUsers) {
            fh.saveUser(user);
        }
        
        JOptionPane.showMessageDialog(this, "Student details updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
        refreshTable();
    }

    private void onRemoveStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);
        String sid = JOptionPane.showInputDialog(this, "Enter Student ID to remove (e.g., U002):", "Remove Student", JOptionPane.QUESTION_MESSAGE);
        if (sid == null || sid.trim().isEmpty()) return;
        sid = sid.trim();

        List<ClassGroup> all = loadAllClasses();
        for (ClassGroup c : all) {
            if (classId.equals(c.getClassId())) {
                List<String> ids = new ArrayList<>(c.getStudentIds() == null ? new ArrayList<>() : c.getStudentIds());
                List<String> filtered = new ArrayList<>();
                for (String x : ids) {
                    if (!x.equals(sid)) {
                        filtered.add(x);
                    }
                }
                ids = filtered;
                c.setStudentIds(ids);
                break;
            }
        }
        if (writeClassesAtomic(all)) {
            refreshTable();
        }
    }

    private void onRegisterStudent() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a class first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String classId = (String) tableModel.getValueAt(row, 0);

        // Prompt for student details
        javax.swing.JTextField u = new javax.swing.JTextField();
        javax.swing.JPasswordField p = new javax.swing.JPasswordField();
        javax.swing.JTextField full = new javax.swing.JTextField();
        javax.swing.JButton showPasswordBtn = new javax.swing.JButton("👁");
        showPasswordBtn.setToolTipText("Show/Hide Password");
        
        javax.swing.JPanel passwordPanel = new javax.swing.JPanel(new java.awt.BorderLayout());
        passwordPanel.add(p, java.awt.BorderLayout.CENTER);
        passwordPanel.add(showPasswordBtn, java.awt.BorderLayout.EAST);
        
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 2, 8, 6));
        panel.add(new JLabel("Username:", SwingConstants.RIGHT)); panel.add(u);
        panel.add(new JLabel("Password:", SwingConstants.RIGHT)); panel.add(passwordPanel);
        panel.add(new JLabel("Full Name:", SwingConstants.RIGHT)); panel.add(full);
        
        // Password visibility toggle
        showPasswordBtn.addActionListener(new java.awt.event.ActionListener() {
            private boolean isPasswordVisible = false;
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (isPasswordVisible) {
                    p.setEchoChar('*');
                    showPasswordBtn.setText("👁");
                } else {
                    p.setEchoChar((char) 0);
                    showPasswordBtn.setText("🙈");
                }
                isPasswordVisible = !isPasswordVisible;
            }
        });
        int res = JOptionPane.showConfirmDialog(this, panel, "Register Student", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        models.User user = new models.User();
        user.setRole("student");
        user.setUsername(u.getText().trim());
        user.setPassword(new String(p.getPassword()));
        user.setFullName(full.getText().trim());
        user.setEmail(""); // No email for students

        // teacherId numeric parameter: derive from current teacherId, fallback 0
        int teacherNumeric = 0;
        String teacherId = getCurrentTeacherId();
        if (teacherId != null) {
            String digits = teacherId.replaceAll("[^0-9]", "");
            try { teacherNumeric = Integer.parseInt(digits); } catch (Exception ignored) {}
        }
        boolean ok = authService.registerStudent(user, teacherNumeric);
        if (!ok) {
            JOptionPane.showMessageDialog(this, "Student registration failed.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Attach to class
        List<ClassGroup> all = loadAllClasses();
        for (ClassGroup c : all) {
            if (classId.equals(c.getClassId())) {
                List<String> ids = new ArrayList<>(c.getStudentIds() == null ? new ArrayList<>() : c.getStudentIds());
                if (!ids.contains(user.getUserId())) ids.add(user.getUserId());
                c.setStudentIds(ids);
                break;
            }
        }
        if (writeClassesAtomic(all)) {
            refreshTable();
            JOptionPane.showMessageDialog(this, "Student registered and added to class.", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private boolean writeClassesAtomic(List<ClassGroup> classes) {
        Path file = Paths.get("data", "classes.txt");
        Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Failed to ensure data directory: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            for (ClassGroup c : classes) {
                writer.write(c.toFileString());
                writer.newLine();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed writing classes: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicEx) {
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException replaceEx) {
                JOptionPane.showMessageDialog(this, "Failed replacing classes file: " + replaceEx.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        }
        return true;
    }
}


