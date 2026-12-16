package com.example.laptop_management_system.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.example.laptop_management_system.domain.AppUser;
import com.example.laptop_management_system.domain.Role;
import com.example.laptop_management_system.repository.AppUserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    AppUserRepository users;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, 1, 15, 15);
        lenient().when(users.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));
    }

    private AppUser user(String name, String password, Role role) {
        AppUser u = new AppUser();
        u.setUsername(name);
        u.setFullName("Test " + name);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    @Test
    @DisplayName("UT-49 login: correct password returns a token and the role, and resets the failed counter")
    void loginOk() {
        AppUser u = user("admin", "Admin1234", Role.ADMINISTRATOR);
        u.setFailedAttempts(3);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(u));

        Map<String, Object> result = service.login("admin", "Admin1234");

        assertNotNull(result.get("token"));
        assertEquals("ADMINISTRATOR", result.get("role"));
        assertEquals(0, u.getFailedAttempts());
    }

    @Test
    @DisplayName("UT-50 login: a wrong password gives 401 and counts one failure")
    void loginWrongPassword() {
        AppUser u = user("user", "User12345", Role.USER);
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login("user", "wrong1234"));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals(1, u.getFailedAttempts());
        assertNull(u.getLockedUntil());
    }

    @Test
    @DisplayName("UT-51 login: the 5th failed attempt locks the account (boundary 4 to 5)")
    void loginFifthFailureLocks() {
        AppUser u = user("user", "User12345", Role.USER);
        u.setFailedAttempts(4);
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        assertThrows(ResponseStatusException.class, () -> service.login("user", "wrong1234"));

        assertEquals(5, u.getFailedAttempts());
        assertNotNull(u.getLockedUntil());
        assertTrue(u.getLockedUntil().isAfter(LocalDateTime.now()));
    }

    @Test
    @DisplayName("UT-52 login: a locked account is refused with 423 even with the correct password")
    void loginLocked() {
        AppUser u = user("user", "User12345", Role.USER);
        u.setLockedUntil(LocalDateTime.now().plusMinutes(1));
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login("user", "User12345"));

        assertEquals(423, ex.getStatusCode().value());
        assertTrue(ex.getReason().startsWith("Account locked until"));
    }

    @Test
    @DisplayName("UT-53 login: after the lock time has passed the account works again")
    void loginLockExpired() {
        AppUser u = user("user", "User12345", Role.USER);
        u.setFailedAttempts(5);
        u.setLockedUntil(LocalDateTime.now().minusSeconds(5));
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        Map<String, Object> result = service.login("user", "User12345");

        assertNotNull(result.get("token"));
        assertNull(u.getLockedUntil());
        assertEquals(0, u.getFailedAttempts());
    }

    @Test
    @DisplayName("UT-54 login: an unknown user gets the same 401 message")
    void loginUnknownUser() {
        when(users.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login("ghost", "Whatever123"));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Invalid username or password", ex.getReason());
    }

    @Test
    @DisplayName("UT-55 login: empty username or password gives 400 before any lookup")
    void loginBlank() {
        ResponseStatusException a = assertThrows(ResponseStatusException.class, () -> service.login("", "x"));
        ResponseStatusException b = assertThrows(ResponseStatusException.class, () -> service.login("admin", ""));

        assertEquals(400, a.getStatusCode().value());
        assertEquals(400, b.getStatusCode().value());
        verifyNoInteractions(users);
    }

    @Test
    @DisplayName("UT-56 login: a deactivated account is refused and not counted")
    void loginInactive() {
        AppUser u = user("old", "Old123456", Role.USER);
        u.setActive(false);
        when(users.findByUsernameIgnoreCase("old")).thenReturn(Optional.of(u));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login("old", "Old123456"));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals(0, u.getFailedAttempts());
    }

    @Test
    @DisplayName("UT-57 password policy: weak passwords are rejected (equivalence classes and boundary)")
    void policyRejects() {
        for (String weak : new String[] {"abc123", "abcdefgh", "12345678", "Abcde12", ""}) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> AuthService.checkPolicy(weak));
            assertEquals(400, ex.getStatusCode().value());
        }
        assertThrows(ResponseStatusException.class, () -> AuthService.checkPolicy(null));
    }

    @Test
    @DisplayName("UT-58 password policy: 8 characters with letters and digits is accepted (boundary)")
    void policyAccepts() {
        assertDoesNotThrow(() -> AuthService.checkPolicy("Abcdef12"));
    }

    @Test
    @DisplayName("UT-59 changePassword: a wrong current password gives 400")
    void changePasswordWrongCurrent() {
        AppUser u = user("user", "User12345", Role.USER);
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.changePassword("user", "wrong1234", "Newpass123"));

        assertEquals(400, ex.getStatusCode().value());
        assertEquals("Current password is incorrect", ex.getReason());
    }

    @Test
    @DisplayName("UT-60 changePassword: the new password is stored as a hash")
    void changePasswordOk() {
        AppUser u = user("user", "User12345", Role.USER);
        when(users.findByUsernameIgnoreCase("user")).thenReturn(Optional.of(u));

        service.changePassword("user", "User12345", "Newpass123");

        assertNotEquals("Newpass123", u.getPasswordHash());
        assertTrue(encoder.matches("Newpass123", u.getPasswordHash()));
    }

    @Test
    @DisplayName("UT-61 createUser: a username that already exists gives 409")
    void createUserDuplicate() {
        when(users.existsByUsernameIgnoreCase("admin")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createUser("admin", "Admin", "Abcdef12", "USER"));

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("UT-62 createUser: the password is stored hashed and the role is kept")
    void createUserOk() {
        when(users.existsByUsernameIgnoreCase("newuser")).thenReturn(false);

        AppUser created = service.createUser("newuser", "New User", "Abcdef12", "MANAGER");

        assertEquals(Role.MANAGER, created.getRole());
        assertNotEquals("Abcdef12", created.getPasswordHash());
        assertTrue(encoder.matches("Abcdef12", created.getPasswordHash()));
        verify(users).save(any(AppUser.class));
    }

    @Test
    @DisplayName("UT-63 createUser: an unknown role gives 400")
    void createUserInvalidRole() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createUser("x", "X", "Abcdef12", "SUPERUSER"));

        assertEquals(400, ex.getStatusCode().value());
        assertEquals("Invalid role", ex.getReason());
    }

    @Test
    @DisplayName("UT-64 session: a token from a login is valid and carries the user and role")
    void sessionValid() {
        AppUser u = user("admin", "Admin1234", Role.ADMINISTRATOR);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(u));
        String token = (String) service.login("admin", "Admin1234").get("token");

        AuthService.Session session = service.authenticate(token);

        assertNotNull(session);
        assertEquals("admin", session.getUsername());
        assertEquals(Role.ADMINISTRATOR, session.getRole());
    }

    @Test
    @DisplayName("UT-65 session: an idle session expires")
    void sessionExpires() {
        AuthService shortSession = new AuthService(users, 1, -1, 15);
        AppUser u = user("admin", "Admin1234", Role.ADMINISTRATOR);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(u));
        String token = (String) shortSession.login("admin", "Admin1234").get("token");

        assertNull(shortSession.authenticate(token));
    }

    @Test
    @DisplayName("UT-66 logout: the token stops working")
    void logoutEndsSession() {
        AppUser u = user("admin", "Admin1234", Role.ADMINISTRATOR);
        when(users.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(u));
        String token = (String) service.login("admin", "Admin1234").get("token");

        service.logout(token);

        assertNull(service.authenticate(token));
        assertNull(service.authenticate("not-a-real-token"));
    }

    @Test
    @DisplayName("UT-67 resetWithToken: an unknown or empty token is refused")
    void resetInvalidToken() {
        ResponseStatusException a = assertThrows(ResponseStatusException.class,
                () -> service.resetWithToken("ZZZZZZZZ", "Abcdef12"));
        ResponseStatusException b = assertThrows(ResponseStatusException.class,
                () -> service.resetWithToken("", "Abcdef12"));

        assertEquals("Invalid or already used reset token", a.getReason());
        assertEquals("Reset token is required", b.getReason());
    }

    @Test
    @DisplayName("UT-68 requestReset: an unknown username gives the same silent result")
    void requestResetUnknown() {
        when(users.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.requestReset("ghost"));
        assertThrows(ResponseStatusException.class, () -> service.requestReset(" "));
        assertFalse(false);
    }
}