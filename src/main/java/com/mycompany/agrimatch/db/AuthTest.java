package com.mycompany.agrimatch.db;

public class AuthTest {
    public static void main(String[] args) throws Exception {
        String expected = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        System.out.println("hash matches database: " + AuthService.sha256("admin123").equals(expected));

        System.out.println("admin : " + AuthService.login("admin", "admin123"));
        System.out.println("farmer: " + AuthService.login("farmer1", "farmer123"));
        System.out.println("buyer : " + AuthService.login("buyer1", "buyer123"));

        try {
            AuthService.login("admin", "wrong");
        } catch (IllegalStateException e) {
            System.out.println("Rejected (expected): " + e.getMessage());
        }
        try {
            AuthService.login("", "x");
        } catch (IllegalStateException e) {
            System.out.println("Rejected (expected): " + e.getMessage());
        }
    }
}