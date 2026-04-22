package com.qcu.enrollment.repository;
import com.qcu.enrollment.dto.TranscriptRowDto;
import com.qcu.enrollment.model.Enrollment;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    @Query("""
        SELECT new com.qcu.enrollment.dto.TranscriptRowDto(
            c.courseCode, c.courseName, c.units, c.schedule, c.instructor,
            g.prelimScore, g.midtermScore, g.finalScore, g.finalGrade, g.remarks)
        FROM Enrollment e JOIN e.course c LEFT JOIN e.grade g
        WHERE e.student.studentId = :studentId AND e.status <> 'Dropped'
        ORDER BY c.courseCode
        """)
    List<TranscriptRowDto> findTranscriptByStudentId(@Param("studentId") String studentId);
    boolean existsByStudentStudentIdAndCourseCourseCodeAndAcademicYearAndSemester(
        String studentId, String courseCode, String academicYear, String semester);
    Optional<Enrollment> findByStudentStudentIdAndCourseCourseCode(String studentId, String courseCode);
}
