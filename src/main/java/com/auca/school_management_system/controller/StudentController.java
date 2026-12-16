package com.auca.school_management_system.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.service.StudentService;
import com.auca.school_management_system.security.UserPrincipal;
import com.auca.school_management_system.entity.UserRole;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping("/save")
    public ResponseEntity<String> save(@RequestBody Student student) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.save(student));
    }

    @GetMapping("/all")
    public List<Student> findAll() {
        return studentService.findAll();
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal.studentId() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("This account is not linked to a student");
        }
        return studentService.findById(principal.studentId())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("The student record for this account does not exist"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT && !principal.studentId().equals(id)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Students can only view their own profile");
        }
        var result = studentService.findById(id);
        if (result.isPresent()) {
            return ResponseEntity.ok(result.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The student with that id does not exist");
        }
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @RequestBody Student student) {
        var result = studentService.update(id, student);
        if (result.isPresent()) {
            return ResponseEntity.ok(result.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The student with that id does not exist");
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable UUID id) {
        String message = studentService.delete(id);
        if (message.equals("The student with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @GetMapping("/by-last-name")
    public List<Student> findByLastName(@RequestParam String lastName) {
        return studentService.findByLastName(lastName);
    }

    @GetMapping("/of-teacher/{teacherId}")
    public ResponseEntity<?> findByTeacher(@PathVariable UUID teacherId,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal.role() == UserRole.TEACHER
                && (principal.teacherId() == null || !principal.teacherId().equals(teacherId))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Teachers can view students assigned to their own exams only");
        }
        var result = studentService.findByTeacher(teacherId);
        if (result.isPresent()) {
            return ResponseEntity.ok(result.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The teacher with that id does not exist");
        }
    }
}
