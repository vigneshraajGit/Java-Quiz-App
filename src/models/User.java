package models;

public class User {
    private String userId;
    private String role;
    private String username;
    private String password;
    private String fullName;
    private String email;

    public User() {}

    public User(String userId, String role, String username, String password, String fullName, String email) {
        this.userId = userId;
        this.role = role;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
    }

    public static User fromString(String line) {
        String[] t = line.split("\\|", -1);
        User u = new User();
        u.setUserId(val(t, 0));
        u.setRole(val(t, 1));
        u.setUsername(val(t, 2));
        u.setPassword(val(t, 3));
        u.setFullName(val(t, 4));
        u.setEmail(val(t, 5));
        return u;
    }

    public String toFileString() {
        return join(userId, role, username, password, fullName, email);
    }

    @Override
    public String toString() {
        return "User{" + toFileString() + "}";
    }

    private static String val(String[] arr, int idx) { return idx < arr.length ? arr[idx].trim() : ""; }
    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append('|');
            sb.append(parts[i] == null ? "" : parts[i].trim());
        }
        return sb.toString();
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}


