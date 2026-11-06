package com.auca.school_management_system.dto;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record StudentAcademicView(
        Group group,
        List<Course> courses,
        List<Exam> exams,
        List<Grade> transcript,
        List<Assignment> assignments,
        List<AttendanceView> attendance) {

    public record Group(UUID id, String name, String academicYear) {}
    public record Course(UUID id, String subject, String teacher, String group, String classroom,
            Integer roomNumber, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, String term) {}
    public record Exam(UUID id, String title, LocalDate examDate, String status, String course,
            String teacher, String classroom, Integer roomNumber, LocalTime startTime, LocalTime endTime) {}
    public record Grade(UUID id, String subject, String exam, String course, int marks,
            LocalDate gradedDate, String comment) {}
    public record Assignment(UUID id, String title, String description, LocalDate dueDate,
            String course, String teacher, boolean completed, Instant completedAt) {}
}
