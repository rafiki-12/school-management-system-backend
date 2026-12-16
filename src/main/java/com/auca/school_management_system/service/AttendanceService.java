package com.auca.school_management_system.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auca.school_management_system.dto.AttendanceRequest;
import com.auca.school_management_system.dto.AttendanceView;
import com.auca.school_management_system.entity.AttendanceRecord;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AttendanceRepository;
import com.auca.school_management_system.repository.CourseOfferingRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.repository.UserAccountRepository;
import com.auca.school_management_system.security.UserPrincipal;

@Service
public class AttendanceService {
    private final AttendanceRepository attendance;
    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final UserAccountRepository users;
    private final CourseOfferingRepository courseOfferings;

    public AttendanceService(AttendanceRepository attendance, StudentRepository students,
            TeacherRepository teachers, UserAccountRepository users,
            CourseOfferingRepository courseOfferings) {
        this.attendance = attendance;
        this.students = students;
        this.teachers = teachers;
        this.users = users;
        this.courseOfferings = courseOfferings;
    }

    @Transactional(readOnly = true)
    public List<AttendanceView> findForStaff(LocalDate requestedDate, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            List<AttendanceView> records = findForStudent(principal);
            if (requestedDate != null) {
                records = records.stream()
                        .filter(view -> view.attendanceDate().equals(requestedDate))
                        .toList();
            }
            return records;
        }
        LocalDate date = requestedDate == null ? LocalDate.now() : requestedDate;
        List<AttendanceRecord> records;
        if (principal.role() == UserRole.ADMIN) {
            records = attendance.findByAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(date);
        } else {
            if (principal.teacherId() == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This account is not linked to an active teacher record");
            }
            var teacher = teachers.findById(principal.teacherId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "This account is not linked to an active teacher record"));
            UUID classroomId = teacher.getClassroom() == null ? null : teacher.getClassroom().getId();
            records = attendance.findForTeacherOnDate(teacher.getId(), classroomId, date);
        }
        return records.stream().map(AttendanceView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceView> findForStudent(UserPrincipal principal) {
        if (principal.studentId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This account is not linked to a student");
        }
        return attendance.findByStudentIdOrderByAttendanceDateDesc(principal.studentId())
                .stream().map(AttendanceView::from).toList();
    }

    @Transactional
    public AttendanceView mark(AttendanceRequest request, UserPrincipal principal) {
        var student = students.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "The student record does not exist"));
        LocalDate date = request.attendanceDate() == null ? LocalDate.now() : request.attendanceDate();
        if (date.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendance cannot be recorded for a future date");
        }
        assertCanManageAttendance(student, principal);
        if (attendance.existsByStudentIdAndAttendanceDate(student.getId(), date)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Attendance has already been recorded for this student and date");
        }
        AttendanceRecord record = new AttendanceRecord();
        record.setStudent(student);
        record.setAttendanceDate(date);
        record.setStatus(request.status());
        record.setNote(request.note());
        record.setMarkedBy(users.findById(principal.id()).orElseThrow());
        return AttendanceView.from(attendance.save(record));
    }

    @Transactional
    public AttendanceView update(UUID id, AttendanceRequest request, UserPrincipal principal) {
        AttendanceRecord record = attendance.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "The attendance record does not exist"));
        if (!record.getStudent().getId().equals(request.studentId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "An attendance record cannot be moved to another student");
        }
        assertCanManageAttendance(record.getStudent(), principal);
        record.setStatus(request.status());
        record.setNote(request.note());
        return AttendanceView.from(attendance.save(record));
    }

    @Transactional
    public void delete(UUID id, UserPrincipal principal) {
        if (principal.role() != UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators can delete attendance records");
        }
        if (!attendance.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The attendance record does not exist");
        }
        attendance.deleteById(id);
    }

    private void assertCanManageAttendance(Student student, UserPrincipal principal) {
        if (principal.role() == UserRole.ADMIN) {
            return;
        }
        if (principal.teacherId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This account is not linked to an active teacher record");
        }
        var teacher = teachers.findById(principal.teacherId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This account is not linked to an active teacher record"));
        boolean sameClassroom = teacher.getClassroom() != null
                && student.getClassroom() != null
                && teacher.getClassroom().getId().equals(student.getClassroom().getId());
        boolean teachesStudentGroup = student.getGroup() != null
                && courseOfferings.existsByTeacherIdAndStudentGroupId(teacher.getId(), student.getGroup().getId());
        if (!sameClassroom && !teachesStudentGroup) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Teachers can manage attendance only for students in their assigned classroom or courses");
        }
    }
}
