package com.qcu.enrollment.dto;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
@Data @NoArgsConstructor @AllArgsConstructor
public class CreateStudentRequest {
    @NotBlank(message = "First name is required") String firstName;
    @NotBlank(message = "Last name is required") String lastName;
    String middleName; LocalDate dateOfBirth;
    @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email;
    String contactNumber; String address;
    @NotBlank(message = "Department code is required") String deptCode;
    @NotBlank(message = "Year level is required") String yearLevel;
    String scholarship; String studentType;
    String guardianName; String guardianRelation; String guardianContact;
}
