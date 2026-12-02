package com.hospital.management.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
    name = "app_role",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_app_role_code", columnNames = "code")
    }
)
public class AppRole extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 300)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "app_role_permission",
        joinColumns = @JoinColumn(name = "role_id", foreignKey = @ForeignKey(name = "fk_role_perm_role")),
        inverseJoinColumns = @JoinColumn(name = "permission_id", foreignKey = @ForeignKey(name = "fk_role_perm_perm"))
    )
    private Set<AppPermission> permissions = new HashSet<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Set<AppPermission> getPermissions() { return permissions; }
    public void setPermissions(Set<AppPermission> permissions) { this.permissions = permissions; }
}
