package com.example.laptop_management_system.service;

import com.example.laptop_management_system.domain.AppUser;
import com.example.laptop_management_system.domain.Role;
import com.example.laptop_management_system.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String TOKEN_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public static class Session {
        private final String username;
        private final Role role;
        private volatile LocalDateTime lastActive;

        Session(String username, Role role) {
            this.username = username;
            this.role = role;
            this.lastActive = LocalDateTime.now();
        }

        public String getUsername() { return username; }
        public Role getRole() { return role; }
    }

    private static class ResetEntry {
        private final String username;
        private final LocalDateTime expires;

        ResetEntry(String username, LocalDateTime expires) {
            this.username = username;
            this.expires = expires;
        }
    }

    private final AppUserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, ResetEntry> resetTokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final long lockMinutes;
    private final long sessionMinutes;
    private final long resetMinutes;

    public AuthService(AppUserRepository users,
                       @Value("${app.security.lock-minutes:15}") long lockMinutes,
                       @Value("${app.security.session-minutes:15}") long sessionMinutes,
                       @Value("${app.security.reset-minutes:15}") long resetMinutes) {
        this.users = users;
        this.lockMinutes = lockMinutes;
        this.sessionMinutes = sessionMinutes;
        this.resetMinutes = resetMinutes;
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username and password are required");
        }
        AppUser user = users.findByUsernameIgnoreCase(username.trim()).orElseThrow(this::invalid);
        LocalDateTime now = LocalDateTime.now();

        if (user.getLockedUntil() != null) {
            if (now.isBefore(user.getLockedUntil())) {
                throw new ResponseStatusException(HttpStatus.LOCKED,
                        "Account locked until " + user.getLockedUntil().format(TIME));
            }
            user.setLockedUntil(null);
            user.setFailedAttempts(0);
        }

        if (!user.isActive() || !encoder.matches(password, user.getPasswordHash())) {
            if (user.isActive()) {
                user.setFailedAttempts(user.getFailedAttempts() + 1);
                if (user.getFailedAttempts() >= MAX_ATTEMPTS) {
                    user.setLockedUntil(now.plusMinutes(lockMinutes));
                }
            }
            users.save(user);
            throw invalid();
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(user.getUsername(), user.getRole()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("username", user.getUsername());
        result.put("fullName", user.getFullName());
        result.put("role", user.getRole().name());
        return result;
    }

    public Session authenticate(String token) {
        Session session = sessions.get(token);
        if (session == null) {
            return null;
        }
        if (session.lastActive.plusMinutes(sessionMinutes).isBefore(LocalDateTime.now())) {
            sessions.remove(token);
            return null;
        }
        session.lastActive = LocalDateTime.now();
        return session;
    }

    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    public static void checkPolicy(String password) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must have at least 8 characters, with letters and digits");
        }
    }

    public void changePassword(String username, String current, String next) {
        AppUser user = users.findByUsernameIgnoreCase(username).orElseThrow(this::invalid);
        if (current == null || !encoder.matches(current, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        checkPolicy(next);
        user.setPasswordHash(encoder.encode(next));
        users.save(user);
    }

    
    public void requestReset(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is required");
        }
        users.findByUsernameIgnoreCase(username.trim()).filter(AppUser::isActive).ifPresent(user -> {
            resetTokens.values().removeIf(e -> e.username.equalsIgnoreCase(user.getUsername()));
            StringBuilder token = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                token.append(TOKEN_CHARS.charAt(random.nextInt(TOKEN_CHARS.length())));
            }
            resetTokens.put(token.toString(),
                    new ResetEntry(user.getUsername(), LocalDateTime.now().plusMinutes(resetMinutes)));
            log.warn("PASSWORD RESET TOKEN for user '{}': {} (valid for {} minutes, single use)",
                    user.getUsername(), token, resetMinutes);
        });
    }

    public void resetWithToken(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset token is required");
        }
        String key = token.trim().toUpperCase();
        ResetEntry entry = resetTokens.get(key);
        if (entry == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or already used reset token");
        }
        if (entry.expires.isBefore(LocalDateTime.now())) {
            resetTokens.remove(key);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reset token has expired");
        }
        checkPolicy(newPassword);
        AppUser user = users.findByUsernameIgnoreCase(entry.username).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or already used reset token"));
        user.setPasswordHash(encoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        resetTokens.remove(key);
    }

    public List<AppUser> findAll() {
        return users.findAll();
    }

    public AppUser createUser(String username, String fullName, String password, String roleName) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is required");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Full name is required");
        }
        Role role;
        try {
            role = Role.valueOf(roleName);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }
        checkPolicy(password);
        if (users.existsByUsernameIgnoreCase(username.trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username already exists");
        }
        AppUser user = new AppUser();
        user.setUsername(username.trim());
        user.setFullName(fullName.trim());
        user.setRole(role);
        user.setPasswordHash(encoder.encode(password));
        return users.save(user);
    }

    public void resetPassword(UUID id, String newPassword) {
        AppUser user = users.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "The user with that id does not exist"));
        checkPolicy(newPassword);
        user.setPasswordHash(encoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
    }

    public AppUser setActive(UUID id, boolean active) {
        AppUser user = users.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "The user with that id does not exist"));
        user.setActive(active);
        if (!active) {
            sessions.values().removeIf(s -> s.getUsername().equalsIgnoreCase(user.getUsername()));
        }
        return users.save(user);
    }
}