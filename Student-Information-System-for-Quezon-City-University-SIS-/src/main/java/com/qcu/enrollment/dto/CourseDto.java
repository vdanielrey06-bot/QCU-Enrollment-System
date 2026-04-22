package com.qcu.enrollment.dto;
import lombok.*;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CourseDto {
    String courseCode; String courseName; String deptCode;
    Integer units; Integer maxSlots; Integer availableSlots;
    String schedule; String instructor;
}
