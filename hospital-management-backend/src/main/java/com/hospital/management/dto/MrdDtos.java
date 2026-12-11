package com.hospital.management.dto;

import com.hospital.management.entity.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class MrdDtos {
    private MrdDtos() {}

    // ---- Masters ----

    public record RackRequest(
        @NotBlank @Size(max = 32) String rackCode,
        @NotBlank @Size(max = 100) String roomName,
        @NotBlank @Size(max = 80) String rackLabel,
        @Size(max = 80) String shelfRange,
        @Min(1) Integer capacity,
        @Size(max = 400) String notes,
        Boolean active
    ) {}

    public record RackResponse(
        Long id,
        String rackCode,
        String roomName,
        String rackLabel,
        String shelfRange,
        Integer capacity,
        long fileCount,
        String notes,
        boolean active
    ) {
        public static RackResponse from(MrdRackLocation r, long fileCount) {
            return new RackResponse(
                r.getId(),
                r.getRackCode(),
                r.getRoomName(),
                r.getRackLabel(),
                r.getShelfRange(),
                r.getCapacity(),
                fileCount,
                r.getNotes(),
                r.isActive()
            );
        }
    }

    public record DeficiencyTemplateRequest(
        @NotBlank @Size(max = 32) String itemCode,
        @NotBlank @Size(max = 160) String itemName,
        @NotBlank @Size(max = 32) String category,
        Boolean mandatory,
        @Min(1) Integer defaultDueDays,
        @Min(1) Integer displayOrder,
        Boolean active
    ) {}

    public record DeficiencyTemplateResponse(
        Long id,
        String itemCode,
        String itemName,
        String category,
        boolean mandatory,
        Integer defaultDueDays,
        Integer displayOrder,
        boolean active
    ) {
        public static DeficiencyTemplateResponse from(MrdDeficiencyTemplate t) {
            return new DeficiencyTemplateResponse(
                t.getId(),
                t.getItemCode(),
                t.getItemName(),
                t.getCategory(),
                t.isMandatory(),
                t.getDefaultDueDays(),
                t.getDisplayOrder(),
                t.isActive()
            );
        }
    }

    public record IcdCodeRequest(
        @NotBlank @Size(max = 24) String icdCode,
        @NotBlank @Size(max = 300) String title,
        @Size(max = 120) String chapter,
        @NotBlank @Size(max = 32) String category,
        Boolean active
    ) {}

    public record IcdCodeResponse(
        Long id,
        String icdCode,
        String title,
        String chapter,
        String category,
        boolean active
    ) {
        public static IcdCodeResponse from(MrdIcdCode c) {
            return new IcdCodeResponse(
                c.getId(),
                c.getIcdCode(),
                c.getTitle(),
                c.getChapter(),
                c.getCategory(),
                c.isActive()
            );
        }
    }

    // ---- File Tracking, Deficiencies, Movements, Coding ----

    public record PendingReceiptIpResponse(
        Long admissionId,
        String ipid,
        String pmrn,
        String patientName,
        String department,
        String doctorName,
        String wardName,
        String bedNumber,
        LocalDateTime admitDateTime,
        LocalDateTime dischargeDateTime,
        boolean mlc,
        String mlcNumber,
        String dischargeType,
        String conditionOnDischarge,
        String finalDiagnosis,
        String dataSource
    ) {}

    public record ReceiveFileRequest(
        String encounterType,
        Long ipAdmissionId,
        String opid,
        Long rackLocationId,
        @Size(max = 40) String shelfCode,
        @Size(max = 40) String boxNumber,
        @Min(1) Integer retentionYears,
        Boolean legalHold,
        Boolean runChecklist,
        @Size(max = 1000) String remarks
    ) {}

    public record UpdateFileLocationRequest(
        Long rackLocationId,
        @Size(max = 40) String shelfCode,
        @Size(max = 40) String boxNumber,
        Boolean legalHold,
        @Min(1) Integer retentionYears,
        @Size(max = 1000) String remarks
    ) {}

    public record FileRecordResponse(
        Long id,
        String mrdFileNumber,
        String encounterType,
        Long patientId,
        Long ipAdmissionId,
        Long opConsultationId,
        String pmrn,
        String ipid,
        String opid,
        String patientName,
        String department,
        String doctorName,
        LocalDate admitOrVisitDate,
        LocalDate dischargeDate,
        String status,
        Long rackLocationId,
        String rackCode,
        String rackLabel,
        String shelfCode,
        String boxNumber,
        boolean mlcFlag,
        String mlcNumber,
        boolean legalHold,
        Integer retentionYears,
        LocalDate retentionUntil,
        LocalDateTime receivedAt,
        String receivedBy,
        LocalDateTime codedAt,
        String codedBy,
        LocalDateTime archivedAt,
        String archivedBy,
        int openDeficiencyCount,
        String currentMovementStatus,
        String remarks,
        String dataSource
    ) {
        public static FileRecordResponse from(MrdFileRecord f) {
            MrdRackLocation r = f.getRackLocation();
            return new FileRecordResponse(
                f.getId(),
                f.getMrdFileNumber(),
                f.getEncounterType(),
                f.getPatient() != null ? f.getPatient().getId() : null,
                f.getIpAdmission() != null ? f.getIpAdmission().getId() : null,
                f.getOpConsultation() != null ? f.getOpConsultation().getId() : null,
                f.getPmrn(),
                f.getIpid(),
                f.getOpid(),
                f.getPatientName(),
                f.getDepartment(),
                f.getDoctorName(),
                f.getAdmitOrVisitDate(),
                f.getDischargeDate(),
                f.getStatus(),
                r != null ? r.getId() : null,
                r != null ? r.getRackCode() : null,
                r != null ? (r.getRoomName() + " / " + r.getRackLabel()) : null,
                f.getShelfCode(),
                f.getBoxNumber(),
                f.isMlcFlag(),
                f.getMlcNumber(),
                f.isLegalHold(),
                f.getRetentionYears(),
                f.getRetentionUntil(),
                f.getReceivedAt(),
                f.getReceivedBy(),
                f.getCodedAt(),
                f.getCodedBy(),
                f.getArchivedAt(),
                f.getArchivedBy(),
                f.getOpenDeficiencyCount(),
                f.getCurrentMovementStatus(),
                f.getRemarks(),
                f.getDataSource()
            );
        }
    }

    public record DeficiencyRequest(
        Long templateId,
        @NotBlank @Size(max = 160) String itemName,
        @NotBlank @Size(max = 32) String category,
        @Size(max = 120) String assignedTo,
        LocalDate dueDate,
        @Size(max = 1000) String notes
    ) {}

    public record ResolveDeficiencyRequest(
        @NotBlank @Size(max = 20) String status,
        @Size(max = 1000) String notes
    ) {}

    public record DeficiencyResponse(
        Long id,
        Long mrdFileId,
        String mrdFileNumber,
        String patientName,
        String pmrn,
        String ipid,
        Long templateId,
        String itemName,
        String category,
        String status,
        String assignedTo,
        LocalDate dueDate,
        LocalDateTime resolvedAt,
        String resolvedBy,
        String notes,
        LocalDateTime createdAt
    ) {
        public static DeficiencyResponse from(MrdFileDeficiency d) {
            MrdFileRecord f = d.getMrdFile();
            return new DeficiencyResponse(
                d.getId(),
                f != null ? f.getId() : null,
                f != null ? f.getMrdFileNumber() : null,
                f != null ? f.getPatientName() : null,
                f != null ? f.getPmrn() : null,
                f != null ? f.getIpid() : null,
                d.getTemplate() != null ? d.getTemplate().getId() : null,
                d.getItemName(),
                d.getCategory(),
                d.getStatus(),
                d.getAssignedTo(),
                d.getDueDate(),
                d.getResolvedAt(),
                d.getResolvedBy(),
                d.getNotes(),
                d.getCreatedAt()
            );
        }
    }

    public record FileCheckoutRequest(
        @NotBlank @Size(max = 120) String borrowedBy,
        @Size(max = 100) String borrowerDepartment,
        @NotBlank @Size(max = 32) String purpose,
        LocalDate dueDate,
        @Size(max = 1000) String remarks
    ) {}

    public record FileReturnRequest(
        @Size(max = 1000) String remarks
    ) {}

    public record FileMovementResponse(
        Long id,
        String movementCode,
        Long mrdFileId,
        String mrdFileNumber,
        String pmrn,
        String ipid,
        String patientName,
        String status,
        String borrowedBy,
        String borrowerDepartment,
        String purpose,
        LocalDateTime issuedAt,
        LocalDate dueDate,
        LocalDateTime returnedAt,
        String issuedBy,
        String receivedBackBy,
        boolean overdue,
        String remarks
    ) {
        public static FileMovementResponse from(MrdFileMovement m) {
            MrdFileRecord f = m.getMrdFile();
            boolean overdue = "CHECKED_OUT".equalsIgnoreCase(m.getStatus())
                && m.getDueDate() != null
                && m.getDueDate().isBefore(LocalDate.now());
            return new FileMovementResponse(
                m.getId(),
                m.getMovementCode(),
                f != null ? f.getId() : null,
                f != null ? f.getMrdFileNumber() : null,
                f != null ? f.getPmrn() : null,
                f != null ? f.getIpid() : null,
                f != null ? f.getPatientName() : null,
                m.getStatus(),
                m.getBorrowedBy(),
                m.getBorrowerDepartment(),
                m.getPurpose(),
                m.getIssuedAt(),
                m.getDueDate(),
                m.getReturnedAt(),
                m.getIssuedBy(),
                m.getReceivedBackBy(),
                overdue,
                m.getRemarks()
            );
        }
    }

    public record EncounterDiagnosisRequest(
        Long icdCodeId,
        @NotBlank @Size(max = 24) String icdCode,
        @NotBlank @Size(max = 300) String icdTitle,
        @NotBlank @Size(max = 24) String diagnosisType,
        @Size(max = 500) String notes
    ) {}

    public record EncounterDiagnosisResponse(
        Long id,
        Long mrdFileId,
        Long icdCodeId,
        String icdCode,
        String icdTitle,
        String diagnosisType,
        String codedBy,
        LocalDateTime codedAt,
        boolean verified,
        String verifiedBy,
        LocalDateTime verifiedAt,
        String notes
    ) {
        public static EncounterDiagnosisResponse from(MrdEncounterDiagnosis d) {
            return new EncounterDiagnosisResponse(
                d.getId(),
                d.getMrdFile() != null ? d.getMrdFile().getId() : null,
                d.getIcdCodeRef() != null ? d.getIcdCodeRef().getId() : null,
                d.getIcdCode(),
                d.getIcdTitle(),
                d.getDiagnosisType(),
                d.getCodedBy(),
                d.getCodedAt(),
                d.isVerified(),
                d.getVerifiedBy(),
                d.getVerifiedAt(),
                d.getNotes()
            );
        }
    }

    public record FileDetailResponse(
        FileRecordResponse file,
        List<DeficiencyResponse> deficiencies,
        List<FileMovementResponse> movements,
        List<EncounterDiagnosisResponse> diagnoses,
        String dischargeAdmissionDiagnosis,
        String dischargeFinalDiagnosis,
        String dischargeProcedures,
        String dischargeType,
        String conditionOnDischarge,
        String opProvisionalDiagnosis,
        String opClinicalIcdCode
    ) {}

    // ---- Statutory Registers & ROI ----

    public record MlcRegisterRequest(
        @NotBlank @Size(max = 32) String pmrn,
        String ipid,
        String opid,
        @Size(max = 80) String mlcNumber,
        @NotBlank @Size(max = 32) String caseCategory,
        LocalDateTime incidentDateTime,
        @Size(max = 250) String incidentPlace,
        @Size(max = 120) String broughtBy,
        @Size(max = 80) String broughtByRelation,
        @Size(max = 160) String policeStation,
        @Size(max = 80) String firNumber,
        @Size(max = 120) String constableName,
        @Size(max = 60) String constableBadge,
        Boolean intimationSent,
        @Size(max = 120) String intimationAckBy,
        @Size(max = 2000) String injurySummary,
        @Size(max = 1000) String opinionGiven,
        @Size(max = 120) String examiningDoctor,
        Boolean woundCertificateIssued,
        @Size(max = 24) String status,
        @Size(max = 1000) String remarks
    ) {}

    public record MlcRegisterResponse(
        Long id,
        String mlcRegisterNo,
        Long patientId,
        String pmrn,
        String ipid,
        String opid,
        String patientName,
        String mlcNumber,
        String caseCategory,
        LocalDateTime incidentDateTime,
        String incidentPlace,
        String broughtBy,
        String broughtByRelation,
        String policeStation,
        String firNumber,
        String constableName,
        String constableBadge,
        boolean intimationSent,
        LocalDateTime intimationSentAt,
        String intimationAckBy,
        String injurySummary,
        String opinionGiven,
        String examiningDoctor,
        boolean woundCertificateIssued,
        LocalDateTime woundCertificateIssuedAt,
        String status,
        String remarks,
        String dataSource,
        LocalDateTime createdAt
    ) {
        public static MlcRegisterResponse from(MrdMlcRegister m) {
            return new MlcRegisterResponse(
                m.getId(),
                m.getMlcRegisterNo(),
                m.getPatient() != null ? m.getPatient().getId() : null,
                m.getPmrn(),
                m.getIpid(),
                m.getOpid(),
                m.getPatientName(),
                m.getMlcNumber(),
                m.getCaseCategory(),
                m.getIncidentDateTime(),
                m.getIncidentPlace(),
                m.getBroughtBy(),
                m.getBroughtByRelation(),
                m.getPoliceStation(),
                m.getFirNumber(),
                m.getConstableName(),
                m.getConstableBadge(),
                m.isIntimationSent(),
                m.getIntimationSentAt(),
                m.getIntimationAckBy(),
                m.getInjurySummary(),
                m.getOpinionGiven(),
                m.getExaminingDoctor(),
                m.isWoundCertificateIssued(),
                m.getWoundCertificateIssuedAt(),
                m.getStatus(),
                m.getRemarks(),
                m.getDataSource(),
                m.getCreatedAt()
            );
        }
    }

    public record BirthRecordRequest(
        @NotBlank @Size(max = 32) String motherPmrn,
        String motherIpid,
        @Size(max = 160) String fatherName,
        @Size(max = 120) String babyName,
        @NotBlank @Size(max = 16) String babyGender,
        @NotNull LocalDateTime birthDateTime,
        @DecimalMin("0.100") BigDecimal birthWeightKg,
        Integer apgar1Min,
        Integer apgar5Min,
        @NotBlank @Size(max = 24) String deliveryType,
        @Size(max = 120) String attendingDoctor,
        @Size(max = 120) String pediatrician,
        Boolean liveBirth,
        @Size(max = 80) String municipalRegNo,
        Boolean certificateIssued,
        @Size(max = 1000) String remarks
    ) {}

    public record BirthRecordResponse(
        Long id,
        String birthRegNo,
        Long motherPatientId,
        String motherPmrn,
        String motherIpid,
        String motherName,
        String fatherName,
        String babyName,
        String babyGender,
        LocalDateTime birthDateTime,
        BigDecimal birthWeightKg,
        Integer apgar1Min,
        Integer apgar5Min,
        String deliveryType,
        String attendingDoctor,
        String pediatrician,
        boolean liveBirth,
        String municipalRegNo,
        boolean certificateIssued,
        LocalDateTime certificateIssuedAt,
        String remarks,
        String dataSource
    ) {
        public static BirthRecordResponse from(MrdBirthRecord b) {
            return new BirthRecordResponse(
                b.getId(),
                b.getBirthRegNo(),
                b.getMotherPatient() != null ? b.getMotherPatient().getId() : null,
                b.getMotherPmrn(),
                b.getMotherIpid(),
                b.getMotherName(),
                b.getFatherName(),
                b.getBabyName(),
                b.getBabyGender(),
                b.getBirthDateTime(),
                b.getBirthWeightKg(),
                b.getApgar1Min(),
                b.getApgar5Min(),
                b.getDeliveryType(),
                b.getAttendingDoctor(),
                b.getPediatrician(),
                b.isLiveBirth(),
                b.getMunicipalRegNo(),
                b.isCertificateIssued(),
                b.getCertificateIssuedAt(),
                b.getRemarks(),
                b.getDataSource()
            );
        }
    }

    public record DeathRecordRequest(
        @NotBlank @Size(max = 32) String pmrn,
        String ipid,
        @NotNull LocalDateTime deathDateTime,
        @NotBlank @Size(max = 32) String placeOfDeath,
        @Size(max = 100) String wardName,
        @NotBlank @Size(max = 500) String immediateCause,
        @Size(max = 500) String antecedentCause,
        @Size(max = 500) String underlyingCause,
        @Size(max = 500) String otherSignificantConditions,
        @Size(max = 24) String icdCauseCode,
        @NotBlank @Size(max = 32) String mannerOfDeath,
        Boolean mlcCase,
        Boolean autopsyRequired,
        Boolean autopsyDone,
        @Size(max = 120) String certifyingDoctor,
        @Size(max = 120) String bodyHandedOverTo,
        @Size(max = 80) String bodyHandedOverRelation,
        LocalDateTime bodyHandedOverAt,
        Boolean mccdIssued,
        @Size(max = 80) String municipalRegNo,
        @Size(max = 1000) String remarks
    ) {}

    public record DeathRecordResponse(
        Long id,
        String deathRegNo,
        Long patientId,
        String pmrn,
        String ipid,
        String patientName,
        String ageDisplay,
        String gender,
        LocalDateTime deathDateTime,
        String placeOfDeath,
        String wardName,
        String immediateCause,
        String antecedentCause,
        String underlyingCause,
        String otherSignificantConditions,
        String icdCauseCode,
        String mannerOfDeath,
        boolean mlcCase,
        boolean autopsyRequired,
        boolean autopsyDone,
        String certifyingDoctor,
        String bodyHandedOverTo,
        String bodyHandedOverRelation,
        LocalDateTime bodyHandedOverAt,
        boolean mccdIssued,
        LocalDateTime mccdIssuedAt,
        String municipalRegNo,
        String remarks,
        String dataSource
    ) {
        public static DeathRecordResponse from(MrdDeathRecord d) {
            return new DeathRecordResponse(
                d.getId(),
                d.getDeathRegNo(),
                d.getPatient() != null ? d.getPatient().getId() : null,
                d.getPmrn(),
                d.getIpid(),
                d.getPatientName(),
                d.getAgeDisplay(),
                d.getGender(),
                d.getDeathDateTime(),
                d.getPlaceOfDeath(),
                d.getWardName(),
                d.getImmediateCause(),
                d.getAntecedentCause(),
                d.getUnderlyingCause(),
                d.getOtherSignificantConditions(),
                d.getIcdCauseCode(),
                d.getMannerOfDeath(),
                d.isMlcCase(),
                d.isAutopsyRequired(),
                d.isAutopsyDone(),
                d.getCertifyingDoctor(),
                d.getBodyHandedOverTo(),
                d.getBodyHandedOverRelation(),
                d.getBodyHandedOverAt(),
                d.isMccdIssued(),
                d.getMccdIssuedAt(),
                d.getMunicipalRegNo(),
                d.getRemarks(),
                d.getDataSource()
            );
        }
    }

    public record ReleaseRequestCreate(
        @NotBlank @Size(max = 32) String pmrn,
        String ipid,
        String opid,
        @NotBlank @Size(max = 40) String requestType,
        @NotBlank @Size(max = 160) String requesterName,
        @NotBlank @Size(max = 32) String requesterType,
        @NotBlank @Size(max = 20) String requesterContact,
        @NotBlank @Size(max = 32) String idProofType,
        @NotBlank @Size(max = 64) String idProofNumber,
        @Size(max = 500) String purpose,
        @DecimalMin("0.00") BigDecimal feeAmount,
        @Size(max = 60) String receiptRef,
        @Size(max = 1000) String remarks
    ) {}

    public record ReleaseRequestUpdate(
        @NotBlank @Size(max = 24) String status,
        @DecimalMin("0.00") BigDecimal feeAmount,
        @Size(max = 60) String receiptRef,
        @Size(max = 1000) String remarks
    ) {}

    public record ReleaseRequestResponse(
        Long id,
        String requestNo,
        Long patientId,
        Long mrdFileId,
        String mrdFileNumber,
        String pmrn,
        String ipid,
        String opid,
        String patientName,
        String requestType,
        String requesterName,
        String requesterType,
        String requesterContact,
        String idProofType,
        String idProofNumber,
        String purpose,
        String status,
        BigDecimal feeAmount,
        String receiptRef,
        String approvedBy,
        LocalDateTime approvedAt,
        String dispatchedBy,
        LocalDateTime dispatchedAt,
        String remarks,
        String dataSource,
        LocalDateTime createdAt
    ) {
        public static ReleaseRequestResponse from(MrdReleaseRequest r) {
            return new ReleaseRequestResponse(
                r.getId(),
                r.getRequestNo(),
                r.getPatient() != null ? r.getPatient().getId() : null,
                r.getMrdFile() != null ? r.getMrdFile().getId() : null,
                r.getMrdFile() != null ? r.getMrdFile().getMrdFileNumber() : null,
                r.getPmrn(),
                r.getIpid(),
                r.getOpid(),
                r.getPatientName(),
                r.getRequestType(),
                r.getRequesterName(),
                r.getRequesterType(),
                r.getRequesterContact(),
                r.getIdProofType(),
                r.getIdProofNumber(),
                r.getPurpose(),
                r.getStatus(),
                r.getFeeAmount(),
                r.getReceiptRef(),
                r.getApprovedBy(),
                r.getApprovedAt(),
                r.getDispatchedBy(),
                r.getDispatchedAt(),
                r.getRemarks(),
                r.getDataSource(),
                r.getCreatedAt()
            );
        }
    }

    // ---- Dashboard & Reports ----

    public record MrdDashboardResponse(
        long pendingReceiptCount,
        long totalFilesCount,
        long deficientFilesCount,
        long readyForCodingCount,
        long codedOrArchivedCount,
        long checkedOutFilesCount,
        long overdueMovementsCount,
        long openMlcCount,
        long birthRecordsCount,
        long deathRecordsCount,
        long pendingRoiCount
    ) {}

    public record TopIcdRow(
        String icdCode,
        String icdTitle,
        long count
    ) {}

    public record MrdAnalyticsResponse(
        LocalDate fromDate,
        LocalDate toDate,
        String scope,
        long totalDischarges,
        long mrdFilesReceived,
        long mrdFilesCoded,
        double averageLengthOfStayDays,
        double bedOccupancyRatePct,
        long totalActiveBeds,
        long deathCount,
        double grossDeathRatePct,
        long lamaDamaCount,
        double lamaDamaRatePct,
        long mlcCount,
        long birthCount,
        long openDeficienciesCount,
        long overdueMovementsCount,
        List<TopIcdRow> topDiagnoses,
        List<FileMovementResponse> overdueMovements,
        List<DeficiencyResponse> openDeficiencies
    ) {}
}
