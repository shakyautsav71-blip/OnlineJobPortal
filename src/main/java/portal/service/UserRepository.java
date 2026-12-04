package portal.service;

import portal.model.PortalUser;
import portal.model.UserRole;

import java.sql.SQLException;

/** Persistence boundary keeps authentication service independent of JDBC. */
public interface UserRepository {
    PortalUser authenticate(String email, char[] password) throws SQLException;
    void register(String name, String email, char[] password, UserRole role, String companyName) throws SQLException;
}
