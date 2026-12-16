package com.example.laptop_management_system.controller;

import com.example.laptop_management_system.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        return authService.login(body.get("username"), body.get("password"));
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@RequestBody Map<String, String> body) {
        authService.requestReset(body.get("username"));
        return Map.of("message",
                "If the account exists, a reset token has been generated. "
                        + "In this project it is shown in the server console (no e-mail is sent).");
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@RequestBody Map<String, String> body) {
        authService.resetWithToken(body.get("token"), body.get("newPassword"));
        return Map.of("message", "Password reset successfully, you can now sign in");
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7));
        }
        return Map.of("message", "Logged out");
    }

    @GetMapping("/me")
    public Map<String, Object> me(HttpServletRequest request) {
        AuthService.Session session = (AuthService.Session) request.getAttribute("authSession");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", session.getUsername());
        result.put("role", session.getRole().name());
        return result;
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(HttpServletRequest request,
                                              @RequestBody Map<String, String> body) {
        AuthService.Session session = (AuthService.Session) request.getAttribute("authSession");
        authService.changePassword(session.getUsername(), body.get("currentPassword"), body.get("newPassword"));
        return Map.of("message", "Password changed successfully");
    }
}