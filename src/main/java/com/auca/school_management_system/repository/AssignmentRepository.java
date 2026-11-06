package com.auca.school_management_system.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.auca.school_management_system.entity.Assignment;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    @Query("select a from Assignment a where a.courseOffering.studentGroup.id = :groupId order by a.dueDate asc")
    List<Assignment> findForGroup(@Param("groupId") UUID groupId);
}
