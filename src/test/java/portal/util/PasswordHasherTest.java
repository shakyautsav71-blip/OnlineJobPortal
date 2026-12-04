package portal.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {
    @Test void bcryptHashIsSaltedAndVerifiesOnlyMatchingPassword() {
        char[] password = "a-demo-password-123".toCharArray();
        String first = PasswordHasher.hash(password);
        String second = PasswordHasher.hash(password);
        assertTrue(first.startsWith("$2a$"));
        assertNotEquals(first, second);
        assertTrue(PasswordHasher.verify(password, first));
        assertFalse(PasswordHasher.verify("incorrect-password".toCharArray(), first));
        assertFalse(PasswordHasher.needsUpgrade(first));
    }

    @Test void legacySha256CanBeVerifiedAndMarkedForUpgrade() {
        String legacy = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        assertTrue(PasswordHasher.verify("admin123".toCharArray(), legacy));
        assertTrue(PasswordHasher.needsUpgrade(legacy));
        assertFalse(PasswordHasher.verify("wrong".toCharArray(), legacy));
    }
}
