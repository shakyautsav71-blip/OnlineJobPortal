package portal.dao;

import portal.model.PortalUser;
import portal.model.UserFactory;
import portal.model.UserRole;
import portal.service.UserRepository;
import portal.util.Database;
import portal.util.PasswordHasher;

import java.sql.*;

/** JDBC implementation of account creation and authentication. */
public final class UserDao implements UserRepository {
    @Override public PortalUser authenticate(String email, char[] password) throws SQLException {
        String sql = "SELECT user_id,name,email,role,status,password_hash FROM users WHERE email=?";
        try (Connection c = Database.connect(); PreparedStatement q = c.prepareStatement(sql)) {
            q.setString(1, email);
            try (ResultSet r = q.executeQuery()) {
                if (!r.next() || !"ACTIVE".equals(r.getString("status")) || !PasswordHasher.verify(password, r.getString("password_hash"))) return null;
                int id = r.getInt("user_id");
                String name = r.getString("name");
                String normalizedEmail = r.getString("email");
                UserRole role = UserRole.parse(r.getString("role"));
                if (PasswordHasher.needsUpgrade(r.getString("password_hash"))) upgradeLegacyHash(c, id, PasswordHasher.hash(password));
                log(c, id, "LOGIN", "User logged in");
                return UserFactory.create(id, name, normalizedEmail, role);
            }
        }
    }

    private void upgradeLegacyHash(Connection c, int userId, String newHash) throws SQLException {
        try (PreparedStatement q = c.prepareStatement("UPDATE users SET password_hash=? WHERE user_id=?")) {
            q.setString(1, newHash); q.setInt(2, userId); q.executeUpdate();
        }
    }

    @Override public void register(String name, String email, char[] password, UserRole role, String companyName) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement q = c.prepareStatement("INSERT INTO users(name,email,password_hash,role) VALUES(?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    q.setString(1, name); q.setString(2, email); q.setString(3, PasswordHasher.hash(password)); q.setString(4, role.name()); q.executeUpdate();
                    try (ResultSet keys = q.getGeneratedKeys()) { if (!keys.next()) throw new SQLException("Could not read the new user ID."); id = keys.getInt(1); }
                }
                if (role == UserRole.EMPLOYER) {
                    try (PreparedStatement q = c.prepareStatement("INSERT INTO employers(user_id,company_name,company_email) VALUES(?,?,?)")) {
                        q.setInt(1, id); q.setString(2, companyName == null || companyName.isBlank() ? name : companyName.trim()); q.setString(3, email); q.executeUpdate();
                    }
                } else {
                    try (PreparedStatement q = c.prepareStatement("INSERT INTO job_seekers(user_id) VALUES(?)")) { q.setInt(1, id); q.executeUpdate(); }
                }
                log(c, id, "REGISTRATION", name + " registered as " + role.name());
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                c.rollback(); throw ex;
            } finally { c.setAutoCommit(true); }
        }
    }

    private void log(Connection c, int userId, String type, String detail) {
        try (PreparedStatement q = c.prepareStatement("INSERT INTO activity_logs(user_id,activity_type,description) VALUES(?,?,?)")) {
            q.setInt(1, userId); q.setString(2, type); q.setString(3, detail); q.executeUpdate();
        } catch (SQLException ignored) { /* Activity logging must not block sign-in. */ }
    }
}
