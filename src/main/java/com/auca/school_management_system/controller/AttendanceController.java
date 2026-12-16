package com.auca.school_management_system.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.auca.school_management_system.dto.AttendanceRequest;
import com.auca.school_management_system.dto.AttendanceView;
import com.auca.school_management_system.entity.UserRole;
import com.auca.school_management_system.security.UserPrincipal;
import com.auca.school_management_system.service.AttendanceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService attendance;

    public AttendanceController(AttendanceService attendance) {
        this.attendance = attendance;
    }

    @GetMapping
    public List<AttendanceView> findForStaff(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal UserPrincipal principal) {
        return attendance.findForStaff(date, principal);
    }

    @GetMapping("/me")
    public List<AttendanceView> findMine(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            return attendance.findForStudent(principal);
        }
        return attendance.findForStaff(date, principal);
    }

    @PostMapping
    public ResponseEntity<AttendanceView> mark(@Valid @RequestBody AttendanceRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendance.mark(request, principal));
    }

    @PutMapping("/{id}")
    public AttendanceView update(@PathVariable UUID id, @Valid @RequestBody AttendanceRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return attendance.update(id, request, principal);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        attendance.delete(id, principal);
        return ResponseEntity.noContent().build();
    }
}
