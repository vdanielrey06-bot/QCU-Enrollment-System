package com.qcu.enrollment.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.CreationTimestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
@Entity
@Table(name = "courses")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Course {
    @Id
    @Column(name = "course_code", length = 10)
    private String courseCode;
    @NotBlank
    @Column(name = "course_name", nullable = false, length = 150)
    private String courseName;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dept_code", nullable = false)
    private Department department;
    @Min(1)
    @Column(name = "units", nullable = false)
    private Integer units;
    @Column(name = "max_slots")
    @Builder.Default
    private Integer maxSlots = 40;
    @Column(name = "available_slots")
    @Builder.Default
    private Integer availableSlots = 40;
    @Column(name = "schedule", length = 60)
    private String schedule;
    @Column(name = "instructor", length = 100)
    private String instructor;
    @Column(name = "academic_year", length = 20)
    @Builder.Default
    private String academicYear = "2025-2026";
    @Column(name = "semester", length = 15)
    @Builder.Default
    private String semester = "1st Semester";
    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Enrollment> enrollments = new ArrayList<>();
    public boolean hasAvailableSlots() {
        return availableSlots != null && availableSlots > 0;
    }
}
