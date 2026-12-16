package com.auca.school_management_system.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.auca.school_management_system.entity.Assignment;
import com.auca.school_management_system.entity.AssignmentSubmission;
import com.auca.school_management_system.entity.AttendanceRecord;
import com.auca.school_management_system.entity.CourseOffering;
import com.auca.school_management_system.entity.Exam;
import com.auca.school_management_system.entity.ExamStatus;
import com.auca.school_management_system.entity.Grade;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AssignmentRepository;
import com.auca.school_management_system.repository.AssignmentSubmissionRepository;
import com.auca.school_management_system.repository.AttendanceRepository;
import com.auca.school_management_system.repository.CourseOfferingRepository;
import com.auca.school_management_system.repository.ExamRepository;
import com.auca.school_management_system.repository.GradeRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.security.UserPrincipal;

@Service
public class DashboardService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassroomService classroomService;
    private final ExamRepository examRepository;
    private final GradeRepository gradeRepository;
    private final AttendanceRepository attendanceRepository;
    private final CourseOfferingRepository offeringRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;

    public DashboardService(
            StudentRepository studentRepository,
            TeacherRepository teacherRepository,
            ClassroomService classroomService,
            ExamRepository examRepository,
            GradeRepository gradeRepository,
            AttendanceRepository attendanceRepository,
            CourseOfferingRepository offeringRepository,
            AssignmentRepository assignmentRepository,
            AssignmentSubmissionRepository submissionRepository) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classroomService = classroomService;
        this.examRepository = examRepository;
        this.gradeRepository = gradeRepository;
        this.attendanceRepository = attendanceRepository;
        this.offeringRepository = offeringRepository;
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
    }

    public Map<String, Long> summary(UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return studentSummary(principal.studentId());
        }
        return adminSummary();
    }

    private Map<String, Long> adminSummary() {
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("students", studentRepository.count());
        summary.put("teachers", teacherRepository.count());
        summary.put("freeClassrooms", (long) classroomService.findFreeClassrooms().size());
        summary.put("examsToday", examRepository.countByExamDate(LocalDate.now()));
        summary.put("planned", examRepository.countByStatus(ExamStatus.PLANNED));
        summary.put("grades", gradeRepository.count());
        summary.put("attendanceToday", (long) attendanceRepository
                .findByAttendanceDateOrderByStudentLastNameAscStudentFirstNameAsc(LocalDate.now()).size());
        return summary;
    }

    private Map<String, Long> studentSummary(UUID studentId) {
        Map<String, Long> summary = new LinkedHashMap<>();
        Student student = studentId == null ? null : studentRepository.findById(studentId).orElse(null);
        if (student == null || student.getGroup() == null) {
            summary.put("students", 0L);
            summary.put("teachers", 0L);
            summary.put("freeClassrooms", 0L);
            summary.put("examsToday", 0L);
            summary.put("planned", 0L);
            summary.put("grades", 0L);
            summary.put("attendanceToday", 0L);
            summary.put("courses", 0L);
            summary.put("assignments", 0L);
            summary.put("submissionsCompleted", 0L);
            summary.put("averageMark", 0L);
            return summary;
        }

        UUID groupId = student.getGroup().getId();
        List<CourseOffering> offerings = offeringRepository.findByStudentGroupId(groupId);
        List<Exam> exams = examRepository.findByStudentIdOrderByExamDateAsc(studentId);
        List<Grade> grades = gradeRepository.findByExamStudentIdOrderByGradedDateDesc(studentId);
        List<AttendanceRecord> attendance = attendanceRepository.findByStudentIdOrderByAttendanceDateDesc(studentId);
        List<Assignment> assignments = assignmentRepository.findForGroup(groupId);
        List<AssignmentSubmission> submissions = submissionRepository.findByStudentId(studentId);
        LocalDate today = LocalDate.now();

        long teachers = offerings.stream()
                .map(CourseOffering::getTeacher)
                .filter(java.util.Objects::nonNull)
                .map(teacher -> teacher.getId())
                .distinct()
                .count();
        long examsToday = exams.stream().filter(exam -> exam.getExamDate().isEqual(today)).count();
        long planned = exams.stream().filter(exam -> exam.getStatus() == ExamStatus.PLANNED).count();
        long attendanceToday = attendance.stream()
                .filter(record -> record.getAttendanceDate().isEqual(today)).count();
        double averageMark = grades.stream()
                .mapToLong(Grade::getMarks)
                .average()
                .orElse(0);

        summary.put("students", 1L);
        summary.put("teachers", teachers);
        summary.put("freeClassrooms", 0L);
        summary.put("examsToday", examsToday);
        summary.put("planned", planned);
        summary.put("grades", (long) grades.size());
        summary.put("attendanceToday", attendanceToday);
        summary.put("courses", (long) offerings.size());
        summary.put("assignments", (long) assignments.size());
        summary.put("submissionsCompleted", (long) submissions.size());
        summary.put("averageMark", Math.round(averageMark));
        return summary;
    }
}
