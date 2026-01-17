/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package application;
import banking.*;
import auth.*;
import operations.*;
import db.FileDatabase;
import java.util.Scanner;
/**
 *
 * @author khedh
 */

/**
 * Console application (menu) for the Banking Management System.
 * Demonstrates backend functionality and respects milestones.
 */
public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        // SERVICES
        AuthService auth = new AuthService();
        Bank bank = new Bank(auth);

        // LOAD DATA
        bank.loadAccounts();      // Load accounts from file
        bank.loadUsers();         // Load users from file
        bank.loadOperations();    // Load operations from file

        // UPDATE next user ID based on loaded users
        bank.updateNextUserId(auth.getUsers());

        // DEFAULT ADMIN
        Admin admin = new Admin(1, "System Admin", "admin", "1234");
        auth.register(admin);

        // MAIN MENU
        while (true) {
            System.out.println("\n=== BANK SYSTEM ===");
            System.out.println("1. Login");
            System.out.println("2. Exit");
            System.out.print("Choose: ");

            int choice = sc.nextInt();
            sc.nextLine();

            if (choice == 1) {
                System.out.print("Username: ");
                String user = sc.nextLine();

                System.out.print("Password: ");
                String pass = sc.nextLine();

                Person p = auth.login(user, pass);

                if (p == null) {
                    System.out.println("Invalid login!");
                } else if (p instanceof Admin) {
                    adminMenu((Admin) p, bank, sc);
                } else if (p instanceof User) {
                    userMenu((User) p, sc);
                }
            } else {
                System.out.println("System closed.");
                break;
            }
        }
    }

    // ========================= ADMIN MENU ================================

    private static void adminMenu(Admin admin, Bank bank, Scanner sc) {
        while (true) {
            System.out.println("\n--- ADMIN MENU ---");
            System.out.println("1. Add Account + User");
            System.out.println("2. Add Operation (Deposit / Withdraw)");
            System.out.println("3. View Balance");
            System.out.println("4. Delete Account");
            System.out.println("5. Delete Operation");
            System.out.println("6. Logout");
            System.out.print("Choose: ");

            int c = sc.nextInt();
            sc.nextLine();

            switch (c) {
                case 1 -> addAccountWithUser(admin, bank, sc);
                case 2 -> addOperationMenu(bank, sc);
                case 3 -> adminViewBalance(bank, sc);
                case 4 -> adminDeleteAccount(bank, sc);
                case 5 -> adminDeleteOperation(bank, sc);
                case 6 -> { return; }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    // ========================= Add Account + User ================================

    private static void addAccountWithUser(Admin admin, Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int num = sc.nextInt();
        sc.nextLine();

        System.out.print("Initial balance: ");
        double bal = sc.nextDouble();
        sc.nextLine();

        System.out.print("Owner name: ");
        String owner = sc.nextLine();

        System.out.print("Username: ");
        String username = sc.nextLine();

        System.out.print("Password: ");
        String password = sc.nextLine();

        admin.addAccount(bank, num, bal, owner, username, password);
    }

    // ========================= Add Operation Menu ================================

    private static void addOperationMenu(Bank bank, Scanner sc) {

        System.out.println("\n--- ADD OPERATION ---");
        System.out.println("1. Deposit");
        System.out.println("2. Withdraw");
        System.out.print("Choose: ");

        int op = sc.nextInt();

        switch (op) {
            case 1 -> adminDeposit(bank, sc);
            case 2 -> adminWithdraw(bank, sc);
            default -> System.out.println("Invalid choice!");
        }
    }

    // ========================= Deposit ================================

    private static void adminDeposit(Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int accNum = sc.nextInt();
        sc.nextLine();

        Account acc = bank.getAccount(accNum);

        if (acc == null) {
            System.out.println("Account does not exist!");
            return;
        }

        System.out.print("Amount: ");
        double amount = sc.nextDouble();
        sc.nextLine();

        acc.deposit(amount);
        db.FileDatabase.rewriteAccounts(bank.getAccounts());
        System.out.println("Deposit successful!");

        Operation op = new Operation(
                acc.getOperations().size() + 1,
                "DEPOSIT",
                amount,
                java.time.LocalDateTime.now(),
                accNum
        );

        FileDatabase.saveOperation(op);
    }

    // ========================= Withdraw ================================

    private static void adminWithdraw(Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int accNum = sc.nextInt();
        sc.nextLine();

        Account acc = bank.getAccount(accNum);

        if (acc == null) {
            System.out.println("Account does not exist!");
            return;
        }

        System.out.print("Amount: ");
        double amount = sc.nextDouble();
        sc.nextLine();

        if (acc.withdraw(amount)) {
            System.out.println("Withdrawal successful!");

            Operation op = new Operation(
                    acc.getOperations().size() + 1,
                    "WITHDRAW",
                    amount,
                    java.time.LocalDateTime.now(),
                    accNum
            );

            FileDatabase.saveOperation(op);

        } else {
            System.out.println("Insufficient balance!");
        }
    }

    // ========================= View Balance ================================

    private static void adminViewBalance(Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int accNum = sc.nextInt();
        sc.nextLine();

        Account acc = bank.getAccount(accNum);

        if (acc == null) {
            System.out.println(" Account does not exist!");
            return;
        }

        System.out.println("Balance = " + acc.getBalance());
    }

    // ========================= Delete Account ================================

    private static void adminDeleteAccount(Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int accNum = sc.nextInt();
        sc.nextLine();

        bank.deleteAccount(accNum);  // Also rewrites file
    }

    // ========================= Delete Operation ================================

    private static void adminDeleteOperation(Bank bank, Scanner sc) {

        System.out.print("Account number: ");
        int accNum = sc.nextInt();
        sc.nextLine();

        Account acc = bank.getAccount(accNum);

        if (acc == null) {
            System.out.println(" Account does not exist!");
            return;
        }

        System.out.print("Operation ID: ");
        int opId = sc.nextInt();
        sc.nextLine();

        acc.deleteOperation(opId);
    }

    // ========================= USER MENU ================================

    private static void userMenu(User user, Scanner sc) {
        while (true) {
            System.out.println("1. View Balance");
            System.out.println("2. View Personal Info");
            System.out.println("3. List Operations");
            System.out.println("4. Modify personal information");
            System.out.println("5. Logout");


            int c = sc.nextInt();
            sc.nextLine();

            switch (c) {
                case 1 -> System.out.println("Balance: " + user.getAccount().getBalance());
                case 2 -> user.viewPersonalInfo();
                case 3 -> user.listOperations();
                case 4 -> user.modifyCredentials(sc);
                case 5 -> { return; }

                default -> System.out.println("Invalid option!");
            }
        }
    }
}
