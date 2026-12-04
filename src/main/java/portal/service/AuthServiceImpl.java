package portal.service;

import portal.model.PortalUser;
import portal.model.UserRole;

import java.sql.SQLException;
import java.util.regex.Pattern;

public final class AuthServiceImpl implements AuthService {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private final UserRepository users;

    public AuthServiceImpl(UserRepository users) { this.users = users; }

    @Override public PortalUser login(String email, char[] password) throws SQLException {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) throw new IllegalArgumentException("Enter a valid email address.");
        if (password == null || password.length == 0) throw new IllegalArgumentException("Password is required.");
        return users.authenticate(email.trim(), password);
    }

    @Override public void register(String name, String email, char[] password, UserRole role, String companyName) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required.");
        if (email == null || !EMAIL.matcher(email.trim()).matches()) throw new IllegalArgumentException("Enter a valid email address.");
        if (password == null || password.length < 8) throw new IllegalArgumentException("Password must contain at least 8 characters.");
        if (role == null || role == UserRole.ADMIN) throw new IllegalArgumentException("Choose Employer or Job Seeker.");
        users.register(name.trim(), email.trim(), password, role, companyName);
    }
}
