package com.hospital.management.service;

import com.hospital.management.dto.ConsultationSummaryRow;
import com.hospital.management.dto.RegistrationReportResponse;
import com.hospital.management.dto.ReportItemResponse;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.repository.OpConsultationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReportService {
    private static final Map<String, Function<ReportItemResponse, String>> GROUP_EXTRACTORS = Map.of(
        "specialization", ReportItemResponse::specialization,
        "doctor", ReportItemResponse::doctor,
        "patientType", ReportItemResponse::patientType,
        "unitName", ReportItemResponse::unitName,
        "feeType", r -> r.feeType() == null || r.feeType().isBlank() ? "Unspecified" : r.feeType(),
        "caseType", r -> r.caseType() == null || r.caseType().isBlank() ? "Unspecified" : r.caseType()
    );

    private final OpConsultationRepository consultationRepository;

    public ReportService(OpConsultationRepository consultationRepository) {
        this.consultationRepository = consultationRepository;
    }

    @Transactional(readOnly = true)
    public RegistrationReportResponse getRegistrationReport(
        String type,
        String source,
        LocalDate fromDate,
        LocalDate toDate,
        String specialization,
        String doctor,
        String patientType,
        String unitName,
        String feeType,
        String caseType,
        String groupBy
    ) {
        String normalizedType = normalizeType(type);
        String regTypeFilter = switch (normalizedType) {
            case "NEW" -> "NEW";
            case "OLD" -> "OLD";
            default -> null;
        };

        String normalizedSource = normalizeSource(source);
        String sourceFilter = "ALL".equals(normalizedSource) ? null : normalizedSource;

        String effectiveGroupBy = GROUP_EXTRACTORS.containsKey(groupBy) ? groupBy : "specialization";

        List<OpConsultation> consultations = consultationRepository.findForReport(
            regTypeFilter,
            sourceFilter,
            fromDate,
            toDate,
            trimToNull(specialization),
            trimToNull(doctor),
            trimToNull(patientType),
            trimToNull(unitName),
            trimToNull(feeType),
            trimToNull(caseType)
        );

        List<ReportItemResponse> records = consultations.stream()
            .map(ReportItemResponse::from)
            .toList();

        long totalCount = records.size();
        long newCount = records.stream().filter(r -> "NEW".equals(r.registrationType())).count();
        long oldCount = records.stream().filter(r -> "OLD".equals(r.registrationType())).count();
        long actualCount = records.stream().filter(r -> "ACTUAL".equals(r.dataSource())).count();
        long systemCount = records.stream().filter(r -> "SYSTEM".equals(r.dataSource())).count();
        long uniquePatientCount = records.stream().map(ReportItemResponse::patientId).distinct().count();

        Function<ReportItemResponse, String> extractor = GROUP_EXTRACTORS.get(effectiveGroupBy);
        List<ConsultationSummaryRow> breakdown = records.stream()
            .collect(Collectors.groupingBy(r -> {
                String val = extractor.apply(r);
                return val == null || val.isBlank() ? "Unspecified" : val;
            }))
            .entrySet()
            .stream()
            .map(entry -> {
                List<ReportItemResponse> groupItems = entry.getValue();
                long gTotal = groupItems.size();
                long gNew = groupItems.stream().filter(r -> "NEW".equals(r.registrationType())).count();
                long gOld = groupItems.stream().filter(r -> "OLD".equals(r.registrationType())).count();
                long gUnique = groupItems.stream().map(ReportItemResponse::patientId).distinct().count();
                return new ConsultationSummaryRow(entry.getKey(), gTotal, gNew, gOld, gUnique);
            })
            .sorted(Comparator.comparingLong(ConsultationSummaryRow::totalCount).reversed()
                .thenComparing(ConsultationSummaryRow::groupKey))
            .toList();

        return new RegistrationReportResponse(
            normalizedType,
            normalizedSource,
            effectiveGroupBy,
            totalCount,
            newCount,
            oldCount,
            actualCount,
            systemCount,
            uniquePatientCount,
            breakdown,
            records
        );
    }

    private String normalizeType(String type) {
        if (type == null || type.isBlank()) return "ALL";
        String upper = type.trim().toUpperCase();
        return switch (upper) {
            case "NEW", "OLD", "CONSULTATION", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "ALL";
        String upper = source.trim().toUpperCase();
        return switch (upper) {
            case "ACTUAL", "SYSTEM", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
