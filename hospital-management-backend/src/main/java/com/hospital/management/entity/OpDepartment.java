package com.hospital.management.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "op_department", uniqueConstraints = {
    @UniqueConstraint(name = "uk_op_department_name", columnNames = "name")
})
public class OpDepartment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(length = 24)
    private String code;

    @Column(length = 1000)
    private String doctors;

    private Integer minAge;

    private Integer maxAge;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDoctors() { return doctors; }
    public void setDoctors(String doctors) { this.doctors = doctors; }

    public Integer getMinAge() { return minAge; }
    public void setMinAge(Integer minAge) { this.minAge = minAge; }

    public Integer getMaxAge() { return maxAge; }
    public void setMaxAge(Integer maxAge) { this.maxAge = maxAge; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
