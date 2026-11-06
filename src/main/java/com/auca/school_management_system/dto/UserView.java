package com.auca.school_management_system.dto;

import java.util.UUID;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;

public record UserView(
        UUID id,
        String username,
        UserRole role,
        boolean enabled,
        UUID studentId,
        String studentName,
        UUID teacherId,
        String teacherName) {

    public static UserView from(UserAccount user) {
        UUID studentId = user.getStudent() == null ? null : user.getStudent().getId();
        String studentName = user.getStudent() == null ? null
                : user.getStudent().getFirstName() + " " + user.getStudent().getLastName();
        UUID teacherId = user.getTeacher() == null ? null : user.getTeacher().getId();
        String teacherName = user.getTeacher() == null ? null
                : user.getTeacher().getFirstName() + " " + user.getTeacher().getLastName();
        return new UserView(user.getId(), user.getUsername(), user.getRole(), user.isEnabled(),
                studentId, studentName, teacherId, teacherName);
    }
}
