import java.io.*;
import java.util.Properties;
import java.util.Scanner;

public class Main {
    private static final String CONFIG_DIR = "config";
    private static final String CONFIG_FILE = CONFIG_DIR + File.separator + "app.properties";
    private static Properties config;

    public static void main(String[] args) {
        config = loadOrCreateConfig();
        Login.initialize(config);

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Secure Bank App ===");

        boolean loggedIn = false;
        while (!loggedIn) {
            System.out.println("\n1. Login");
            System.out.println("2. Register");
            System.out.print("Choose an option: ");
            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter 1 or 2.");
                continue;
            }

            if (choice == 1) {
                // Login
                System.out.print("Username: ");
                String username = scanner.nextLine();
                System.out.print("Password: ");
                String password = scanner.nextLine();

                if (Login.authenticate(username, password)) {
                    System.out.println("Login successful! Welcome, " + username + ".");
                    loggedIn = true;
                    showAccountMenu(scanner, Login.getAccount(username));
                } else {
                    System.out.println("Invalid credentials. Try again.");
                }
            } else if (choice == 2) {
                // Registration
                System.out.print("Choose a username: ");
                String newUser = scanner.nextLine();
                if (Login.userExists(newUser)) {
                    System.out.println("Username already taken. Try another.");
                    continue;
                }
                System.out.print("Choose a password: ");
                String newPass = scanner.nextLine();
                System.out.print("Initial deposit amount (0 if none): ");
                double initDeposit;
                try {
                    initDeposit = Double.parseDouble(scanner.nextLine());
                } catch (NumberFormatException e) {
                    initDeposit = 0;
                }
                if (Login.registerUser(newUser, newPass, initDeposit)) {
                    System.out.println("Registration successful! You can now login.");
                } else {
                    System.out.println("Registration failed. Please try again.");
                }
            } else {
                System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }

    private static void showAccountMenu(Scanner scanner, Account account) {
        boolean quit = false;
        while (!quit) {
            System.out.println("\n--- Account Menu ---");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Logout");
            System.out.print("Choose an option: ");
            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
                continue;
            }

            switch (choice) {
                case 1:
                    System.out.println("Balance: $" + account.getBalance());
                    break;
                case 2:
                    System.out.print("Amount to deposit: ");
                    try {
                        double deposit = Double.parseDouble(scanner.nextLine());
                        account.deposit(deposit);
                        System.out.println("Deposited $" + deposit + ". New balance: $" + account.getBalance());
                    } catch (IllegalArgumentException | NumberFormatException e) {
                        System.out.println("Invalid amount.");
                    }
                    break;
                case 3:
                    System.out.print("Amount to withdraw: ");
                    try {
                        double withdraw = Double.parseDouble(scanner.nextLine());
                        if (account.withdraw(withdraw)) {
                            System.out.println("Withdrew $" + withdraw + ". New balance: $" + account.getBalance());
                        } else {
                            System.out.println("Insufficient funds.");
                        }
                    } catch (IllegalArgumentException | NumberFormatException e) {
                        System.out.println("Invalid amount.");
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
    }

    // loadOrCreateConfig() is exactly as before (unchanged) – keep it.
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
            new File(CONFIG_DIR).mkdirs();
            String aesKey = Login.generateAesKey();
            String salt = Login.generateSalt();
            String hash = Login.hashPassword("admin123", salt);
            props.setProperty("encryption.key", aesKey);
            props.setProperty("user1.username", "admin");
            props.setProperty("user1.salt", salt);
            props.setProperty("user1.passwordHash", hash);
            props.setProperty("user1.accountNumber", "1001");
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