package com.qcu.enrollment.repository;
import com.qcu.enrollment.model.Course;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
@Repository
public interface CourseRepository extends JpaRepository<Course, String> {
    List<Course> findByDepartmentDeptCodeAndIsActiveTrue(String deptCode);
    List<Course> findByIsActiveTrue();
    @Query("SELECT COALESCE(SUM(c.availableSlots), 0) FROM Course c WHERE c.isActive = true")
    long sumAvailableSlots();
    @Query("SELECT COALESCE(SUM(c.availableSlots), 0) FROM Course c WHERE c.department.deptCode = :deptCode AND c.isActive = true")
    long sumAvailableSlotsByDeptCode(@Param("deptCode") String deptCode);
    long countByDepartmentDeptCode(String deptCode);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Course c WHERE c.courseCode = :code")
    Optional<Course> findByIdWithLock(@Param("code") String code);
}
