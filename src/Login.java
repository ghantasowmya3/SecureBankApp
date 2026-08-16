import java.io.*;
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
    private static String encryptionKey;
    private static String configFilePath = "config" + File.separator + "app.properties";

    public static void initialize(Properties props) {
        encryptionKey = props.getProperty("encryption.key");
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

    public static boolean authenticate(String username, String password) {
        UserInfo info = users.get(username);
        if (info == null) return false;
        String computedHash = hashPassword(password, info.salt);
        return computedHash.equals(info.passwordHash);
    }

    public static boolean userExists(String username) {
        return users.containsKey(username);
    }

    /**
     * Register a new user: hashes password, generates account number,
     * saves to properties file and updates in‑memory map.
     */
    public static boolean registerUser(String username, String password, double initialBalance) {
        if (userExists(username)) return false;

        String salt = generateSalt();
        String hash = hashPassword(password, salt);
        String accountNumber = "ACC" + System.currentTimeMillis();

        // Add to in‑memory map
        UserInfo info = new UserInfo(salt, hash, accountNumber);
        users.put(username, info);

        // Persist to properties file
        boolean success = saveUserToProperties(username, salt, hash, accountNumber);
        if (!success) {
            // Rollback in‑memory addition if save fails
            users.remove(username);
            return false;
        }

        // Create the actual account (with initial balance if needed)
        Account acc = new Account(accountNumber, username);
        if (initialBalance > 0) {
            acc.deposit(initialBalance);
        }
        // Note: Account data isn't persisted here – you may want to save balances to file later.
        // For now, we just store credentials.
        return true;
    }

    private static boolean saveUserToProperties(String username, String salt, String hash, String accNum) {
        Properties props = new Properties();
        File configFile = new File(configFilePath);
        if (!configFile.exists()) {
            System.err.println("Config file missing; cannot save new user.");
            return false;
        }
        try (FileInputStream fis = new FileInputStream(configFile)) {
            props.load(fis);
        } catch (IOException e) {
            System.err.println("Error reading config: " + e.getMessage());
            return false;
        }

        // Find next free user index
        int index = 1;
        while (props.getProperty("user" + index + ".username") != null) {
            index++;
        }
        props.setProperty("user" + index + ".username", username);
        props.setProperty("user" + index + ".salt", salt);
        props.setProperty("user" + index + ".passwordHash", hash);
        props.setProperty("user" + index + ".accountNumber", accNum);

        try (FileOutputStream fos = new FileOutputStream(configFile)) {
            props.store(fos, "Secure Bank App Configuration - DO NOT COMMIT TO GIT");
            return true;
        } catch (IOException e) {
            System.err.println("Error saving config: " + e.getMessage());
            return false;
        }
    }

    public static Account getAccount(String username) {
        UserInfo info = users.get(username);
        if (info == null) return null;
        // For simplicity, we create a fresh Account every time.
        // A better approach would store balances in a separate file, but this is a demo.
        return new Account(info.accountNumber, username);
    }

    // The following static methods are unchanged (hashPassword, generateSalt, generateAesKey)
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

    public static String generateSalt() {
        SecureRandom sr = new SecureRandom();
        byte[] salt = new byte[16];
        sr.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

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