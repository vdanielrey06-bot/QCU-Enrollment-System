package com.qcu.enrollment.dto;
import lombok.*;
import java.util.List;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardStatsDto {
    Long totalEnrolled; Long totalCourses; Long totalSlotsLeft; Double avgUnitsPerStudent;
    List<DeptSummaryDto> deptSummaries;
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DeptSummaryDto {
        String deptCode; String deptName; Long enrolledCount;
        Long courseCount; Long totalSlotsLeft; Integer fillRatePct;
    }
}
