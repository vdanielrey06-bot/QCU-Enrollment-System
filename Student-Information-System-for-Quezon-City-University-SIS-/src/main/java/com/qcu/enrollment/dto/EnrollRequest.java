package com.qcu.enrollment.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
@Data @NoArgsConstructor @AllArgsConstructor
public class EnrollRequest {
    @NotBlank(message = "studentId is required") String studentId;
}
