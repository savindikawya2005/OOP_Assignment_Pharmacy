package pharmacy.service;

import pharmacy.db.Database;
import pharmacy.exception.AccessDeniedException;
import pharmacy.exception.DuplicateRecordException;
import pharmacy.exception.InvalidInputException;
import pharmacy.model.User;
import pharmacy.util.FileUtil;
import pharmacy.util.Session;
import pharmacy.util.ValidationUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;

// Member 1: Handles login authentication and staff user management.
public class UserService {

    public User login(String rawUsername, String rawPassword) throws InvalidInputException, SQLException {
        String username = ValidationUtil.clean(rawUsername).toLowerCase();
        if (username.isEmpty() || rawPassword == null || rawPassword.isEmpty()) {
            throw new InvalidInputException("Please enter both username and password.");
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("SELECT * FROM users WHERE username = ?");
            stmt.setString(1, username);
            rs = stmt.executeQuery();

            if (!rs.next()) {
                FileUtil.writeLog(username, "Failed login (user not found)");
                throw new InvalidInputException("Invalid username or password.");
            }

            User user = mapRow(rs);
            if (!user.isActive()) {
                FileUtil.writeLog(username, "Failed login (account inactive)");
                throw new InvalidInputException("This account is deactivated. Contact the administrator.");
            }

            String hash = ValidationUtil.hashPassword(rawPassword);
            if (!hash.equals(user.getPasswordHash())) {
                FileUtil.writeLog(username, "Failed login (wrong password)");
                throw new InvalidInputException("Invalid username or password.");
            }

            LocalDateTime now = LocalDateTime.now();
            updateLastLogin(conn, user.getUserId(), now);
            user.setLastLogin(now);

            Session.login(user);
            FileUtil.writeLog(user.getUsername(), "Logged in as " + user.getRole());
            return user;
        } finally {
            Database.close(conn, stmt, rs);
        }
    }

    public void addUser(String fullName, String username, String email, String password, String role)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.USERS);

        String cleanName = ValidationUtil.requireText(fullName, "Full name", 2);
        String cleanUser = ValidationUtil.validateUsername(username);
        String cleanEmail = ValidationUtil.validateEmail(email, true);
        String cleanPass = ValidationUtil.validatePassword(password);
        String cleanRole = checkRole(role);

        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = Database.getConnection();
            if (isDuplicate(conn, cleanUser, cleanEmail, 0)) {
                throw new DuplicateRecordException("Username or email already exists.");
            }

            String sql = "INSERT INTO users (full_name, username, email, password_hash, role, active) "
                    + "VALUES (?, ?, ?, ?, ?, 1)";
            stmt = conn.prepareStatement(sql);
            stmt.setString(1, cleanName);
            stmt.setString(2, cleanUser);
            stmt.setString(3, cleanEmail);
            stmt.setString(4, ValidationUtil.hashPassword(cleanPass));
            stmt.setString(5, cleanRole);
            stmt.executeUpdate();

            FileUtil.writeLog(Session.getCurrentUsername(), "Added user " + cleanUser + " (" + cleanRole + ")");
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void updateUser(int userId, String fullName, String username, String email,
                           String newPassword, String role)
            throws AccessDeniedException, InvalidInputException, DuplicateRecordException, SQLException {
        Session.checkAccess(Session.USERS);

        String cleanName = ValidationUtil.requireText(fullName, "Full name", 2);
        String cleanUser = ValidationUtil.validateUsername(username);
        String cleanEmail = ValidationUtil.validateEmail(email, true);
        String cleanRole = checkRole(role);
        boolean changePassword = newPassword != null && !newPassword.trim().isEmpty();
        if (changePassword) {
            ValidationUtil.validatePassword(newPassword);
        }

        Connection conn = null;
        PreparedStatement stmt = null;

        try {
            conn = Database.getConnection();
            if (isDuplicate(conn, cleanUser, cleanEmail, userId)) {
                throw new DuplicateRecordException("Username or email is already used by another user.");
            }

            if (changePassword) {
                String sql = "UPDATE users SET full_name = ?, username = ?, email = ?, "
                        + "password_hash = ?, role = ? WHERE user_id = ?";
                stmt = conn.prepareStatement(sql);
                stmt.setString(1, cleanName);
                stmt.setString(2, cleanUser);
                stmt.setString(3, cleanEmail);
                stmt.setString(4, ValidationUtil.hashPassword(newPassword));
                stmt.setString(5, cleanRole);
                stmt.setInt(6, userId);
            } else {
                String sql = "UPDATE users SET full_name = ?, username = ?, email = ?, role = ? WHERE user_id = ?";
                stmt = conn.prepareStatement(sql);
                stmt.setString(1, cleanName);
                stmt.setString(2, cleanUser);
                stmt.setString(3, cleanEmail);
                stmt.setString(4, cleanRole);
                stmt.setInt(5, userId);
            }
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Updated user ID " + userId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void setUserActive(int userId, boolean active)
            throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.USERS);

        if (!active && Session.getCurrentUser().getUserId() == userId) {
            throw new InvalidInputException("You cannot deactivate your own account.");
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("UPDATE users SET active = ? WHERE user_id = ?");
            stmt.setBoolean(1, active);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(),
                    (active ? "Activated" : "Deactivated") + " user ID " + userId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public void deleteUser(int userId) throws AccessDeniedException, InvalidInputException, SQLException {
        Session.checkAccess(Session.USERS);

        if (Session.getCurrentUser().getUserId() == userId) {
            throw new InvalidInputException("You cannot delete your own logged-in account.");
        }

        Connection conn = null;
        PreparedStatement stmt = null;
        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement("DELETE FROM users WHERE user_id = ?");
            stmt.setInt(1, userId);
            stmt.executeUpdate();
            FileUtil.writeLog(Session.getCurrentUsername(), "Deleted user ID " + userId);
        } finally {
            Database.close(conn, stmt, null);
        }
    }

    public ArrayList<User> findUsers(String keyword) throws AccessDeniedException, SQLException {
        return findUsers(keyword, "ALL", "ALL");
    }

    public ArrayList<User> findUsers(String keyword, String roleFilter, String statusFilter)
            throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.USERS);

        ArrayList<User> list = new ArrayList<User>();
        String cleanKey = ValidationUtil.clean(keyword).toLowerCase();

        StringBuilder sql = new StringBuilder("SELECT * FROM users WHERE 1=1");
        if (!cleanKey.isEmpty()) {
            sql.append(" AND (LOWER(full_name) LIKE ? OR LOWER(username) LIKE ? OR LOWER(email) LIKE ?)");
        }
        if (roleFilter != null && !"ALL".equalsIgnoreCase(roleFilter)) {
            sql.append(" AND role = ?");
        }
        if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND active = 1");
        } else if ("INACTIVE".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND active = 0");
        }
        sql.append(" ORDER BY user_id ASC");

        Connection conn = null;
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            conn = Database.getConnection();
            stmt = conn.prepareStatement(sql.toString());
            int index = 1;
            if (!cleanKey.isEmpty()) {
                String pattern = "%" + cleanKey + "%";
                stmt.setString(index++, pattern);
                stmt.setString(index++, pattern);
                stmt.setString(index++, pattern);
            }
            if (roleFilter != null && !"ALL".equalsIgnoreCase(roleFilter)) {
                stmt.setString(index++, roleFilter.toUpperCase());
            }

            rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } finally {
            Database.close(conn, stmt, rs);
        }
        return list;
    }

    public HashMap<String, Integer> countUsersByRole() throws AccessDeniedException, SQLException {
        Session.checkAccess(Session.USERS);
        HashMap<String, Integer> counts = new HashMap<String, Integer>();
        counts.put("ADMIN", 0);
        counts.put("PHARMACIST", 0);
        counts.put("CASHIER", 0);

        ArrayList<User> users = findUsers("");
        for (int i = 0; i < users.size(); i++) {
            String role = users.get(i).getRole();
            counts.put(role, counts.getOrDefault(role, 0) + 1);
        }
        return counts;
    }

    private String checkRole(String role) throws InvalidInputException {
        String clean = ValidationUtil.clean(role).toUpperCase();
        if (!clean.equals("ADMIN") && !clean.equals("PHARMACIST") && !clean.equals("CASHIER")) {
            throw new InvalidInputException("Role must be ADMIN, PHARMACIST, or CASHIER.");
        }
        return clean;
    }

    private boolean isDuplicate(Connection conn, String username, String email, int ignoreUserId) throws SQLException {
        PreparedStatement stmt = null;
        ResultSet rs = null;
        try {
            stmt = conn.prepareStatement(
                    "SELECT COUNT(*) FROM users WHERE (username = ? OR email = ?) AND user_id <> ?");
            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setInt(3, ignoreUserId);
            rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } finally {
            Database.close(null, stmt, rs);
        }
    }

    private void updateLastLogin(Connection conn, int userId, LocalDateTime now) throws SQLException {
        PreparedStatement stmt = null;
        try {
            stmt = conn.prepareStatement("UPDATE users SET last_login = ? WHERE user_id = ?");
            stmt.setTimestamp(1, Timestamp.valueOf(now));
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        } finally {
            Database.close(null, stmt, null);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp loginTs = rs.getTimestamp("last_login");
        return User.fromRole(
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getBoolean("active"),
                createdTs != null ? createdTs.toLocalDateTime() : null,
                loginTs != null ? loginTs.toLocalDateTime() : null
        );
    }
}
