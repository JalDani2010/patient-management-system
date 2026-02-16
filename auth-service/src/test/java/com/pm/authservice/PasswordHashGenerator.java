package com.pm.authservice;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        
        // Generate hash for "password123"
        String password123Hash = encoder.encode("password123");
        System.out.println("Hash for 'password123': " + password123Hash);
        
        // Verify it matches
        boolean matches = encoder.matches("password123", password123Hash);
        System.out.println("Verification: " + matches);
        
        // Also generate hash for "password" for reference
        String passwordHash = encoder.encode("password");
        System.out.println("\nHash for 'password': " + passwordHash);
    }
}

