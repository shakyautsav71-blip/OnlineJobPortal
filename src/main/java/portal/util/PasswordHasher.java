package portal.util;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** BCrypt password storage, with one-time SHA-256 compatibility for the original demo database. */
public final class PasswordHasher {
    private PasswordHasher() { }

    public static String hash(char[] password) {
        if (password == null || password.length == 0) throw new IllegalArgumentException("Password is required.");
        return BCrypt.hashpw(new String(password), BCrypt.gensalt(12));
    }

    public static boolean verify(char[] password, String encoded) {
        if (password == null || encoded == null) return false;
        if (encoded.startsWith("$2a$") || encoded.startsWith("$2b$") || encoded.startsWith("$2y$")) {
            try { return BCrypt.checkpw(new String(password), encoded); }
            catch (IllegalArgumentException malformed) { return false; }
        }
        // Transitional support only: successful legacy login is immediately re-hashed with BCrypt.
        if (encoded.matches("(?i)^[0-9a-f]{64}$")) {
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(new String(password).getBytes(StandardCharsets.UTF_8));
                return MessageDigest.isEqual(HexFormat.of().formatHex(digest).getBytes(StandardCharsets.US_ASCII), encoded.toLowerCase().getBytes(StandardCharsets.US_ASCII));
            } catch (Exception unavailable) { throw new IllegalStateException("Legacy password verification is unavailable.", unavailable); }
        }
        return false;
    }

    public static boolean needsUpgrade(String encoded) {
        return encoded != null && encoded.matches("(?i)^[0-9a-f]{64}$");
    }
}
