package com.qcu.enrollment.model;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
@Entity
@Table(name = "grades")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Grade {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "grade_id")
    private UUID gradeId;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false, unique = true)
    private Enrollment enrollment;
    @Column(name = "prelim_score", precision = 5, scale = 2)
    private BigDecimal prelimScore;
    @Column(name = "midterm_score", precision = 5, scale = 2)
    private BigDecimal midtermScore;
    @Column(name = "final_score", precision = 5, scale = 2)
    private BigDecimal finalScore;
    @Column(name = "final_grade", precision = 4, scale = 2)
    private BigDecimal finalGrade;
    @Column(name = "remarks", length = 20)
    private String remarks;
    @Column(name = "submitted_at", updatable = false)
    private OffsetDateTime submittedAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
}
