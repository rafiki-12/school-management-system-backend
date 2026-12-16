package com.auca.school_management_system.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.auca.school_management_system.entity.AttendanceRecord;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {
    List<AttendanceRecord> findByAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(LocalDate date);
    List<AttendanceRecord> findByStudentClassroomIdAndAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(
            UUID classroomId, LocalDate date);
    List<AttendanceRecord> findByStudentIdOrderByAttendanceDateDesc(UUID studentId);
    boolean existsByStudentIdAndAttendanceDate(UUID studentId, LocalDate date);

    @Query("""
            select a from AttendanceRecord a
            join fetch a.student s
            left join fetch s.classroom
            join fetch a.markedBy
            where a.attendanceDate = :date
              and (
                (:classroomId is not null and s.classroom.id = :classroomId)
                or (s.group is not null and exists (
                    select 1 from CourseOffering co
                    where co.teacher.id = :teacherId
                      and co.studentGroup.id = s.group.id
                ))
              )
            order by s.lastName asc, s.firstName asc
            """)
    List<AttendanceRecord> findForTeacherOnDate(
            @Param("teacherId") UUID teacherId,
            @Param("classroomId") UUID classroomId,
            @Param("date") LocalDate date);
}
