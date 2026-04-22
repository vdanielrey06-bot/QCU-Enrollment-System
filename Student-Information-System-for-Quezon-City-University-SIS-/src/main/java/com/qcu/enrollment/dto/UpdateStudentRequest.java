package com.qcu.enrollment.dto;
import lombok.*;
@Data @NoArgsConstructor @AllArgsConstructor
public class UpdateStudentRequest {
    String firstName; String lastName; String middleName; String contactNumber;
    String address; String deptCode; String yearLevel; String scholarship;
    String studentType; String enrollmentStatus;
    String guardianName; String guardianRelation; String guardianContact;
}
