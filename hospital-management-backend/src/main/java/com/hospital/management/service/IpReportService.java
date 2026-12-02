package com.hospital.management.service;

import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpReportResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.repository.IpAdmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IpReportService {
    private final IpAdmissionRepository admissionRepository;

    public IpReportService(IpAdmissionRepository admissionRepository) {
        this.admissionRepository = admissionRepository;
    }

    @Transactional(readOnly = true)
    public IpReportResponse generateReport(
        LocalDate fromDate,
        LocalDate toDate,
        String classification,
        String viewMode,
        List<String> departments
    ) {
        return generateReport(fromDate, toDate, classification, viewMode, departments, null);
    }

    @Transactional(readOnly = true)
    public IpReportResponse generateReport(
        LocalDate fromDate,
        LocalDate toDate,
        String classification,
        String viewMode,
        List<String> departments,
        String address
    ) {
        String normClass = normalizeClassification(classification);
        String normView = "SUMMARY".equalsIgnoreCase(viewMode) ? "SUMMARY" : "DETAIL";
        List<String> addressTokens = splitAddressTokens(address);

        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;

        List<IpAdmission> raw = admissionRepository.findForReport(fromDt, toDt);

        Set<String> deptFilter = departments == null
            ? Set.of()
            : departments.stream()
                .filter(d -> d != null && !d.isBlank())
                .map(d -> d.trim().toLowerCase())
                .collect(Collectors.toSet());

        List<IpAdmissionResponse> filtered = raw.stream()
            .filter(a -> deptFilter.isEmpty()
                || deptFilter.contains(safeLower(a.getSpecialization()))
                || deptFilter.contains(safeLower(a.getSubDepartment())))
            .filter(a -> matchesClassificationFilter(a, normClass))
            .filter(a -> matchesAddressFilter(a, addressTokens))
            .map(IpAdmissionResponse::from)
            .toList();

        long totalCount = filtered.size();
        long admittedCount = filtered.stream().filter(r -> "ADMITTED".equals(r.status())).count();
        long dischargedCount = filtered.stream().filter(r -> "DISCHARGED".equals(r.status())).count();
        long cancelledCount = filtered.stream().filter(r -> "CANCELLED".equals(r.status())).count();

        Function<IpAdmissionResponse, String> grouper = groupExtractor(normClass);
        List<IpReportResponse.IpReportSummaryRow> summaryRows = filtered.stream()
            .collect(Collectors.groupingBy(r -> {
                String label = grouper.apply(r);
                return (label == null || label.isBlank()) ? "Unspecified" : label;
            }))
            .entrySet()
            .stream()
            .map(e -> {
                List<IpAdmissionResponse> items = e.getValue();
                long adm = items.stream().filter(r -> "ADMITTED".equals(r.status())).count();
                long dis = items.stream().filter(r -> "DISCHARGED".equals(r.status())).count();
                long can = items.stream().filter(r -> "CANCELLED".equals(r.status())).count();
                return new IpReportResponse.IpReportSummaryRow(e.getKey(), adm, dis, can, items.size());
            })
            .sorted(Comparator.comparingLong(IpReportResponse.IpReportSummaryRow::totalCount).reversed()
                .thenComparing(IpReportResponse.IpReportSummaryRow::label))
            .toList();

        return new IpReportResponse(
            normClass,
            normView,
            totalCount,
            admittedCount,
            dischargedCount,
            cancelledCount,
            summaryRows,
            filtered
        );
    }

    private boolean matchesClassificationFilter(IpAdmission a, String classification) {
        return switch (classification) {
            case "DISCHARGE_PATIENTS", "SUB_DEPT_DISCHARGES" -> "DISCHARGED".equals(a.getStatus());
            case "ON_BED_STATUS", "WARD_WISE_ON_BED" -> "ADMITTED".equals(a.getStatus());
            case "NEW_BORN" -> "NEWBORN".equalsIgnoreCase(a.getAdmissionType())
                || (a.getPatient() != null && a.getPatient().getAge() != null && a.getPatient().getAge() == 0)
                || (a.getPatient() != null && "Baby".equalsIgnoreCase(a.getPatient().getTitle()));
            default -> true;
        };
    }

    private List<String> splitAddressTokens(String address) {
        if (address == null || address.isBlank()) {
            return List.of();
        }
        return Arrays.stream(address.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(String::toLowerCase)
            .toList();
    }

    private boolean matchesAddressFilter(IpAdmission a, List<String> addressTokens) {
        if (addressTokens.isEmpty()) {
            return true;
        }
        for (String addressNeedle : addressTokens) {
            if (!matchesAddressToken(a, addressNeedle)) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesAddressToken(IpAdmission a, String addressNeedle) {
        if (containsIgnoreCase(a.getAddress(), addressNeedle)
            || containsIgnoreCase(a.getArea(), addressNeedle)
            || containsIgnoreCase(a.getCity(), addressNeedle)
            || containsIgnoreCase(a.getState(), addressNeedle)
            || containsIgnoreCase(a.getCountry(), addressNeedle)) {
            return true;
        }
        if (a.getPatient() == null) {
            return false;
        }
        if (containsIgnoreCase(a.getPatient().getAddress(), addressNeedle)
            || containsIgnoreCase(a.getPatient().getArea(), addressNeedle)
            || containsIgnoreCase(a.getPatient().getCity(), addressNeedle)
            || containsIgnoreCase(a.getPatient().getState(), addressNeedle)
            || containsIgnoreCase(a.getPatient().getCountry(), addressNeedle)) {
            return true;
        }
        Address addr = a.getPatient().getAddressRecord();
        if (addr == null) {
            return false;
        }
        return containsIgnoreCase(addr.getAddressLine(), addressNeedle)
            || containsIgnoreCase(addr.getLocality(), addressNeedle)
            || containsIgnoreCase(addr.getVillage(), addressNeedle)
            || containsIgnoreCase(addr.getMandal(), addressNeedle)
            || containsIgnoreCase(addr.getDistrict(), addressNeedle)
            || containsIgnoreCase(addr.getState(), addressNeedle)
            || containsIgnoreCase(addr.getCountry(), addressNeedle)
            || containsIgnoreCase(addr.getPin(), addressNeedle);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    private Function<IpAdmissionResponse, String> groupExtractor(String classification) {
        return switch (classification) {
            case "SPECIALIZATION_WISE", "DEPT_WISE" -> IpAdmissionResponse::specialization;
            case "SUB_DEPT_ADMISSIONS", "SUB_DEPT_DISCHARGES" ->
                r -> r.subDepartment() != null && !r.subDepartment().isBlank() ? r.subDepartment() : r.specialization();
            case "DISTRICT_WISE" -> IpAdmissionResponse::city;
            case "STATE_WISE" -> IpAdmissionResponse::state;
            case "COUNTRY_WISE" -> IpAdmissionResponse::country;
            case "ON_BED_STATUS", "BED_STATUS_DATES", "WARD_WISE_ON_BED" -> IpAdmissionResponse::wardName;
            case "DISCHARGE_PATIENTS" -> IpAdmissionResponse::specialization;
            case "NEW_BORN" -> IpAdmissionResponse::wardName;
            default -> IpAdmissionResponse::specialization;
        };
    }

    private String normalizeClassification(String classification) {
        if (classification == null || classification.isBlank()) {
            return "DEPT_WISE";
        }
        return classification.trim().toUpperCase();
    }

    private String safeLower(String val) {
        return val == null ? "" : val.trim().toLowerCase();
    }
}
