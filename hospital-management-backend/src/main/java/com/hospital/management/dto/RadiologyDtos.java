package com.hospital.management.dto;

import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyModality;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.entity.RadiologyOrderItem;
import com.hospital.management.entity.RadiologyReportTemplate;
import com.hospital.management.entity.RadiologyStudy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class RadiologyDtos {
    private RadiologyDtos() {}

    // ---- Masters ----

    public record ModalityRequest(
        @NotBlank @Size(max = 32) String modalityCode,
        @NotBlank @Size(max = 120) String modalityName,
        @NotBlank @Size(max = 24) String modalityType,
        @Size(max = 80) String roomLocation,
        @Min(1) Integer defaultTatHours,
        Boolean active
    ) {}

    public record ModalityResponse(
        Long id,
        String modalityCode,
        String modalityName,
        String modalityType,
        String roomLocation,
        Integer defaultTatHours,
        boolean active
    ) {
        public static ModalityResponse from(RadiologyModality m) {
            return new ModalityResponse(
                m.getId(),
                m.getModalityCode(),
                m.getModalityName(),
                m.getModalityType(),
                m.getRoomLocation(),
                m.getDefaultTatHours(),
                m.isActive()
            );
        }
    }

    public record StudyRequest(
        @NotBlank @Size(max = 32) String studyCode,
        @NotBlank @Size(max = 160) String studyName,
        @NotNull Long modalityId,
        @Size(max = 80) String bodyPart,
        Boolean contrastApplicable,
        Boolean consentRequired,
        @Size(max = 400) String prepInstructions,
        @Min(1) Integer tatHours,
        @NotNull @DecimalMin("0.00") BigDecimal opRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipGeneralRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipSpecialRate,
        @NotNull @DecimalMin("0.00") BigDecimal ipIcuRate,
        Boolean active
    ) {}

    public record StudyResponse(
        Long id,
        String studyCode,
        String studyName,
        Long modalityId,
        String modalityCode,
        String modalityName,
        String modalityType,
        String bodyPart,
        boolean contrastApplicable,
        boolean consentRequired,
        String prepInstructions,
        Integer tatHours,
        BigDecimal opRate,
        BigDecimal ipGeneralRate,
        BigDecimal ipSpecialRate,
        BigDecimal ipIcuRate,
        boolean active
    ) {
        public static StudyResponse from(RadiologyStudy s) {
            RadiologyModality m = s.getModality();
            return new StudyResponse(
                s.getId(),
                s.getStudyCode(),
                s.getStudyName(),
                m != null ? m.getId() : null,
                m != null ? m.getModalityCode() : null,
                m != null ? m.getModalityName() : null,
                m != null ? m.getModalityType() : null,
                s.getBodyPart(),
                s.isContrastApplicable(),
                s.isConsentRequired(),
                s.getPrepInstructions(),
                s.getTatHours(),
                s.getOpRate(),
                s.getIpGeneralRate(),
                s.getIpSpecialRate(),
                s.getIpIcuRate(),
                s.isActive()
            );
        }
    }

    public record TemplateRequest(
        @NotBlank @Size(max = 32) String templateCode,
        @NotBlank @Size(max = 140) String templateName,
        @NotBlank @Size(max = 24) String modalityType,
        Long studyId,
        @Size(max = 600) String defaultTechnique,
        @NotBlank @Size(max = 4000) String defaultFindings,
        @NotBlank @Size(max = 2000) String defaultImpression,
        Boolean active
    ) {}

    public record TemplateResponse(
        Long id,
        String templateCode,
        String templateName,
        String modalityType,
        Long studyId,
        String studyCode,
        String studyName,
        String defaultTechnique,
        String defaultFindings,
        String defaultImpression,
        boolean active
    ) {
        public static TemplateResponse from(RadiologyReportTemplate t) {
            RadiologyStudy st = t.getStudy();
            return new TemplateResponse(
                t.getId(),
                t.getTemplateCode(),
                t.getTemplateName(),
                t.getModalityType(),
                st != null ? st.getId() : null,
                st != null ? st.getStudyCode() : null,
                st != null ? st.getStudyName() : null,
                t.getDefaultTechnique(),
                t.getDefaultFindings(),
                t.getDefaultImpression(),
                t.isActive()
            );
        }
    }

    // ---- Orders & Workflow ----

    public record OrderCreateRequest(
        @NotBlank @Size(max = 8) String encounterType,
        @NotNull Long patientId,
        String opid,
        Long ipAdmissionId,
        String ipid,
        String orderingDoctor,
        String priority,
        String billingStatus,
        String billRefNo,
        @NotBlank @Size(max = 500) String clinicalIndication,
        @Size(max = 400) String notes,
        @NotEmpty @Valid List<Long> studyIds
    ) {}

    public record ScheduleItemRequest(
        LocalDateTime scheduledAt,
        @Size(max = 80) String modalityRoom,
        Boolean portableScan,
        @Size(max = 16) String contrastUsed,
        @Size(max = 240) String contrastDetails,
        Boolean allergyScreened,
        @Size(max = 120) String renalCreatinineEgfr,
        @Size(max = 24) String pregnancyScreened,
        Boolean consentObtained
    ) {}

    public record ScanCompleteRequest(
        @NotBlank @Size(max = 120) String performedBy,
        LocalDateTime scanCompletedAt,
        @Size(max = 16) String contrastUsed,
        @Size(max = 240) String contrastDetails,
        Boolean allergyScreened,
        @Size(max = 120) String renalCreatinineEgfr,
        @Size(max = 24) String pregnancyScreened,
        Boolean consentObtained,
        @Size(max = 240) String exposureOrDoseNotes,
        @Min(0) Integer filmsOrMediaCount,
        @Size(max = 400) String pacsOrImageLink,
        @Size(max = 600) String technicianNotes
    ) {}

    public record ReportEntryRequest(
        @NotBlank @Size(max = 800) String technique,
        @NotBlank @Size(max = 4000) String findings,
        @NotBlank @Size(max = 2000) String impression,
        @Size(max = 1000) String recommendation,
        Boolean criticalFinding,
        @Size(max = 200) String criticalNotifiedTo,
        @NotBlank @Size(max = 120) String reportedBy
    ) {}

    public record VerifyReportRequest(
        @NotBlank @Size(max = 120) String verifiedBy,
        @Size(max = 800) String technique,
        @Size(max = 4000) String findings,
        @Size(max = 2000) String impression,
        @Size(max = 1000) String recommendation,
        Boolean criticalFinding,
        @Size(max = 200) String criticalNotifiedTo
    ) {}

    public record OrderItemResponse(
        Long id,
        Long studyId,
        String studyCode,
        String studyName,
        String modalityType,
        String modalityName,
        boolean contrastApplicable,
        boolean consentRequired,
        Integer tatHours,
        String itemStatus,
        LocalDateTime scheduledAt,
        String modalityRoom,
        boolean portableScan,
        String contrastUsed,
        String contrastDetails,
        boolean allergyScreened,
        String renalCreatinineEgfr,
        String pregnancyScreened,
        boolean consentObtained,
        String performedBy,
        LocalDateTime scanCompletedAt,
        String exposureOrDoseNotes,
        Integer filmsOrMediaCount,
        String pacsOrImageLink,
        String technicianNotes,
        String technique,
        String findings,
        String impression,
        String recommendation,
        boolean criticalFinding,
        String criticalNotifiedTo,
        String reportedBy,
        LocalDateTime reportedAt,
        String verifiedBy,
        LocalDateTime verifiedAt,
        boolean overdueTat
    ) {
        public static OrderItemResponse from(RadiologyOrderItem i, LocalDateTime orderDateTime) {
            RadiologyStudy st = i.getStudy();
            boolean done = "VERIFIED".equalsIgnoreCase(i.getItemStatus()) || "CANCELLED".equalsIgnoreCase(i.getItemStatus());
            int tat = i.getTatHours() != null ? i.getTatHours() : 4;
            boolean overdue = !done && orderDateTime != null && orderDateTime.plusHours(tat).isBefore(LocalDateTime.now());
            return new OrderItemResponse(
                i.getId(),
                st != null ? st.getId() : null,
                i.getStudyCode(),
                i.getStudyName(),
                i.getModalityType(),
                i.getModalityName(),
                st != null && st.isContrastApplicable(),
                st != null && st.isConsentRequired(),
                tat,
                i.getItemStatus(),
                i.getScheduledAt(),
                i.getModalityRoom(),
                i.isPortableScan(),
                i.getContrastUsed(),
                i.getContrastDetails(),
                i.isAllergyScreened(),
                i.getRenalCreatinineEgfr(),
                i.getPregnancyScreened(),
                i.isConsentObtained(),
                i.getPerformedBy(),
                i.getScanCompletedAt(),
                i.getExposureOrDoseNotes(),
                i.getFilmsOrMediaCount(),
                i.getPacsOrImageLink(),
                i.getTechnicianNotes(),
                i.getTechnique(),
                i.getFindings(),
                i.getImpression(),
                i.getRecommendation(),
                i.isCriticalFinding(),
                i.getCriticalNotifiedTo(),
                i.getReportedBy(),
                i.getReportedAt(),
                i.getVerifiedBy(),
                i.getVerifiedAt(),
                overdue
            );
        }
    }

    public record OrderResponse(
        Long id,
        String radOrderNo,
        String accessionNo,
        String encounterType,
        Long patientId,
        String pmrn,
        String patientName,
        Integer age,
        String ageUnit,
        String gender,
        String mobileNumber,
        String opid,
        String ipid,
        String wardName,
        String bedNumber,
        String orderingDoctor,
        LocalDateTime orderDateTime,
        String priority,
        String billingStatus,
        String billRefNo,
        String clinicalIndication,
        String status,
        String notes,
        boolean systemGenerated,
        boolean hasCriticalFinding,
        boolean hasOverdueTat,
        List<OrderItemResponse> items
    ) {
        public static OrderResponse from(RadiologyOrder o, List<RadiologyOrderItem> items) {
            Patient p = o.getPatient();
            String fullName = p == null ? "-" : java.util.stream.Stream.of(
                p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName()
            ).filter(s -> s != null && !s.isBlank()).collect(java.util.stream.Collectors.joining(" "));
            List<OrderItemResponse> itemDtos = items.stream()
                .map(i -> OrderItemResponse.from(i, o.getOrderDateTime()))
                .toList();
            boolean critical = itemDtos.stream().anyMatch(OrderItemResponse::criticalFinding);
            boolean overdue = itemDtos.stream().anyMatch(OrderItemResponse::overdueTat);
            return new OrderResponse(
                o.getId(),
                o.getRadOrderNo(),
                o.getAccessionNo(),
                o.getEncounterType(),
                p != null ? p.getId() : null,
                o.getPmrn(),
                fullName,
                p != null ? p.getAge() : null,
                p != null ? p.getAgeUnit() : null,
                p != null ? p.getGender() : null,
                p != null ? p.getMobileNumber() : null,
                o.getOpid(),
                o.getIpid(),
                o.getWardName(),
                o.getBedNumber(),
                o.getOrderingDoctor(),
                o.getOrderDateTime(),
                o.getPriority(),
                o.getBillingStatus(),
                o.getBillRefNo(),
                o.getClinicalIndication(),
                o.getStatus(),
                o.getNotes(),
                p != null && "SYSTEM".equalsIgnoreCase(p.getDataSource()),
                critical,
                overdue,
                itemDtos
            );
        }
    }

    // ---- Dashboard & Reports ----

    public record ModalityMatrixRow(
        String modalityType,
        String modalityName,
        long orderedCount,
        long scheduledCount,
        long scanCompletedCount,
        long reportedCount,
        long verifiedCount,
        long statPendingCount,
        double avgTatHours,
        long totalCount
    ) {}

    public record DashboardResponse(
        LocalDate fromDate,
        LocalDate toDate,
        long totalOrders,
        long opOrders,
        long ipOrders,
        long pendingScanQueue,
        long pendingReportingQueue,
        long verifiedCount,
        long statOrders,
        long criticalFindingsCount,
        long overdueTatCount,
        List<ModalityMatrixRow> modalityMatrix,
        List<OrderResponse> urgentQueue,
        List<OrderResponse> criticalAlerts
    ) {}

    public record ReportGroupRow(
        String groupKey,
        long orderCount,
        long studyCount,
        long verifiedCount,
        long statCount,
        long criticalCount
    ) {}

    public record ReportSummaryResponse(
        LocalDate fromDate,
        LocalDate toDate,
        String scope,
        long totalOrders,
        long totalStudies,
        long verifiedStudies,
        long pendingStudies,
        long statOrders,
        long criticalFindings,
        long overdueTatCount,
        List<ReportGroupRow> groupedBreakdown,
        List<OrderResponse> orders
    ) {}
}
