package com.qcu.enrollment.controller;

import com.qcu.enrollment.dto.*;
import com.qcu.enrollment.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * StudentController  –  REST endpoints for /api/students/**
 *
 * ENDPOINT MAP  (mirrors shared.js fetch() calls):
 * ─────────────────────────────────────────────────────────────
 *  GET    /api/students               → getAllStudents()
 *         ?dept=BSIT&year=2nd+Year    → filtered list (enrollment-list.html)
 *         &status=Enrolled&q=Santos
 *         &page=0&size=20
 *
 *  GET    /api/students/{id}          → getStudentById()  (viewStudent modal)
 *
 *  POST   /api/students               → createStudent()   (register-student.html)
 *         Body: CreateStudentRequest
 *
 *  PUT    /api/students/{id}          → updateStudent()   (edit form)
 *         Body: UpdateStudentRequest
 *
 *  DELETE /api/students/{id}          → deleteStudent()   (removeStudent button)
 *
 *  GET    /api/students/{id}/transcript   → getTranscript()   (student-portal grades/COR)
 *  GET    /api/students/{id}/attendance   → getAttendance()   (student-portal attendance)
 *  GET    /api/students/stats             → getDashboardStats() (dashboard.html)
 */
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5500", "http://127.0.0.1:5500"})
public class StudentController {

    private final StudentService studentService;

    // ── GET /api/students  (with optional filters + pagination) ───
    @GetMapping
    public ResponseEntity<Page<StudentSummaryDto>> getAllStudents(
            @RequestParam(required = false)              String dept,
            @RequestParam(required = false)              String year,
            @RequestParam(required = false)              String status,
            @RequestParam(required = false)              String q,
            @RequestParam(defaultValue = "0")            int    page,
            @RequestParam(defaultValue = "100")          int    size,
            @RequestParam(defaultValue = "lastName")     String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        return ResponseEntity.ok(studentService.findAll(dept, year, status, q, pageable));
    }

    // ── GET /api/students/stats  (must come BEFORE /{id}) ────────
    //   If this route were placed after /{id}, Spring would try
    //   to resolve "stats" as a student ID and get a 404.
    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDto> getDashboardStats() {
        return ResponseEntity.ok(studentService.getDashboardStats());
    }

    // ── GET /api/students/{id} ─────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<StudentDetailDto> getStudentById(@PathVariable String id) {
        return ResponseEntity.ok(studentService.findById(id));
    }

    // ── POST /api/students  (register new student) ────────────────
    @PostMapping
    public ResponseEntity<StudentDetailDto> createStudent(
            @Valid @RequestBody CreateStudentRequest request) {
        StudentDetailDto created = studentService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ── PUT /api/students/{id}  (update student profile) ──────────
    @PutMapping("/{id}")
    public ResponseEntity<StudentDetailDto> updateStudent(
            @PathVariable String id,
            @Valid @RequestBody UpdateStudentRequest request) {
        return ResponseEntity.ok(studentService.update(id, request));
    }

    // ── DELETE /api/students/{id}  (remove student) ───────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteStudent(@PathVariable String id) {
        studentService.delete(id);
        return ResponseEntity.ok(Map.of(
            "message", "Student " + id + " removed successfully."));
    }

    // ── GET /api/students/{id}/transcript ─────────────────────────
    @GetMapping("/{id}/transcript")
    public ResponseEntity<List<TranscriptRowDto>> getTranscript(@PathVariable String id) {
        return ResponseEntity.ok(studentService.getTranscript(id));
    }

    // ── GET /api/students/{id}/attendance ─────────────────────────
    @GetMapping("/{id}/attendance")
    public ResponseEntity<List<AttendanceSummaryDto>> getAttendance(@PathVariable String id) {
        return ResponseEntity.ok(studentService.getAttendanceSummary(id));
    }
}
