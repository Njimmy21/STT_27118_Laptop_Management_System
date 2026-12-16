package com.example.laptop_management_system.config;

import com.example.laptop_management_system.repository.AppUserRepository;
import com.example.laptop_management_system.service.AuthService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final AppUserRepository repository;
    private final AuthService authService;

    public DataSeeder(AppUserRepository repository, AuthService authService) {
        this.repository = repository;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        authService.createUser("admin", "System Administrator", "Admin1234", "ADMINISTRATOR");
        authService.createUser("itstaff", "IT Staff Member", "Staff1234", "IT_STAFF");
        authService.createUser("manager", "Department Manager", "Manager1234", "MANAGER");
        authService.createUser("user", "Regular User", "User12345", "USER");
    }
}