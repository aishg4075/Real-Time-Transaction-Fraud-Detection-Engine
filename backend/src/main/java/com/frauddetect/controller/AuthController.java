package com.frauddetect.controller;

import com.frauddetect.dto.LoginRequest;
import com.frauddetect.dto.LoginResponse;
import com.frauddetect.model.UserAccount;
import com.frauddetect.security.UserPrincipal;
import com.frauddetect.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> register(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String email = request.get("email");
        String password = request.get("password");
        String displayName = request.get("displayName");
        String role = request.getOrDefault("role", "ANALYST");

        UserAccount account = authService.register(username, email, password, displayName, role);
        return ResponseEntity.ok(Map.of("id", account.id().toString(), "username", account.username()));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(Map.of(
            "id", principal.id().toString(),
            "username", principal.username(),
            "displayName", principal.displayName(),
            "role", principal.role()
        ));
    }
}
