package com.auca.school_management_system.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auca.school_management_system.dto.AcademicRequests;
import com.auca.school_management_system.dto.AttendanceView;
import com.auca.school_management_system.dto.StudentAcademicView;
import com.auca.school_management_system.entity.Assignment;
import com.auca.school_management_system.entity.AssignmentSubmission;
import com.auca.school_management_system.entity.CourseOffering;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.entity.StudentGroup;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AssignmentRepository;
import com.auca.school_management_system.repository.AssignmentSubmissionRepository;
import com.auca.school_management_system.repository.AttendanceRepository;
import com.auca.school_management_system.repository.ClassroomRepository;
import com.auca.school_management_system.repository.CourseOfferingRepository;
import com.auca.school_management_system.repository.ExamRepository;
import com.auca.school_management_system.repository.GradeRepository;
import com.auca.school_management_system.repository.StudentGroupRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.SubjectRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.security.UserPrincipal;

@Service
public class AcademicService {
    private final StudentGroupRepository groups;
    private final CourseOfferingRepository offerings;
    private final AssignmentRepository assignments;
    private final AssignmentSubmissionRepository submissions;
    private final StudentRepository students;
    private final SubjectRepository subjects;
    private final TeacherRepository teachers;
    private final ClassroomRepository classrooms;
    private final ExamRepository exams;
    private final GradeRepository grades;
    private final AttendanceRepository attendance;

    public AcademicService(StudentGroupRepository groups, CourseOfferingRepository offerings,
            AssignmentRepository assignments, AssignmentSubmissionRepository submissions,
            StudentRepository students, SubjectRepository subjects, TeacherRepository teachers,
            ClassroomRepository classrooms, ExamRepository exams, GradeRepository grades,
            AttendanceRepository attendance) {
        this.groups = groups;
        this.offerings = offerings;
        this.assignments = assignments;
        this.submissions = submissions;
        this.students = students;
        this.subjects = subjects;
        this.teachers = teachers;
        this.classrooms = classrooms;
        this.exams = exams;
        this.grades = grades;
        this.attendance = attendance;
    }

    @Transactional(readOnly = true)
    public List<StudentGroup> listGroups() { return groups.findAll(); }

    @Transactional(readOnly = true)
    public List<StudentGroup> listGroupsFor(UserPrincipal principal) {
        if (principal.role() != UserRole.STUDENT) {
            return listGroups();
        }
        UUID groupId = studentGroupId(principal.studentId());
        return groupId == null ? List.of() : groups.findAllById(List.of(groupId));
    }

    @Transactional
    public StudentGroup createGroup(AcademicRequests.Group request) {
        String name = required(request.name(), "Group name is required");
        String year = required(request.academicYear(), "Academic year is required");
        if (groups.existsByNameIgnoreCaseAndAcademicYearIgnoreCase(name, year)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That group already exists for this academic year");
        }
        StudentGroup group = new StudentGroup();
        group.setName(name);
        group.setAcademicYear(year);
        return groups.save(group);
    }

    @Transactional(readOnly = true)
    public List<CourseOffering> listOfferings() { return offerings.findAll(); }

    @Transactional(readOnly = true)
    public List<CourseOffering> listOfferingsFor(UserPrincipal principal) {
        if (principal.role() != UserRole.STUDENT) {
            return listOfferings();
        }
        UUID groupId = studentGroupId(principal.studentId());
        return groupId == null ? List.of() : offerings.findByStudentGroupId(groupId);
    }

    @Transactional
    public CourseOffering createOffering(AcademicRequests.Offering request) {
        if (request.dayOfWeek() == null || request.startTime() == null || request.endTime() == null
                || !request.endTime().isAfter(request.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose a weekday and a valid start and end time");
        }
        StudentGroup group = groups.findById(requiredId(request.groupId(), "Group is required"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The student group does not exist"));
        var subject = subjects.findById(requiredId(request.subjectId(), "Course is required"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The course does not exist"));
        var teacher = teachers.findById(requiredId(request.teacherId(), "Teacher is required"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The teacher does not exist"));
        var classroom = classrooms.findById(requiredId(request.classroomId(), "Classroom is required"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The classroom does not exist"));
        if (teacher.getSubjects().stream().noneMatch(taught -> taught.getId().equals(subject.getId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Assign this course to the teacher before adding it to the group timetable");
        }

        CourseOffering offering = new CourseOffering();
        offering.setStudentGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setClassroom(classroom);
        offering.setDayOfWeek(request.dayOfWeek());
        offering.setStartTime(request.startTime());
        offering.setEndTime(request.endTime());
        offering.setTerm(required(request.term(), "Term is required"));
        return offerings.save(offering);
    }

    @Transactional(readOnly = true)
    public List<Assignment> listAssignments() { return assignments.findAll(); }

    @Transactional(readOnly = true)
    public List<Assignment> listAssignmentsFor(UserPrincipal principal) {
        if (principal.role() != UserRole.STUDENT) {
            return listAssignments();
        }
        UUID groupId = studentGroupId(principal.studentId());
        return groupId == null ? List.of() : assignments.findForGroup(groupId);
    }

    private UUID studentGroupId(UUID studentId) {
        if (studentId == null) {
            return null;
        }
        return students.findById(studentId).map(Student::getGroup).map(group -> group.getId()).orElse(null);
    }

    @Transactional
    public Assignment createAssignment(AcademicRequests.Assignment request) {
        CourseOffering offering = offerings.findById(requiredId(request.offeringId(), "Course offering is required"))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "The course timetable entry does not exist"));
        String title = required(request.title(), "Assignment title is required");
        if (request.dueDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignment due date is required");
        }
        Assignment assignment = new Assignment();
        assignment.setCourseOffering(offering);
        assignment.setTitle(title);
        assignment.setDescription(request.description() == null ? "" : request.description().trim());
        assignment.setDueDate(request.dueDate());
        return assignments.save(assignment);
    }

    @Transactional(readOnly = true)
    public StudentAcademicView forStudent(UserPrincipal principal) {
        Student student = students.findById(principal.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "This account is not linked to an active student record"));

        List<CourseOffering> studentOfferings = student.getGroup() == null ? List.of()
                : offerings.findByStudentGroupId(student.getGroup().getId()).stream()
                        .sorted(Comparator.comparing(CourseOffering::getDayOfWeek)
                                .thenComparing(CourseOffering::getStartTime)).toList();
        List<StudentAcademicView.Course> courses = studentOfferings.stream().map(this::courseView).toList();

        List<StudentAcademicView.Exam> studentExams = exams.findByStudentIdOrderByExamDateAsc(student.getId())
                .stream().map(exam -> new StudentAcademicView.Exam(exam.getId(), exam.getTitle(), exam.getExamDate(),
                        exam.getStatus() == null ? null : exam.getStatus().name(),
                        exam.getCourseOffering() == null ? null : exam.getCourseOffering().getSubject().getName(),
                        exam.getTeacher() == null ? null : fullName(exam.getTeacher().getFirstName(), exam.getTeacher().getLastName()),
                        exam.getCourseOffering() == null ? classroomName(student.getClassroom())
                                : classroomName(exam.getCourseOffering().getClassroom()),
                        exam.getCourseOffering() == null ? roomNumber(student.getClassroom())
                                : roomNumber(exam.getCourseOffering().getClassroom()),
                        exam.getStartTime() != null ? exam.getStartTime()
                                : exam.getCourseOffering() == null ? null : exam.getCourseOffering().getStartTime(),
                        exam.getEndTime() != null ? exam.getEndTime()
                                : exam.getCourseOffering() == null ? null : exam.getCourseOffering().getEndTime()))
                .toList();

        List<StudentAcademicView.Grade> transcript = grades.findByExamStudentIdOrderByGradedDateDesc(student.getId())
                .stream().map(grade -> new StudentAcademicView.Grade(grade.getId(), grade.getSubjectName(),
                        grade.getExam() == null ? null : grade.getExam().getTitle(),
                        grade.getExam() == null || grade.getExam().getCourseOffering() == null ? null
                                : grade.getExam().getCourseOffering().getSubject().getName(),
                        grade.getMarks(), grade.getGradedDate(), grade.getComment())).toList();

        List<Assignment> studentAssignments = student.getGroup() == null ? List.of()
                : assignments.findForGroup(student.getGroup().getId());
        var completedByAssignment = submissions.findByStudentId(student.getId()).stream()
                .collect(java.util.stream.Collectors.toMap(s -> s.getAssignment().getId(), s -> s, (a, b) -> a));
        List<StudentAcademicView.Assignment> assignmentViews = studentAssignments.stream().map(assignment -> {
            var completion = completedByAssignment.get(assignment.getId());
            var offering = assignment.getCourseOffering();
            return new StudentAcademicView.Assignment(assignment.getId(), assignment.getTitle(),
                    assignment.getDescription(), assignment.getDueDate(), offering.getSubject().getName(),
                    fullName(offering.getTeacher().getFirstName(), offering.getTeacher().getLastName()),
                    completion != null && completion.isCompleted(), completion == null ? null : completion.getCompletedAt());
        }).toList();

        List<AttendanceView> attendanceViews = attendance.findByStudentIdOrderByAttendanceDateDesc(student.getId())
                .stream().map(AttendanceView::from).toList();
        StudentAcademicView.Group group = student.getGroup() == null ? null
                : new StudentAcademicView.Group(student.getGroup().getId(), student.getGroup().getName(),
                        student.getGroup().getAcademicYear());
        return new StudentAcademicView(group, courses, studentExams, transcript, assignmentViews, attendanceViews);
    }

    @Transactional
    public StudentAcademicView.Assignment updateCompletion(UUID assignmentId, boolean completed,
            UserPrincipal principal) {
        Student student = students.findById(principal.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "This account is not linked to an active student record"));
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The assignment does not exist"));
        if (student.getGroup() == null || !student.getGroup().getId()
                .equals(assignment.getCourseOffering().getStudentGroup().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Students can update assignments for their own group only");
        }
        AssignmentSubmission submission = submissions.findByStudentIdAndAssignmentId(student.getId(), assignmentId)
                .orElseGet(AssignmentSubmission::new);
        submission.setStudent(student);
        submission.setAssignment(assignment);
        submission.setCompleted(completed);
        submission.setCompletedAt(completed ? Instant.now() : null);
        submissions.save(submission);
        CourseOffering offering = assignment.getCourseOffering();
        return new StudentAcademicView.Assignment(assignment.getId(), assignment.getTitle(), assignment.getDescription(),
                assignment.getDueDate(), offering.getSubject().getName(),
                fullName(offering.getTeacher().getFirstName(), offering.getTeacher().getLastName()),
                completed, submission.getCompletedAt());
    }

    private StudentAcademicView.Course courseView(CourseOffering offering) {
        return new StudentAcademicView.Course(offering.getId(), offering.getSubject().getName(),
                fullName(offering.getTeacher().getFirstName(), offering.getTeacher().getLastName()),
                offering.getStudentGroup().getName(), classroomName(offering.getClassroom()),
                roomNumber(offering.getClassroom()), offering.getDayOfWeek(), offering.getStartTime(),
                offering.getEndTime(), offering.getTerm());
    }

    private static String classroomName(com.auca.school_management_system.entity.Classroom classroom) {
        return classroom == null ? null : classroom.getName();
    }

    private static Integer roomNumber(com.auca.school_management_system.entity.Classroom classroom) {
        return classroom == null ? null : classroom.getRoomNumber();
    }

    private static String fullName(String first, String last) {
        return ((first == null ? "" : first) + " " + (last == null ? "" : last)).trim();
    }

    private static UUID requiredId(UUID value, String message) {
        if (value == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        return value;
    }

    private static String required(String value, String message) {
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        return value.trim();
    }
}
