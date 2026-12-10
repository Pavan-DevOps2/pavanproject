package com.hospital.management.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.ModelCaseDayNote;
import com.hospital.management.entity.ModelCaseInvestigation;
import com.hospital.management.entity.ModelCaseTreatment;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ModelCaseDtos {
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private ModelCaseDtos() {}

    public record DayNoteDto(
        Long id,
        @Min(1) @Max(60) int dayNumber,
        String roundType,
        String severityFlag,
        String doctorSubjective,
        String doctorObjective,
        String doctorAssessment,
        String doctorPlanAndAdvice,
        String doctorMedicationsSummary,
        String nursingShift,
        String nursingShiftNote,
        String nursingTaskTitle,
        String nursingTaskCategory,
        String nursingTaskInstructions
    ) {
        public static DayNoteDto from(ModelCaseDayNote n) {
            return new DayNoteDto(
                n.getId(),
                n.getDayNumber(),
                n.getRoundType(),
                n.getSeverityFlag(),
                n.getDoctorSubjective(),
                n.getDoctorObjective(),
                n.getDoctorAssessment(),
                n.getDoctorPlanAndAdvice(),
                n.getDoctorMedicationsSummary(),
                n.getNursingShift(),
                n.getNursingShiftNote(),
                n.getNursingTaskTitle(),
                n.getNursingTaskCategory(),
                n.getNursingTaskInstructions()
            );
        }
    }

    public record LabResultParamDto(
        Long parameterId,
        String parameterCode,
        String parameterName,
        String unit,
        String referenceRange,
        String resultValue,
        String abnormalFlag,
        String remarks
    ) {}

    public static List<LabResultParamDto> parseResultValues(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return JSON_MAPPER.readValue(json, new TypeReference<List<LabResultParamDto>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    public static String toResultValuesJson(List<LabResultParamDto> values) {
        if (values == null || values.isEmpty()) return null;
        List<LabResultParamDto> nonEmpty = values.stream()
            .filter(v -> v != null && v.resultValue() != null && !v.resultValue().isBlank())
            .toList();
        if (nonEmpty.isEmpty()) return null;
        try {
            return JSON_MAPPER.writeValueAsString(nonEmpty);
        } catch (Exception ex) {
            return null;
        }
    }

    public record InvestigationDto(
        Long id,
        @NotBlank(message = "Category is required") String category,
        Long labTestId,
        Long radiologyStudyId,
        String itemCodeSnapshot,
        String itemNameSnapshot,
        @Min(1) @Max(60) int dayNumber,
        String priority,
        String clinicalIndication,
        Boolean mandatory,
        List<LabResultParamDto> resultValues,
        String descriptiveFindings,
        String descriptiveImpression,
        String cultureOrganism,
        String cultureColonyCount,
        String pathologistNote,
        String bloodComponentType,
        String bloodGroup,
        Integer bloodUnits
    ) {
        public static InvestigationDto from(ModelCaseInvestigation i) {
            return new InvestigationDto(
                i.getId(),
                i.getCategory(),
                i.getLabTestId(),
                i.getRadiologyStudyId(),
                i.getItemCodeSnapshot(),
                i.getItemNameSnapshot(),
                i.getDayNumber(),
                i.getPriority(),
                i.getClinicalIndication(),
                i.isMandatory(),
                parseResultValues(i.getResultValuesJson()),
                i.getDescriptiveFindings(),
                i.getDescriptiveImpression(),
                i.getCultureOrganism(),
                i.getCultureColonyCount(),
                i.getPathologistNote(),
                i.getBloodComponentType(),
                i.getBloodGroup(),
                i.getBloodUnits()
            );
        }
    }

    public record TreatmentDto(
        Long id,
        @NotBlank(message = "Treatment type is required") String treatmentType,
        String drugName,
        String dose,
        String route,
        String frequency,
        String scheduleTimes,
        @Min(1) @Max(60) int durationDays,
        Long serviceId,
        String serviceNameSnapshot,
        @Min(1) @Max(60) int startDay,
        Boolean dailyRepeat,
        @Min(1) @Max(50) int quantity,
        String instructions
    ) {
        public static TreatmentDto from(ModelCaseTreatment t) {
            return new TreatmentDto(
                t.getId(),
                t.getTreatmentType(),
                t.getDrugName(),
                t.getDose(),
                t.getRoute(),
                t.getFrequency(),
                t.getScheduleTimes(),
                t.getDurationDays(),
                t.getServiceId(),
                t.getServiceNameSnapshot(),
                t.getStartDay(),
                t.isDailyRepeat(),
                t.getQuantity(),
                t.getInstructions()
            );
        }
    }

    public record CaseSheetRequest(
        String caseSheetCode,
        @NotBlank(message = "Diagnosis name is required") String diagnosisName,
        String icdCode,
        @NotBlank(message = "Specialization / department is required") String specialization,
        String admissionType,
        Boolean active,
        @NotNull Boolean maleAllowed,
        @NotNull @Min(0) @Max(125) Integer maleMinAge,
        @NotNull @Min(0) @Max(125) Integer maleMaxAge,
        @NotNull Boolean femaleAllowed,
        @NotNull @Min(0) @Max(125) Integer femaleMinAge,
        @NotNull @Min(0) @Max(125) Integer femaleMaxAge,
        @NotNull @Min(1) @Max(60) Integer minStayDays,
        @NotNull @Min(1) @Max(60) Integer maxStayDays,
        String nursingDiagnosis,
        String nursingExpectedGoal,
        String nursingInterventions,
        String defaultDietType,
        BigDecimal tempMinF,
        BigDecimal tempMaxF,
        Integer pulseMin,
        Integer pulseMax,
        Integer bpSysMin,
        Integer bpSysMax,
        Integer bpDiaMin,
        Integer bpDiaMax,
        Integer spo2Min,
        Integer spo2Max,
        Integer respRateMin,
        Integer respRateMax,
        String finalDiagnosis,
        String hospitalCourseTemplate,
        String proceduresPerformedSummary,
        String conditionOnDischarge,
        String dischargeMedicationsText,
        String dietAndActivityAdvice,
        String followUpInstructions,
        Integer followUpDays,
        List<@Valid DayNoteDto> dayNotes,
        List<@Valid InvestigationDto> investigations,
        List<@Valid TreatmentDto> treatments
    ) {}

    public record CaseSheetResponse(
        Long id,
        String caseSheetCode,
        String diagnosisName,
        String icdCode,
        String specialization,
        String admissionType,
        boolean active,
        boolean maleAllowed,
        Integer maleMinAge,
        Integer maleMaxAge,
        boolean femaleAllowed,
        Integer femaleMinAge,
        Integer femaleMaxAge,
        Integer minStayDays,
        Integer maxStayDays,
        String nursingDiagnosis,
        String nursingExpectedGoal,
        String nursingInterventions,
        String defaultDietType,
        BigDecimal tempMinF,
        BigDecimal tempMaxF,
        Integer pulseMin,
        Integer pulseMax,
        Integer bpSysMin,
        Integer bpSysMax,
        Integer bpDiaMin,
        Integer bpDiaMax,
        Integer spo2Min,
        Integer spo2Max,
        Integer respRateMin,
        Integer respRateMax,
        String finalDiagnosis,
        String hospitalCourseTemplate,
        String proceduresPerformedSummary,
        String conditionOnDischarge,
        String dischargeMedicationsText,
        String dietAndActivityAdvice,
        String followUpInstructions,
        Integer followUpDays,
        LocalDateTime updatedAt,
        List<DayNoteDto> dayNotes,
        List<InvestigationDto> investigations,
        List<TreatmentDto> treatments
    ) {
        public static CaseSheetResponse from(ClinicalModelCaseSheet s) {
            return new CaseSheetResponse(
                s.getId(),
                s.getCaseSheetCode(),
                s.getDiagnosisName(),
                s.getIcdCode(),
                s.getSpecialization(),
                s.getAdmissionType(),
                s.isActive(),
                s.isMaleAllowed(),
                s.getMaleMinAge(),
                s.getMaleMaxAge(),
                s.isFemaleAllowed(),
                s.getFemaleMinAge(),
                s.getFemaleMaxAge(),
                s.getMinStayDays(),
                s.getMaxStayDays(),
                s.getNursingDiagnosis(),
                s.getNursingExpectedGoal(),
                s.getNursingInterventions(),
                s.getDefaultDietType(),
                s.getTempMinF(),
                s.getTempMaxF(),
                s.getPulseMin(),
                s.getPulseMax(),
                s.getBpSysMin(),
                s.getBpSysMax(),
                s.getBpDiaMin(),
                s.getBpDiaMax(),
                s.getSpo2Min(),
                s.getSpo2Max(),
                s.getRespRateMin(),
                s.getRespRateMax(),
                s.getFinalDiagnosis(),
                s.getHospitalCourseTemplate(),
                s.getProceduresPerformedSummary(),
                s.getConditionOnDischarge(),
                s.getDischargeMedicationsText(),
                s.getDietAndActivityAdvice(),
                s.getFollowUpInstructions(),
                s.getFollowUpDays(),
                s.getUpdatedAt(),
                s.getDayNotes().stream().map(DayNoteDto::from).toList(),
                s.getInvestigations().stream().map(InvestigationDto::from).toList(),
                s.getTreatments().stream().map(TreatmentDto::from).toList()
            );
        }
    }

    public record OptionItem(Long id, String code, String name, String groupName) {}

    public record CaseSheetOptionsResponse(
        List<String> departments,
        List<OptionItem> labTests,
        List<OptionItem> radiologyStudies,
        List<OptionItem> bloodComponents,
        List<OptionItem> wardServices,
        List<OptionItem> medicines
    ) {}

    public record MatchPreviewResponse(
        String specialization,
        String gender,
        Integer age,
        int matchCount,
        List<CaseSheetResponse> matches
    ) {}

    public record LabTestParamTemplateItem(
        Long parameterId,
        String parameterCode,
        String parameterName,
        String groupHeader,
        String unit,
        String dataType,
        String allowedOptions,
        String referenceRange,
        BigDecimal normalLow,
        BigDecimal normalHigh,
        BigDecimal criticalLow,
        BigDecimal criticalHigh
    ) {}

    public record LabTestTemplateResponse(
        Long testId,
        String testCode,
        String testName,
        String testType,
        List<LabTestParamTemplateItem> parameters
    ) {}

    public record SystemPatientCandidateResponse(
        Long admissionId,
        String ipid,
        String pmrn,
        String patientName,
        Integer age,
        String gender,
        String specialization,
        String wardName,
        String bedNumber,
        String doctor,
        LocalDateTime admitDateTime,
        Long currentCaseSheetId,
        String currentCaseSheetCode,
        String currentDiagnosis,
        Integer plannedStayDays,
        Integer lastCaseDayApplied,
        LocalDateTime expectedDischargeAt,
        boolean eligible,
        String eligibilityReason
    ) {}

    public record AssignSystemPatientsRequest(
        @jakarta.validation.constraints.NotEmpty(message = "Select at least one SYSTEM IP patient")
        List<String> ipids,
        Boolean runTillDischargeNow
    ) {}

    public record AssignSystemPatientsResponse(
        Long caseSheetId,
        String caseSheetCode,
        String diagnosisName,
        int assignedCount,
        int dischargedCount,
        List<String> assignedIpids,
        List<String> dischargedIpids
    ) {}
}
