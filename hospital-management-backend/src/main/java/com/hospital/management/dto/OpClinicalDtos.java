package com.hospital.management.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class OpClinicalDtos {

    public record PrescriptionItemDto(
        Long id,
        Long medicineId,
        String drugName,
        String dose,
        String route,
        String frequency,
        Integer durationDays,
        Integer quantity,
        String instructions
    ) {}

    public record ConsultationSaveRequest(
        String chiefComplaints,
        String historyOfPresentIllness,
        String pastHistory,
        String allergies,
        Integer bpSystolic,
        Integer bpDiastolic,
        Integer pulseBpm,
        BigDecimal tempF,
        Integer spo2Pct,
        BigDecimal weightKg,
        BigDecimal heightCm,
        String examinationFindings,
        String provisionalDiagnosis,
        String icdCode,
        String clinicalAdvice,
        LocalDate followUpDate,
        Boolean admissionAdvised,
        String admissionAdviceNotes,
        String consultationStatus,
        List<PrescriptionItemDto> prescriptions,
        String editReason
    ) {
        public ConsultationSaveRequest(
            String chiefComplaints,
            String historyOfPresentIllness,
            String pastHistory,
            String allergies,
            Integer bpSystolic,
            Integer bpDiastolic,
            Integer pulseBpm,
            BigDecimal tempF,
            Integer spo2Pct,
            BigDecimal weightKg,
            BigDecimal heightCm,
            String examinationFindings,
            String provisionalDiagnosis,
            String icdCode,
            String clinicalAdvice,
            LocalDate followUpDate,
            Boolean admissionAdvised,
            String admissionAdviceNotes,
            String consultationStatus,
            List<PrescriptionItemDto> prescriptions
        ) {
            this(
                chiefComplaints, historyOfPresentIllness, pastHistory, allergies,
                bpSystolic, bpDiastolic, pulseBpm, tempF, spo2Pct, weightKg, heightCm,
                examinationFindings, provisionalDiagnosis, icdCode, clinicalAdvice, followUpDate,
                admissionAdvised, admissionAdviceNotes, consultationStatus, prescriptions, null
            );
        }
    }

    public record OpQueueItemResponse(
        Long consultationId,
        String opid,
        Long patientId,
        String pmrn,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String doctor,
        String specialization,
        String unitName,
        LocalDate registrationDate,
        LocalDateTime createdAt,
        String consultationStatus,
        String provisionalDiagnosis,
        boolean admissionAdvised,
        String admissionAdviceNotes
    ) {}

    public record ConsultationResponse(
        Long id,
        String opid,
        Long patientId,
        String pmrn,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String doctor,
        String specialization,
        String unitName,
        LocalDate registrationDate,
        String chiefComplaints,
        String historyOfPresentIllness,
        String pastHistory,
        String allergies,
        Integer bpSystolic,
        Integer bpDiastolic,
        Integer pulseBpm,
        BigDecimal tempF,
        Integer spo2Pct,
        BigDecimal weightKg,
        BigDecimal heightCm,
        String examinationFindings,
        String provisionalDiagnosis,
        String icdCode,
        String clinicalAdvice,
        LocalDate followUpDate,
        boolean admissionAdvised,
        String admissionAdviceNotes,
        String consultationStatus,
        LocalDateTime completedAt,
        String completedBy,
        String lastEditReason,
        LocalDateTime lastEditedAt,
        String lastEditedBy,
        List<PrescriptionItemDto> prescriptions,
        List<LabOrderResponse> labOrders,
        List<RadiologyDtos.OrderResponse> radiologyOrders,
        String patientTitle,
        String patientFullName,
        String guardianName,
        String patientType,
        String patientAddress,
        String aadharNumber,
        LocalDateTime visitCreatedAt
    ) {
        public ConsultationResponse(
            Long id,
            String opid,
            Long patientId,
            String pmrn,
            String patientName,
            Integer age,
            String ageUnit,
            String gender,
            String mobileNumber,
            String doctor,
            String specialization,
            String unitName,
            LocalDate registrationDate,
            String chiefComplaints,
            String historyOfPresentIllness,
            String pastHistory,
            String allergies,
            Integer bpSystolic,
            Integer bpDiastolic,
            Integer pulseBpm,
            BigDecimal tempF,
            Integer spo2Pct,
            BigDecimal weightKg,
            BigDecimal heightCm,
            String examinationFindings,
            String provisionalDiagnosis,
            String icdCode,
            String clinicalAdvice,
            LocalDate followUpDate,
            boolean admissionAdvised,
            String admissionAdviceNotes,
            String consultationStatus,
            LocalDateTime completedAt,
            String completedBy,
            String lastEditReason,
            LocalDateTime lastEditedAt,
            String lastEditedBy,
            List<PrescriptionItemDto> prescriptions,
            List<LabOrderResponse> labOrders,
            List<RadiologyDtos.OrderResponse> radiologyOrders
        ) {
            this(
                id, opid, patientId, pmrn, patientName, age, ageUnit, gender, mobileNumber,
                doctor, specialization, unitName, registrationDate,
                chiefComplaints, historyOfPresentIllness, pastHistory, allergies,
                bpSystolic, bpDiastolic, pulseBpm, tempF, spo2Pct, weightKg, heightCm,
                examinationFindings, provisionalDiagnosis, icdCode, clinicalAdvice, followUpDate,
                admissionAdvised, admissionAdviceNotes, consultationStatus,
                completedAt, completedBy, lastEditReason, lastEditedAt, lastEditedBy,
                prescriptions, labOrders, radiologyOrders,
                null, patientName, null, null, null, null, null
            );
        }
    }
}
