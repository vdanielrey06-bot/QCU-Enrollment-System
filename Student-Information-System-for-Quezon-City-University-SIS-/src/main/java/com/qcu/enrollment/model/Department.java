package com.qcu.enrollment.model;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;
@Entity
@Table(name = "departments")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Department {
    @Id
    @Column(name = "dept_code", length = 10)
    private String deptCode;
    @Column(name = "dept_name", nullable = false, unique = true, length = 100)
    private String deptName;
    @OneToMany(mappedBy = "department")
    @Builder.Default
    private List<Student> students = new ArrayList<>();
    @OneToMany(mappedBy = "department")
    @Builder.Default
    private List<Course> courses = new ArrayList<>();
}
