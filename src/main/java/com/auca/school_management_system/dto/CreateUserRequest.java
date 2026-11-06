package com.auca.school_management_system.dto;

import java.util.UUID;
import com.auca.school_management_system.entity.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100) String username,
        @NotBlank @Size(min = 12, max = 100) String password,
        @NotNull UserRole role,
        UUID studentId,
        UUID teacherId) {}
