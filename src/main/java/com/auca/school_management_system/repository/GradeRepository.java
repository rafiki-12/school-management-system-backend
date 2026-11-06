package com.auca.school_management_system.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.auca.school_management_system.entity.Grade;

public interface GradeRepository extends JpaRepository<Grade, UUID> {

    @Query("""
            select g from Grade g
            where g.exam.student.regNumber = :regNumber
            order by g.gradedDate desc
            """)
    List<Grade> findByStudentRegNumber(@Param("regNumber") String regNumber);

    @Query("""
            select g from Grade g
            where g.exam.student.regNumber = :regNumber
              and g.exam.teacher.id = :teacherId
            order by g.gradedDate desc
            """)
    List<Grade> findByStudentRegNumberAndTeacherId(
            @Param("regNumber") String regNumber, @Param("teacherId") UUID teacherId);

    List<Grade> findByExamStudentIdOrderByGradedDateDesc(UUID studentId);

    List<Grade> findAllByOrderByGradedDateDesc();

    List<Grade> findByExamTeacherIdOrderByGradedDateDesc(UUID teacherId);

    @Query("select g from Grade g where g.id = :id and g.exam.teacher.id = :teacherId")
    java.util.Optional<Grade> findByIdAndTeacherId(@Param("id") UUID id, @Param("teacherId") UUID teacherId);

    boolean existsByExamId(UUID examId);
}
