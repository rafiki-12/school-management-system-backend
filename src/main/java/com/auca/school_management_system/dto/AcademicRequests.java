package com.auca.school_management_system.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public final class AcademicRequests {
    private AcademicRequests() {}

    public record Group(String name, String academicYear) {}
    public record Offering(UUID groupId, UUID subjectId, UUID teacherId, UUID classroomId,
            DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String term) {}
    public record Assignment(UUID offeringId, String title, String description, LocalDate dueDate) {}
    public record Completion(boolean completed) {}
}
