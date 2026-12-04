package portal.service;

import org.junit.jupiter.api.Test;
import portal.model.PortalUser;
import portal.model.UserRole;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    @Test void validatesRegistrationBeforeCallingRepository() {
        UserRepository repository = new UserRepository() {
            public PortalUser authenticate(String email, char[] password) { return null; }
            public void register(String name, String email, char[] password, UserRole role, String companyName) { fail("Repository should not receive invalid input"); }
        };
        AuthService service = new AuthServiceImpl(repository);
        assertThrows(IllegalArgumentException.class, () -> service.register(" ", "bad-email", new char[0], UserRole.ADMIN, ""));
        assertThrows(IllegalArgumentException.class, () -> service.login("bad-email", "secret".toCharArray()));
    }

    @Test void delegatesValidatedLoginToRepository() throws SQLException {
        PortalUser expected = new portal.model.JobSeekerUser(9, "Candidate", "candidate@example.com");
        UserRepository repository = new UserRepository() {
            public PortalUser authenticate(String email, char[] password) { assertEquals("candidate@example.com", email); return expected; }
            public void register(String name, String email, char[] password, UserRole role, String companyName) { }
        };
        assertSame(expected, new AuthServiceImpl(repository).login(" candidate@example.com ", "password123".toCharArray()));
    }
}
