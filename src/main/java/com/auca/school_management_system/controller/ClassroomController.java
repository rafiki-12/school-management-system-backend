package com.auca.school_management_system.controller;

import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.auca.school_management_system.entity.Classroom;
import com.auca.school_management_system.service.ClassroomService;

@RestController
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private static final String INVALID_CAPACITY_MESSAGE = "Capacity must be a positive whole number";

    private final ClassroomService classroomService;

    public ClassroomController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @PostMapping("/save")
    public ResponseEntity<String> save(@RequestBody Classroom classroom) {
        if (!hasValidCapacity(classroom)) {
            return ResponseEntity.badRequest().body(INVALID_CAPACITY_MESSAGE);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.save(classroom));
    }

    @GetMapping("/all")
    public List<Classroom> findAll() {
        return classroomService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable UUID id) {
        var result = classroomService.findById(id);
        if (result.isPresent()) {
            return ResponseEntity.ok(result.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The classroom with that id does not exist");
        }
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @RequestBody Classroom classroom) {
        if (!hasValidCapacity(classroom)) {
            return ResponseEntity.badRequest().body(INVALID_CAPACITY_MESSAGE);
        }
        var result = classroomService.update(id, classroom);
        if (result.isPresent()) {
            return ResponseEntity.ok(result.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("The classroom with that id does not exist");
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> delete(@PathVariable UUID id) {
        String message = classroomService.delete(id);
        if (message.equals(ClassroomService.CLASSROOM_NOT_FOUND_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        } else if (message.equals(ClassroomService.CLASSROOM_ASSIGNED_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else if (message.equals(ClassroomService.CLASSROOM_BOOKED_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        } else {
            return ResponseEntity.ok(message);
        }
    }

    @GetMapping("/free")
    public List<Classroom> findFree() {
        return classroomService.findFreeClassrooms();
    }

    @PostMapping("/{id}/book")
    public ResponseEntity<String> book(@PathVariable UUID id, @RequestBody BookingRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(ClassroomService.BOOKING_REQUIRED_MESSAGE);
        }

        String message = classroomService.book(
                id,
                request.bookingDate(),
                request.startTime(),
                request.endTime());

        if (message.equals(ClassroomService.CLASSROOM_NOT_FOUND_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        }
        if (message.equals(ClassroomService.CLASSROOM_NOT_FREE_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        }
        if (!message.equals(ClassroomService.CLASSROOM_BOOKED_SUCCESS_MESSAGE)) {
            return ResponseEntity.badRequest().body(message);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(message);
    }

    @DeleteMapping("/{id}/booking")
    public ResponseEntity<String> cancelBooking(@PathVariable UUID id) {
        String message = classroomService.cancelBooking(id);
        if (message.equals(ClassroomService.CLASSROOM_NOT_FOUND_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);
        }
        if (message.equals(ClassroomService.BOOKING_IN_PROGRESS_MESSAGE)
                || message.equals(ClassroomService.NO_ACTIVE_BOOKING_MESSAGE)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message);
        }
        return ResponseEntity.ok(message);
    }

    private boolean hasValidCapacity(Classroom classroom) {
        return classroom.getCapacity() != null && classroom.getCapacity() > 0;
    }

    public record BookingRequest(LocalDate bookingDate, LocalTime startTime, LocalTime endTime) {
    }
}
