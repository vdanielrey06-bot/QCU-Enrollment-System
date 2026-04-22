package com.qcu.enrollment.service;

import com.qcu.enrollment.dto.*;
import com.qcu.enrollment.exception.ResourceNotFoundException;
import com.qcu.enrollment.model.*;
import com.qcu.enrollment.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * StudentService  –  business logic layer for all student operations.
 *
 * OPERATIONS:
 *   findAll()          → paginated list with filters   (enrollment-list.html)
 *   findById()         → single student detail         (viewStudent modal)
 *   create()           → register new student          (register-student.html)
 *   update()           → partial update of profile     (future edit form)
 *   delete()           → remove student                (removeStudent button)
 *   getTranscript()    → grades + subjects              (student-portal grades/COR)
 *   getAttendanceSummary() → per-course attendance     (student-portal attendance)
 *   getDashboardStats()→ all stat cards + dept table   (dashboard.html)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // all reads are read-only; writes override below
public class StudentService {

    private final StudentRepository    studentRepo;
    private final DepartmentRepository deptRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final AttendanceRepository attendanceRepo;
    private final CourseRepository     courseRepo;

    // ════════════════════════════════════════════════════════════
    //  READ  –  paginated list with optional filters
    //  Powering: enrollment-list.html → renderTable()
    //  Mapped to: GET /api/students?dept=&year=&status=&q=
    // ════════════════════════════════════════════════════════════
    public Page<StudentSummaryDto> findAll(
            String dept, String year, String status, String q, Pageable pageable) {

        // Treat empty strings as null so the JPQL "IS NULL" branch is triggered
        String deptParam   = (dept   != null && dept.isBlank())   ? null : dept;
        String yearParam   = (year   != null && year.isBlank())   ? null : year;
        String statusParam = (status != null && status.isBlank()) ? null : status;
        String qParam      = (q      != null && q.isBlank())      ? null : q;

        return studentRepo
            .findWithFilters(deptParam, yearParam, statusParam, qParam, pageable)
            .map(this::toSummaryDto);
    }

    // ════════════════════════════════════════════════════════════
    //  READ  –  single student
    //  Powering: enrollment-list.html → viewStudent(id) modal
    //  Mapped to: GET /api/students/{id}
    // ════════════════════════════════════════════════════════════
    public StudentDetailDto findById(String id) {
        Student student = studentRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Student", "id", id));
        return toDetailDto(student);
    }

    // ════════════════════════════════════════════════════════════
    //  CREATE  –  register a new student
    //  Powering: register-student.html → submitRegistration()
    //  Mapped to: POST /api/students
    //
    //  Business rules:
    //   1. Department must exist.
    //   2. Email must be unique.
    //   3. Student ID generated as "UQ-{2025000 + count + 1}".
    //      For a real system, use a DB sequence or UUID instead.
    // ════════════════════════════════════════════════════════════
    @Transactional
    public StudentDetailDto create(CreateStudentRequest req) {

        // Rule 1: department must exist
        Department dept = deptRepo.findById(req.getDeptCode())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Department", "code", req.getDeptCode()));

        // Rule 2: duplicate email check
        if (studentRepo.existsByEmail(req.getEmail())) {
            throw new IllegalArgumentException(
                "A student with email '" + req.getEmail() + "' is already registered.");
        }

        // Rule 3: generate student ID
        long count = studentRepo.count();
        String newId = "UQ-" + (2025000L + count + 1);

        Student student = Student.builder()
            .studentId(newId)
            .firstName(req.getFirstName())
            .lastName(req.getLastName())
            .middleName(req.getMiddleName())
            .dateOfBirth(req.getDateOfBirth())
            .email(req.getEmail())
            .contactNumber(req.getContactNumber())
            .address(req.getAddress())
            .department(dept)
            .yearLevel(req.getYearLevel())
            .scholarship(req.getScholarship() != null ? req.getScholarship() : "None")
            .studentType(req.getStudentType() != null ? req.getStudentType() : "Regular")
            .enrollmentStatus("Enrolled")
            .totalUnits(0)
            .guardianName(req.getGuardianName())
            .guardianRelation(req.getGuardianRelation())
            .guardianContact(req.getGuardianContact())
            .build();

        return toDetailDto(studentRepo.save(student));
    }

    // ════════════════════════════════════════════════════════════
    //  UPDATE  –  partial profile update (patch semantics)
    //  Only non-null fields in the request are applied.
    //  Mapped to: PUT /api/students/{id}
    //
    //  Business rules:
    //   1. Student must exist.
    //   2. Department change only allowed if new dept exists.
    //   3. Null fields in request are left unchanged.
    // ════════════════════════════════════════════════════════════
    @Transactional
    public StudentDetailDto update(String id, UpdateStudentRequest req) {

        Student s = studentRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Student", "id", id));

        // Apply only provided fields (patch pattern)
        if (req.getFirstName()        != null) s.setFirstName(req.getFirstName());
        if (req.getLastName()         != null) s.setLastName(req.getLastName());
        if (req.getMiddleName()       != null) s.setMiddleName(req.getMiddleName());
        if (req.getContactNumber()    != null) s.setContactNumber(req.getContactNumber());
        if (req.getAddress()          != null) s.setAddress(req.getAddress());
        if (req.getYearLevel()        != null) s.setYearLevel(req.getYearLevel());
        if (req.getScholarship()      != null) s.setScholarship(req.getScholarship());
        if (req.getStudentType()      != null) s.setStudentType(req.getStudentType());
        if (req.getEnrollmentStatus() != null) s.setEnrollmentStatus(req.getEnrollmentStatus());
        if (req.getGuardianName()     != null) s.setGuardianName(req.getGuardianName());
        if (req.getGuardianRelation() != null) s.setGuardianRelation(req.getGuardianRelation());
        if (req.getGuardianContact()  != null) s.setGuardianContact(req.getGuardianContact());

        if (req.getDeptCode() != null) {
            Department dept = deptRepo.findById(req.getDeptCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Department", "code", req.getDeptCode()));
            s.setDepartment(dept);
        }

        return toDetailDto(studentRepo.save(s));
    }

    // ════════════════════════════════════════════════════════════
    //  DELETE  –  remove student
    //  Powering: enrollment-list.html → removeStudent(id)
    //  Mapped to: DELETE /api/students/{id}
    //
    //  Note: CASCADE ALL on enrollments means all linked enrollments,
    //        attendance, and grades are also deleted automatically.
    // ════════════════════════════════════════════════════════════
    @Transactional
    public void delete(String id) {
        if (!studentRepo.existsById(id)) {
            throw new ResourceNotFoundException("Student", "id", id);
        }
        studentRepo.deleteById(id);
    }

    // ════════════════════════════════════════════════════════════
    //  TRANSCRIPT  –  grades and subjects
    //  Powering: student-portal.html → section-grades, section-cor
    //  Mapped to: GET /api/students/{id}/transcript
    // ════════════════════════════════════════════════════════════
    public List<TranscriptRowDto> getTranscript(String studentId) {
        // Validates existence first – throws 404 if not found
        if (!studentRepo.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", "id", studentId);
        }
        return enrollmentRepo.findTranscriptByStudentId(studentId);
    }

    // ════════════════════════════════════════════════════════════
    //  ATTENDANCE  –  per-course attendance summary
    //  Powering: student-portal.html → section-attendance
    //  Mapped to: GET /api/students/{id}/attendance
    // ════════════════════════════════════════════════════════════
    public List<AttendanceSummaryDto> getAttendanceSummary(String studentId) {
        if (!studentRepo.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", "id", studentId);
        }
        return attendanceRepo.findSummaryByStudentId(studentId);
    }

    // ════════════════════════════════════════════════════════════
    //  DASHBOARD STATS  –  all stat cards + department summary table
    //  Powering: dashboard.html → stat-total, stat-slots, stat-avg,
    //                             dept-table-body
    //  Mapped to: GET /api/students/stats
    // ════════════════════════════════════════════════════════════
    public DashboardStatsDto getDashboardStats() {
        long   total     = studentRepo.countByEnrollmentStatus("Enrolled");
        long   courses   = courseRepo.count();
        long   slotsLeft = courseRepo.sumAvailableSlots();
        double avgUnits  = studentRepo.avgTotalUnits();

        List<DashboardStatsDto.DeptSummaryDto> deptSummaries =
            deptRepo.findAll().stream().map(dept -> {
                long enrolled    = studentRepo.countByDeptCodeAndEnrollmentStatus(
                                       dept.getDeptCode(), "Enrolled");
                long deptCourses = courseRepo.countByDepartmentDeptCode(dept.getDeptCode());
                long slots       = courseRepo.sumAvailableSlotsByDeptCode(dept.getDeptCode());
                int  fillRate    = deptCourses == 0 ? 0
                    : (int) Math.min(100,
                        Math.round((enrolled / (double)(deptCourses * 10)) * 100));

                return DashboardStatsDto.DeptSummaryDto.builder()
                    .deptCode(dept.getDeptCode())
                    .deptName(dept.getDeptName())
                    .enrolledCount(enrolled)
                    .courseCount(deptCourses)
                    .totalSlotsLeft(slots)
                    .fillRatePct(fillRate)
                    .build();
            }).collect(Collectors.toList());

        return DashboardStatsDto.builder()
            .totalEnrolled(total)
            .totalCourses(courses)
            .totalSlotsLeft(slotsLeft)
            .avgUnitsPerStudent(avgUnits)
            .deptSummaries(deptSummaries)
            .build();
    }

    // ════════════════════════════════════════════════════════════
    //  PRIVATE MAPPERS  –  Entity → DTO
    // ════════════════════════════════════════════════════════════
    private StudentSummaryDto toSummaryDto(Student s) {
        return StudentSummaryDto.builder()
            .studentId(s.getStudentId())
            .firstName(s.getFirstName())
            .lastName(s.getLastName())
            .middleName(s.getMiddleName())
            .email(s.getEmail())
            .deptCode(s.getDepartment().getDeptCode())
            .yearLevel(s.getYearLevel())
            .totalUnits(s.getTotalUnits())
            .enrollmentStatus(s.getEnrollmentStatus())
            .enrolledDate(s.getEnrolledDate())
            .build();
    }

    private StudentDetailDto toDetailDto(Student s) {
        return StudentDetailDto.builder()
            .studentId(s.getStudentId())
            .firstName(s.getFirstName())
            .lastName(s.getLastName())
            .middleName(s.getMiddleName())
            .dateOfBirth(s.getDateOfBirth())
            .email(s.getEmail())
            .contactNumber(s.getContactNumber())
            .address(s.getAddress())
            .deptCode(s.getDepartment().getDeptCode())
            .deptName(s.getDepartment().getDeptName())
            .yearLevel(s.getYearLevel())
            .scholarship(s.getScholarship())
            .studentType(s.getStudentType())
            .enrollmentStatus(s.getEnrollmentStatus())
            .totalUnits(s.getTotalUnits())
            .guardianName(s.getGuardianName())
            .guardianRelation(s.getGuardianRelation())
            .guardianContact(s.getGuardianContact())
            .enrolledDate(s.getEnrolledDate())
            .build();
    }
}
