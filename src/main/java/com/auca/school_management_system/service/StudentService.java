package com.auca.school_management_system.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.auca.school_management_system.entity.Student;
import com.auca.school_management_system.repository.ClassroomRepository;
import com.auca.school_management_system.repository.StudentRepository;
import com.auca.school_management_system.repository.TeacherRepository;
import com.auca.school_management_system.repository.StudentGroupRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final ClassroomRepository classroomRepository;
    private final StudentGroupRepository groupRepository;

    public StudentService(StudentRepository studentRepository, TeacherRepository teacherRepository,
            ClassroomRepository classroomRepository, StudentGroupRepository groupRepository) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.classroomRepository = classroomRepository;
        this.groupRepository = groupRepository;
    }

    public String save(Student student) {
        resolveClassroom(student);
        resolveGroup(student);
        studentRepository.save(student);
        return "Student saved successfully";
    }

    public List<Student> findAll() {
        return studentRepository.findAll();
    }

    public Optional<Student> findById(UUID id) {
        return studentRepository.findById(id);
    }

    public Optional<Student> update(UUID id, Student updatedStudent) {
        return studentRepository.findById(id).map(student -> {
            student.setFirstName(updatedStudent.getFirstName());
            student.setLastName(updatedStudent.getLastName());
            student.setRegNumber(updatedStudent.getRegNumber());
            student.setGuardianPhone(updatedStudent.getGuardianPhone());
            resolveClassroom(updatedStudent);
            student.setClassroom(updatedStudent.getClassroom());
            resolveGroup(updatedStudent);
            student.setGroup(updatedStudent.getGroup());
            return studentRepository.save(student);
        });
    }

    public String delete(UUID id) {
        if (!studentRepository.existsById(id)) {
            return "The student with that id does not exist";
        }

        studentRepository.deleteById(id);
        return "Student deleted successfully";
    }

    public List<Student> findByLastName(String lastName) {
        return studentRepository.findByLastNameIgnoreCaseOrderByFirstNameAsc(lastName);
    }

    public Optional<List<Student>> findByTeacher(UUID teacherId) {
        if (!teacherRepository.existsById(teacherId)) {
            return Optional.empty();
        }
        java.util.LinkedHashMap<UUID, Student> students = new java.util.LinkedHashMap<>();
        for (Student student : studentRepository.findDistinctByExamTeacherId(teacherId)) {
            students.put(student.getId(), student);
        }
        for (Student student : studentRepository.findDistinctByCourseOfferingTeacherId(teacherId)) {
            students.put(student.getId(), student);
        }
        return Optional.of(List.copyOf(students.values()));
    }

    private void resolveClassroom(Student student) {
        if (student.getClassroom() == null) {
            return;
        }
        if (student.getClassroom().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The student classroom needs an id");
        }
        student.setClassroom(classroomRepository.findById(student.getClassroom().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "The classroom for this student does not exist")));
    }

    private void resolveGroup(Student student) {
        if (student.getGroup() == null) return;
        if (student.getGroup().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The student group needs an id");
        }
        student.setGroup(groupRepository.findById(student.getGroup().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "The group for this student does not exist")));
    }
}
