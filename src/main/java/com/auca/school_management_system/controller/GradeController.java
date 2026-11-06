package com.auca.school_management_system.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.auca.school_management_system.entity.Grade;
import com.auca.school_management_system.service.GradeService;
import com.auca.school_management_system.security.UserPrincipal;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    private final GradeService gradeService;

    public GradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @PostMapping("/save")
    public ResponseEntity<String> save(@RequestParam UUID examId, @RequestBody Grade grade,
            @AuthenticationPrincipal UserPrincipal principal) {
        String message = gradeService.save(examId, grade, principal);
        if (message.equals("Grade saved successfully")) {
            return ResponseEntity.status(HttpStatus.CREATED).body(message);
        } else if (message.equals("The exam with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(message);
        }
    }

    @GetMapping("/student/{regNumber}")
    public List<Grade> findByStudent(@PathVariable String regNumber,
            @AuthenticationPrincipal UserPrincipal principal) {
        return gradeService.findByStudent(regNumber, principal);
    }

    @GetMapping("/me")
    public ResponseEntity<?> findForStudent(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal.studentId() == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("This account is not linked to a student");
        }
        return ResponseEntity.ok(gradeService.findForStudent(principal.studentId(), principal));
    }

    @GetMapping("/all")
    public List<Grade> findAll(@AuthenticationPrincipal UserPrincipal principal) {
        return gradeService.findAll(principal);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        String message = gradeService.delete(id, principal);
        if (message.equals("The grade with that id does not exist")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }
}
