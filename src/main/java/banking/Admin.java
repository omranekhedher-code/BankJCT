/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package banking;
import db.FileDatabase;
/**
 *
 * @author khedh
 */


public class Admin extends Person {

    public Admin(int id, String name, String username, String password) {
        super(id, name, username, password);
    }

    public User addAccount(
            Bank bank,
            int accountNumber,
            double initialBalance,
            String ownerName,
            String username,
            String password
    ) {

        // 1. Créer le compte
        Account acc = new Account(accountNumber, initialBalance);
        bank.addAccount(acc); // Ajout en mémoire + sauvegarde dans fichier

        // 2. ID User auto-généré
        int newUserId = bank.generateUserID();

        // 3. Créer l’utilisateur relié au compte
        User user = new User(newUserId, ownerName, username, password, acc);

        // 4. Sauvegarder dans les fichiers
        FileDatabase.saveUser(user);

        // 5. Enregistrer sur AuthService pour login
        bank.getAuthService().register(user);

        System.out.println("Account + User created and saved to file successfully!");
        return user;
    }
}
