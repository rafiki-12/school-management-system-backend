package com.auca.school_management_system.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.auca.school_management_system.entity.AttendanceRecord;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {
    List<AttendanceRecord> findByAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(LocalDate date);
    List<AttendanceRecord> findByStudentClassroomIdAndAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(
            UUID classroomId, LocalDate date);
    List<AttendanceRecord> findByStudentIdOrderByAttendanceDateDesc(UUID studentId);
    boolean existsByStudentIdAndAttendanceDate(UUID studentId, LocalDate date);
}
