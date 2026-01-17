/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package banking;

import db.FileDatabase;
import java.util.Scanner;

/**
 *
 * @author khedh
 */
public class User extends Person {

    private Account account;

    public User(int id, String name, String username, String password, Account account) {
        super(id, name, username, password);
        this.account = account;
    }

    public Account getAccount() {
        return account;
    }

    public void updatePersonalInfo(String name, String password) {
        this.name = name;
        this.password = password;
    }

    public void listOperations() {
        account.getOperations().values().forEach(System.out::println);
    }
   public void viewPersonalInfo() {
    System.out.println("=== USER INFORMATION ===");
    System.out.println("Name          : " + this.name);
    System.out.println("Username      : " + this.username);
    System.out.println("Password      : " + this.password);
    System.out.println("Account Number: " + this.account.getAccountNumber());
}
public void setName(String name) { this.name = name; }
public void setUsername(String username) { this.username = username; }
public void setPassword(String password) { this.password = password; }


   public void modifyCredentials(Scanner sc) {

    System.out.println("\n--- MODIFY LOGIN INFORMATION ---");

    System.out.print("New username: ");
    this.username = sc.nextLine();

    System.out.print("New password: ");
    this.password = sc.nextLine();

    // Save new credentials to file
    FileDatabase.updateUserCredentials(this);

    System.out.println("Username and password updated successfully!");
}



}
