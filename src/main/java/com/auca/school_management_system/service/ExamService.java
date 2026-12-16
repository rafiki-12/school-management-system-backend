package com.auca.school_management_system.service;

import com.auca.school_management_system.entity.Exam;
import com.auca.school_management_system.entity.ExamStatus;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.entity.Teacher;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.ExamRepository;
import com.auca.school_management_system.repository.GradeRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.repository.CourseOfferingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.auca.school_management_system.security.UserPrincipal;

@Service
public class ExamService {

    private final ExamRepository examRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final GradeRepository gradeRepository;
    private final CourseOfferingRepository offeringRepository;

    public ExamService(
            ExamRepository examRepository,
            StudentRepository studentRepository,
            TeacherRepository teacherRepository,
            GradeRepository gradeRepository,
            CourseOfferingRepository offeringRepository) {
        this.examRepository = examRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.gradeRepository = gradeRepository;
        this.offeringRepository = offeringRepository;
    }

    @Transactional
    public String save(Exam exam, UserPrincipal principal) {
        if (exam.getExamDate() == null) {
            return "Exam date is required";
        }
        if (exam.getExamDate().isBefore(LocalDate.now())) {
            return "Exam date cannot be in the past";
        }
        if (exam.getCourseOffering() != null && exam.getCourseOffering().getId() == null) {
            return "The course timetable entry needs an id";
        }
        if (exam.getStudent() == null || exam.getStudent().getId() == null
                || !studentRepository.existsById(exam.getStudent().getId())) {
            return "The student with that id does not exist";
        }
        if (principal.role() == UserRole.TEACHER) {
            if (principal.teacherId() == null || (exam.getTeacher() != null && exam.getTeacher().getId() != null
                    && !principal.teacherId().equals(exam.getTeacher().getId()))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Teachers can create exams only under their own account");
            }
            exam.setTeacher(teacherRepository.findById(principal.teacherId()).orElse(null));
        }
        if (exam.getTeacher() == null || exam.getTeacher().getId() == null
                || !teacherRepository.existsById(exam.getTeacher().getId())) {
            return "The teacher with that id does not exist";
        }
        if (examRepository.existsByTeacherIdAndExamDateAndStatusNot(
                exam.getTeacher().getId(), exam.getExamDate(), ExamStatus.VOIDED)) {
            return "Teacher already supervises an exam on that date";
        }
        Student student = studentRepository.findById(exam.getStudent().getId()).orElseThrow();
        Teacher teacher = teacherRepository.findById(exam.getTeacher().getId()).orElseThrow();
        if (exam.getCourseOffering() != null && exam.getCourseOffering().getId() != null) {
            var offering = offeringRepository.findById(exam.getCourseOffering().getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "The course timetable entry does not exist"));
            if (student.getGroup() == null || !student.getGroup().getId().equals(offering.getStudentGroup().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The exam course must belong to the student's group");
            }
            if (!teacher.getId().equals(offering.getTeacher().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The exam teacher must teach the selected course");
            }
            exam.setCourseOffering(offering);
        }
        if (principal.role() == UserRole.TEACHER) {
            assertTeacherOwnsStudentClassroom(student, teacher);
        }
        exam.setStudent(student);
        exam.setTeacher(teacher);
        exam.setStatus(ExamStatus.PLANNED);
        examRepository.save(exam);
        return "Exam saved successfully";
    }

    public List<Exam> findAll(UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return examRepository.findByStudentIdOrderByExamDateAsc(principal.studentId());
        }
        return principal.role() == UserRole.ADMIN ? examRepository.findAll()
                : examRepository.findByTeacherIdOrderByExamDateAsc(principal.teacherId());
    }

    public Optional<Exam> findById(UUID id, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return examRepository.findByIdAndStudentId(id, principal.studentId());
        }
        return principal.role() == UserRole.ADMIN ? examRepository.findById(id)
                : examRepository.findByIdAndTeacherId(id, principal.teacherId());
    }

    @Transactional
    public Optional<Exam> update(UUID id, Exam updatedExam, UserPrincipal principal) {
        Optional<Exam> existingExam = principal.role() == UserRole.ADMIN ? examRepository.findById(id)
                : examRepository.findByIdAndTeacherId(id, principal.teacherId());

        if (existingExam.isPresent()) {
            Exam exam = existingExam.get();
            exam.setExamDate(updatedExam.getExamDate());
            exam.setTitle(updatedExam.getTitle());
            if (updatedExam.getStudent() != null && updatedExam.getStudent().getId() != null) {
                Student student = studentRepository.findById(updatedExam.getStudent().getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "The student with that id does not exist"));
                exam.setStudent(student);
            }
            if (principal.role() == UserRole.TEACHER && updatedExam.getTeacher() != null
                    && updatedExam.getTeacher().getId() != null
                    && !principal.teacherId().equals(updatedExam.getTeacher().getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Teachers cannot reassign exams to another teacher");
            }
            if (principal.role() == UserRole.ADMIN && updatedExam.getTeacher() != null
                    && updatedExam.getTeacher().getId() != null) {
                teacherRepository.findById(updatedExam.getTeacher().getId()).ifPresent(exam::setTeacher);
            }

            if (principal.role() == UserRole.TEACHER) {
                assertTeacherOwnsStudentClassroom(exam.getStudent(), exam.getTeacher());
            }

            if (updatedExam.getCourseOffering() != null && updatedExam.getCourseOffering().getId() != null) {
                var offering = offeringRepository.findById(updatedExam.getCourseOffering().getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "The course timetable entry does not exist"));
                if (exam.getStudent().getGroup() == null
                        || !exam.getStudent().getGroup().getId().equals(offering.getStudentGroup().getId())
                        || !exam.getTeacher().getId().equals(offering.getTeacher().getId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "The exam student and teacher must match the selected course group");
                }
                exam.setCourseOffering(offering);
            } else {
                exam.setCourseOffering(null);
            }

            return Optional.of(examRepository.save(exam));
        }

        return Optional.empty();
    }

    @Transactional
    public String delete(UUID id, UserPrincipal principal) {
        Optional<Exam> exam = principal.role() == UserRole.ADMIN ? examRepository.findById(id)
                : examRepository.findByIdAndTeacherId(id, principal.teacherId());
        if (exam.isEmpty()) {
            return "The exam with that id does not exist";
        }
        if (gradeRepository.existsByExamId(id)) {
            return "That exam has grades, delete them first";
        }
        examRepository.delete(exam.get());
        return "Exam deleted successfully";
    }

    public List<Exam> findByStatus(ExamStatus status, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return examRepository.findByStudentIdAndStatusOrderByExamDateAsc(principal.studentId(), status);
        }
        return principal.role() == UserRole.ADMIN ? examRepository.findByStatusOrderByExamDateAsc(status)
                : examRepository.findByTeacherIdAndStatusOrderByExamDateAsc(principal.teacherId(), status);
    }

    public List<Exam> findBetween(LocalDate start, LocalDate end, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return examRepository.findByStudentIdAndExamDateBetweenOrderByExamDateAsc(
                    principal.studentId(), start, end);
        }
        return principal.role() == UserRole.ADMIN ? examRepository.findByExamDateBetweenOrderByExamDateAsc(start, end)
                : examRepository.findByTeacherIdAndExamDateBetweenOrderByExamDateAsc(
                        principal.teacherId(), start, end);
    }

    @Transactional
    public String updateStatus(UUID id, ExamStatus newStatus, UserPrincipal principal) {
        Optional<Exam> result = principal.role() == UserRole.ADMIN ? examRepository.findById(id)
                : examRepository.findByIdAndTeacherId(id, principal.teacherId());
        if (result.isEmpty()) {
            return "The exam with that id does not exist";
        }
        Exam exam = result.get();
        ExamStatus currentStatus = exam.getStatus();
        boolean allowed = currentStatus == ExamStatus.PLANNED
                && (newStatus == ExamStatus.WRITTEN || newStatus == ExamStatus.VOIDED)
                || currentStatus == ExamStatus.WRITTEN
                && (newStatus == ExamStatus.MARKED || newStatus == ExamStatus.VOIDED);
        if (!allowed) {
            return "Cannot change status from " + currentStatus + " to " + newStatus;
        }
        exam.setStatus(newStatus);
        examRepository.save(exam);
        return "Exam status updated successfully";
    }

    public List<Object[]> countByStatus(UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            List<Object[]> counts = new ArrayList<>();
            for (ExamStatus status : ExamStatus.values()) {
                long count = examRepository.countByStudentIdAndStatus(principal.studentId(), status);
                if (count > 0) {
                    counts.add(new Object[] {status, count});
                }
            }
            return counts;
        }
        if (principal.role() == UserRole.ADMIN) {
            return examRepository.countExamsByStatus();
        }
        List<Object[]> counts = new ArrayList<>();
        for (ExamStatus status : ExamStatus.values()) {
            long count = examRepository.countByTeacherIdAndStatus(principal.teacherId(), status);
            if (count > 0) {
                counts.add(new Object[] {status, count});
            }
        }
        return counts;
    }

    @Transactional
    public String cancelDay(UUID teacherId, LocalDate date, UserPrincipal principal) {
        if (principal.role() == UserRole.TEACHER
                && (principal.teacherId() == null || !principal.teacherId().equals(teacherId))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Teachers can cancel only their own exams");
        }
        int cancelled = examRepository.cancelByTeacherAndDate(
                teacherId, date, ExamStatus.VOIDED, ExamStatus.MARKED);
        return cancelled + " exams cancelled";
    }

    public Page<Exam> findPage(Pageable pageable, UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return examRepository.findByStudentId(principal.studentId(), pageable);
        }
        return principal.role() == UserRole.ADMIN ? examRepository.findAll(pageable)
                : examRepository.findByTeacherId(principal.teacherId(), pageable);
    }

    public List<Exam> findForStudent(UUID studentId) {
        return examRepository.findByStudentIdOrderByExamDateAsc(studentId);
    }

    private void assertTeacherOwnsStudentClassroom(Student student, Teacher teacher) {
        if (student.getClassroom() == null || teacher.getClassroom() == null
                || !student.getClassroom().getId().equals(teacher.getClassroom().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Teachers can manage exams only for students in their assigned classroom");
        }
    }
}
