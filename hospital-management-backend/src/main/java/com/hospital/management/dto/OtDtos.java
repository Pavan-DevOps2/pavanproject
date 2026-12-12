package com.hospital.management.dto;

import com.hospital.management.entity.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class OtDtos {
    private OtDtos() {}

    private static String formatPatientName(Patient p) {
        if (p == null) return "-";
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(s -> s != null && !s.isBlank())
            .collect(Collectors.joining(" "));
    }

    // ---- Masters ----

    public record OtRoomRequest(
        @NotBlank @Size(max = 32) String roomCode,
        @NotBlank @Size(max = 120) String roomName,
        @NotBlank @Size(max = 24) String roomType,
        @Size(max = 40) String floor,
        @Size(max = 120) String specialty,
        @Size(max = 24) String status,
        @NotNull @DecimalMin("0.00") BigDecimal hourlyRate,
        @Min(0) Integer turnoverMinutes,
        Boolean hepaCertified,
        Boolean active
    ) {}

    public record OtRoomResponse(
        Long id,
        String roomCode,
        String roomName,
        String roomType,
        String floor,
        String specialty,
        String status,
        BigDecimal hourlyRate,
        Integer turnoverMinutes,
        boolean hepaCertified,
        boolean active
    ) {
        public static OtRoomResponse from(OtRoom r) {
            return new OtRoomResponse(
                r.getId(),
                r.getRoomCode(),
                r.getRoomName(),
                r.getRoomType(),
                r.getFloor(),
                r.getSpecialty(),
                r.getStatus(),
                r.getHourlyRate(),
                r.getTurnoverMinutes(),
                r.isHepaCertified(),
                r.isActive()
            );
        }
    }

    public record OtProcedureRequest(
        @NotBlank @Size(max = 32) String procedureCode,
        @NotBlank @Size(max = 180) String name,
        @NotBlank @Size(max = 80) String specialty,
        @Size(max = 32) String icdPcsCode,
        @NotBlank @Size(max = 24) String complexity,
        @NotNull @Min(10) Integer defaultDurationMinutes,
        @NotBlank @Size(max = 24) String defaultAnesthesiaType,
        @NotBlank @Size(max = 24) String billingMode,
        @NotNull @DecimalMin("0.00") BigDecimal opRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipGeneralRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipSpecialRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipIcuRate,
        @DecimalMin("0.00") BigDecimal surgeonFeePercent,
        @DecimalMin("0.00") BigDecimal anesthetistFeePercent,
        @DecimalMin("0.00") BigDecimal otRoomFeePercent,
        Boolean requiresBlood,
        @Min(0) Integer defaultBloodUnits,
        @Size(max = 500) String prepInstructions,
        Boolean active
    ) {}

    public record OtProcedureResponse(
        Long id,
        String procedureCode,
        String name,
        String specialty,
        String icdPcsCode,
        String complexity,
        Integer defaultDurationMinutes,
        String defaultAnesthesiaType,
        String billingMode,
        BigDecimal opRate,
        BigDecimal ipGeneralRate,
        BigDecimal ipSpecialRate,
        BigDecimal ipIcuRate,
        BigDecimal surgeonFeePercent,
        BigDecimal anesthetistFeePercent,
        BigDecimal otRoomFeePercent,
        boolean requiresBlood,
        Integer defaultBloodUnits,
        String prepInstructions,
        boolean active
    ) {
        public static OtProcedureResponse from(OtProcedureMaster p) {
            return new OtProcedureResponse(
                p.getId(),
                p.getProcedureCode(),
                p.getName(),
                p.getSpecialty(),
                p.getIcdPcsCode(),
                p.getComplexity(),
                p.getDefaultDurationMinutes(),
                p.getDefaultAnesthesiaType(),
                p.getBillingMode(),
                p.getOpRate(),
                p.getIpGeneralRate(),
                p.getIpSpecialRate(),
                p.getIpIcuRate(),
                p.getSurgeonFeePercent(),
                p.getAnesthetistFeePercent(),
                p.getOtRoomFeePercent(),
                p.isRequiresBlood(),
                p.getDefaultBloodUnits(),
                p.getPrepInstructions(),
                p.isActive()
            );
        }
    }

    public record OtEquipmentRequest(
        @NotBlank @Size(max = 32) String equipmentCode,
        @NotBlank @Size(max = 140) String name,
        @NotBlank @Size(max = 24) String category,
        @NotNull @Min(1) Integer totalQuantity,
        @Size(max = 60) String sterilizationBatch,
        @Size(max = 60) String loadNumber,
        LocalDate sterilizationDate,
        LocalDate sterilizationExpiry,
        @Size(max = 24) String status,
        @Size(max = 400) String notes,
        Boolean active
    ) {}

    public record OtEquipmentResponse(
        Long id,
        String equipmentCode,
        String name,
        String category,
        Integer totalQuantity,
        String sterilizationBatch,
        String loadNumber,
        LocalDate sterilizationDate,
        LocalDate sterilizationExpiry,
        String status,
        String notes,
        boolean active
    ) {
        public static OtEquipmentResponse from(OtEquipmentMaster e) {
            return new OtEquipmentResponse(
                e.getId(),
                e.getEquipmentCode(),
                e.getName(),
                e.getCategory(),
                e.getTotalQuantity(),
                e.getSterilizationBatch(),
                e.getLoadNumber(),
                e.getSterilizationDate(),
                e.getSterilizationExpiry(),
                e.getStatus(),
                e.getNotes(),
                e.isActive()
            );
        }
    }

    // ---- Surgery Case & Scheduling ----

    public record OtCaseCreateRequest(
        @NotBlank @Size(max = 8) String encounterType,
        Long patientId,
        String pmrn,
        Long ipAdmissionId,
        String ipid,
        String opid,
        Long procedureId,
        @NotBlank @Size(max = 200) String procedureName,
        @Size(max = 400) String secondaryProcedures,
        @NotBlank @Size(max = 80) String specialty,
        @Size(max = 80) String laterality,
        @Size(max = 16) String priority,
        Long otRoomId,
        LocalDate scheduledDate,
        LocalDateTime scheduledStart,
        @Min(10) Integer estimatedDurationMinutes,
        @NotBlank @Size(max = 120) String primarySurgeon,
        @Size(max = 120) String assistantSurgeon,
        @Size(max = 120) String anesthetist,
        @Size(max = 120) String scrubNurse,
        @Size(max = 120) String circulatingNurse,
        @Size(max = 400) String requiredEquipment,
        @Size(max = 300) String bloodRequirementNotes,
        @Size(max = 500) String preOpDiagnosis,
        @Size(max = 300) String npoInstruction,
        @Size(max = 800) String remarks,
        @Size(max = 24) String billingMode,
        Boolean postToBilling
    ) {}

    public record OtCaseScheduleRequest(
        @NotNull Long otRoomId,
        @NotNull LocalDateTime scheduledStart,
        @Min(10) Integer estimatedDurationMinutes,
        @Size(max = 120) String primarySurgeon,
        @Size(max = 120) String assistantSurgeon,
        @Size(max = 120) String anesthetist,
        @Size(max = 120) String scrubNurse,
        @Size(max = 120) String circulatingNurse,
        Boolean emergencyOverride
    ) {}

    public record OtCaseCancelRequest(
        @NotBlank @Size(max = 24) String action, // CANCELLED | POSTPONED
        @NotBlank @Size(max = 400) String reason
    ) {}

    public record OtCaseStatusRequest(
        @NotBlank @Size(max = 28) String status,
        Boolean emergencyOverride,
        @Size(max = 400) String overrideReason
    ) {}

    // ---- Clinical Sections ----

    public record OtPacRequest(
        @NotBlank @Size(max = 16) String asaGrade,
        @NotBlank @Size(max = 8) String mallampatiGrade,
        @Size(max = 24) String weightKg,
        @Size(max = 24) String heightCm,
        Integer bpSystolic,
        Integer bpDiastolic,
        Integer pulseBpm,
        Integer spo2Pct,
        @Min(0) @Max(120) Integer respiratoryRate,
        @Size(max = 400) String airwayNotes,
        @Size(max = 500) String comorbidities,
        @Size(max = 500) String currentMedications,
        Boolean allergiesVerified,
        @Size(max = 400) String allergyDetails,
        @Min(0) Integer npoHours,
        @Size(max = 40) String plannedAnesthesia,
        @Size(max = 500) String preMedicationOrders,
        @NotBlank @Size(max = 24) String fitnessStatus,
        @Size(max = 600) String highRiskNotes
    ) {}

    public record OtPacResponse(
        Long id,
        String asaGrade,
        String mallampatiGrade,
        String weightKg,
        String heightCm,
        Integer bpSystolic,
        Integer bpDiastolic,
        Integer pulseBpm,
        Integer spo2Pct,
        Integer respiratoryRate,
        String airwayNotes,
        String comorbidities,
        String currentMedications,
        boolean allergiesVerified,
        String allergyDetails,
        Integer npoHours,
        String plannedAnesthesia,
        String preMedicationOrders,
        String fitnessStatus,
        String highRiskNotes,
        String assessedBy,
        LocalDateTime assessedAt
    ) {
        public static OtPacResponse from(OtPacAssessment p) {
            if (p == null) return null;
            return new OtPacResponse(
                p.getId(), p.getAsaGrade(), p.getMallampatiGrade(), p.getWeightKg(), p.getHeightCm(),
                p.getBpSystolic(), p.getBpDiastolic(), p.getPulseBpm(), p.getSpo2Pct(), p.getRespiratoryRate(),
                p.getAirwayNotes(), p.getComorbidities(), p.getCurrentMedications(),
                p.isAllergiesVerified(), p.getAllergyDetails(), p.getNpoHours(),
                p.getPlannedAnesthesia(), p.getPreMedicationOrders(), p.getFitnessStatus(),
                p.getHighRiskNotes(), p.getAssessedBy(), p.getAssessedAt()
            );
        }
    }

    public record OtPreopClearanceRequest(
        Boolean surgicalConsentSigned,
        Boolean anesthesiaConsentSigned,
        Boolean highRiskConsentSigned,
        Boolean bloodConsentSigned,
        @Size(max = 120) String consentSignatory,
        @Size(max = 60) String consentRelation,
        @Size(max = 120) String consentWitness,
        Boolean siteMarked,
        @Size(max = 120) String siteMarkedBy,
        Boolean npoVerified,
        Boolean skinPrepDone,
        Boolean jewelryDenturesRemoved,
        Boolean idBandVerified,
        Boolean ivAccessPatent,
        Boolean preOpAntibioticGiven,
        @Size(max = 160) String preOpAntibioticName,
        Boolean labCleared,
        Boolean radiologyCleared,
        Boolean bloodReserved,
        Boolean billingCleared,
        Boolean emergencyOverride,
        @Size(max = 400) String overrideReason,
        Boolean markWardCleared,
        @Size(max = 600) String remarks
    ) {}

    public record OtPreopClearanceResponse(
        Long id,
        boolean surgicalConsentSigned,
        boolean anesthesiaConsentSigned,
        boolean highRiskConsentSigned,
        boolean bloodConsentSigned,
        String consentSignatory,
        String consentRelation,
        String consentWitness,
        LocalDateTime consentSignedAt,
        boolean siteMarked,
        String siteMarkedBy,
        boolean npoVerified,
        boolean skinPrepDone,
        boolean jewelryDenturesRemoved,
        boolean idBandVerified,
        boolean ivAccessPatent,
        boolean preOpAntibioticGiven,
        String preOpAntibioticName,
        boolean labCleared,
        boolean radiologyCleared,
        boolean bloodReserved,
        boolean billingCleared,
        boolean emergencyOverride,
        String overrideReason,
        String wardNurseClearedBy,
        LocalDateTime wardNurseClearedAt,
        String remarks
    ) {
        public static OtPreopClearanceResponse from(OtPreopClearance c) {
            if (c == null) return null;
            return new OtPreopClearanceResponse(
                c.getId(), c.isSurgicalConsentSigned(), c.isAnesthesiaConsentSigned(),
                c.isHighRiskConsentSigned(), c.isBloodConsentSigned(), c.getConsentSignatory(),
                c.getConsentRelation(), c.getConsentWitness(), c.getConsentSignedAt(),
                c.isSiteMarked(), c.getSiteMarkedBy(), c.isNpoVerified(), c.isSkinPrepDone(),
                c.isJewelryDenturesRemoved(), c.isIdBandVerified(), c.isIvAccessPatent(),
                c.isPreOpAntibioticGiven(), c.getPreOpAntibioticName(), c.isLabCleared(),
                c.isRadiologyCleared(), c.isBloodReserved(), c.isBillingCleared(),
                c.isEmergencyOverride(), c.getOverrideReason(), c.getWardNurseClearedBy(),
                c.getWardNurseClearedAt(), c.getRemarks()
            );
        }
    }

    public record OtWhoChecklistRequest(
        Boolean signInCompleted,
        Boolean signInIdentityConsentConfirmed,
        Boolean signInSiteMarkedConfirmed,
        Boolean signInAnesthesiaMachineChecked,
        Boolean signInPulseOximeterOn,
        Boolean signInAllergyChecked,
        Boolean signInAirwayRiskChecked,
        Boolean signInBloodLossRiskChecked,
        Boolean timeOutCompleted,
        Boolean timeOutTeamIntroduced,
        Boolean timeOutPatientSiteConfirmed,
        Boolean timeOutCriticalEventsReviewed,
        Boolean timeOutAntibioticWithin60Min,
        Boolean timeOutImagingDisplayed,
        Boolean timeOutCssdSterilityVerified,
        Boolean signOutCompleted,
        Boolean signOutProcedureRecorded,
        Boolean signOutEquipmentIssuesChecked,
        Boolean signOutRecoveryConcernsReviewed,
        Boolean signOutSpecimensLabeled,
        @Min(0) Integer spongeCountInitial,
        @Min(0) Integer spongeCountAdded,
        @Min(0) Integer spongeCountFinal,
        @Min(0) Integer instrumentCountInitial,
        @Min(0) Integer instrumentCountAdded,
        @Min(0) Integer instrumentCountFinal,
        @Min(0) Integer needleCountInitial,
        @Min(0) Integer needleCountAdded,
        @Min(0) Integer needleCountFinal,
        Boolean countReconciled,
        @Size(max = 500) String countDiscrepancyNotes
    ) {}

    public record OtWhoChecklistResponse(
        Long id,
        boolean signInCompleted,
        boolean signInIdentityConsentConfirmed,
        boolean signInSiteMarkedConfirmed,
        boolean signInAnesthesiaMachineChecked,
        boolean signInPulseOximeterOn,
        boolean signInAllergyChecked,
        boolean signInAirwayRiskChecked,
        boolean signInBloodLossRiskChecked,
        String signInBy,
        LocalDateTime signInAt,
        boolean timeOutCompleted,
        boolean timeOutTeamIntroduced,
        boolean timeOutPatientSiteConfirmed,
        boolean timeOutCriticalEventsReviewed,
        boolean timeOutAntibioticWithin60Min,
        boolean timeOutImagingDisplayed,
        boolean timeOutCssdSterilityVerified,
        String timeOutBy,
        LocalDateTime timeOutAt,
        boolean signOutCompleted,
        boolean signOutProcedureRecorded,
        boolean signOutEquipmentIssuesChecked,
        boolean signOutRecoveryConcernsReviewed,
        boolean signOutSpecimensLabeled,
        Integer spongeCountInitial,
        Integer spongeCountAdded,
        Integer spongeCountFinal,
        Integer instrumentCountInitial,
        Integer instrumentCountAdded,
        Integer instrumentCountFinal,
        Integer needleCountInitial,
        Integer needleCountAdded,
        Integer needleCountFinal,
        boolean countReconciled,
        String countDiscrepancyNotes,
        String signOutBy,
        LocalDateTime signOutAt
    ) {
        public static OtWhoChecklistResponse from(OtSafetyChecklist w) {
            if (w == null) return null;
            return new OtWhoChecklistResponse(
                w.getId(),
                w.isSignInCompleted(), w.isSignInIdentityConsentConfirmed(), w.isSignInSiteMarkedConfirmed(),
                w.isSignInAnesthesiaMachineChecked(), w.isSignInPulseOximeterOn(), w.isSignInAllergyChecked(),
                w.isSignInAirwayRiskChecked(), w.isSignInBloodLossRiskChecked(), w.getSignInBy(), w.getSignInAt(),
                w.isTimeOutCompleted(), w.isTimeOutTeamIntroduced(), w.isTimeOutPatientSiteConfirmed(),
                w.isTimeOutCriticalEventsReviewed(), w.isTimeOutAntibioticWithin60Min(), w.isTimeOutImagingDisplayed(),
                w.isTimeOutCssdSterilityVerified(), w.getTimeOutBy(), w.getTimeOutAt(),
                w.isSignOutCompleted(), w.isSignOutProcedureRecorded(), w.isSignOutEquipmentIssuesChecked(),
                w.isSignOutRecoveryConcernsReviewed(), w.isSignOutSpecimensLabeled(),
                w.getSpongeCountInitial(), w.getSpongeCountAdded(), w.getSpongeCountFinal(),
                w.getInstrumentCountInitial(), w.getInstrumentCountAdded(), w.getInstrumentCountFinal(),
                w.getNeedleCountInitial(), w.getNeedleCountAdded(), w.getNeedleCountFinal(),
                w.isCountReconciled(), w.getCountDiscrepancyNotes(), w.getSignOutBy(), w.getSignOutAt()
            );
        }
    }

    public record OtAnesthesiaRequest(
        @NotBlank @Size(max = 32) String anesthesiaType,
        @Size(max = 120) String anesthetistName,
        LocalDateTime calledFromWardAt,
        LocalDateTime holdingArrivedAt,
        LocalDateTime wheelInAt,
        LocalDateTime inductionAt,
        LocalDateTime intubationAt,
        LocalDateTime incisionAt,
        LocalDateTime closureAt,
        LocalDateTime extubationAt,
        LocalDateTime wheelOutAt,
        LocalDateTime roomCleanedAt,
        @Size(max = 40) String airwayDevice,
        @Size(max = 40) String ettSize,
        @Size(max = 400) String inductionAgents,
        @Size(max = 400) String maintenanceAgents,
        @Size(max = 400) String regionalBlockDetails,
        @Min(0) Integer ivFluidsMl,
        @Min(0) Integer estimatedBloodLossMl,
        @Min(0) Integer urineOutputMl,
        @Min(0) Integer bloodUnitsTransfused,
        String vitalsTimelineJson,
        @Size(max = 1000) String intraOpDrugsNotes,
        @Size(max = 600) String intraOpComplications,
        Boolean signRecord
    ) {}

    public record OtAnesthesiaResponse(
        Long id,
        String anesthesiaType,
        String anesthetistName,
        LocalDateTime calledFromWardAt,
        LocalDateTime holdingArrivedAt,
        LocalDateTime wheelInAt,
        LocalDateTime inductionAt,
        LocalDateTime intubationAt,
        LocalDateTime incisionAt,
        LocalDateTime closureAt,
        LocalDateTime extubationAt,
        LocalDateTime wheelOutAt,
        LocalDateTime roomCleanedAt,
        String airwayDevice,
        String ettSize,
        String inductionAgents,
        String maintenanceAgents,
        String regionalBlockDetails,
        Integer ivFluidsMl,
        Integer estimatedBloodLossMl,
        Integer urineOutputMl,
        Integer bloodUnitsTransfused,
        String vitalsTimelineJson,
        String intraOpDrugsNotes,
        String intraOpComplications,
        String anesthetistSignedBy,
        LocalDateTime anesthetistSignedAt
    ) {
        public static OtAnesthesiaResponse from(OtAnesthesiaRecord a) {
            if (a == null) return null;
            return new OtAnesthesiaResponse(
                a.getId(), a.getAnesthesiaType(), a.getAnesthetistName(),
                a.getCalledFromWardAt(), a.getHoldingArrivedAt(), a.getWheelInAt(),
                a.getInductionAt(), a.getIntubationAt(), a.getIncisionAt(),
                a.getClosureAt(), a.getExtubationAt(), a.getWheelOutAt(), a.getRoomCleanedAt(),
                a.getAirwayDevice(), a.getEttSize(), a.getInductionAgents(),
                a.getMaintenanceAgents(), a.getRegionalBlockDetails(), a.getIvFluidsMl(),
                a.getEstimatedBloodLossMl(), a.getUrineOutputMl(), a.getBloodUnitsTransfused(),
                a.getVitalsTimelineJson(), a.getIntraOpDrugsNotes(), a.getIntraOpComplications(),
                a.getAnesthetistSignedBy(), a.getAnesthetistSignedAt()
            );
        }
    }

    public record OtOperativeNoteRequest(
        @Size(max = 500) String preOpDiagnosis,
        @Size(max = 500) String postOpDiagnosis,
        @Size(max = 300) String procedurePerformed,
        @Size(max = 120) String surgeonName,
        @Size(max = 120) String assistantName,
        @Size(max = 120) String scrubNurseName,
        @Size(max = 120) String circulatingNurseName,
        @Size(max = 200) String incisionType,
        @Size(max = 2000) String intraOpFindings,
        @Size(max = 3000) String operativeSteps,
        @Size(max = 600) String closureDetails,
        @Size(max = 400) String drainsPlaced,
        @Size(max = 400) String specimensSent,
        Long histopathLabTestId,
        @Size(max = 600) String intraOpComplications,
        @Size(max = 2000) String postOpInstructions,
        Boolean signNote
    ) {}

    public record OtPacuRequest(
        @Size(max = 32) String pacuBed,
        @Min(0) @Max(2) Integer pacuActivityScore,
        @Size(max = 200) String pacuActivityOther,
        @Min(0) @Max(2) Integer pacuRespirationScore,
        @Size(max = 200) String pacuRespirationOther,
        @Min(0) @Max(2) Integer pacuCirculationScore,
        @Min(0) @Max(2) Integer pacuConsciousnessScore,
        @Size(max = 200) String pacuConsciousnessOther,
        @Min(0) @Max(2) Integer pacuSpo2Score,
        @Min(0) @Max(10) Integer pacuPainVas,
        @Size(max = 600) String pacuVitalsNotes,
        Boolean pacuPonv,
        @Size(max = 32) String pacuDischargeStatus,
        Boolean pushPostOpOrders,
        Boolean npoPostOp,
        @Size(max = 120) String postOpDietType,
        @Size(max = 180) String postOpAnalgesicDrug,
        @Size(max = 60) String postOpAnalgesicDose,
        @Size(max = 24) String postOpAnalgesicRoute,
        @Size(max = 24) String postOpAnalgesicFreq,
        @Size(max = 200) String postOpDrainLineType,
        @Size(max = 120) String postOpDrainSite
    ) {}

    public record OtOperativeNoteResponse(
        Long id,
        String preOpDiagnosis,
        String postOpDiagnosis,
        String procedurePerformed,
        String surgeonName,
        String assistantName,
        String scrubNurseName,
        String circulatingNurseName,
        String incisionType,
        String intraOpFindings,
        String operativeSteps,
        String closureDetails,
        String drainsPlaced,
        String specimensSent,
        String histopathLabOrderNo,
        String intraOpComplications,
        String postOpInstructions,
        String surgeonSignedBy,
        LocalDateTime surgeonSignedAt,
        LocalDateTime pacuArrivedAt,
        String pacuBed,
        Integer pacuActivityScore,
        String pacuActivityOther,
        Integer pacuRespirationScore,
        String pacuRespirationOther,
        Integer pacuCirculationScore,
        Integer pacuConsciousnessScore,
        String pacuConsciousnessOther,
        Integer pacuSpo2Score,
        Integer pacuAldreteTotal,
        Integer pacuPainVas,
        String pacuVitalsNotes,
        boolean pacuPonv,
        String pacuDischargeStatus,
        String pacuDischargedBy,
        LocalDateTime pacuDischargedAt,
        boolean postOpOrdersPushed
    ) {
        public static OtOperativeNoteResponse from(OtOperativeNote n) {
            if (n == null) return null;
            return new OtOperativeNoteResponse(
                n.getId(), n.getPreOpDiagnosis(), n.getPostOpDiagnosis(), n.getProcedurePerformed(),
                n.getSurgeonName(), n.getAssistantName(), n.getScrubNurseName(), n.getCirculatingNurseName(),
                n.getIncisionType(), n.getIntraOpFindings(), n.getOperativeSteps(), n.getClosureDetails(),
                n.getDrainsPlaced(), n.getSpecimensSent(), n.getHistopathLabOrderNo(),
                n.getIntraOpComplications(), n.getPostOpInstructions(), n.getSurgeonSignedBy(), n.getSurgeonSignedAt(),
                n.getPacuArrivedAt(), n.getPacuBed(), n.getPacuActivityScore(), n.getPacuActivityOther(),
                n.getPacuRespirationScore(), n.getPacuRespirationOther(), n.getPacuCirculationScore(),
                n.getPacuConsciousnessScore(), n.getPacuConsciousnessOther(), n.getPacuSpo2Score(),
                n.getPacuAldreteTotal(), n.getPacuPainVas(), n.getPacuVitalsNotes(), n.isPacuPonv(),
                n.getPacuDischargeStatus(), n.getPacuDischargedBy(), n.getPacuDischargedAt(), n.isPostOpOrdersPushed()
            );
        }
    }

    // ---- Consumables & Implants ----

    public record OtConsumableRequest(
        @NotBlank @Size(max = 24) String itemType, // MEDICINE | CONSUMABLE | IMPLANT | EQUIPMENT
        Long medicineId,
        Long equipmentId,
        @Size(max = 40) String itemCode,
        @NotBlank @Size(max = 180) String itemName,
        @Size(max = 80) String lotSerialNo,
        @Size(max = 80) String udiCode,
        @Size(max = 120) String manufacturer,
        @NotNull @Min(1) Integer quantity,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        Boolean deductPharmacyStock,
        @Size(max = 400) String remarks
    ) {}

    public record OtConsumableResponse(
        Long id,
        String itemType,
        Long medicineId,
        String batchNo,
        Long equipmentId,
        String itemCode,
        String itemName,
        String lotSerialNo,
        String udiCode,
        String manufacturer,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        Long billedChargeId,
        String remarks,
        LocalDateTime createdAt,
        String createdBy
    ) {
        public static OtConsumableResponse from(OtCaseConsumable c) {
            return new OtConsumableResponse(
                c.getId(),
                c.getItemType(),
                c.getMedicine() != null ? c.getMedicine().getId() : null,
                c.getBatch() != null ? c.getBatch().getBatchNo() : null,
                c.getEquipment() != null ? c.getEquipment().getId() : null,
                c.getItemCode(),
                c.getItemName(),
                c.getLotSerialNo(),
                c.getUdiCode(),
                c.getManufacturer(),
                c.getQuantity(),
                c.getUnitPrice(),
                c.getTotalAmount(),
                c.getBilledChargeId(),
                c.getRemarks(),
                c.getCreatedAt(),
                c.getCreatedBy()
            );
        }
    }

    public record OtBillingPostRequest(
        @Size(max = 24) String billingMode, // PACKAGE | ITEMIZED | AAROGYASRI | EHS | INSURANCE
        @DecimalMin("0.00") BigDecimal overridePackageAmount,
        @DecimalMin("0.00") BigDecimal surgeonFee,
        @DecimalMin("0.00") BigDecimal assistantFee,
        @DecimalMin("0.00") BigDecimal anesthetistFee,
        @DecimalMin("0.00") BigDecimal otRoomFee,
        @DecimalMin("0.00") BigDecimal discountAmount,
        @Size(max = 24) String paymentMode
    ) {}

    public record OtBillingPostResponse(
        String otCaseNo,
        String billingMode,
        String billingStatus,
        String billRefNo,
        BigDecimal totalPostedAmount,
        int chargesPostedCount
    ) {}

    // ---- Readiness & Summary / Detail ----

    public record OtReadinessSnapshot(
        String drugAllergies,
        boolean npoOrderActive,
        int labOrdersCount,
        int labVerifiedCount,
        int radOrdersCount,
        int radVerifiedCount,
        int bloodRequestsCount,
        int bloodIssuedOrCrossmatchedCount,
        BigDecimal ipAdvancePaid
    ) {}

    public record OtSurgeryCaseSummary(
        Long id,
        String otCaseNo,
        String encounterType,
        Long patientId,
        String pmrn,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        Long ipAdmissionId,
        String ipid,
        String wardName,
        String bedNumber,
        String opid,
        Long procedureId,
        String procedureCode,
        String procedureName,
        String secondaryProcedures,
        String specialty,
        String laterality,
        String priority,
        Long otRoomId,
        String otRoomCode,
        String otRoomName,
        LocalDate scheduledDate,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        Integer estimatedDurationMinutes,
        String primarySurgeon,
        String assistantSurgeon,
        String anesthetist,
        String scrubNurse,
        String circulatingNurse,
        String status,
        String pacFitnessStatus,
        boolean preOpConsentsSigned,
        boolean whoSignInDone,
        boolean whoTimeOutDone,
        boolean whoSignOutDone,
        boolean operativeNoteSigned,
        Integer pacuAldreteTotal,
        String billingMode,
        String billingStatus,
        String billRefNo,
        BigDecimal billedAmount,
        String remarks
    ) {
        public static OtSurgeryCaseSummary from(
            OtSurgeryCase c,
            OtPacAssessment pac,
            OtPreopClearance preop,
            OtSafetyChecklist who,
            OtOperativeNote opNote
        ) {
            Patient p = c.getPatient();
            return new OtSurgeryCaseSummary(
                c.getId(),
                c.getOtCaseNo(),
                c.getEncounterType(),
                p != null ? p.getId() : null,
                c.getPmrn(),
                formatPatientName(p),
                p != null ? p.getAge() : null,
                p != null ? p.getAgeUnit() : null,
                p != null ? p.getGender() : null,
                p != null ? p.getMobileNumber() : null,
                c.getIpAdmission() != null ? c.getIpAdmission().getId() : null,
                c.getIpid(),
                c.getWardName(),
                c.getBedNumber(),
                c.getOpid(),
                c.getProcedure() != null ? c.getProcedure().getId() : null,
                c.getProcedureCode(),
                c.getProcedureName(),
                c.getSecondaryProcedures(),
                c.getSpecialty(),
                c.getLaterality(),
                c.getPriority(),
                c.getOtRoom() != null ? c.getOtRoom().getId() : null,
                c.getOtRoomCode(),
                c.getOtRoomName(),
                c.getScheduledDate(),
                c.getScheduledStart(),
                c.getScheduledEnd(),
                c.getEstimatedDurationMinutes(),
                c.getPrimarySurgeon(),
                c.getAssistantSurgeon(),
                c.getAnesthetist(),
                c.getScrubNurse(),
                c.getCirculatingNurse(),
                c.getStatus(),
                pac != null ? pac.getFitnessStatus() : "PENDING",
                preop != null && preop.isSurgicalConsentSigned() && preop.isAnesthesiaConsentSigned(),
                who != null && who.isSignInCompleted(),
                who != null && who.isTimeOutCompleted(),
                who != null && who.isSignOutCompleted(),
                opNote != null && opNote.getSurgeonSignedAt() != null,
                opNote != null ? opNote.getPacuAldreteTotal() : null,
                c.getBillingMode(),
                c.getBillingStatus(),
                c.getBillRefNo(),
                c.getBilledAmount(),
                c.getRemarks()
            );
        }
    }

    public record OtSurgeryCaseDetail(
        OtSurgeryCaseSummary summary,
        String requiredEquipment,
        String bloodRequirementNotes,
        String preOpDiagnosis,
        String npoInstruction,
        String remarks,
        String cancellationReason,
        String cancelledBy,
        LocalDateTime cancelledAt,
        boolean postToBilling,
        OtReadinessSnapshot readiness,
        OtPacResponse pac,
        OtPreopClearanceResponse preopClearance,
        OtWhoChecklistResponse whoChecklist,
        OtAnesthesiaResponse anesthesiaRecord,
        OtOperativeNoteResponse operativeNote,
        List<OtConsumableResponse> consumables
    ) {}

    // ---- Dashboard & Reports ----

    public record OtDashboardResponse(
        LocalDate date,
        long totalScheduled,
        long requestedPendingSchedule,
        long inPreOpHolding,
        long inOtRunning,
        long inPacuRecovery,
        long completedToday,
        long emergencyCases,
        long cancelledOrPostponed,
        List<OtRoomResponse> rooms,
        List<OtSurgeryCaseSummary> todayCases
    ) {}

    public record OtReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        long totalCases,
        long completedCases,
        long emergencyCases,
        long electiveCases,
        long cancelledCases,
        long postponedCases,
        double cancellationRatePct,
        double whoChecklistCompliancePct,
        double antibiotic60MinCompliancePct,
        double averageDurationMinutes,
        double averageTurnoverMinutes,
        BigDecimal totalBilledAmount,
        List<OtSurgeryCaseSummary> cases,
        List<ImplantRegisterItem> implants
    ) {}

    public record ImplantRegisterItem(
        String otCaseNo,
        LocalDate scheduledDate,
        String pmrn,
        String patientName,
        String ipid,
        String procedureName,
        String primarySurgeon,
        String itemName,
        String manufacturer,
        String lotSerialNo,
        String udiCode,
        Integer quantity,
        BigDecimal totalAmount
    ) {}
}
