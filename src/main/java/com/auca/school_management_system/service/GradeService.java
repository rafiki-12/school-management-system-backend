package com.auca.school_management_system.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.auca.school_management_system.entity.Exam;
import com.auca.school_management_system.entity.ExamStatus;
import com.auca.school_management_system.entity.Grade;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.ExamRepository;
import com.auca.school_management_system.repository.GradeRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GradeService {

    private final GradeRepository gradeRepository;
    private final ExamRepository examRepository;
    private final StudentRepository students;

    public GradeService(GradeRepository gradeRepository, ExamRepository examRepository,
            StudentRepository students) {
        this.gradeRepository = gradeRepository;
        this.examRepository = examRepository;
        this.students = students;
    }

    @Transactional
    public String save(UUID examId, Grade grade, UserPrincipal principal) {
        Optional<Exam> examResult = examRepository.findById(examId);
        if (examResult.isEmpty()) {
            return "The exam with that id does not exist";
        }
        Exam exam = examResult.get();
        if (principal.role() == UserRole.TEACHER
                && (principal.teacherId() == null || !principal.teacherId().equals(exam.getTeacher().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Teachers can add grades only to their own exams");
        }
        if (exam.getStatus() != ExamStatus.MARKED) {
            return "Grades are only for MARKED exams";
        }
        grade.setExam(exam);
        grade.setGradedDate(LocalDate.now());
        gradeRepository.save(grade);
        return "Grade saved successfully";
    }

    public List<Grade> findByStudent(String regNumber, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            Student student = students.findById(principal.studentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "This account is not linked to a student"));
            if (!student.getRegNumber().equals(regNumber)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Students can only view their own grades");
            }
            return gradeRepository.findByStudentRegNumber(regNumber);
        }
        if (principal.role() == UserRole.TEACHER) {
            return gradeRepository.findByStudentRegNumberAndTeacherId(regNumber, principal.teacherId());
        }
        return gradeRepository.findByStudentRegNumber(regNumber);
    }

    public List<Grade> findForStudent(UUID studentId, UserPrincipal principal) {
        if (!studentId.equals(principal.studentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Students can only view their own grades");
        }
        return gradeRepository.findByExamStudentIdOrderByGradedDateDesc(studentId);
    }

    public List<Grade> findAll(UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return gradeRepository.findByExamStudentIdOrderByGradedDateDesc(principal.studentId());
        }
        return principal.role() == UserRole.ADMIN ? gradeRepository.findAllByOrderByGradedDateDesc()
                : gradeRepository.findByExamTeacherIdOrderByGradedDateDesc(principal.teacherId());
    }

    @Transactional
    public String delete(UUID id, UserPrincipal principal) {
        if (!gradeRepository.existsById(id)) {
            return "The grade with that id does not exist";
        }
        if (principal.role() == UserRole.TEACHER
                && gradeRepository.findByIdAndTeacherId(id, principal.teacherId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teachers can delete only grades from their own exams");
        }
        gradeRepository.deleteById(id);
        return "Grade deleted successfully";
    }
}
