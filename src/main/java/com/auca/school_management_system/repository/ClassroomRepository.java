package com.auca.school_management_system.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.auca.school_management_system.entity.Classroom;
import com.auca.school_management_system.entity.ClassroomStatus;
import java.util.List;
import java.util.Optional;

public interface ClassroomRepository extends JpaRepository<Classroom, UUID> {

    Optional<Classroom> findByRoomNumber(int roomNumber);

    List<Classroom> findByStatusOrderByRoomNumberAsc(ClassroomStatus status);
}
