package com.qcu.enrollment.service;

import com.qcu.enrollment.dto.*;
import com.qcu.enrollment.exception.ResourceNotFoundException;
import com.qcu.enrollment.model.*;
import com.qcu.enrollment.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CourseService  –  business logic for course listing and enrollment.
 *
 * OPERATIONS:
 *   findAll()       → list courses (with optional dept filter)  [course-selection.html]
 *   findByCode()    → single course detail
 *   enrollStudent() → enroll a student in a course              [enrollCourse()]
 *   dropStudent()   → drop a student from a course              [future drop button]
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private static final String ACADEMIC_YEAR = "2025-2026";
    private static final String SEMESTER      = "1st Semester";

    private final CourseRepository     courseRepo;
    private final StudentRepository    studentRepo;
    private final EnrollmentRepository enrollmentRepo;

    // ════════════════════════════════════════════════════════════
    //  READ  –  list all active courses, optional dept filter
    //  Powering: course-selection.html → renderCourses()
    //            filter-course-dept dropdown
    //  Mapped to: GET /api/courses?dept=BSIT
    // ════════════════════════════════════════════════════════════
    public List<CourseDto> findAll(String dept) {
        List<Course> courses = (dept != null && !dept.isBlank())
            ? courseRepo.findByDepartmentDeptCodeAndIsActiveTrue(dept)
            : courseRepo.findByIsActiveTrue();

        return courses.stream().map(this::toCourseDto).collect(Collectors.toList());
    }

    // ════════════════════════════════════════════════════════════
    //  READ  –  single course
    //  Mapped to: GET /api/courses/{code}
    // ════════════════════════════════════════════════════════════
    public CourseDto findByCode(String code) {
        Course course = courseRepo.findById(code)
            .orElseThrow(() -> new ResourceNotFoundException("Course", "code", code));
        return toCourseDto(course);
    }

    // ════════════════════════════════════════════════════════════
    //  ENROLL STUDENT  –  core enrollment transaction
    //  Powering: course-selection.html → enrollCourse(idx)
    //            replaces: courses[idx].slots--; saveCourses(courses)
    //  Mapped to: POST /api/courses/{code}/enroll
    //
    //  Business rules (transactional – all-or-nothing):
    //   1. Course must exist and be active.
    //   2. Student must exist.
    //   3. No duplicate enrollment for same student/course/term.
    //   4. Course must have at least one available slot.
    //   5. Decrement availableSlots atomically (pessimistic lock).
    //   6. Increment student's totalUnits.
    // ════════════════════════════════════════════════════════════
    @Transactional
    public EnrollmentResponseDto enrollStudent(String courseCode, String studentId) {

        // Rule 1: course must exist and be active
        Course course = courseRepo.findByIdWithLock(courseCode)
            .orElseThrow(() -> new ResourceNotFoundException("Course", "code", courseCode));

        if (Boolean.FALSE.equals(course.getIsActive())) {
            throw new IllegalStateException("Course " + courseCode + " is no longer active.");
        }

        // Rule 2: student must exist
        Student student = studentRepo.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));

        // Rule 3: duplicate enrollment check
        boolean alreadyEnrolled = enrollmentRepo
            .existsByStudentStudentIdAndCourseCourseCodeAndAcademicYearAndSemester(
                studentId, courseCode, ACADEMIC_YEAR, SEMESTER);

        if (alreadyEnrolled) {
            throw new IllegalStateException(
                "Student " + studentId + " is already enrolled in " + courseCode
                + " for " + SEMESTER + " " + ACADEMIC_YEAR + ".");
        }

        // Rule 4: slot availability check (after lock, so the read is consistent)
        if (!course.hasAvailableSlots()) {
            throw new IllegalStateException(
                "No available slots for course " + courseCode + ".");
        }

        // Rule 5: decrement slot
        course.setAvailableSlots(course.getAvailableSlots() - 1);
        courseRepo.save(course);

        // Rule 6: increment student units
        student.setTotalUnits(student.getTotalUnits() + course.getUnits());
        studentRepo.save(student);

        // Create enrollment record
        Enrollment enrollment = Enrollment.builder()
            .student(student)
            .course(course)
            .academicYear(ACADEMIC_YEAR)
            .semester(SEMESTER)
            .status("Active")
            .build();

        Enrollment saved = enrollmentRepo.save(enrollment);

        return EnrollmentResponseDto.builder()
            .enrollmentId(saved.getEnrollmentId().toString())
            .studentId(studentId)
            .courseCode(courseCode)
            .courseName(course.getCourseName())
            .status("Active")
            .message("Successfully enrolled in " + course.getCourseName() + ".")
            .build();
    }

    // ════════════════════════════════════════════════════════════
    //  DROP STUDENT  –  removes enrollment and restores slot
    //  Mapped to: DELETE /api/courses/{code}/enroll?studentId=...
    //
    //  Business rules:
    //   1. Enrollment must exist and be Active.
    //   2. Mark enrollment as "Dropped" (soft delete, keeps history).
    //   3. Restore available slot.
    //   4. Decrement student's totalUnits.
    // ════════════════════════════════════════════════════════════
    @Transactional
    public void dropStudent(String courseCode, String studentId) {

        Enrollment enrollment = enrollmentRepo
            .findByStudentStudentIdAndCourseCourseCode(studentId, courseCode)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Enrollment", "student/course", studentId + "/" + courseCode));

        if (!"Active".equals(enrollment.getStatus())) {
            throw new IllegalStateException(
                "Enrollment is not active (current status: " + enrollment.getStatus() + ").");
        }

        // Soft-delete: mark as Dropped
        enrollment.setStatus("Dropped");
        enrollmentRepo.save(enrollment);

        // Restore slot
        Course course = courseRepo.findByIdWithLock(courseCode)
            .orElseThrow(() -> new ResourceNotFoundException("Course", "code", courseCode));
        course.setAvailableSlots(Math.min(
            course.getAvailableSlots() + 1,
            course.getMaxSlots()
        ));
        courseRepo.save(course);

        // Reduce student's unit load
        Student student = studentRepo.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student", "id", studentId));
        student.setTotalUnits(Math.max(0, student.getTotalUnits() - course.getUnits()));
        studentRepo.save(student);
    }

    // ════════════════════════════════════════════════════════════
    //  PRIVATE MAPPER
    // ════════════════════════════════════════════════════════════
    private CourseDto toCourseDto(Course c) {
        return CourseDto.builder()
            .courseCode(c.getCourseCode())
            .courseName(c.getCourseName())
            .deptCode(c.getDepartment().getDeptCode())
            .units(c.getUnits())
            .maxSlots(c.getMaxSlots())
            .availableSlots(c.getAvailableSlots())
            .schedule(c.getSchedule())
            .instructor(c.getInstructor())
            .build();
    }
}
