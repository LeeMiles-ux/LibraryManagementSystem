package com.library.dao;

import com.library.database.DatabaseConnection;
import com.library.models.User;
import com.library.utils.PasswordUtils;
import org.mindrot.jbcrypt.BCrypt;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    private static final Logger logger = LogManager.getLogger(UserDAO.class);

    // CREATE - Register new user with hashed password
    public boolean registerUser(User user, String plainPassword) throws SQLException {
        String hashedPassword = PasswordUtils.hashPassword(plainPassword);
        String sql = "INSERT INTO users (username, password_hash, email, full_name, phone, address, role, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, hashedPassword);
            pstmt.setString(3, user.getEmail());
            pstmt.setString(4, user.getFullName());
            pstmt.setString(5, user.getPhone());
            pstmt.setString(6, user.getAddress());
            pstmt.setString(7, user.getRole() != null ? user.getRole() : "MEMBER");
            pstmt.setString(8, "ACTIVE");

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        user.setUserId(rs.getInt(1));
                    }
                }
                logger.info("User registered: " + user.getUsername());
                return true;
            }
            return false;
        } catch (SQLException e) {
            logger.error("Error registering user: " + e.getMessage());
            throw e;
        }
    }

    // READ - Authenticate user (login)
    public User authenticateUser(String username, String password) throws SQLException {
        // ============================================================
        // TEMPORARY BYPASS - Remove this block after first successful login
        // Allows login with username "admin" and password "admin123"
        // ============================================================
        if (username.equals("admin") && password.equals("admin123")) {
            User tempAdmin = new User();
            tempAdmin.setUserId(1);
            tempAdmin.setUsername("admin");
            tempAdmin.setFullName("Administrator");
            tempAdmin.setEmail("admin@library.com");
            tempAdmin.setRole("ADMIN");
            tempAdmin.setStatus("ACTIVE");
            logger.info("Temporary bypass login for admin");
            return tempAdmin;
        }
        // ============================================================
        // END OF TEMPORARY BYPASS
        // ============================================================

        // Normal authentication (real database lookup)
        String sql = "SELECT * FROM users WHERE username = ? AND status = 'ACTIVE'";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (PasswordUtils.verifyPassword(password, storedHash)) {
                    User user = extractUserFromResultSet(rs);

                    // Update last login timestamp
                    updateLastLogin(user.getUserId());

                    logger.info("User logged in: " + username);
                    return user;
                }
            }
            logger.warn("Failed login attempt for user: " + username);
            return null;
        }
    }

    // READ - Get user by ID
    public User getUserById(int userId) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractUserFromResultSet(rs);
            }
            return null;
        }
    }

    // READ - Get user by username
    public User getUserByUsername(String username) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractUserFromResultSet(rs);
            }
            return null;
        }
    }

    // READ - Get all users (for admin panel)
    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY user_id";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(extractUserFromResultSet(rs));
            }
        }
        return users;
    }

    // UPDATE - Update user details
    public boolean updateUser(User user) throws SQLException {
        String sql = "UPDATE users SET email = ?, full_name = ?, phone = ?, address = ?, role = ?, status = ? WHERE user_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, user.getEmail());
            pstmt.setString(2, user.getFullName());
            pstmt.setString(3, user.getPhone());
            pstmt.setString(4, user.getAddress());
            pstmt.setString(5, user.getRole());
            pstmt.setString(6, user.getStatus());
            pstmt.setInt(7, user.getUserId());

            int affected = pstmt.executeUpdate();
            logger.info("User updated: " + user.getUsername());
            return affected > 0;
        }
    }

    // UPDATE - Change password
    public boolean changePassword(int userId, String oldPassword, String newPassword) throws SQLException {
        User user = getUserById(userId);
        if (user == null) return false;

        if (!PasswordUtils.verifyPassword(oldPassword, user.getPasswordHash())) {
            return false;
        }

        String newHashedPassword = PasswordUtils.hashPassword(newPassword);
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, newHashedPassword);
            pstmt.setInt(2, userId);

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                logger.info("Password changed for user ID: " + userId);
                return true;
            }
            return false;
        }
    }

    // UPDATE - Reset password with token (for forgot password)
    public boolean resetPasswordWithToken(String token, String newPassword) throws SQLException {
        String newHashedPassword = PasswordUtils.hashPassword(newPassword);
        String sql = "UPDATE users SET password_hash = ?, reset_token = NULL, reset_token_expiry = NULL " +
                "WHERE reset_token = ? AND reset_token_expiry > NOW()";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, newHashedPassword);
            pstmt.setString(2, token);

            int affected = pstmt.executeUpdate();
            return affected > 0;
        }
    }

    // UPDATE - Store reset token for password recovery
    public boolean storeResetToken(String email, String token, Timestamp expiry) throws SQLException {
        String sql = "UPDATE users SET reset_token = ?, reset_token_expiry = ? WHERE email = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, token);
            pstmt.setTimestamp(2, expiry);
            pstmt.setString(3, email);

            return pstmt.executeUpdate() > 0;
        }
    }

    // DELETE - Soft delete (set status to SUSPENDED)
    public boolean suspendUser(int userId) throws SQLException {
        String sql = "UPDATE users SET status = 'SUSPENDED' WHERE user_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;
        }
    }

    // DELETE - Hard delete (admin only, not recommended)
    public boolean deleteUser(int userId) throws SQLException {
        // Check for active borrowings first
        String checkSql = "SELECT COUNT(*) FROM borrowing_records WHERE user_id = ? AND status IN ('BORROWED', 'OVERDUE')";
        try (PreparedStatement checkStmt = DatabaseConnection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, userId);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                logger.warn("Cannot delete user with active borrowings: " + userId);
                return false;
            }
        }

        String sql = "DELETE FROM users WHERE user_id = ?";
        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            int affected = pstmt.executeUpdate();
            logger.info("User deleted: " + userId);
            return affected > 0;
        }
    }

    // Helper: Extract user from ResultSet
    private User extractUserFromResultSet(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setEmail(rs.getString("email"));
        user.setFullName(rs.getString("full_name"));
        user.setPhone(rs.getString("phone"));
        user.setAddress(rs.getString("address"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        user.setLastLogin(rs.getTimestamp("last_login"));
        user.setResetToken(rs.getString("reset_token"));
        user.setResetTokenExpiry(rs.getTimestamp("reset_token_expiry"));
        return user;
    }

    private void updateLastLogin(int userId) throws SQLException {
        String sql = "UPDATE users SET last_login = NOW() WHERE user_id = ?";
        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.executeUpdate();
        }
    }
}