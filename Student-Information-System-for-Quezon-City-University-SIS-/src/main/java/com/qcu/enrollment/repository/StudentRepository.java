package com.qcu.enrollment.repository;
import com.qcu.enrollment.model.Student;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
@Repository
public interface StudentRepository extends JpaRepository<Student, String> {
    @Query("""
        SELECT s FROM Student s JOIN FETCH s.department d
        WHERE (:dept IS NULL OR d.deptCode = :dept)
          AND (:year IS NULL OR s.yearLevel = :year)
          AND (:status IS NULL OR s.enrollmentStatus = :status)
          AND (:q IS NULL
               OR LOWER(CONCAT(s.firstName, ' ', s.lastName)) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(s.studentId) LIKE LOWER(CONCAT('%', :q, '%')))
        """)
    Page<Student> findWithFilters(@Param("dept") String dept, @Param("year") String year,
        @Param("status") String status, @Param("q") String q, Pageable pageable);
    long countByEnrollmentStatus(String status);
    @Query("SELECT COUNT(s) FROM Student s WHERE s.department.deptCode = :deptCode AND s.enrollmentStatus = :status")
    long countByDeptCodeAndEnrollmentStatus(@Param("deptCode") String deptCode, @Param("status") String status);
    @Query("SELECT COALESCE(AVG(s.totalUnits), 0.0) FROM Student s")
    double avgTotalUnits();
    boolean existsByEmail(String email);
}
