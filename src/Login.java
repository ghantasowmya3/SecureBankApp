import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class Login {
    private static final Map<String, UserInfo> users = new HashMap<>();
    private static String encryptionKey; // AES key (for future use)

    /**
     * Initialize login module with data from the properties file.
     */
    public static void initialize(Properties props) {
        encryptionKey = props.getProperty("encryption.key");

        // Load all users (format: userX.username, userX.salt, userX.passwordHash, userX.accountNumber)
        int userIndex = 1;
        while (true) {
            String username = props.getProperty("user" + userIndex + ".username");
            if (username == null) break;

            String salt = props.getProperty("user" + userIndex + ".salt");
            String hash = props.getProperty("user" + userIndex + ".passwordHash");
            String accNum = props.getProperty("user" + userIndex + ".accountNumber");

            if (salt == null || hash == null || accNum == null) {
                System.err.println("Incomplete data for user" + userIndex + ", skipping.");
                userIndex++;
                continue;
            }

            UserInfo info = new UserInfo(salt, hash, accNum);
            users.put(username, info);
            userIndex++;
        }
    }

    /**
     * Authenticate a user by username and password.
     */
    public static boolean authenticate(String username, String password) {
        UserInfo info = users.get(username);
        if (info == null) return false;

        String computedHash = hashPassword(password, info.salt);
        return computedHash.equals(info.passwordHash);
    }

    /**
     * Retrieve the Account object for a logged‑in user.
     */
    public static Account getAccount(String username) {
        UserInfo info = users.get(username);
        if (info == null) return null;
        return new Account(info.accountNumber, username);
    }

    /**
     * Hash a password with a given salt using SHA‑256.
     */
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update((password + salt).getBytes());
            byte[] digest = md.digest();
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    /**
     * Generate a random salt (Base64 encoded).
     */
    public static String generateSalt() {
        SecureRandom sr = new SecureRandom();
        byte[] salt = new byte[16];
        sr.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * Generate a random AES‑256 key (Base64 encoded).
     */
    public static String generateAesKey() {
        try {
            KeyGenerator kg = KeyGenerator.getInstance("AES");
            kg.init(256);
            SecretKey key = kg.generateKey();
            return Base64.getEncoder().encodeToString(key.getEncoded());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("AES not available", e);
        }
    }

    /**
     * Simple inner class to hold user data.
     */
    private static class UserInfo {
        String salt;
        String passwordHash;
        String accountNumber;

        UserInfo(String salt, String passwordHash, String accountNumber) {
            this.salt = salt;
            this.passwordHash = passwordHash;
            this.accountNumber = accountNumber;
        }
    }
}