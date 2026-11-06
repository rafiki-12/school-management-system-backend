package com.auca.school_management_system.dto;

import java.time.LocalDate;
import java.util.UUID;
import com.auca.school_management_system.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceRequest(
        @NotNull UUID studentId,
        LocalDate attendanceDate,
        @NotNull AttendanceStatus status,
        @Size(max = 500) String note) {}
