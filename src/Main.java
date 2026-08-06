public class Main {

    public static void main(String[] args) {

        // Create account object
        Account account = new Account(
                "1001",
                "Sowmya",
                5000
        );

        // Display account details
        account.displayAccountDetails();

        System.out.println();

        // Deposit money
        account.deposit(2000);

        // Withdraw money
        account.withdraw(1000);

        System.out.println();

        // Display updated details
        account.displayAccountDetails();
    }
}