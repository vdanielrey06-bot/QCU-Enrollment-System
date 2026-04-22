package com.qcu.enrollment.dto;
import lombok.*;
import java.math.BigDecimal;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TranscriptRowDto {
    String courseCode; String courseName; Integer units; String schedule;
    String instructor; BigDecimal prelimScore; BigDecimal midtermScore;
    BigDecimal finalScore; BigDecimal finalGrade; String remarks;
}
