package com.qcu.enrollment.dto;
import lombok.*;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class EnrollmentResponseDto {
    String enrollmentId; String studentId; String courseCode;
    String courseName; String status; String message;
}
