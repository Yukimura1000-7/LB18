package com.example.model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserRepository {
    private final String url;

    public UserRepository(String dbPath) throws SQLException {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "email TEXT NOT NULL)";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    public List<User> getUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, name, email FROM users ORDER BY id";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(new User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("email")
                ));
            }
        }
        return users;
    }

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE LOWER(TRIM(email)) = LOWER(TRIM(?)) LIMIT 1";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void addUser(String name, String email) throws SQLException {
        String sql = "INSERT INTO users(name, email) VALUES(?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name.trim());
            pstmt.setString(2, email.trim());
            pstmt.executeUpdate();
        }
    }

    public String saveImportedUsers(List<User> users) throws SQLException {
        int added = 0;
        int rejected = 0;
        List<String> reasons = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(url)) {
            conn.setAutoCommit(false);
            try {
                Set<String> existingEmails = new HashSet<>();
                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery("SELECT email FROM users")) {
                    while (rs.next()) {
                        String existing = rs.getString("email");
                        if (existing != null) {
                            existingEmails.add(existing.trim().toLowerCase());
                        }
                    }
                }

                String insertSql = "INSERT INTO users(name, email) VALUES(?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    for (int i = 0; i < users.size(); i++) {
                        User item = users.get(i);
                        if (item == null) {
                            rejected++;
                            reasons.add("Запись #" + (i + 1) + ": пустой объект");
                            continue;
                        }

                        String cleanName = item.getName() == null ? "" : item.getName().trim();
                        String cleanEmail = item.getEmail() == null ? "" : item.getEmail().trim();
                        String emailKey = cleanEmail.toLowerCase();

                        if (cleanName.isEmpty()) {
                            rejected++;
                            reasons.add("Запись #" + (i + 1) + ": пустое name");
                        } else if (cleanEmail.isEmpty()) {
                            rejected++;
                            reasons.add("Запись #" + (i + 1) + " (" + cleanName + "): пустой email");
                        } else if (existingEmails.contains(emailKey)) {
                            rejected++;
                            reasons.add("Запись #" + (i + 1) + " (" + cleanEmail + "): повтор email");
                        } else {
                            pstmt.setString(1, cleanName);
                            pstmt.setString(2, cleanEmail);
                            pstmt.executeUpdate();
                            existingEmails.add(emailKey);
                            added++;
                        }
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }

        StringBuilder report = new StringBuilder();
        report.append("Добавлено: ").append(added).append("\n");
        report.append("Отклонено: ").append(rejected);
        if (!reasons.isEmpty()) {
            report.append("\n\nПричины отклонения:\n");
            for (String r : reasons) {
                report.append("• ").append(r).append("\n");
            }
        }
        return report.toString().trim();
    }
}