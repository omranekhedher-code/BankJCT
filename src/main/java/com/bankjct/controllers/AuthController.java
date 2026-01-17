package com.bankjct.controllers;

import auth.AuthService;
import banking.Person;
import banking.User;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, Object> req) {

        String username = req.get("username") == null ? "" : String.valueOf(req.get("username")).trim();
        String password = req.get("password") == null ? "" : String.valueOf(req.get("password"));

        if (username.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username/password required"));
        }

        Person p = authService.login(username, password);
        if (p == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }

        String role = (p instanceof User) ? "USER" : "ADMIN";
        if ("admin".equals(username)) role = "ADMIN";

        String name = null;
        try { name = p.getName(); } catch (Exception ignored) {}

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "role", role,
                "name", (name != null && !name.isBlank()) ? name : username,
                "fullName", (name != null && !name.isBlank()) ? name : username
        ));
    }
}
