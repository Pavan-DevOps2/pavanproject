package com.hospital.management.service;

import com.hospital.management.dto.ConsultationSummaryRow;
import com.hospital.management.dto.RegistrationReportResponse;
import com.hospital.management.dto.ReportItemResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.OpConsultationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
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
        return getRegistrationReport(
            type, source, fromDate, toDate, specialization, doctor, patientType, unitName, feeType, caseType, null, groupBy
        );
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
        String address,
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

        List<String> addressTokens = splitAddressTokens(address);
        String dbAddressQuery = addressTokens.isEmpty() ? null : addressTokens.get(0);
        String normSpec = trimToNull(specialization);
        String normDoc = trimToNull(doctor);
        String normPatType = trimToNull(patientType);
        String normUnit = trimToNull(unitName);
        String normFeeType = trimToNull(feeType);
        String normCaseType = trimToNull(caseType);

        if (addressTokens.isEmpty()) {
            List<Object[]> totalsRows = consultationRepository.summarizeReportTotals(
                regTypeFilter, sourceFilter, fromDate, toDate,
                normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
            );
            if (!totalsRows.isEmpty()) {
                Object[] t = totalsRows.get(0);
                long totalCount = toLong(t[0]);
                long newCount = toLong(t[1]);
                long oldCount = toLong(t[2]);
                long newMaleCount = toLong(t[3]);
                long newFemaleCount = toLong(t[4]);
                long oldMaleCount = toLong(t[5]);
                long oldFemaleCount = toLong(t[6]);
                long actualCount = toLong(t[7]);
                long systemCount = toLong(t[8]);
                long uniquePatientCount = toLong(t[9]);

                List<ConsultationSummaryRow> breakdown = consultationRepository.groupReportSummary(
                    regTypeFilter, sourceFilter, fromDate, toDate,
                    normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType,
                    effectiveGroupBy
                ).stream()
                    .map(row -> new ConsultationSummaryRow(
                        row[0] != null ? String.valueOf(row[0]) : "Unspecified",
                        toLong(row[1]),
                        toLong(row[2]),
                        toLong(row[3]),
                        toLong(row[4]),
                        toLong(row[5]),
                        toLong(row[6]),
                        toLong(row[7]),
                        toLong(row[8])
                    ))
                    .sorted(Comparator.comparingLong(ConsultationSummaryRow::totalCount).reversed()
                        .thenComparing(ConsultationSummaryRow::groupKey))
                    .toList();

                List<ReportItemResponse> records = consultationRepository.findForReportPage(
                    regTypeFilter, sourceFilter, fromDate, toDate,
                    normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType,
                    null, PageRequest.of(0, 2000)
                ).stream()
                    .map(ReportItemResponse::from)
                    .toList();

                return new RegistrationReportResponse(
                    normalizedType,
                    normalizedSource,
                    effectiveGroupBy,
                    totalCount,
                    newCount,
                    oldCount,
                    newMaleCount,
                    newFemaleCount,
                    oldMaleCount,
                    oldFemaleCount,
                    actualCount,
                    systemCount,
                    uniquePatientCount,
                    breakdown,
                    records
                );
            }
        }

        List<OpConsultation> consultations = consultationRepository.findForReport(
            regTypeFilter,
            sourceFilter,
            fromDate,
            toDate,
            normSpec,
            normDoc,
            normPatType,
            normUnit,
            normFeeType,
            normCaseType,
            dbAddressQuery
        );

        List<ReportItemResponse> records = consultations.stream()
            .filter(c -> addressTokens.size() <= 1 || matchesAllAddressTokens(c.getPatient(), addressTokens))
            .map(ReportItemResponse::from)
            .toList();

        long totalCount = records.size();
        long newCount = records.stream().filter(r -> "NEW".equals(r.registrationType())).count();
        long oldCount = records.stream().filter(r -> "OLD".equals(r.registrationType())).count();
        long newMaleCount = records.stream().filter(r -> "NEW".equals(r.registrationType()) && isMale(r.gender())).count();
        long newFemaleCount = records.stream().filter(r -> "NEW".equals(r.registrationType()) && isFemale(r.gender())).count();
        long oldMaleCount = records.stream().filter(r -> "OLD".equals(r.registrationType()) && isMale(r.gender())).count();
        long oldFemaleCount = records.stream().filter(r -> "OLD".equals(r.registrationType()) && isFemale(r.gender())).count();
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
                long gNewMale = groupItems.stream().filter(r -> "NEW".equals(r.registrationType()) && isMale(r.gender())).count();
                long gNewFemale = groupItems.stream().filter(r -> "NEW".equals(r.registrationType()) && isFemale(r.gender())).count();
                long gOldMale = groupItems.stream().filter(r -> "OLD".equals(r.registrationType()) && isMale(r.gender())).count();
                long gOldFemale = groupItems.stream().filter(r -> "OLD".equals(r.registrationType()) && isFemale(r.gender())).count();
                long gUnique = groupItems.stream().map(ReportItemResponse::patientId).distinct().count();
                return new ConsultationSummaryRow(
                    entry.getKey(), gTotal, gNew, gOld,
                    gNewMale, gNewFemale, gOldMale, gOldFemale, gUnique
                );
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
            newMaleCount,
            newFemaleCount,
            oldMaleCount,
            oldFemaleCount,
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

    private List<String> splitAddressTokens(String address) {
        if (address == null || address.isBlank()) {
            return List.of();
        }
        return Arrays.stream(address.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }

    private boolean matchesAllAddressTokens(Patient patient, List<String> tokens) {
        if (patient == null) {
            return false;
        }
        Address addr = patient.getAddressRecord();
        for (String token : tokens) {
            String needle = token.toLowerCase();
            boolean matched = containsIgnoreCase(patient.getAddress(), needle)
                || containsIgnoreCase(patient.getArea(), needle)
                || containsIgnoreCase(patient.getCity(), needle)
                || containsIgnoreCase(patient.getState(), needle)
                || containsIgnoreCase(patient.getCountry(), needle)
                || (addr != null && (
                    containsIgnoreCase(addr.getAddressLine(), needle)
                    || containsIgnoreCase(addr.getLocality(), needle)
                    || containsIgnoreCase(addr.getVillage(), needle)
                    || containsIgnoreCase(addr.getMandal(), needle)
                    || containsIgnoreCase(addr.getDistrict(), needle)
                    || containsIgnoreCase(addr.getState(), needle)
                    || containsIgnoreCase(addr.getCountry(), needle)
                    || containsIgnoreCase(addr.getPin(), needle)
                ));
            if (!matched) {
                return false;
            }
        }
        return true;
    }

    private boolean isMale(String gender) {
        if (gender == null) return false;
        String g = gender.trim();
        return "Male".equalsIgnoreCase(g) || "M".equalsIgnoreCase(g);
    }

    private boolean isFemale(String gender) {
        if (gender == null) return false;
        String g = gender.trim();
        return "Female".equalsIgnoreCase(g) || "F".equalsIgnoreCase(g);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    private long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }
}
