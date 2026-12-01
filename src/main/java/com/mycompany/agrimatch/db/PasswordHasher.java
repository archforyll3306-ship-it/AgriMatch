package com.mycompany.agrimatch.db;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing with PBKDF2-HMAC-SHA256 and a random salt per password (built into Java, no extra library).
 * Stored format: pbkdf2$iterations$salt$hash (salt and hash are Base64).
 * Old accounts that still hold a plain SHA-256 hash keep working, and are upgraded at their next login.
 */
public final class PasswordHasher {

    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 600_000;   // OWASP's recommendation for PBKDF2-HMAC-SHA256
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {}

    /** Hashes a new password with a fresh random salt. */
    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, ITERATIONS, KEY_BITS);
        return PREFIX + "$" + ITERATIONS + "$" + b64(salt) + "$" + b64(key);
    }

    /** True if the password matches the stored value (new format, or the old plain SHA-256). */
    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;

        if (stored.startsWith(PREFIX + "$")) {
            String[] p = stored.split("\\$");
            if (p.length != 4) return false;
            try {
                int iterations = Integer.parseInt(p[1]);
                byte[] salt = Base64.getDecoder().decode(p[2]);
                byte[] expected = Base64.getDecoder().decode(p[3]);
                byte[] actual = derive(password, salt, iterations, expected.length * 8);
                return MessageDigest.isEqual(expected, actual);     // constant-time comparison
            } catch (IllegalArgumentException e) {                  // damaged value in the database
                return false;
            }
        }

        // legacy: unsalted SHA-256 written as 64 hex characters
        byte[] expected = stored.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
        byte[] actual = AuthService.sha256(password).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, actual);
    }

    /** True for legacy hashes and for hashes made with fewer iterations than today's setting. */
    public static boolean needsUpgrade(String stored) {
        if (stored == null || !stored.startsWith(PREFIX + "$")) return true;
        String[] p = stored.split("\\$");
        if (p.length != 4) return true;
        try {
            return Integer.parseInt(p[1]) < ITERATIONS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations, int bits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, bits);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available on this Java.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String b64(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }
}