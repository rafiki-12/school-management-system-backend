package com.auca.school_management_system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.hasSize;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.auca.school_management_system.entity.Assignment;
import com.auca.school_management_system.entity.AttendanceRecord;
import com.auca.school_management_system.entity.AttendanceStatus;
import com.auca.school_management_system.entity.AuthSession;
import com.auca.school_management_system.entity.Classroom;
import com.auca.school_management_system.entity.CourseOffering;
import com.auca.school_management_system.entity.Exam;
import com.auca.school_management_system.entity.ExamStatus;
import com.auca.school_management_system.entity.Grade;
import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.entity.StudentGroup;
import com.auca.school_management_system.entity.Subject;
import com.auca.school_management_system.entity.Teacher;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AssignmentRepository;
import com.auca.school_management_system.repository.AttendanceRepository;
import com.auca.school_management_system.repository.AuthSessionRepository;
import com.auca.school_management_system.repository.ClassroomRepository;
import com.auca.school_management_system.repository.CourseOfferingRepository;
import com.auca.school_management_system.repository.ExamRepository;
import com.auca.school_management_system.repository.GradeRepository;
import com.auca.school_management_system.repository.StudentGroupRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.SubjectRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.repository.UserAccountRepository;
import com.auca.school_management_system.security.SessionTokenService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:school-management-system-academic-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class StudentAcademicPortalTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private StudentRepository students;
    @Autowired private StudentGroupRepository groups;
    @Autowired private SubjectRepository subjects;
    @Autowired private TeacherRepository teachers;
    @Autowired private ClassroomRepository classrooms;
    @Autowired private CourseOfferingRepository offerings;
    @Autowired private AssignmentRepository assignments;
    @Autowired private ExamRepository exams;
    @Autowired private GradeRepository grades;
    @Autowired private AttendanceRepository attendance;
    @Autowired private UserAccountRepository users;
    @Autowired private AuthSessionRepository sessions;
    @Autowired private SessionTokenService tokens;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder passwords;

    @Test
    void studentPortalShowsOnlyLinkedStudentsOwnAcademicRecords() throws Exception {
        Classroom room = new Classroom();
        room.setRoomNumber(51);
        room.setName("Portal test room");
        room = classrooms.save(room);

        StudentGroup group = new StudentGroup();
        group.setName("Portal test group");
        group.setAcademicYear("2026-2027");
        group = groups.save(group);
        StudentGroup otherGroup = new StudentGroup();
        otherGroup.setName("Other portal group");
        otherGroup.setAcademicYear("2026-2027");
        otherGroup = groups.save(otherGroup);

        Subject subject = new Subject();
        subject.setName("Portal Mathematics");
        subject = subjects.save(subject);
        Teacher teacher = new Teacher();
        teacher.setFirstName("Portal");
        teacher.setLastName("Teacher");
        teacher.setEmail("portal-teacher@example.test");
        teacher.setClassroom(room);
        teacher.getSubjects().add(subject);
        teacher = teachers.save(teacher);

        Student student = saveStudent("PORTAL-OWN", group, room);
        Student otherStudent = saveStudent("PORTAL-OTHER", otherGroup, room);

        CourseOffering offering = new CourseOffering();
        offering.setStudentGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setClassroom(room);
        offering.setDayOfWeek(DayOfWeek.MONDAY);
        offering.setStartTime(LocalTime.of(8, 0));
        offering.setEndTime(LocalTime.of(9, 0));
        offering.setTerm("Term 1");
        offering = offerings.save(offering);

        Assignment assignment = new Assignment();
        assignment.setCourseOffering(offering);
        assignment.setTitle("Portal assignment");
        assignment.setDescription("Complete the practice questions");
        assignment.setDueDate(LocalDate.now().plusDays(5));
        assignments.save(assignment);

        Exam exam = new Exam();
        exam.setTitle("Portal exam");
        exam.setExamDate(LocalDate.now().plusDays(2));
        exam.setStatus(ExamStatus.MARKED);
        exam.setStudent(student);
        exam.setTeacher(teacher);
        exam.setCourseOffering(offering);
        exams.save(exam);

        Grade grade = new Grade();
        grade.setExam(exam);
        grade.setSubjectName(subject.getName());
        grade.setMarks(87);
        grade.setGradedDate(LocalDate.now());
        grades.save(grade);

        UserAccount account = new UserAccount();
        account.setUsername("portal-test-student");
        account.setPasswordHash(passwords.encode("not-used-in-this-test"));
        account.setRole(UserRole.STUDENT);
        account.setStudent(student);
        account = users.save(account);

        AttendanceRecord attendanceRecord = new AttendanceRecord();
        attendanceRecord.setStudent(student);
        attendanceRecord.setAttendanceDate(LocalDate.now());
        attendanceRecord.setStatus(AttendanceStatus.PRESENT);
        attendanceRecord.setMarkedBy(account);
        attendance.save(attendanceRecord);

        AuthSession session = new AuthSession();
        session.setUser(account);
        session.setTokenHash(tokens.hash("portal-test-token"));
        session.setExpiresAt(Instant.now().plusSeconds(1800));
        sessions.save(session);

        mockMvc.perform(get("/api/academic/me").header("Authorization", "Bearer portal-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.group.name").value("Portal test group"))
                .andExpect(jsonPath("$.courses", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.courses[0].teacher").value("Portal Teacher"))
                .andExpect(jsonPath("$.exams", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.exams[0].classroom").value("Portal test room"))
                .andExpect(jsonPath("$.transcript[0].marks").value(87))
                .andExpect(jsonPath("$.assignments[0].completed").value(false))
                .andExpect(jsonPath("$.attendance", org.hamcrest.Matchers.hasSize(1)));

        mockMvc.perform(get("/api/students/{id}", otherStudent.getId())
                        .header("Authorization", "Bearer portal-test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/academic/assignments/{id}/completion", assignment.getId())
                        .header("Authorization", "Bearer portal-test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void studentCanReadAllPortalViews() throws Exception {
        Classroom room = new Classroom();
        room.setRoomNumber(52);
        room.setName("Portal test room 2");
        room = classrooms.save(room);

        StudentGroup group = new StudentGroup();
        group.setName("Portal test group 2");
        group.setAcademicYear("2026-2027");
        group = groups.save(group);

        StudentGroup otherGroup = new StudentGroup();
        otherGroup.setName("Portal test group 2 other");
        otherGroup.setAcademicYear("2026-2027");
        otherGroup = groups.save(otherGroup);

        Subject subject = new Subject();
        subject.setName("Portal Mathematics 2");
        subject = subjects.save(subject);

        Teacher teacher = new Teacher();
        teacher.setFirstName("Portal");
        teacher.setLastName("Teacher Two");
        teacher.setEmail("portal-teacher-two@example.test");
        teacher.setClassroom(room);
        teacher.getSubjects().add(subject);
        teacher = teachers.save(teacher);

        Student student = saveStudent("PORTAL-OWN-2", group, room);
        Student otherStudent = saveStudent("PORTAL-OTHER-2", otherGroup, room);

        CourseOffering offering = new CourseOffering();
        offering.setStudentGroup(group);
        offering.setSubject(subject);
        offering.setTeacher(teacher);
        offering.setClassroom(room);
        offering.setDayOfWeek(java.time.DayOfWeek.TUESDAY);
        offering.setStartTime(java.time.LocalTime.of(9, 0));
        offering.setEndTime(java.time.LocalTime.of(10, 0));
        offering.setTerm("Term 1");
        offering = offerings.save(offering);

        Assignment assignment = new Assignment();
        assignment.setCourseOffering(offering);
        assignment.setTitle("Portal assignment 2");
        assignment.setDescription("Complete the practice questions");
        assignment.setDueDate(java.time.LocalDate.now().plusDays(5));
        assignments.save(assignment);

        Exam exam = new Exam();
        exam.setTitle("Portal exam 2");
        exam.setExamDate(java.time.LocalDate.now().plusDays(2));
        exam.setStatus(ExamStatus.MARKED);
        exam.setStudent(student);
        exam.setTeacher(teacher);
        exam.setCourseOffering(offering);
        exams.save(exam);

        Grade grade = new Grade();
        grade.setExam(exam);
        grade.setSubjectName(subject.getName());
        grade.setMarks(87);
        grade.setGradedDate(java.time.LocalDate.now());
        grades.save(grade);

        UserAccount account = new UserAccount();
        account.setUsername("portal-test-student-2");
        account.setPasswordHash(passwords.encode("not-used-in-this-test"));
        account.setRole(UserRole.STUDENT);
        account.setStudent(student);
        account = users.save(account);

        AttendanceRecord attendanceRecord = new AttendanceRecord();
        attendanceRecord.setStudent(student);
        attendanceRecord.setAttendanceDate(java.time.LocalDate.now());
        attendanceRecord.setStatus(AttendanceStatus.PRESENT);
        attendanceRecord.setMarkedBy(account);
        attendance.save(attendanceRecord);

        AuthSession session = new AuthSession();
        session.setUser(account);
        session.setTokenHash(tokens.hash("portal-test-token-2"));
        session.setExpiresAt(java.time.Instant.now().plusSeconds(1800));
        sessions.save(session);

        mockMvc.perform(get("/api/academic/me")
                .header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses", hasSize(1)))
                .andExpect(jsonPath("$.exams", hasSize(1)))
                .andExpect(jsonPath("$.transcript", hasSize(1)))
                .andExpect(jsonPath("$.assignments", hasSize(1)))
                .andExpect(jsonPath("$.attendance", hasSize(1)));

        mockMvc.perform(get("/api/exams/me").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/grades/me").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/attendance/me").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/students/me").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.regNumber").value("PORTAL-OWN-2"));

        mockMvc.perform(get("/api/dashboard/summary").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/academic/offerings").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/academic/groups").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/academic/assignments").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/exams/all").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/grades/all").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/attendance").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/exams/by-status").param("status", "MARKED").header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/students/{id}", student.getId()).header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/students/{id}", otherStudent.getId())
                        .header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/grades/student/{regNumber}", "PORTAL-OTHER-2")
                        .header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/grades/student/{regNumber}", "PORTAL-OWN-2")
                        .header("Authorization", "Bearer portal-test-token-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private Student saveStudent(String registration, StudentGroup group, Classroom room) {
        Student student = new Student();
        student.setFirstName("Portal");
        student.setLastName(registration.endsWith("OWN") ? "Owner" : "Other");
        student.setRegNumber(registration);
        student.setGuardianPhone("0000000000");
        student.setGroup(group);
        student.setClassroom(room);
        return students.save(student);
    }
}
