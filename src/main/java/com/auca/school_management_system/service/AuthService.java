package com.auca.school_management_system.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auca.school_management_system.dto.BootstrapAdminRequest;
import com.auca.school_management_system.dto.LoginRequest;
import com.auca.school_management_system.dto.LoginResponse;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AuthSessionRepository;
import com.auca.school_management_system.repository.UserAccountRepository;
import com.auca.school_management_system.security.SessionTokenService;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final SessionTokenService tokens;

    public AuthService(UserAccountRepository users, AuthSessionRepository sessions,
            PasswordEncoder passwordEncoder, SessionTokenService tokens) {
        this.users = users;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Transactional
    public LoginResponse bootstrapAdmin(BootstrapAdminRequest request) {
        if (users.count() != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An administrator has already been initialized");
        }
        UserAccount admin = new UserAccount();
        admin.setUsername(request.username().trim());
        admin.setPasswordHash(passwordEncoder.encode(request.password()));
        admin.setRole(UserRole.ADMIN);
        users.save(admin);
        return tokens.issue(admin);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserAccount user = users.findByUsernameIgnoreCase(request.username().trim())
                .filter(UserAccount::isEnabled)
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Username or password is incorrect"));
        return tokens.issue(user);
    }

    /**
     * Revokes the current bearer session token within a transaction.
     */
    @Transactional
    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token is required");
        }
        String token = authorization.substring("Bearer ".length()).trim();
        if (!token.isEmpty()) {
            sessions.deleteByTokenHash(tokens.hash(token));
        }
    }
}
