package com.hospital.management.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "mrd_file_movements",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_mrd_movement_code", columnNames = "movementCode")
    },
    indexes = {
        @Index(name = "idx_mrd_mov_file", columnList = "mrd_file_id, status"),
        @Index(name = "idx_mrd_mov_due", columnList = "status, dueDate")
    }
)
public class MrdFileMovement extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String movementCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mrd_file_id", nullable = false, foreignKey = @ForeignKey(name = "fk_mrd_mov_file"))
    private MrdFileRecord mrdFile;

    @Column(nullable = false, length = 20)
    private String status = "CHECKED_OUT";

    @Column(nullable = false, length = 120)
    private String borrowedBy;

    @Column(length = 100)
    private String borrowerDepartment;

    @Column(nullable = false, length = 32)
    private String purpose = "CLINICAL_REVIEW";

    @Column(nullable = false)
    private LocalDateTime issuedAt;

    private LocalDate dueDate;

    private LocalDateTime returnedAt;

    @Column(length = 80)
    private String issuedBy;

    @Column(length = 80)
    private String receivedBackBy;

    @Column(length = 1000)
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMovementCode() { return movementCode; }
    public void setMovementCode(String movementCode) { this.movementCode = movementCode; }

    public MrdFileRecord getMrdFile() { return mrdFile; }
    public void setMrdFile(MrdFileRecord mrdFile) { this.mrdFile = mrdFile; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getBorrowedBy() { return borrowedBy; }
    public void setBorrowedBy(String borrowedBy) { this.borrowedBy = borrowedBy; }

    public String getBorrowerDepartment() { return borrowerDepartment; }
    public void setBorrowerDepartment(String borrowerDepartment) { this.borrowerDepartment = borrowerDepartment; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }

    public String getIssuedBy() { return issuedBy; }
    public void setIssuedBy(String issuedBy) { this.issuedBy = issuedBy; }

    public String getReceivedBackBy() { return receivedBackBy; }
    public void setReceivedBackBy(String receivedBackBy) { this.receivedBackBy = receivedBackBy; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
