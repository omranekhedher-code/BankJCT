/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package auth;

/**
 *
 * @author khedh
 */
import banking.*;
import db.FileDatabase;
import java.util.ArrayList;
import java.util.List;
public class AuthService {

    private List<Person> users = new ArrayList<>();

    // =====================================================================
    // REGISTER USER IN MEMORY
    // =====================================================================
    public void register(Person p) {
        users.add(p);
    }

    public List<Person> getUsers() {
        return users;
    }

    // =====================================================================
    // LOAD USERS FROM FILE
    // =====================================================================
    public void loadUsers(Bank bank) {
        FileDatabase.loadUsers(users, bank.getAccounts());
        System.out.println("Users loaded from file.");
    }
    public void removeUserByAccount(int accountNumber) {
    users.removeIf(p -> p instanceof User u && u.getAccount() != null 
                        && u.getAccount().getAccountNumber() == accountNumber);
}
    // =====================================================================
    // LOGIN WITH ACCOUNT DELETION CHECK
    // =====================================================================
    public Person login(String username, String password) {

        for (Person p : users) {

            if (p.authenticate(username, password)) {

                // Si c'est un User (pas un Admin)
                if (p instanceof User u) {

                    // Compte supprimé → acc = null
                    if (u.getAccount() == null) {
                        System.out.println("Votre compte a été supprimé. Veuillez contacter l'administration de la banque.");
                        return null;
                    }
                }

                return p; // Login normal (User avec compte actif ou Admin)
            }
        }

        return null; // username ou password incorrect
    }
}
