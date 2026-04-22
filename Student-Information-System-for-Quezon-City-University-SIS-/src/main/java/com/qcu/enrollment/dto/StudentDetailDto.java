package com.qcu.enrollment.dto;
import lombok.*;
import java.time.LocalDate;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentDetailDto {
    String studentId; String firstName; String lastName; String middleName;
    LocalDate dateOfBirth; String email; String contactNumber; String address;
    String deptCode; String deptName; String yearLevel; String scholarship;
    String studentType; String enrollmentStatus; Integer totalUnits;
    String guardianName; String guardianRelation; String guardianContact;
    LocalDate enrolledDate;
}
