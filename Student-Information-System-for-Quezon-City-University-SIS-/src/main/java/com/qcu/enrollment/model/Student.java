package com.qcu.enrollment.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
@Entity
@Table(name = "students")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Student {
    @Id
    @Column(name = "student_id", length = 20)
    private String studentId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @NotBlank @Size(max = 60)
    @Column(name = "first_name", nullable = false)
    private String firstName;
    @NotBlank @Size(max = 60)
    @Column(name = "last_name", nullable = false)
    private String lastName;
    @Size(max = 60)
    @Column(name = "middle_name")
    private String middleName;
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;
    @NotBlank @Email
   @Column(name = "email", nullable = false, unique = true, columnDefinition = "citext")
    private String email;
    @Size(max = 20)
    @Column(name = "contact_number")
    private String contactNumber;
    @Column(name = "address", columnDefinition = "TEXT")
    private String address;
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dept_code", nullable = false)
    private Department department;
    @NotBlank
    @Column(name = "year_level", nullable = false, length = 15)
    private String yearLevel;
    @Column(name = "scholarship", length = 50)
    @Builder.Default
    private String scholarship = "None";
    @Column(name = "student_type", length = 20)
    @Builder.Default
    private String studentType = "Regular";
    @Column(name = "enrollment_status", length = 15)
    @Builder.Default
    private String enrollmentStatus = "Enrolled";
    @Column(name = "total_units")
    @Builder.Default
    private Integer totalUnits = 0;
    @Column(name = "guardian_name", length = 100)
    private String guardianName;
    @Column(name = "guardian_relation", length = 50)
    private String guardianRelation;
    @Column(name = "guardian_contact", length = 20)
    private String guardianContact;
    @Column(name = "enrolled_date")
    @Builder.Default
    private LocalDate enrolledDate = LocalDate.now();
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Enrollment> enrollments = new ArrayList<>();
    public String getFullName() {
        return firstName + (middleName != null ? " " + middleName : "") + " " + lastName;
    }
}
