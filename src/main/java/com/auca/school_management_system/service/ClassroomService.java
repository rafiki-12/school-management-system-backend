package com.auca.school_management_system.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.auca.school_management_system.entity.Classroom;
import com.auca.school_management_system.entity.ClassroomStatus;
import com.auca.school_management_system.repository.ClassroomRepository;
import com.auca.school_management_system.repository.TeacherRepository;

@Service
public class ClassroomService {

    public static final String CLASSROOM_NOT_FOUND_MESSAGE = "The classroom with that id does not exist";
    public static final String CLASSROOM_ASSIGNED_MESSAGE = "Cannot delete the classroom because it is assigned to a teacher";
    public static final String CLASSROOM_BOOKED_MESSAGE = "Cannot delete the classroom while it is booked or in use";
    public static final String BOOKING_IN_PROGRESS_MESSAGE = "A classroom booking in progress cannot be cancelled";
    public static final String NO_ACTIVE_BOOKING_MESSAGE = "There is no upcoming classroom booking to cancel";
    public static final String BOOKING_REQUIRED_MESSAGE = "Booking date, start time, and end time are required";
    public static final String BOOKING_TIME_INVALID_MESSAGE = "The end time must be later than the start time";
    public static final String BOOKING_PAST_MESSAGE = "A classroom booking must start in the future";
    public static final String CLASSROOM_NOT_FREE_MESSAGE = "This classroom is not free for a new booking";
    public static final String CLASSROOM_BOOKED_SUCCESS_MESSAGE = "Classroom booked successfully";

    private static final ZoneId SCHOOL_TIME_ZONE = ZoneId.of("Africa/Kigali");

    private final ClassroomRepository classroomRepository;
    private final TeacherRepository teacherRepository;

    public ClassroomService(ClassroomRepository classroomRepository, TeacherRepository teacherRepository) {
        this.classroomRepository = classroomRepository;
        this.teacherRepository = teacherRepository;
    }

    public String save(Classroom classroom) {
        classroom.setBookingDate(null);
        classroom.setStartTime(null);
        classroom.setEndTime(null);
        classroom.setStatus(ClassroomStatus.FREE);
        classroomRepository.save(classroom);
        return "Classroom saved successfully";
    }

    public List<Classroom> findAll() {
        List<Classroom> classrooms = classroomRepository.findAll();
        classrooms.forEach(classroom -> {
            if (refreshStatus(classroom)) {
                classroomRepository.save(classroom);
            }
        });
        return classrooms;
    }

    public Optional<Classroom> findById(UUID id) {
        Optional<Classroom> result = classroomRepository.findById(id);
        result.ifPresent(classroom -> {
            if (refreshStatus(classroom)) {
                classroomRepository.save(classroom);
            }
        });
        return result;
    }

    public Optional<Classroom> update(UUID id, Classroom updatedClassroom) {
        return classroomRepository.findById(id).map(classroom -> {
            classroom.setRoomNumber(updatedClassroom.getRoomNumber());
            classroom.setName(updatedClassroom.getName());
            classroom.setCapacity(updatedClassroom.getCapacity());
            return classroomRepository.save(classroom);
        });
    }

    public String book(UUID id, LocalDate bookingDate, LocalTime startTime, LocalTime endTime) {
        if (bookingDate == null || startTime == null || endTime == null) {
            return BOOKING_REQUIRED_MESSAGE;
        }
        if (!endTime.isAfter(startTime)) {
            return BOOKING_TIME_INVALID_MESSAGE;
        }

        LocalDateTime now = LocalDateTime.now(SCHOOL_TIME_ZONE);
        LocalDateTime bookingStart = bookingDate.atTime(startTime);
        if (bookingStart.isBefore(now)) {
            return BOOKING_PAST_MESSAGE;
        }

        Optional<Classroom> result = classroomRepository.findById(id);
        if (result.isEmpty()) {
            return CLASSROOM_NOT_FOUND_MESSAGE;
        }

        Classroom classroom = result.get();
        refreshStatus(classroom);
        if (classroom.getStatus() != ClassroomStatus.FREE) {
            classroomRepository.save(classroom);
            return CLASSROOM_NOT_FREE_MESSAGE;
        }

        classroom.setBookingDate(bookingDate);
        classroom.setStartTime(startTime);
        classroom.setEndTime(endTime);
        refreshStatus(classroom);
        classroomRepository.save(classroom);
        return CLASSROOM_BOOKED_SUCCESS_MESSAGE;
    }

    public String cancelBooking(UUID id) {
        Optional<Classroom> result = classroomRepository.findById(id);
        if (result.isEmpty()) {
            return CLASSROOM_NOT_FOUND_MESSAGE;
        }

        Classroom classroom = result.get();
        refreshStatus(classroom);
        if (classroom.getStatus() == ClassroomStatus.TAKEN) {
            classroomRepository.save(classroom);
            return BOOKING_IN_PROGRESS_MESSAGE;
        }
        if (classroom.getStatus() != ClassroomStatus.BOOKED) {
            classroomRepository.save(classroom);
            return NO_ACTIVE_BOOKING_MESSAGE;
        }

        classroom.setBookingDate(null);
        classroom.setStartTime(null);
        classroom.setEndTime(null);
        classroom.setStatus(ClassroomStatus.FREE);
        classroomRepository.save(classroom);
        return "Classroom booking cancelled successfully";
    }

    public String delete(UUID id) {
        var result = classroomRepository.findById(id);
        if (result.isEmpty()) {
            return CLASSROOM_NOT_FOUND_MESSAGE;
        }
        Classroom classroom = result.get();
        if (refreshStatus(classroom)) {
            classroomRepository.save(classroom);
        }
        if (teacherRepository.existsByClassroom(classroom)) {
            return CLASSROOM_ASSIGNED_MESSAGE;
        }
        if (classroom.getStatus() != ClassroomStatus.FREE) {
            return CLASSROOM_BOOKED_MESSAGE;
        }
        classroomRepository.delete(classroom);
        return "Classroom deleted successfully";
    }

    public Optional<Classroom> findByRoomNumber(int roomNumber) {
        return classroomRepository.findByRoomNumber(roomNumber);
    }

    public List<Classroom> findFreeClassrooms() {
        refreshStatuses();
        return classroomRepository.findByStatusOrderByRoomNumberAsc(ClassroomStatus.FREE);
    }

    @Scheduled(fixedRate = 30_000)
    @Transactional
    public void refreshStatuses() {
        List<Classroom> classrooms = classroomRepository.findAll();
        for (Classroom classroom : classrooms) {
            if (refreshStatus(classroom)) {
                classroomRepository.save(classroom);
            }
        }
    }

    private boolean refreshStatus(Classroom classroom) {
        ClassroomStatus nextStatus = calculateStatus(classroom);
        if (classroom.getStatus() == nextStatus) {
            return false;
        }
        classroom.setStatus(nextStatus);
        return true;
    }

    private ClassroomStatus calculateStatus(Classroom classroom) {
        if (classroom.getBookingDate() == null
                || classroom.getStartTime() == null
                || classroom.getEndTime() == null) {
            return ClassroomStatus.FREE;
        }

        LocalDateTime now = LocalDateTime.now(SCHOOL_TIME_ZONE);
        LocalDateTime bookingStart = classroom.getBookingDate().atTime(classroom.getStartTime());
        LocalDateTime bookingEnd = classroom.getBookingDate().atTime(classroom.getEndTime());
        if (now.isBefore(bookingStart)) {
            return ClassroomStatus.BOOKED;
        }
        if (now.isBefore(bookingEnd)) {
            return ClassroomStatus.TAKEN;
        }
        return ClassroomStatus.FREE;
    }
}
