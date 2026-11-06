package com.auca.school_management_system.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.auca.school_management_system.entity.AssignmentSubmission;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, UUID> {
    Optional<AssignmentSubmission> findByStudentIdAndAssignmentId(UUID studentId, UUID assignmentId);
    List<AssignmentSubmission> findByStudentId(UUID studentId);
}
