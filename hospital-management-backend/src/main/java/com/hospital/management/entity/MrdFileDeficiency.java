package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_file_deficiencies",
    indexes = {
        @Index(name = "idx_mrd_def_file_status", columnList = "mrd_file_id, status"),
        @Index(name = "idx_mrd_def_due", columnList = "status, dueDate")
    }
)
public class MrdFileDeficiency extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mrd_file_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_def_file"))
    private MrdFileRecord mrdFile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", foreignKey = @ForeignKey(name = "fk_mrd_def_template"))
    private MrdDeficiencyTemplate template;

    @Column(nullable = false, length = 160)
    private String itemName;

    @Column(nullable = false, length = 32)
    private String category = "CLINICAL";

    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(length = 120)
    private String assignedTo;

    private LocalDate dueDate;

    private LocalDateTime resolvedAt;

    @Column(length = 80)
    private String resolvedBy;

    @Column(length = 1000)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MrdFileRecord getMrdFile() { return mrdFile; }
    public void setMrdFile(MrdFileRecord mrdFile) { this.mrdFile = mrdFile; }

    public MrdDeficiencyTemplate getTemplate() { return template; }
    public void setTemplate(MrdDeficiencyTemplate template) { this.template = template; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAssignedTo() { return assignedTo; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
