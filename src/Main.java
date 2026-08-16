import java.io.*;
import java.util.Properties;
import java.util.Scanner;

public class Main {
    private static final String CONFIG_DIR = "config";
    private static final String CONFIG_FILE = CONFIG_DIR + File.separator + "app.properties";
    private static Properties config;

    public static void main(String[] args) {
        // Load or create configuration
        config = loadOrCreateConfig();

        // Initialize Login with loaded users
        Login.initialize(config);

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Secure Bank App ===");

        // Login loop
        String username;
        String password;
        while (true) {
            System.out.print("Username: ");
            username = scanner.nextLine();
            System.out.print("Password: ");
            password = scanner.nextLine();

            if (Login.authenticate(username, password)) {
                System.out.println("Login successful! Welcome, " + username + ".");
                break;
            } else {
                System.out.println("Invalid credentials. Try again.");
            }
        }

        // Account menu
        Account account = Login.getAccount(username);
        boolean quit = false;
        while (!quit) {
            System.out.println("\n--- Account Menu ---");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Logout");
            System.out.print("Choose an option: ");
            int choice = Integer.parseInt(scanner.nextLine());

            switch (choice) {
                case 1:
                    System.out.println("Balance: $" + account.getBalance());
                    break;
                case 2:
                    System.out.print("Amount to deposit: ");
                    double deposit = Double.parseDouble(scanner.nextLine());
                    account.deposit(deposit);
                    System.out.println("Deposited $" + deposit + ". New balance: $" + account.getBalance());
                    break;
                case 3:
                    System.out.print("Amount to withdraw: ");
                    double withdraw = Double.parseDouble(scanner.nextLine());
                    if (account.withdraw(withdraw)) {
                        System.out.println("Withdrew $" + withdraw + ". New balance: $" + account.getBalance());
                    } else {
                        System.out.println("Insufficient funds.");
                    }
                    break;
                case 4:
                    quit = true;
                    System.out.println("Logged out.");
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }

    /**
     * Loads the config file from disk; if missing, creates a default one
     * with a generated AES key and a default admin user.
     */
    private static Properties loadOrCreateConfig() {
        Properties props = new Properties();
        File configFile = new File(CONFIG_FILE);

        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile)) {
                props.load(fis);
                System.out.println("Configuration loaded from " + CONFIG_FILE);
            } catch (IOException e) {
                System.err.println("Error reading config, using defaults.");
            }
        } else {
            // Create directory if needed
            new File(CONFIG_DIR).mkdirs();

            // Generate a random AES‑256 key (Base64 encoded)
            String aesKey = Login.generateAesKey();

            // Default user: admin / admin123
            String salt = Login.generateSalt();
            String hash = Login.hashPassword("admin123", salt);

            props.setProperty("encryption.key", aesKey);
            props.setProperty("user1.username", "admin");
            props.setProperty("user1.salt", salt);
            props.setProperty("user1.passwordHash", hash);
            props.setProperty("user1.accountNumber", "1001");

            // Save the properties file
            try (FileOutputStream fos = new FileOutputStream(configFile)) {
                props.store(fos, "Secure Bank App Configuration - DO NOT COMMIT TO GIT");
                System.out.println("Generated default configuration at " + CONFIG_FILE);
                System.out.println("Default credentials: admin / admin123");
                System.out.println("Please change the password after first login!");
            } catch (IOException e) {
                System.err.println("Could not save config file.");
            }
        }
        return props;
    }
}