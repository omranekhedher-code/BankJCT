package com.bankjct.controllers;

import auth.AuthService;
import banking.Account;
import banking.User;
import com.bankjct.dto.ProfileUpdateRequest;
import db.FileDatabase;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    private User getUserFromHeader(HttpServletRequest request) {
        String username = request.getHeader("X-Username");
        if (username == null) return null;

        username = username.trim();
        if (username.isEmpty()) return null;

        for (var p : authService.getUsers()) {
            if (p instanceof User u) {
                if (username.equals(u.getUsername())) {
                    return u;
                }
            }
        }
        return null;
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            HttpServletRequest request,
            @RequestBody ProfileUpdateRequest req
    ) {
        User user = getUserFromHeader(request);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        user.setName(req.getName());
        user.setUsername(req.getUsername());
        user.setPassword(req.getPassword());

        FileDatabase.updateUserCredentials(user);

        return ResponseEntity.ok(Map.of("message", "Profile updated"));
    }

    @GetMapping("/balance")
    public ResponseEntity<?> getBalance(HttpServletRequest request) {
        User user = getUserFromHeader(request);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        Account acc = user.getAccount();
        if (acc == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Account not found"));
        }

        String clientId = String.valueOf(acc.getAccountNumber());

        try {
            FileDatabase.ClientBalanceResult result = FileDatabase.getClientBalance(clientId);

            return ResponseEntity.ok(Map.of(
                    "clientId", result.getClientId(),
                    "balance", result.getNumericValue(),
                    "formatted", result.getFormatted(),
                    "currency", "TND"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Server error"));
        }
    }

    // ===================== OPERATIONS (User Dashboard) =====================
    // ✅ DEMO: identify user with X-Username (NO TOKEN)
    @GetMapping("/operations")
    public ResponseEntity<?> getOperations(HttpServletRequest request) {
        User user = getUserFromHeader(request);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        Account acc = user.getAccount();
        if (acc == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Account not found"));
        }

        int accountNumber = acc.getAccountNumber();

        try {
            var ops = FileDatabase.loadOperationsForAccount(accountNumber);
            return ResponseEntity.ok(Map.of("operations", ops));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Server error"));
        }
    }
}
