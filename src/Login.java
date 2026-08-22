import java.io.*;
import java.nio.charset.StandardCharsets;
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

    private static String configFilePath =
            "config" + File.separator + "app.properties";


    // ============================================================
    // INITIALIZE USERS
    // ============================================================

    public static void initialize(Properties props) {

        encryptionKey = props.getProperty("encryption.key");

        int userIndex = 1;

        while (true) {

            String username =
                    props.getProperty("user" + userIndex + ".username");

            if (username == null) {
                break;
            }

            String salt =
                    props.getProperty("user" + userIndex + ".salt");

            String hash =
                    props.getProperty("user" + userIndex + ".passwordHash");

            String accNum =
                    props.getProperty("user" + userIndex + ".accountNumber");


            if (salt == null || hash == null || accNum == null) {

                System.err.println(
                        "Incomplete data for user"
                                + userIndex
                                + ", skipping."
                );

                userIndex++;
                continue;
            }


            UserInfo info =
                    new UserInfo(salt, hash, accNum);

            users.put(username, info);

            userIndex++;
        }
    }


    // ============================================================
    // PASSWORD VALIDATION
    // ============================================================

    /**
     * Validates password according to the following rules:
     *
     * 1. At least 8 characters
     * 2. At least one uppercase letter
     * 3. At least one lowercase letter
     * 4. At least one digit
     * 5. At least one special character
     * 6. No whitespace
     */
    public static boolean validatePassword(String password) {

        if (password == null) {
            return false;
        }

        // Minimum length
        if (password.length() < 8) {
            return false;
        }

        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password.toCharArray()) {

            // Reject spaces and other whitespace
            if (Character.isWhitespace(c)) {
                return false;
            }

            if (Character.isUpperCase(c)) {

                hasUppercase = true;

            } else if (Character.isLowerCase(c)) {

                hasLowercase = true;

            } else if (Character.isDigit(c)) {

                hasDigit = true;

            } else {

                // Anything that isn't a letter or digit
                // is considered a special character
                hasSpecial = true;
            }
        }

        return hasUppercase
                && hasLowercase
                && hasDigit
                && hasSpecial;
    }


    // ============================================================
    // PASSWORD VALIDATION MESSAGE
    // ============================================================

    /**
     * Returns a useful message explaining why a password
     * is invalid.
     */
    public static String getPasswordValidationMessage(String password) {

        if (password == null || password.isEmpty()) {

            return "Password cannot be empty.";
        }


        if (password.length() < 8) {

            return "Password must contain at least 8 characters.";
        }


        boolean hasUppercase = false;
        boolean hasLowercase = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;


        for (char c : password.toCharArray()) {

            if (Character.isWhitespace(c)) {

                return "Password cannot contain spaces.";
            }


            if (Character.isUpperCase(c)) {

                hasUppercase = true;

            } else if (Character.isLowerCase(c)) {

                hasLowercase = true;

            } else if (Character.isDigit(c)) {

                hasDigit = true;

            } else {

                hasSpecial = true;
            }
        }


        if (!hasUppercase) {

            return "Password must contain at least one uppercase letter.";
        }


        if (!hasLowercase) {

            return "Password must contain at least one lowercase letter.";
        }


        if (!hasDigit) {

            return "Password must contain at least one digit.";
        }


        if (!hasSpecial) {

            return "Password must contain at least one special character.";
        }


        return "Password is valid.";
    }


    // ============================================================
    // AUTHENTICATE USER
    // ============================================================

    public static boolean authenticate(
            String username,
            String password) {

        UserInfo info = users.get(username);

        if (info == null) {
            return false;
        }

        if (password == null) {
            return false;
        }

        String computedHash =
                hashPassword(password, info.salt);

        byte[] computedBytes =
                computedHash.getBytes(StandardCharsets.UTF_8);

        byte[] storedBytes =
                info.passwordHash.getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(
                computedBytes,
                storedBytes
        );
    }


    // ============================================================
    // CHECK USER EXISTS
    // ============================================================

    public static boolean userExists(String username) {

        return username != null
                && users.containsKey(username);
    }


    // ============================================================
    // REGISTER USER
    // ============================================================

    /**
     * Register a new user:
     *
     * 1. Checks whether username already exists
     * 2. Validates password
     * 3. Generates salt
     * 4. Hashes password
     * 5. Generates account number
     * 6. Saves user to properties file
     * 7. Updates in-memory user map
     */
    public static boolean registerUser(
            String username,
            String password,
            double initialBalance) {


        // Validate username
        if (username == null || username.trim().isEmpty()) {

            System.err.println(
                    "Username cannot be empty."
            );

            return false;
        }


        // Check duplicate username
        if (userExists(username)) {

            System.err.println(
                    "Username already exists."
            );

            return false;
        }


        // Validate password
        if (!validatePassword(password)) {

            System.err.println(
                    getPasswordValidationMessage(password)
            );

            return false;
        }


        // Validate initial balance
        if (initialBalance < 0) {

            System.err.println(
                    "Initial balance cannot be negative."
            );

            return false;
        }


        // Generate random salt
        String salt = generateSalt();


        // Hash password
        String hash =
                hashPassword(password, salt);


        // Generate account number
        String accountNumber =
                "ACC" + System.currentTimeMillis();


        // Create user information
        UserInfo info =
                new UserInfo(
                        salt,
                        hash,
                        accountNumber
                );


        // Add to in-memory map
        users.put(username, info);


        // Save user to properties file
        boolean success =
                saveUserToProperties(
                        username,
                        salt,
                        hash,
                        accountNumber
                );


        // Roll back if saving failed
        if (!success) {

            users.remove(username);

            return false;
        }


        // Create actual account
        Account acc =
                new Account(
                        accountNumber,
                        username
                );


        // Deposit initial balance
        if (initialBalance > 0) {

            acc.deposit(initialBalance);
        }


        return true;
    }


    // ============================================================
    // SAVE USER TO PROPERTIES FILE
    // ============================================================

    private static boolean saveUserToProperties(
            String username,
            String salt,
            String hash,
            String accNum) {


        Properties props =
                new Properties();


        File configFile =
                new File(configFilePath);


        // Check config file
        if (!configFile.exists()) {

            System.err.println(
                    "Config file missing; cannot save new user."
            );

            return false;
        }


        // Read existing properties
        try (FileInputStream fis =
                     new FileInputStream(configFile)) {

            props.load(fis);

        } catch (IOException e) {

            System.err.println(
                    "Error reading config: "
                            + e.getMessage()
            );

            return false;
        }


        // Find next available user index
        int index = 1;

        while (
                props.getProperty(
                        "user" + index + ".username"
                ) != null
        ) {

            index++;
        }


        // Store user information
        props.setProperty(
                "user" + index + ".username",
                username
        );

        props.setProperty(
                "user" + index + ".salt",
                salt
        );

        props.setProperty(
                "user" + index + ".passwordHash",
                hash
        );

        props.setProperty(
                "user" + index + ".accountNumber",
                accNum
        );


        // Save properties
        try (FileOutputStream fos =
                     new FileOutputStream(configFile)) {

            props.store(
                    fos,
                    "Secure Bank App Configuration - DO NOT COMMIT TO GIT"
            );

            return true;

        } catch (IOException e) {

            System.err.println(
                    "Error saving config: "
                            + e.getMessage()
            );

            return false;
        }
    }


    // ============================================================
    // GET ACCOUNT
    // ============================================================

    public static Account getAccount(String username) {

        UserInfo info =
                users.get(username);


        if (info == null) {

            return null;
        }


        // For simplicity, create a fresh Account every time.
        // A better implementation would persist account balances.

        return new Account(
                info.accountNumber,
                username
        );
    }


    // ============================================================
    // HASH PASSWORD
    // ============================================================

    public static String hashPassword(
            String password,
            String salt) {

        try {

            MessageDigest md =
                    MessageDigest.getInstance("SHA-256");


            String passwordWithSalt =
                    password + salt;


            md.update(
                    passwordWithSalt.getBytes(
                            StandardCharsets.UTF_8
                    )
            );


            byte[] digest =
                    md.digest();


            return Base64
                    .getEncoder()
                    .encodeToString(digest);


        } catch (NoSuchAlgorithmException e) {

            throw new RuntimeException(
                    "SHA-256 not available",
                    e
            );
        }
    }


    // ============================================================
    // GENERATE SALT
    // ============================================================

    public static String generateSalt() {

        SecureRandom sr =
                new SecureRandom();


        byte[] salt =
                new byte[16];


        sr.nextBytes(salt);


        return Base64
                .getEncoder()
                .encodeToString(salt);
    }


    // ============================================================
    // GENERATE AES KEY
    // ============================================================

    public static String generateAesKey() {

        try {

            KeyGenerator kg =
                    KeyGenerator.getInstance("AES");


            kg.init(256);


            SecretKey key =
                    kg.generateKey();


            return Base64
                    .getEncoder()
                    .encodeToString(
                            key.getEncoded()
                    );


        } catch (NoSuchAlgorithmException e) {

            throw new RuntimeException(
                    "AES not available",
                    e
            );
        }
    }


    // ============================================================
    // USER INFORMATION CLASS
    // ============================================================

    private static class UserInfo {

        String salt;

        String passwordHash;

        String accountNumber;


        UserInfo(
                String salt,
                String passwordHash,
                String accountNumber) {

            this.salt = salt;

            this.passwordHash = passwordHash;

            this.accountNumber = accountNumber;
        }
    }
}