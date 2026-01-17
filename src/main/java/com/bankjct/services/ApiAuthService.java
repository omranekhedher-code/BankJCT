package com.bankjct.services;

import org.springframework.stereotype.Service;

/**
 * DEMO MODE:
 * Token / Authorization disabled.
 * This service is kept فقط باش المشروع يcompile،
 * لكن ما عادش يستعمل token ولا يقوم بأي تحقق.
 */
@Service
public class ApiAuthService {

    // ✅ no dependencies, no constructor issues

    public ApiAuthService() {}

    /**
     * In demo mode: always "valid" (or return null if you prefer).
     */
    public boolean isTokenValid(String token) {
        return true;
    }

    /**
     * In demo mode: no user resolved from token.
     * (We identify user by X-Username in UserController)
     */
    public Object getUserFromToken(String token) {
        return null;
    }
}
