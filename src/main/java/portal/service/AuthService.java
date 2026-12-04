package portal.service;

import portal.model.PortalUser;
import portal.model.UserRole;

import java.sql.SQLException;

public interface AuthService {
    PortalUser login(String email, char[] password) throws SQLException;
    void register(String name, String email, char[] password, UserRole role, String companyName) throws SQLException;
}
