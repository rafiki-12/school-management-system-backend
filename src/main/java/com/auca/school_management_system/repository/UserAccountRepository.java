package com.auca.school_management_system.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    @EntityGraph(attributePaths = {"student", "teacher"})
    Optional<UserAccount> findByUsernameIgnoreCase(String username);
    @EntityGraph(attributePaths = {"student", "teacher"})
    Optional<UserAccount> findDetailedById(UUID id);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByStudentId(UUID studentId);
    boolean existsByTeacherId(UUID teacherId);
    long countByRoleAndEnabledTrue(UserRole role);
}
