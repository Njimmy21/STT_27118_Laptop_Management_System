package com.example.laptop_management_system.config;

import com.example.laptop_management_system.domain.Role;
import com.example.laptop_management_system.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Instant;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7) : null;
        AuthService.Session session = token == null ? null : authService.authenticate(token);
        if (session == null) {
            return deny(response, 401, "Unauthorized", "Authentication required or session expired");
        }
        if (!allowed(session.getRole(), request.getMethod(), request.getRequestURI())) {
            return deny(response, 403, "Forbidden", "You do not have permission for this action");
        }
        request.setAttribute("authSession", session);
        return true;
    }

    private boolean allowed(Role role, String method, String path) {
        if (path.startsWith("/api/auth/")) {
            return true;
        }
        if (path.startsWith("/api/users")) {
            return role == Role.ADMINISTRATOR;
        }
        return switch (role) {
            case ADMINISTRATOR, IT_STAFF -> true;
            case MANAGER -> method.equals("GET")
                    || (method.equals("PATCH") && path.matches("/api/loans/[^/]+/status"));
            case USER -> (method.equals("GET")
                    && (path.startsWith("/api/laptops") || path.startsWith("/api/loans")
                        || path.startsWith("/api/dashboard") || path.startsWith("/api/students")
                        || path.startsWith("/api/custodians")))
                    || (method.equals("POST") && path.equals("/api/loans/save"));
        };
    }

    private boolean deny(HttpServletResponse response, int status, String error, String message)
            throws Exception {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status
                + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
        return false;
    }
}