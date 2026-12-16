package com.example.laptop_management_system.controller;

import com.example.laptop_management_system.domain.AppUser;
import com.example.laptop_management_system.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/all")
    public List<AppUser> findAll() {
        return authService.findAll();
    }

    @PostMapping("/save")
    public ResponseEntity<AppUser> save(@RequestBody Map<String, String> body) {
        AppUser created = authService.createUser(body.get("username"), body.get("fullName"),
                body.get("password"), body.get("role"));
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PostMapping("/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        authService.resetPassword(id, body.get("newPassword"));
        return Map.of("message", "Password reset successfully");
    }

    @PatchMapping("/{id}/active")
    public AppUser setActive(@PathVariable UUID id, @RequestParam boolean value) {
        return authService.setActive(id, value);
    }
}