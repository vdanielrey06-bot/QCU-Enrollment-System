package com.qcu.enrollment.repository;
import com.qcu.enrollment.dto.AttendanceSummaryDto;
import com.qcu.enrollment.model.Attendance;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;
@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {
    @Query("""
        SELECT new com.qcu.enrollment.dto.AttendanceSummaryDto(
            c.courseCode, c.courseName,
            SUM(CASE WHEN a.status = 'Present' THEN 1L ELSE 0L END),
            SUM(CASE WHEN a.status = 'Absent'  THEN 1L ELSE 0L END),
            SUM(CASE WHEN a.status = 'Late'    THEN 1L ELSE 0L END),
            'Good Standing')
        FROM Attendance a JOIN a.enrollment e JOIN e.course c
        WHERE e.student.studentId = :studentId
        GROUP BY c.courseCode, c.courseName ORDER BY c.courseCode
        """)
    List<AttendanceSummaryDto> findSummaryByStudentId(@Param("studentId") String studentId);
}
