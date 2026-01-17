/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package banking;

/**
 *
 * @author khedh
 */
import db.FileDatabase;
import exceptions.*;
import operations.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.time.LocalDateTime;
import java.util.HashMap;

public class Account {

    private int accountNumber;
    private double balance;

    // Map des opérations en mémoire
    private HashMap<Integer, Operation> operations = new HashMap<>();
    private int nextOperationId = 1;

    public Account(int accountNumber, double balance) {
        this.accountNumber = accountNumber;
        this.balance = balance;
    }

    // =====================================================================
    // GETTERS
    // =====================================================================

    public int getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public HashMap<Integer, Operation> getOperations() {
        return operations;
    }

    // =====================================================================
    // ✅ NEW: deposit/withdraw with external opId (from FileDatabase)
    // (ما حذفنا شي، زدنا برك)
    // =====================================================================

    public void deposit(double amount, int opId) {
        if (amount <= 0) {
            System.out.println("Invalid amount");
            return;
        }

        balance += amount;

        // ✅ نفس opId اللي باش يتكتب في operations.txt
        addOperationWithId(opId, "DEPOSIT", amount, LocalDateTime.now());
    }

    public boolean withdraw(double amount, int opId) {
        if (amount <= 0) {
            System.out.println("Invalid amount");
            return false;
        }

        if (amount > balance) {
            System.out.println("Insufficient balance");
            return false;
        }

        balance -= amount;

        // ✅ نفس opId اللي باش يتكتب في operations.txt
        addOperationWithId(opId, "WITHDRAW", amount, LocalDateTime.now());
        return true;
    }

    // ✅ NEW helper: يضيف العملية بالـ ID اللي نحدّدوه (global)
    private void addOperationWithId(int opId, String type, double amount, LocalDateTime ts) {
        Operation op = new Operation(
                opId,
                type,
                amount,
                ts,
                accountNumber
        );

        operations.put(opId, op);

        // نخلي nextOperationId ديما أكبر من آخر ID باش ما يصيرش تعارض
        nextOperationId = Math.max(nextOperationId, opId + 1);
    }

    // =====================================================================
    // DEPOSIT
    // =====================================================================

    public void deposit(double amount) {
        if (amount <= 0) {
            System.out.println("Invalid amount");
            return;
        }

        balance += amount;

        addOperation("DEPOSIT", amount);
    }

    // =====================================================================
    // WITHDRAW
    // =====================================================================

    public boolean withdraw(double amount) {
        if (amount <= 0) {
            System.out.println("Invalid amount");
            return false;
        }

        if (amount > balance) {
            System.out.println("Insufficient balance");
            return false;
        }

        balance -= amount;

        addOperation("WITHDRAW", amount);
        return true;
    }

    // =====================================================================
    // ADD OPERATION (also saved in file via FileDatabase in Bank)
    // =====================================================================

    private void addOperation(String type, double amount) {

        Operation op = new Operation(
                nextOperationId,
                type,
                amount,
                LocalDateTime.now(),
                accountNumber
        );

        operations.put(nextOperationId, op);

        // La sauvegarde fichier sera faite par Bank via FileDatabase
        // pour rester cohérent avec ton architecture

        nextOperationId++;
    }

    // =====================================================================
    // DELETE OPERATION
    // =====================================================================

    public void deleteOperation(int id) {
        if (operations.containsKey(id)) {
            operations.remove(id);
            System.out.println("Operation removed.");
        } else {
            System.out.println("Operation ID not found.");
        }
    }

    // =====================================================================
    // LOAD OPERATION FROM FILE
    // =====================================================================

    public void loadOperationFromFile(int id, String type, double amount, String dateString) {
        Operation op = new Operation(
                id,
                type,
                amount,
                LocalDateTime.parse(dateString),
                accountNumber
        );

        operations.put(id, op);
        nextOperationId = Math.max(nextOperationId, id + 1); // pour éviter conflits d'ID
    }
}
