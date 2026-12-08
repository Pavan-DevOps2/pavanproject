package com.hospital.management.dto;

import com.hospital.management.entity.BbBloodCollection;
import com.hospital.management.entity.BbBloodIssue;
import com.hospital.management.entity.BbBloodRequest;
import com.hospital.management.entity.BbBloodReturn;
import com.hospital.management.entity.BbComponentUnit;
import com.hospital.management.entity.BbCrossmatch;
import com.hospital.management.entity.BbDonor;
import com.hospital.management.entity.BbLabScreening;
import com.hospital.management.entity.BbTransfusionMonitor;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class BloodBankDtos {
    private BloodBankDtos() {}

    public record DashboardResponse(
        long totalUnits,
        long availableUnits,
        long todaysCollection,
        long todaysIssue,
        long pendingRequests,
        long nearExpiryUnits,
        long discardUnits,
        long quarantineUnits,
        List<StockMatrixRow> stockMatrix
    ) {}

    public record StockMatrixRow(
        String bloodGroup,
        long totalAvailable,
        Map<String, Long> byComponent
    ) {}

    // ---- 1. Donor ----
    public record DonorRequest(
        @NotBlank(message = "Donor name is required") String fullName,
        LocalDate dob,
        @NotNull(message = "Age is required") Integer age,
        @NotBlank(message = "Gender is required") String gender,
        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[6-9][0-9]{9}$", message = "Mobile number must be 10 digits starting from 6")
        String mobileNumber,
        String address,
        @NotBlank(message = "Blood group is required") String bloodGroup,
        @NotBlank(message = "ID proof type is required") String idProofType,
        @NotBlank(message = "ID proof number is required") String idProofNumber,
        String donorType,
        Boolean previousDonation,
        LocalDate lastDonationDate,
        BigDecimal weightKg,
        BigDecimal hemoglobinGdl,
        Integer bpSystolic,
        Integer bpDiastolic,
        Integer pulseBpm,
        String deferralStatus,
        String deferralReason,
        LocalDate deferralUntilDate
    ) {}

    public record DonorResponse(
        Long id, String donorCode, String fullName, LocalDate dob, Integer age, String gender,
        String mobileNumber, String address, String bloodGroup, String idProofType, String idProofNumber,
        String donorType, boolean previousDonation, LocalDate lastDonationDate,
        BigDecimal weightKg, BigDecimal hemoglobinGdl, Integer bpSystolic, Integer bpDiastolic,
        Integer pulseBpm, String deferralStatus, String deferralReason, LocalDate deferralUntilDate,
        LocalDateTime createdAt
    ) {
        public static DonorResponse from(BbDonor d) {
            return new DonorResponse(
                d.getId(), d.getDonorCode(), d.getFullName(), d.getDob(), d.getAge(), d.getGender(),
                d.getMobileNumber(), d.getAddress(), d.getBloodGroup(), d.getIdProofType(), d.getIdProofNumber(),
                d.getDonorType(), d.isPreviousDonation(), d.getLastDonationDate(),
                d.getWeightKg(), d.getHemoglobinGdl(), d.getBpSystolic(), d.getBpDiastolic(),
                d.getPulseBpm(), d.getDeferralStatus(), d.getDeferralReason(), d.getDeferralUntilDate(),
                d.getCreatedAt()
            );
        }
    }

    // ---- 2. Collection ----
    public record CollectionRequest(
        @NotNull(message = "Donor ID is required") Long donorId,
        String donationType,
        LocalDateTime collectionDateTime,
        @NotBlank(message = "Collection bag number is required") String collectionBagNumber,
        String bagType,
        Integer collectionVolumeMl,
        String phlebotomist,
        String collectionSite,
        String adverseReaction,
        String collectionStatus
    ) {}

    public record CollectionResponse(
        Long id, String donationCode, Long donorId, String donorCode, String donorName,
        String bloodGroup, String donationType, LocalDateTime collectionDateTime,
        String collectionBagNumber, String bagType, Integer collectionVolumeMl,
        String phlebotomist, String collectionSite, String adverseReaction,
        String collectionStatus, String labStatus
    ) {
        public static CollectionResponse from(BbBloodCollection c) {
            return new CollectionResponse(
                c.getId(), c.getDonationCode(),
                c.getDonor().getId(), c.getDonor().getDonorCode(), c.getDonor().getFullName(),
                c.getBloodGroup(), c.getDonationType(), c.getCollectionDateTime(),
                c.getCollectionBagNumber(), c.getBagType(), c.getCollectionVolumeMl(),
                c.getPhlebotomist(), c.getCollectionSite(), c.getAdverseReaction(),
                c.getCollectionStatus(), c.getLabStatus()
            );
        }
    }

    // ---- 3. Lab Screening ----
    public record LabScreeningRequest(
        @NotNull(message = "Collection ID is required") Long collectionId,
        @NotBlank(message = "Sample barcode is required") String sampleBarcode,
        @NotBlank(message = "ABO group is required") String aboGroup,
        @NotBlank(message = "Rh typing is required") String rhTyping,
        String hivStatus,
        String hbsagStatus,
        String hcvStatus,
        String syphilisStatus,
        String malariaStatus,
        String testMethod,
        String kitLotNumber,
        String technician,
        String verifiedBy,
        String finalStatus
    ) {}

    public record LabScreeningResponse(
        Long id, Long collectionId, String donationCode, String collectionBagNumber, String donorName,
        String sampleBarcode, String aboGroup, String rhTyping,
        String hivStatus, String hbsagStatus, String hcvStatus, String syphilisStatus, String malariaStatus,
        String testMethod, String kitLotNumber, String technician, String verifiedBy,
        LocalDateTime testedAt, String finalStatus
    ) {
        public static LabScreeningResponse from(BbLabScreening s) {
            BbBloodCollection c = s.getCollection();
            return new LabScreeningResponse(
                s.getId(), c.getId(), c.getDonationCode(), c.getCollectionBagNumber(),
                c.getDonor().getFullName(), s.getSampleBarcode(), s.getAboGroup(), s.getRhTyping(),
                s.getHivStatus(), s.getHbsagStatus(), s.getHcvStatus(), s.getSyphilisStatus(), s.getMalariaStatus(),
                s.getTestMethod(), s.getKitLotNumber(), s.getTechnician(), s.getVerifiedBy(),
                s.getTestedAt(), s.getFinalStatus()
            );
        }
    }

    // ---- 4 & 5. Component Prep & Inventory ----
    public record ComponentPrepRequest(
        @NotNull(message = "Collection ID is required") Long collectionId,
        @NotBlank(message = "Component type is required") String componentType,
        String componentBagNumber,
        Integer volumeMl,
        LocalDateTime preparationDateTime,
        LocalDateTime expiryDateTime,
        String storageCentre,
        String storageEquipment,
        String shelfPosition,
        String preparedBy,
        String verifiedBy
    ) {}

    public record ComponentUnitResponse(
        Long id, String componentBagNumber, Long collectionId, String donationCode, String parentBagNumber,
        String bloodGroup, String componentType, Integer volumeMl,
        LocalDateTime collectionDateTime, LocalDateTime preparationDateTime, LocalDateTime expiryDateTime,
        String storageCentre, String storageEquipment, String shelfPosition,
        String preparedBy, String verifiedBy, String stockStatus,
        String reservedRequestCode, String discardReason, boolean nearExpiry
    ) {
        public static ComponentUnitResponse from(BbComponentUnit u) {
            boolean near = ("AVAILABLE".equals(u.getStockStatus()) || "RESERVED".equals(u.getStockStatus()))
                && u.getExpiryDateTime() != null
                && !u.getExpiryDateTime().isBefore(LocalDateTime.now())
                && u.getExpiryDateTime().isBefore(LocalDateTime.now().plusDays(5));
            return new ComponentUnitResponse(
                u.getId(), u.getComponentBagNumber(),
                u.getCollection() != null ? u.getCollection().getId() : null,
                u.getCollection() != null ? u.getCollection().getDonationCode() : null,
                u.getParentBagNumber(), u.getBloodGroup(), u.getComponentType(), u.getVolumeMl(),
                u.getCollectionDateTime(), u.getPreparationDateTime(), u.getExpiryDateTime(),
                u.getStorageCentre(), u.getStorageEquipment(), u.getShelfPosition(),
                u.getPreparedBy(), u.getVerifiedBy(), u.getStockStatus(),
                u.getReservedRequestCode(), u.getDiscardReason(), near
            );
        }
    }

    // ---- 6. Patient Blood Request & Sample Acceptance ----
    public record BloodRequestCreate(
        String patientScope,
        String ipid,
        String pmrn,
        String opid,
        String patientName,
        Integer age,
        String gender,
        String wardOrDepartment,
        String bedNumber,
        String consultantDoctor,
        String diagnosis,
        @NotBlank(message = "Patient blood group is required") String patientBloodGroup,
        @NotBlank(message = "Component required is required") String componentRequired,
        @NotNull @Min(1) Integer unitsRequested,
        LocalDateTime requiredDateTime,
        String priority,
        String indication,
        String specialRequirements
    ) {}

    public record SampleDecisionRequest(
        String sampleId,
        LocalDateTime sampleCollectionDate,
        String sampleType,
        Boolean labelVerified,
        Boolean patientIdVerified,
        String sampleCondition,
        Integer sampleVolumeMl,
        String collectionStaff,
        @NotBlank(message = "Sample decision is required") String sampleDecision
    ) {}

    public record BloodRequestResponse(
        Long id, String requestCode, LocalDateTime requestDateTime, String patientScope,
        Long patientId, Long ipAdmissionId, String pmrn, String opid, String ipid,
        String patientName, Integer age, String gender, String wardOrDepartment, String bedNumber,
        String consultantDoctor, String diagnosis, String patientBloodGroup, String componentRequired,
        Integer unitsRequested, Integer unitsIssued, LocalDateTime requiredDateTime,
        String priority, String indication, String specialRequirements, String requestedBy,
        String sampleId, LocalDateTime sampleCollectionDate, LocalDateTime sampleReceivedDate,
        String sampleReceivedBy, String sampleType, boolean labelVerified, boolean patientIdVerified,
        String sampleCondition, Integer sampleVolumeMl, String collectionStaff,
        String sampleDecision, String status
    ) {
        public static BloodRequestResponse from(BbBloodRequest r) {
            return new BloodRequestResponse(
                r.getId(), r.getRequestCode(), r.getRequestDateTime(), r.getPatientScope(),
                r.getPatient() != null ? r.getPatient().getId() : null,
                r.getIpAdmission() != null ? r.getIpAdmission().getId() : null,
                r.getPmrn(), r.getOpid(), r.getIpid(),
                r.getPatientName(), r.getAge(), r.getGender(), r.getWardOrDepartment(), r.getBedNumber(),
                r.getConsultantDoctor(), r.getDiagnosis(), r.getPatientBloodGroup(), r.getComponentRequired(),
                r.getUnitsRequested(), r.getUnitsIssued(), r.getRequiredDateTime(),
                r.getPriority(), r.getIndication(), r.getSpecialRequirements(), r.getRequestedBy(),
                r.getSampleId(), r.getSampleCollectionDate(), r.getSampleReceivedDate(),
                r.getSampleReceivedBy(), r.getSampleType(), r.isLabelVerified(), r.isPatientIdVerified(),
                r.getSampleCondition(), r.getSampleVolumeMl(), r.getCollectionStaff(),
                r.getSampleDecision(), r.getStatus()
            );
        }
    }

    // ---- 7. Crossmatch ----
    public record CrossmatchCreateRequest(
        @NotNull(message = "Request ID is required") Long requestId,
        @NotNull(message = "Component Unit ID is required") Long componentUnitId,
        String compatibilityMethod,
        @NotBlank(message = "Crossmatch result is required") String crossmatchResult,
        String verifiedBy,
        Integer validityHours
    ) {}

    public record CrossmatchResponse(
        Long id, String crossmatchCode, Long requestId, String requestCode, String patientName,
        String pmrn, String ipid, Long componentUnitId, String componentBagNumber,
        String patientBloodGroup, String donorBloodGroup, String componentRequired,
        String compatibilityMethod, String crossmatchResult, String performedBy, String verifiedBy,
        LocalDateTime resultDateTime, LocalDateTime validUntil, String status
    ) {
        public static CrossmatchResponse from(BbCrossmatch x) {
            BbBloodRequest r = x.getBloodRequest();
            BbComponentUnit u = x.getComponentUnit();
            return new CrossmatchResponse(
                x.getId(), x.getCrossmatchCode(), r.getId(), r.getRequestCode(), r.getPatientName(),
                r.getPmrn(), r.getIpid(), u.getId(), u.getComponentBagNumber(),
                x.getPatientBloodGroup(), x.getDonorBloodGroup(), x.getComponentRequired(),
                x.getCompatibilityMethod(), x.getCrossmatchResult(), x.getPerformedBy(), x.getVerifiedBy(),
                x.getResultDateTime(), x.getValidUntil(), x.getStatus()
            );
        }
    }

    // ---- 8. Blood Issue ----
    public record BloodIssueCreateRequest(
        @NotNull(message = "Crossmatch ID is required") Long crossmatchId,
        String receivedBy,
        Boolean postToBilling,
        Long billingServiceId
    ) {}

    public record BloodIssueResponse(
        Long id, String issueCode, Long requestId, String requestCode, String patientScope,
        String pmrn, String ipid, String patientName, String wardOrDepartment, String bedNumber,
        String consultantDoctor, Long componentUnitId, String componentBagNumber,
        String componentType, String bloodGroup, Long crossmatchId, String crossmatchCode,
        LocalDateTime issueDateTime, String issuedBy, String receivedBy, String issueStatus,
        boolean postToBilling, Long billingServiceId, Long billedChargeId, boolean chargeCancelled
    ) {
        public static BloodIssueResponse from(BbBloodIssue i) {
            BbBloodRequest r = i.getBloodRequest();
            BbComponentUnit u = i.getComponentUnit();
            return new BloodIssueResponse(
                i.getId(), i.getIssueCode(), r.getId(), r.getRequestCode(), r.getPatientScope(),
                r.getPmrn(), r.getIpid(), r.getPatientName(), r.getWardOrDepartment(), r.getBedNumber(),
                r.getConsultantDoctor(), u.getId(), u.getComponentBagNumber(),
                u.getComponentType(), u.getBloodGroup(),
                i.getCrossmatch() != null ? i.getCrossmatch().getId() : null,
                i.getCrossmatch() != null ? i.getCrossmatch().getCrossmatchCode() : null,
                i.getIssueDateTime(), i.getIssuedBy(), i.getReceivedBy(), i.getIssueStatus(),
                i.isPostToBilling(), i.getBillingServiceId(), i.getBilledChargeId(), i.isChargeCancelled()
            );
        }
    }

    // ---- 9. Transfusion Monitoring ----
    public record TransfusionMonitorRequest(
        @NotNull(message = "Issue ID is required") Long issueId,
        LocalDateTime transfusionStartTime,
        LocalDateTime transfusionEndTime,
        String nurseName,
        String doctorName,
        BigDecimal baselineTempC, Integer baselinePulse, String baselineBp, Integer baselineRespRate, Integer baselineSpo2,
        BigDecimal duringTempC, Integer duringPulse, String duringBp, Integer duringRespRate, Integer duringSpo2,
        BigDecimal endTempC, Integer endPulse, String endBp, Integer endRespRate, Integer endSpo2,
        Boolean reactionOccurred,
        String reactionSeverity,
        String reactionNotes,
        String status
    ) {}

    public record TransfusionMonitorResponse(
        Long id, String transfusionCode, Long issueId, String issueCode, String componentBagNumber,
        String componentType, String bloodGroup, String patientName, String pmrn, String ipid,
        LocalDateTime transfusionStartTime, LocalDateTime transfusionEndTime,
        String nurseName, String doctorName,
        BigDecimal baselineTempC, Integer baselinePulse, String baselineBp, Integer baselineRespRate, Integer baselineSpo2,
        BigDecimal duringTempC, Integer duringPulse, String duringBp, Integer duringRespRate, Integer duringSpo2,
        BigDecimal endTempC, Integer endPulse, String endBp, Integer endRespRate, Integer endSpo2,
        boolean reactionOccurred, String reactionSeverity, String reactionNotes, String status
    ) {
        public static TransfusionMonitorResponse from(BbTransfusionMonitor t) {
            BbBloodIssue i = t.getBloodIssue();
            BbBloodRequest r = i.getBloodRequest();
            BbComponentUnit u = i.getComponentUnit();
            return new TransfusionMonitorResponse(
                t.getId(), t.getTransfusionCode(), i.getId(), i.getIssueCode(),
                u.getComponentBagNumber(), u.getComponentType(), u.getBloodGroup(),
                r.getPatientName(), r.getPmrn(), r.getIpid(),
                t.getTransfusionStartTime(), t.getTransfusionEndTime(),
                t.getNurseName(), t.getDoctorName(),
                t.getBaselineTempC(), t.getBaselinePulse(), t.getBaselineBp(), t.getBaselineRespRate(), t.getBaselineSpo2(),
                t.getDuringTempC(), t.getDuringPulse(), t.getDuringBp(), t.getDuringRespRate(), t.getDuringSpo2(),
                t.getEndTempC(), t.getEndPulse(), t.getEndBp(), t.getEndRespRate(), t.getEndSpo2(),
                t.isReactionOccurred(), t.getReactionSeverity(), t.getReactionNotes(), t.getStatus()
            );
        }
    }

    // ---- 10. Blood Return ----
    public record BloodReturnRequest(
        @NotNull(message = "Issue ID is required") Long issueId,
        String returnedBy,
        String reasonForReturn,
        String bagSealCondition,
        String storageTempEvidence,
        String transportConditions,
        String returnRemarks,
        @NotBlank(message = "Assessment decision is required") String assessmentDecision,
        Boolean cancelPostedIpCharge
    ) {}

    public record BloodReturnResponse(
        Long id, String returnCode, Long issueId, String issueCode, String componentBagNumber,
        String componentType, String patientName, String pmrn, String ipid,
        LocalDateTime issueDateTime, LocalDateTime returnDateTime,
        String returnedBy, String receivedBy, String reasonForReturn,
        String bagSealCondition, String storageTempEvidence, String transportConditions,
        String returnRemarks, String assessmentDecision, boolean chargeCancelled
    ) {
        public static BloodReturnResponse from(BbBloodReturn rt) {
            BbBloodIssue i = rt.getBloodIssue();
            BbBloodRequest rq = i.getBloodRequest();
            BbComponentUnit u = i.getComponentUnit();
            return new BloodReturnResponse(
                rt.getId(), rt.getReturnCode(), i.getId(), i.getIssueCode(),
                u.getComponentBagNumber(), u.getComponentType(), rq.getPatientName(), rq.getPmrn(), rq.getIpid(),
                i.getIssueDateTime(), rt.getReturnDateTime(),
                rt.getReturnedBy(), rt.getReceivedBy(), rt.getReasonForReturn(),
                rt.getBagSealCondition(), rt.getStorageTempEvidence(), rt.getTransportConditions(),
                rt.getReturnRemarks(), rt.getAssessmentDecision(), rt.isChargeCancelled()
            );
        }
    }
}
