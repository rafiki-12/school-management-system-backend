package com.auca.school_management_system.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.auca.school_management_system.entity.StudentGroup;

public interface StudentGroupRepository extends JpaRepository<StudentGroup, UUID> {
    boolean existsByNameIgnoreCaseAndAcademicYearIgnoreCase(String name, String academicYear);
}
