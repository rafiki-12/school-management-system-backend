package com.auca.school_management_system.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.auca.school_management_system.entity.CourseOffering;

public interface CourseOfferingRepository extends JpaRepository<CourseOffering, UUID> {
    List<CourseOffering> findByStudentGroupId(UUID groupId);
    List<CourseOffering> findByTeacherId(UUID teacherId);
    boolean existsByTeacherIdAndStudentGroupId(UUID teacherId, UUID studentGroupId);
}
