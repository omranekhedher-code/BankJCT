package com.bankjct.config;

import auth.AuthService;
import banking.Admin;
import banking.Bank;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public AuthService authService() {
        AuthService authService = new AuthService();

        Admin admin = new Admin(1, "System Admin", "admin", "1234");
        authService.register(admin);

        return authService;
    }

    @Bean
    public Bank bank(AuthService authService) {
        Bank bank = new Bank(authService);

        bank.loadAccounts();
        bank.loadUsers();
        bank.loadOperations();

        bank.updateNextUserId(authService.getUsers());

        return bank;
    }

    
}
