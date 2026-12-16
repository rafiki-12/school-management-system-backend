package com.auca.school_management_system.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.auca.school_management_system.dto.AcademicRequests;
import com.auca.school_management_system.dto.StudentAcademicView;
import com.auca.school_management_system.entity.Assignment;
import com.auca.school_management_system.entity.CourseOffering;
import com.auca.school_management_system.entity.StudentGroup;
import com.auca.school_management_system.security.UserPrincipal;
import com.auca.school_management_system.service.AcademicService;

@RestController
@RequestMapping("/api/academic")
public class AcademicController {
    private final AcademicService academic;

    public AcademicController(AcademicService academic) { this.academic = academic; }

    @GetMapping("/me")
    public StudentAcademicView myAcademicRecord(@AuthenticationPrincipal UserPrincipal principal) {
        return academic.forStudent(principal);
    }

    @GetMapping("/groups")
    public List<StudentGroup> groups(@AuthenticationPrincipal UserPrincipal principal) {
        return academic.listGroupsFor(principal);
    }

    @PostMapping("/groups")
    public ResponseEntity<StudentGroup> createGroup(@RequestBody AcademicRequests.Group request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academic.createGroup(request));
    }

    @GetMapping("/offerings")
    public List<CourseOffering> offerings(@AuthenticationPrincipal UserPrincipal principal) {
        return academic.listOfferingsFor(principal);
    }

    @PostMapping("/offerings")
    public ResponseEntity<CourseOffering> createOffering(@RequestBody AcademicRequests.Offering request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academic.createOffering(request));
    }

    @GetMapping("/assignments")
    public List<Assignment> assignments(@AuthenticationPrincipal UserPrincipal principal) {
        return academic.listAssignmentsFor(principal);
    }

    @PostMapping("/assignments")
    public ResponseEntity<Assignment> createAssignment(@RequestBody AcademicRequests.Assignment request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academic.createAssignment(request));
    }

    @PutMapping("/assignments/{id}/completion")
    public StudentAcademicView.Assignment setCompletion(@PathVariable UUID id,
            @RequestBody AcademicRequests.Completion request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return academic.updateCompletion(id, request.completed(), principal);
    }
}
