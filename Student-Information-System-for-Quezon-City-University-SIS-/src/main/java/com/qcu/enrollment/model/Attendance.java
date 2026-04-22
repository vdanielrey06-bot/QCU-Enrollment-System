package com.qcu.enrollment.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
@Entity
@Table(name = "attendance")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Attendance {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "attendance_id")
    private UUID attendanceId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;
    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;
    @Column(name = "status", length = 10, nullable = false)
    private String status;
    @Column(name = "remarks", length = 200)
    private String remarks;
    @Column(name = "recorded_at", updatable = false)
    private OffsetDateTime recordedAt;
}
