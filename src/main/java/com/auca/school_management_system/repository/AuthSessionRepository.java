package com.auca.school_management_system.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.auca.school_management_system.entity.AuthSession;

public interface AuthSessionRepository extends JpaRepository<AuthSession, java.util.UUID> {
    @EntityGraph(attributePaths = {"user", "user.student", "user.teacher"})
    Optional<AuthSession> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
    void deleteByTokenHash(String tokenHash);
    void deleteByUserId(java.util.UUID userId);
}
