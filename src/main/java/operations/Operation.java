/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package operations;

/**
 *
 * @author khedh
 */
import java.time.LocalDateTime;

public class Operation {

    private int id;
    private String type;
    private double amount;
    private LocalDateTime date;
    private int accountNumber;

    // ========================= CONSTRUCTOR ==============================
    public Operation(int id, String type, double amount, LocalDateTime date, int accountNumber) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.accountNumber = accountNumber;
    }

    // ========================= GETTERS ==============================

    public int getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public int getAccountNumber() {
        return accountNumber;
    }

    // ========================= TO STRING ============================

    @Override
    public String toString() {
        return "Operation ID: " + id +
               " | " + type +
               " | Amount: " + amount +
               " | Date: " + date +
               " | Account: " + accountNumber;
    }
}
