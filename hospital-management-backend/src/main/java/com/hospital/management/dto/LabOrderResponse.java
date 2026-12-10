package com.hospital.management.dto;

import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.Patient;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record LabOrderResponse(
    Long id,
    String labOrderNo,
    String encounterType,
    Long patientId,
    String pmrn,
    String patientName,
    Integer age,
    String ageUnit,
    String gender,
    String mobileNumber,
    String opid,
    Long ipAdmissionId,
    String ipid,
    String wardName,
    String bedNumber,
    String orderingDoctor,
    LocalDateTime orderDateTime,
    String priority,
    String billingStatus,
    String billRefNo,
    String status,
    String notes,
    List<LabOrderTestDto> tests
) {
    public record LabOrderTestDto(
        Long id,
        Long labTestId,
        String testCode,
        String testName,
        String departmentName,
        String testType,
        String sampleCode,
        String sampleName,
        String templateCode,
        String templateType,
        String templateName,
        String signatoryTitle,
        String headerNote,
        String footerDisclaimer,
        String technicianSignature,
        String administratorSignature,
        String pathologistSignature,
        String sampleBarcode,
        LocalDateTime collectedAt,
        LocalDateTime enteredAt,
        String enteredBy,
        LocalDateTime verifiedAt,
        String verifiedBy,
        String status,
        String descriptiveFindings,
        String descriptiveImpression,
        String cultureOrganism,
        String cultureColonyCount,
        String sensitivityJson,
        String pathologistNote,
        boolean chargedToIp,
        Integer tatHours,
        boolean outsourced,
        boolean sampleRejected,
        String sampleRejectionReason,
        LocalDateTime sampleRejectedAt,
        String sampleRejectedBy,
        int redrawCount,
        boolean hasCriticalValue,
        String criticalNotifiedTo,
        LocalDateTime criticalNotifiedAt,
        String criticalNotifiedBy,
        String criticalNotificationNote,
        List<LabResultValueDto> values
    ) {
        public static LabOrderTestDto from(LabOrderTest ot, List<LabResultValue> values) {
            return from(ot, values, null);
        }

        public static LabOrderTestDto from(
            LabOrderTest ot,
            List<LabResultValue> values,
            com.hospital.management.entity.LabReportTemplate fallbackTemplate
        ) {
            String techSig = ot.getTechnicianSignatureSnapshot() != null
                ? ot.getTechnicianSignatureSnapshot()
                : (fallbackTemplate != null ? fallbackTemplate.getTechnicianSignature() : null);
            String adminSig = ot.getAdministratorSignatureSnapshot() != null
                ? ot.getAdministratorSignatureSnapshot()
                : (fallbackTemplate != null ? fallbackTemplate.getAdministratorSignature() : null);
            String pathSig = ot.getPathologistSignatureSnapshot() != null
                ? ot.getPathologistSignatureSnapshot()
                : (fallbackTemplate != null ? fallbackTemplate.getPathologistSignature() : null);
            List<LabResultValueDto> valueDtos = values.stream().map(LabResultValueDto::from).toList();
            boolean hasCritical = valueDtos.stream().anyMatch(
                v -> "CRITICAL_LOW".equalsIgnoreCase(v.abnormalFlag())
                    || "CRITICAL_HIGH".equalsIgnoreCase(v.abnormalFlag())
            );
            Integer tatHours = ot.getLabTest() != null ? ot.getLabTest().getTatHours() : 4;
            boolean outsourced = ot.getLabTest() != null && ot.getLabTest().isOutsourced();
            return new LabOrderTestDto(
                ot.getId(),
                ot.getLabTest().getId(),
                ot.getTestCodeSnapshot(),
                ot.getTestNameSnapshot(),
                ot.getDepartmentNameSnapshot(),
                ot.getTestTypeSnapshot(),
                ot.getSampleCodeSnapshot(),
                ot.getSampleNameSnapshot(),
                ot.getTemplateCodeSnapshot(),
                ot.getTemplateTypeSnapshot(),
                ot.getTemplateNameSnapshot(),
                ot.getSignatoryTitleSnapshot(),
                ot.getHeaderNoteSnapshot(),
                ot.getFooterDisclaimerSnapshot(),
                techSig,
                adminSig,
                pathSig,
                ot.getSampleBarcode(),
                ot.getCollectedAt(),
                ot.getEnteredAt(),
                ot.getEnteredBy(),
                ot.getVerifiedAt(),
                ot.getVerifiedBy(),
                ot.getStatus(),
                ot.getDescriptiveFindings(),
                ot.getDescriptiveImpression(),
                ot.getCultureOrganism(),
                ot.getCultureColonyCount(),
                ot.getSensitivityJson(),
                ot.getPathologistNote(),
                ot.isChargedToIp(),
                tatHours,
                outsourced,
                Boolean.TRUE.equals(ot.getSampleRejected()),
                ot.getSampleRejectionReason(),
                ot.getSampleRejectedAt(),
                ot.getSampleRejectedBy(),
                ot.getRedrawCount() != null ? ot.getRedrawCount() : 0,
                hasCritical,
                ot.getCriticalNotifiedTo(),
                ot.getCriticalNotifiedAt(),
                ot.getCriticalNotifiedBy(),
                ot.getCriticalNotificationNote(),
                valueDtos
            );
        }
    }

    public record LabResultValueDto(
        Long id,
        Long parameterId,
        String parameterCode,
        String parameterName,
        String groupHeader,
        String unit,
        String dataType,
        String allowedOptions,
        String resultValue,
        String referenceRange,
        BigDecimal normalLow,
        BigDecimal normalHigh,
        BigDecimal criticalLow,
        BigDecimal criticalHigh,
        String abnormalFlag,
        String remarks,
        Integer displayOrder
    ) {
        public static LabResultValueDto from(LabResultValue v) {
            return new LabResultValueDto(
                v.getId(),
                v.getParameterId(),
                v.getParameterCodeSnapshot(),
                v.getParameterNameSnapshot(),
                v.getGroupHeaderSnapshot(),
                v.getUnitSnapshot(),
                v.getDataTypeSnapshot(),
                v.getAllowedOptionsSnapshot(),
                v.getResultValue(),
                v.getReferenceRangeSnapshot(),
                v.getNormalLowSnapshot(),
                v.getNormalHighSnapshot(),
                v.getCriticalLowSnapshot(),
                v.getCriticalHighSnapshot(),
                v.getAbnormalFlag(),
                v.getRemarks(),
                v.getDisplayOrder()
            );
        }
    }

    public static LabOrderResponse from(LabOrder order, List<LabOrderTestDto> tests) {
        Patient p = order.getPatient();
        String fullName = Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));

        return new LabOrderResponse(
            order.getId(),
            order.getLabOrderNo(),
            order.getEncounterType(),
            p.getId(),
            order.getPmrn(),
            fullName,
            p.getAge(),
            p.getAgeUnit(),
            p.getGender(),
            p.getMobileNumber(),
            order.getOpid(),
            order.getIpAdmission() != null ? order.getIpAdmission().getId() : null,
            order.getIpid(),
            order.getWardName(),
            order.getBedNumber(),
            order.getOrderingDoctor(),
            order.getOrderDateTime(),
            order.getPriority(),
            order.getBillingStatus(),
            order.getBillRefNo(),
            order.getStatus(),
            order.getNotes(),
            tests
        );
    }
}
