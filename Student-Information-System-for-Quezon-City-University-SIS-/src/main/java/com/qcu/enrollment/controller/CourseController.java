package com.qcu.enrollment.controller;

import com.qcu.enrollment.dto.*;
import com.qcu.enrollment.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CourseController  –  REST endpoints for /api/courses/**
 *
 * ENDPOINT MAP:
 * ─────────────────────────────────────────────────────────────
 *  GET    /api/courses               → listCourses()        (course-selection.html)
 *         ?dept=BSIT                 → filtered by department
 *
 *  GET    /api/courses/{code}        → getCourse()
 *
 *  POST   /api/courses/{code}/enroll → enrollStudent()      (enrollCourse button)
 *         Body: { studentId: "UQ-2025001" }
 *
 *  DELETE /api/courses/{code}/enroll → dropCourse()
 *         ?studentId=UQ-2025001
 */
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5500", "http://127.0.0.1:5500"})
public class CourseController {

    private final CourseService courseService;

    // ── GET /api/courses  (all active, optional dept filter) ──────
    @GetMapping
    public ResponseEntity<List<CourseDto>> listCourses(
            @RequestParam(required = false) String dept) {
        return ResponseEntity.ok(courseService.findAll(dept));
    }

    // ── GET /api/courses/{code} ────────────────────────────────────
    @GetMapping("/{code}")
    public ResponseEntity<CourseDto> getCourse(@PathVariable String code) {
        return ResponseEntity.ok(courseService.findByCode(code));
    }

    // ── POST /api/courses/{code}/enroll ────────────────────────────
    //  Replaces in course-selection.html:
    //    courses[idx].slots--;  saveCourses(courses);
    //  With:
    //    fetch(`/api/courses/${courseCode}/enroll`, {
    //      method: 'POST',
    //      headers: { 'Content-Type': 'application/json' },
    //      body: JSON.stringify({ studentId })
    //    })
    @PostMapping("/{code}/enroll")
    public ResponseEntity<EnrollmentResponseDto> enrollStudent(
            @PathVariable String code,
            @Valid @RequestBody EnrollRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(courseService.enrollStudent(code, request.getStudentId()));
    }

    // ── DELETE /api/courses/{code}/enroll?studentId= ───────────────
    @DeleteMapping("/{code}/enroll")
    public ResponseEntity<Void> dropCourse(
            @PathVariable  String code,
            @RequestParam  String studentId) {
        courseService.dropStudent(code, studentId);
        return ResponseEntity.noContent().build();
    }
}
