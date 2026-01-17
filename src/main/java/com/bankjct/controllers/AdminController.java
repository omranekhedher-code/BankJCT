package com.bankjct.controllers;

import banking.Bank;
import banking.Account;
import operations.Operation;

import com.bankjct.dto.AmountRequest;
import com.bankjct.dto.AddAccountUserRequest;
import db.FileDatabase;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final Bank bank;

    public AdminController(Bank bank) {
        this.bank = bank;
    }

    private boolean isAdmin(HttpServletRequest request) {
        return true; // DEMO MODE
    }

    // ==========================
    // ✅ CREATE ACCOUNT + USER
    // ==========================
    @PostMapping("/accounts")
    public ResponseEntity<?> createAccountAndUser(
            HttpServletRequest request,
            @RequestBody AddAccountUserRequest req
    ) {
        if (!isAdmin(request)) {
            return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));
        }

        if (req == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Missing request body"));
        }

        if (req.getId() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid id"));
        }

        String name = req.getName() == null ? "" : req.getName().trim();
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        String password = req.getPassword() == null ? "" : req.getPassword();
        int accountNumber = req.getAccountNumber();
        double balance = req.getBalance();

        if (name.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "Name is required"));
        if (username.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "Username is required"));
        if (password.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "Password is required"));
        if (accountNumber <= 0) return ResponseEntity.badRequest().body(Map.of("error", "Invalid accountNumber"));
        if (Double.isNaN(balance) || Double.isInfinite(balance)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid balance"));
        }

        // ---- Duplicate checks (in-memory) ----
        if (bank.getAccount(accountNumber) != null) {
            return ResponseEntity.status(409).body(Map.of("error", "Account already exists"));
        }

        boolean usernameExists = bank.getAuthService().getUsers().stream()
                .anyMatch(p -> p.getUsername().equals(username));
        if (usernameExists) {
            return ResponseEntity.status(409).body(Map.of("error", "Username already exists"));
        }

        // ---- Duplicate checks (files) ----
        if (FileDatabase.usernameExists(username)) {
            return ResponseEntity.status(409).body(Map.of("error", "Username already exists (file)"));
        }
        if (FileDatabase.accountExists(accountNumber)) {
            return ResponseEntity.status(409).body(Map.of("error", "Account already exists (file)"));
        }

        // ---- Create in memory ----
        Account acc = new Account(accountNumber, balance);
        bank.addAccount(acc);

        banking.User user = new banking.User(req.getId(), name, username, password, acc);

        // ---- Persist to files ----
        FileDatabase.saveUser(user);
        FileDatabase.rewriteAccounts(bank.getAccounts());

        // ---- Register for login in memory ----
        bank.getAuthService().register(user);

        return ResponseEntity.status(201).body(Map.of(
                "message", "Account and user created",
                "accountNumber", acc.getAccountNumber(),
                "balance", acc.getBalance(),
                "userId", user.getId(),
                "username", user.getUsername()
        ));
    }

    // ==========================
    // ✅ BALANCE
    // ==========================
    @GetMapping("/accounts/{accountNumber}/balance")
    public ResponseEntity<?> getBalance(HttpServletRequest request, @PathVariable int accountNumber) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        Account acc = bank.getAccount(accountNumber);
        if (acc == null) return ResponseEntity.status(404).body(Map.of("error", "Account not found"));

        return ResponseEntity.ok(Map.of("balance", acc.getBalance()));
    }

    // ==========================
    // ✅ DEPOSIT (logs -> operations.txt)
    // ==========================
    @PostMapping("/accounts/{accountNumber}/deposit")
    public ResponseEntity<?> deposit(HttpServletRequest request,
                                     @PathVariable int accountNumber,
                                     @RequestBody AmountRequest req) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        Account acc = bank.getAccount(accountNumber);
        if (acc == null) return ResponseEntity.status(404).body(Map.of("error", "Account not found"));

        if (req == null || req.getAmount() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid amount"));
        }

        double amount = req.getAmount();

        int opId = FileDatabase.nextOperationId();

        acc.deposit(amount, opId); // ✅ نفس ID في memory
        FileDatabase.rewriteAccounts(bank.getAccounts());
        FileDatabase.appendOperation(opId, "DEPOSIT", amount, LocalDateTime.now(), accountNumber);


        return ResponseEntity.ok(Map.of(
                "message", "Deposit successful",
                "operationId", opId,
                "balance", acc.getBalance()
        ));
    }

    // ==========================
    // ✅ WITHDRAW (logs -> operations.txt)
    // ==========================
    @PostMapping("/accounts/{accountNumber}/withdraw")
    public ResponseEntity<?> withdraw(HttpServletRequest request,
                                      @PathVariable int accountNumber,
                                      @RequestBody AmountRequest req) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        Account acc = bank.getAccount(accountNumber);
        if (acc == null) return ResponseEntity.status(404).body(Map.of("error", "Account not found"));

        if (req == null || req.getAmount() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid amount"));
        }

        double amount = req.getAmount();

        int opId = FileDatabase.nextOperationId();   // 1️⃣ نجيب الـ ID الأول

        boolean ok = acc.withdraw(amount, opId);    // 2️⃣ نستعمل نفس الـ ID في memory
        if (!ok) {
            return ResponseEntity.badRequest().body(Map.of("error", "Insufficient balance"));
        }

        FileDatabase.rewriteAccounts(bank.getAccounts());   // 3️⃣ نحفظ الحسابات

        FileDatabase.appendOperation(opId, "WITHDRAW", amount, LocalDateTime.now(), accountNumber); // 4️⃣ نحفظ العملية في الملف

        return ResponseEntity.ok(Map.of(
                "message", "Withdraw successful",
                "operationId", opId,
                "balance", acc.getBalance()
        ));
    }

    // ==========================
    // ✅ OPERATIONS (memory)
    // ==========================
    @GetMapping("/accounts/{accountNumber}/operations")
    public ResponseEntity<?> getOperations(HttpServletRequest request, @PathVariable int accountNumber) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        Account acc = bank.getAccount(accountNumber);
        if (acc == null) return ResponseEntity.status(404).body(Map.of("error", "Account not found"));

        Collection<Operation> ops = acc.getOperations().values();
        return ResponseEntity.ok(ops);
    }

    @DeleteMapping("/accounts/{accountNumber}/operations/{opId}")
    public ResponseEntity<?> deleteOperation(HttpServletRequest request, @PathVariable int accountNumber, @PathVariable int opId) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        Account acc = bank.getAccount(accountNumber);
        if (acc == null) return ResponseEntity.status(404).body(Map.of("error", "Account not found"));

        acc.deleteOperation(opId);
        return ResponseEntity.ok(Map.of("message", "Operation deleted"));
    }

    // ==========================
    // ✅ DELETE ACCOUNT (files: accounts.txt + operations.txt + users.txt)
    // ==========================
    @DeleteMapping("/accounts/{accountNumber}")
    public ResponseEntity<?> deleteAccount(HttpServletRequest request, @PathVariable int accountNumber) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        if (accountNumber <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid accountNumber"));
        }

        // 1) delete from files
        boolean accDeleted = FileDatabase.deleteAccountByNumber(accountNumber);
        int opsDeleted = FileDatabase.deleteOperationsByAccountNumber(accountNumber);
        boolean userDeleted = FileDatabase.deleteUserByAccountNumber(accountNumber);

        if (!accDeleted) {
            return ResponseEntity.status(404).body(Map.of(
                    "error", "Account not found",
                    "operationsDeleted", opsDeleted,
                    "userDeleted", userDeleted
            ));
        }

        // 2) delete from memory
        try {
            bank.getAccounts().remove(accountNumber);
        } catch (Exception ignored) {}

        return ResponseEntity.ok(Map.of(
                "message", "Account deleted",
                "accountNumber", accountNumber,
                "operationsDeleted", opsDeleted,
                "userDeleted", userDeleted
        ));
    }

    // ==========================
    // ✅ DELETE OPERATION (files: operations.txt) + remove from memory
    // ==========================
    @DeleteMapping("/operations/{opId}")
    public ResponseEntity<?> deleteOperationById(HttpServletRequest request, @PathVariable int opId) {
        if (!isAdmin(request)) return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));

        if (opId <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid operation id"));
        }

        // 1) remove from memory (search in all accounts)
        try {
            for (Account a : bank.getAccounts().values()) {
                try { a.deleteOperation(opId); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}

        // 2) remove from file
        boolean removed = FileDatabase.deleteOperationById(opId);
        if (!removed) {
            return ResponseEntity.status(404).body(Map.of("error", "Operation not found"));
        }

        return ResponseEntity.ok(Map.of("message", "Operation deleted", "operationId", opId));
    }
}
