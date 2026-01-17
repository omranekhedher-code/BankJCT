/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package banking;
import auth.AuthService;
import db.FileDatabase;
import java.util.HashMap;
import java.util.List;
/**
 *
 * @author khedh
 */


public class Bank {

    private HashMap<Integer, Account> accounts = new HashMap<>();
    private AuthService authService;
    private int nextUserId = 1;

    public Bank(AuthService authService) {
        this.authService = authService;
    }

    public AuthService getAuthService() {
        return authService;
    }

    // =====================================================================
    // ADD ACCOUNT (saved to file)
    // =====================================================================
    public void addAccount(Account acc) {
        accounts.put(acc.getAccountNumber(), acc);
        FileDatabase.saveAccount(acc);
        System.out.println("Account saved to file successfully!");
    }

    // =====================================================================
    // GET ACCOUNT
    // =====================================================================
    public Account getAccount(int number) {
        return accounts.get(number);
    }

    // =====================================================================
    // DELETE ACCOUNT
    // =====================================================================
    public void deleteAccount(int number) {
        if (!accounts.containsKey(number)) {
            System.out.println("Account does not exist!");
            return;
        }

        accounts.remove(number);
        FileDatabase.rewriteAccounts(accounts);
        // ==== REMOVE USER ASSOCIATED WITH THIS ACCOUNT ====
        authService.removeUserByAccount(number);
        FileDatabase.rewriteUsers(authService.getUsers());
        System.out.println("Account deleted successfully!");
    }

    // =====================================================================
    // LOAD ACCOUNTS (from file)
    // =====================================================================
    public void loadAccounts() {
        FileDatabase.loadAccounts(accounts);
        System.out.println("Accounts loaded from file.");
    }

    // =====================================================================
    // LOAD USERS (from file)
    // =====================================================================
    public void loadUsers() {
        FileDatabase.loadUsers(authService.getUsers(), accounts);
        System.out.println("Users loaded from file.");
    }

    // =====================================================================
    // LOAD OPERATIONS (from file)
    // =====================================================================
    public void loadOperations() {
        FileDatabase.loadOperations(accounts);
        System.out.println("Operations loaded from file.");
    }

    // =====================================================================
    // Generate unique user ID
    // =====================================================================
    public int generateUserID() {
        return nextUserId++;
    }

    public HashMap<Integer, Account> getAccounts() {
        return accounts;
    }
    
    public void updateNextUserId(List<Person> users) {
    int maxId = 0;
    for (Person p : users) {
        if (p.getId() > maxId) {
            maxId = p.getId();
        }
    }
    this.nextUserId = maxId + 1;
}

}


