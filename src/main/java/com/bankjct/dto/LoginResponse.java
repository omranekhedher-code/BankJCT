package com.bankjct.dto;

public class LoginResponse {
    public String token;
    public String role;
    public String fullName;

    public LoginResponse(String token, String role, String fullName) {
        this.token = token;
        this.role = role;
        this.fullName = fullName;
    }
}
