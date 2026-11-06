package com.auca.school_management_system.security;

import java.util.UUID;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;

public record UserPrincipal(UUID id, String username, UserRole role, UUID studentId, UUID teacherId) {
    public static UserPrincipal from(UserAccount user) {
        return new UserPrincipal(user.getId(), user.getUsername(), user.getRole(),
                user.getStudent() == null ? null : user.getStudent().getId(),
                user.getTeacher() == null ? null : user.getTeacher().getId());
    }
}
