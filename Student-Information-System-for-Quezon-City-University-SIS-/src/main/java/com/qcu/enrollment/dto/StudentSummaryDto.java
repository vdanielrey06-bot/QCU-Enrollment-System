package com.qcu.enrollment.dto;
import lombok.*;
import java.time.LocalDate;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentSummaryDto {
    String studentId; String firstName; String lastName; String middleName;
    String email; String deptCode; String yearLevel; Integer totalUnits;
    String enrollmentStatus; LocalDate enrolledDate;
}
