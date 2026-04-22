package com.qcu.enrollment.dto;
import lombok.*;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AttendanceSummaryDto {
    String courseCode; String courseName;
    Long presentCount; Long absentCount; Long lateCount; String standing;
}
