package com.auca.school_management_system.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.auca.school_management_system.dto.CreateUserRequest;
import com.auca.school_management_system.dto.UserView;
import com.auca.school_management_system.entity.UserAccount;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.repository.AuthSessionRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserAccountService {
    private final UserAccountRepository users;
    private final StudentRepository students;
    private final TeacherRepository teachers;
    private final AuthSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserAccountRepository users, StudentRepository students,
            TeacherRepository teachers, AuthSessionRepository sessions, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.students = students;
        this.teachers = teachers;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserView> findAll() {
        return users.findAll().stream().map(UserView::from).toList();
    }

    @Transactional
    public UserView create(CreateUserRequest request) {
        String username = request.username().trim();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already in use");
        }

        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        switch (request.role()) {
            case ADMIN -> {
                if (request.studentId() != null || request.teacherId() != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Administrator accounts cannot be linked to a student or teacher");
                }
            }
            case STUDENT -> {
                if (request.studentId() == null || request.teacherId() != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "A student account must be linked to one student record");
                }
                var student = students.findById(request.studentId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "The student record does not exist"));
                if (users.existsByStudentId(student.getId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "That student already has a login account");
                }
                user.setStudent(student);
            }
            case TEACHER -> {
                if (request.teacherId() == null || request.studentId() != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "A teacher account must be linked to one teacher record");
                }
                var teacher = teachers.findById(request.teacherId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "The teacher record does not exist"));
                if (users.existsByTeacherId(teacher.getId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "That teacher already has a login account");
                }
                user.setTeacher(teacher);
            }
        }
        return UserView.from(users.save(user));
    }

    @Transactional
    public UserView setEnabled(UUID id, boolean enabled) {
        UserAccount user = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "The user does not exist"));
        if (!enabled && user.getRole() == UserRole.ADMIN && user.isEnabled()
                && users.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The last enabled administrator cannot be disabled");
        }
        user.setEnabled(enabled);
        UserAccount saved = users.save(user);
        if (!enabled) {
            sessions.deleteByUserId(id);
        }
        return UserView.from(saved);
    }
}
