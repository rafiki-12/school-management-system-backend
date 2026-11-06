package com.auca.school_management_system.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.auca.school_management_system.dto.BootstrapAdminRequest;
import com.auca.school_management_system.dto.LoginRequest;
import com.auca.school_management_system.dto.LoginResponse;
import com.auca.school_management_system.dto.UserView;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.repository.UserAccountRepository;
import com.auca.school_management_system.security.SessionTokenService;
import com.auca.school_management_system.security.UserPrincipal;
import com.auca.school_management_system.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final UserAccountRepository users;
    private final SessionTokenService tokens;
    private final com.auca.school_management_system.repository.AuthSessionRepository sessions;

    public AuthController(AuthService authService, UserAccountRepository users,
            SessionTokenService tokens,
            com.auca.school_management_system.repository.AuthSessionRepository sessions) {
        this.authService = authService;
        this.users = users;
        this.tokens = tokens;
        this.sessions = sessions;
    }

    @PostMapping("/bootstrap-admin")
    public LoginResponse bootstrapAdmin(@Valid @RequestBody BootstrapAdminRequest request) {
        return authService.bootstrapAdmin(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal UserPrincipal principal) {
        UserAccount account = users.findDetailedById(principal.id()).orElseThrow();
        return UserView.from(account);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        String token = authorization.substring("Bearer ".length()).trim();
        sessions.deleteByTokenHash(tokens.hash(token));
        return ResponseEntity.noContent().build();
    }
}
