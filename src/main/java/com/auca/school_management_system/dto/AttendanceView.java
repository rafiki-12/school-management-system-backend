package com.auca.school_management_system.dto;

import java.time.LocalDate;
import java.util.UUID;
import com.auca.school_management_system.entity.AttendanceRecord;
import com.auca.school_management_system.entity.AttendanceStatus;

public record AttendanceView(
        UUID id,
        UUID studentId,
        String regNumber,
        String firstName,
        String lastName,
        UUID classroomId,
        String classroomName,
        LocalDate attendanceDate,
        AttendanceStatus status,
        String note,
        String markedBy) {
    public static AttendanceView from(AttendanceRecord record) {
        var student = record.getStudent();
        var classroom = student.getClassroom();
        return new AttendanceView(record.getId(), student.getId(), student.getRegNumber(),
                student.getFirstName(), student.getLastName(),
                classroom == null ? null : classroom.getId(),
                classroom == null ? null : classroom.getName(),
                record.getAttendanceDate(), record.getStatus(), record.getNote(),
                record.getMarkedBy().getUsername());
    }
}
