package com.auca.school_management_system.security;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.auca.school_management_system.dto.LoginResponse;
import com.auca.school_management_system.dto.UserView;
import com.auca.school_management_system.entity.AuthSession;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.repository.AuthSessionRepository;

@Service
public class SessionTokenService {
    private final AuthSessionRepository sessions;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long sessionHours;

    public SessionTokenService(AuthSessionRepository sessions,
            @Value("${app.auth.session-hours:12}") long sessionHours) {
        this.sessions = sessions;
        this.sessionHours = Math.max(1, sessionHours);
    }

    @Transactional
    public LoginResponse issue(UserAccount user) {
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        Instant expiresAt = Instant.now().plus(sessionHours, ChronoUnit.HOURS);

        AuthSession session = new AuthSession();
        session.setTokenHash(hash(token));
        session.setExpiresAt(expiresAt);
        session.setUser(user);
        sessions.save(session);

        return new LoginResponse(token, "Bearer", expiresAt, UserView.from(user));
    }

    public String hash(String token) {
        try {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
