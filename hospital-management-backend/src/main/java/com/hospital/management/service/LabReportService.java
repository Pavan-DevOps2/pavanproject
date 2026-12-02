package com.hospital.management.service;

import com.hospital.management.dto.LabOperationReportResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.LabOrderTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class LabReportService {

    private final LabOrderTestRepository orderTestRepository;

    public LabReportService(LabOrderTestRepository orderTestRepository) {
        this.orderTestRepository = orderTestRepository;
    }

    @Transactional(readOnly = true)
    public LabOperationReportResponse getLabReport(
        String encounterType,
        String dataSource,
        LocalDate fromDate,
        LocalDate toDate,
        String search,
        String labDepartment,
        Long testId,
        String investigation,
        String sampleType,
        String testType,
        String status,
        String billingStatus,
        String priority,
        String specialization,
        String doctor,
        String wardName,
        String bedType,
        String admissionStatus,
        String patientType,
        String unitName,
        String feeType,
        String address,
        String groupBy
    ) {
        String encounter = normalizeEncounter(encounterType);
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        List<String> addressTokens = splitTokens(address);
        String normSearch = trimToNull(search);
        String normInvestigation = trimToNull(investigation);
        String normSource = normalizeSource(dataSource);

        List<LabOperationReportResponse.LabReportItemRow> rows = orderTestRepository
            .findForLabReport(encounter, fromDt, toDt)
            .stream()
            .filter(ot -> matchesFilters(
                ot, encounter, normSource, addressTokens, normSearch, labDepartment,
                testId, normInvestigation, sampleType, testType, status, billingStatus,
                priority, specialization, doctor, wardName, bedType, admissionStatus,
                patientType, unitName, feeType
            ))
            .map(this::toItemRow)
            .toList();

        long totalOrders = rows.stream().map(LabOperationReportResponse.LabReportItemRow::orderId).distinct().count();
        long totalTests = rows.size();
        long pendingTests = rows.stream().filter(r -> "PENDING".equalsIgnoreCase(r.status())).count();
        long collectedTests = rows.stream().filter(r -> "COLLECTED".equalsIgnoreCase(r.status())).count();
        long enteredTests = rows.stream().filter(r -> "ENTERED".equalsIgnoreCase(r.status())).count();
        long verifiedTests = rows.stream().filter(r -> "VERIFIED".equalsIgnoreCase(r.status())).count();
        long billedTests = rows.stream().filter(r -> "BILLED".equalsIgnoreCase(r.billingStatus())).count();
        long freeBulkTests = rows.stream().filter(r -> "FREE".equalsIgnoreCase(r.billingStatus())).count();
        long unbilledTests = rows.stream().filter(r -> "UNBILLED".equalsIgnoreCase(r.billingStatus())).count();
        long statTests = rows.stream().filter(r -> "STAT".equalsIgnoreCase(r.priority())).count();
        long actualCount = rows.stream().filter(r -> "ACTUAL".equalsIgnoreCase(r.dataSource())).count();
        long systemCount = rows.stream().filter(r -> "SYSTEM".equalsIgnoreCase(r.dataSource())).count();

        String effectiveGroupBy = normalizeGroupBy(groupBy);
        List<LabOperationReportResponse.LabReportSummaryRow> breakdown = buildBreakdown(rows, effectiveGroupBy);

        return new LabOperationReportResponse(
            encounter,
            effectiveGroupBy,
            totalOrders,
            totalTests,
            pendingTests,
            collectedTests,
            enteredTests,
            verifiedTests,
            billedTests,
            freeBulkTests,
            unbilledTests,
            statTests,
            actualCount,
            systemCount,
            breakdown,
            rows
        );
    }

    private boolean matchesFilters(
        LabOrderTest ot,
        String encounter,
        String source,
        List<String> addressTokens,
        String search,
        String labDepartment,
        Long testId,
        String investigation,
        String sampleType,
        String testType,
        String status,
        String billingStatus,
        String priority,
        String specialization,
        String doctor,
        String wardName,
        String bedType,
        String admissionStatus,
        String patientType,
        String unitName,
        String feeType
    ) {
        LabOrder o = ot.getLabOrder();
        Patient p = o.getPatient();
        OpConsultation c = o.getConsultation();
        IpAdmission a = o.getIpAdmission();

        String effSource = firstNonBlank(
            a != null ? a.getDataSource() : (c != null ? c.getDataSource() : null),
            p.getDataSource(),
            "ACTUAL"
        );
        if (!"ALL".equals(source) && !source.equalsIgnoreCase(effSource)) return false;

        if (!matchesEquals(labDepartment, ot.getDepartmentNameSnapshot())) return false;
        if (testId != null && (ot.getLabTest() == null || !Objects.equals(testId, ot.getLabTest().getId()))) {
            return false;
        }
        if (investigation != null && !containsIgnoreCase(ot.getTestNameSnapshot(), investigation)
            && !containsIgnoreCase(ot.getTestCodeSnapshot(), investigation)) {
            return false;
        }
        if (!matchesEquals(sampleType, ot.getSampleNameSnapshot())) return false;
        if (!matchesEquals(testType, ot.getTestTypeSnapshot())) return false;
        if (!matchesEquals(status, ot.getStatus())) return false;
        if (!matchesEquals(billingStatus, o.getBillingStatus())) return false;
        if (!matchesEquals(priority, o.getPriority())) return false;

        String effSpec = resolveSpecialization(o, c, a, p);
        String effDoc = firstNonBlank(o.getOrderingDoctor(), a != null ? a.getDoctor() : (c != null ? c.getDoctor() : p.getDoctor()));
        String effPatType = a != null ? a.getPatientType() : firstNonBlank(c != null ? c.getPatientType() : null, p.getPatientType());
        String effUnit = a != null ? a.getUnitName() : firstNonBlank(c != null ? c.getUnitName() : null, p.getUnitName());
        String effFeeType = a != null ? a.getFeeType() : firstNonBlank(c != null ? c.getFeeType() : null, p.getFeeType());

        if (!matchesEquals(specialization, effSpec)) return false;
        if (!matchesEquals(doctor, effDoc)) return false;
        if (!matchesEquals(patientType, effPatType)) return false;
        if (!matchesEquals(unitName, effUnit)) return false;
        if (!matchesEquals(feeType, effFeeType)) return false;

        if ("IP".equals(encounter)) {
            String effWard = firstNonBlank(o.getWardName(), a != null ? a.getWardName() : null);
            String effBedType = a != null ? a.getBedType() : null;
            String effAdmStatus = a != null ? a.getStatus() : null;
            if (!matchesEquals(wardName, effWard)) return false;
            if (!matchesEquals(bedType, effBedType)) return false;
            if (!matchesEquals(admissionStatus, effAdmStatus)) return false;
        }

        if (!addressTokens.isEmpty() && !matchesAllAddressTokens(p, addressTokens)) return false;

        if (search != null) {
            String fullName = formatFullName(p);
            String encNo = "IP".equals(encounter) ? o.getIpid() : o.getOpid();
            boolean hit = containsIgnoreCase(o.getLabOrderNo(), search)
                || containsIgnoreCase(o.getBillRefNo(), search)
                || containsIgnoreCase(o.getPmrn(), search)
                || containsIgnoreCase(encNo, search)
                || containsIgnoreCase(fullName, search)
                || containsIgnoreCase(p.getMobileNumber(), search)
                || containsIgnoreCase(ot.getSampleBarcode(), search)
                || containsIgnoreCase(ot.getTestNameSnapshot(), search)
                || containsIgnoreCase(ot.getTestCodeSnapshot(), search)
                || containsIgnoreCase(ot.getDepartmentNameSnapshot(), search)
                || containsIgnoreCase(effDoc, search);
            if (!hit) return false;
        }

        return true;
    }

    private LabOperationReportResponse.LabReportItemRow toItemRow(LabOrderTest ot) {
        LabOrder o = ot.getLabOrder();
        Patient p = o.getPatient();
        OpConsultation c = o.getConsultation();
        IpAdmission a = o.getIpAdmission();
        String effSource = firstNonBlank(
            a != null ? a.getDataSource() : (c != null ? c.getDataSource() : null),
            p.getDataSource(),
            "ACTUAL"
        );
        String encNo = "IP".equals(o.getEncounterType())
            ? firstNonBlank(o.getIpid(), a != null ? a.getIpid() : null)
            : firstNonBlank(o.getOpid(), p.getOpid());

        return new LabOperationReportResponse.LabReportItemRow(
            ot.getId(),
            o.getId(),
            o.getLabOrderNo(),
            o.getOrderDateTime(),
            p.getId(),
            o.getPmrn(),
            encNo,
            formatFullName(p),
            p.getAge(),
            p.getAgeUnit(),
            p.getGender(),
            p.getMobileNumber(),
            formatAddress(p),
            effSource,
            resolveSpecialization(o, c, a, p),
            firstNonBlank(o.getOrderingDoctor(), a != null ? a.getDoctor() : (c != null ? c.getDoctor() : p.getDoctor())),
            firstNonBlank(o.getWardName(), a != null ? a.getWardName() : null),
            firstNonBlank(o.getBedNumber(), a != null ? a.getBedNumber() : null),
            a != null ? a.getBedType() : null,
            a != null ? a.getPatientType() : firstNonBlank(c != null ? c.getPatientType() : null, p.getPatientType()),
            a != null ? a.getUnitName() : firstNonBlank(c != null ? c.getUnitName() : null, p.getUnitName()),
            a != null ? a.getFeeType() : firstNonBlank(c != null ? c.getFeeType() : null, p.getFeeType()),
            ot.getDepartmentNameSnapshot(),
            ot.getLabTest() != null ? ot.getLabTest().getId() : null,
            ot.getTestCodeSnapshot(),
            ot.getTestNameSnapshot(),
            ot.getTestTypeSnapshot(),
            ot.getSampleNameSnapshot(),
            ot.getSampleBarcode(),
            o.getPriority(),
            o.getBillingStatus(),
            o.getBillRefNo(),
            ot.getStatus(),
            ot.getCollectedAt(),
            ot.getEnteredAt(),
            ot.getEnteredBy(),
            ot.getVerifiedAt(),
            ot.getVerifiedBy()
        );
    }

    private List<LabOperationReportResponse.LabReportSummaryRow> buildBreakdown(
        List<LabOperationReportResponse.LabReportItemRow> rows,
        String groupBy
    ) {
        Map<String, SummaryAcc> groups = new LinkedHashMap<>();
        for (LabOperationReportResponse.LabReportItemRow r : rows) {
            String key = switch (groupBy) {
                case "investigation" -> r.testCode() != null && !r.testCode().isBlank()
                    ? r.testName() + " (" + r.testCode() + ")"
                    : defaultLabel(r.testName(), "Unspecified");
                case "sampleType" -> defaultLabel(r.sampleName(), "Unspecified");
                case "testType" -> defaultLabel(r.testType(), "Unspecified");
                case "status" -> defaultLabel(r.status(), "PENDING");
                case "billingStatus" -> defaultLabel(r.billingStatus(), "UNBILLED");
                case "priority" -> defaultLabel(r.priority(), "ROUTINE");
                case "specialization" -> defaultLabel(r.specialization(), "Unspecified");
                case "doctor" -> defaultLabel(r.doctor(), "Unspecified");
                case "wardName" -> defaultLabel(r.wardName(), "Unspecified");
                case "bedType" -> defaultLabel(r.bedType(), "Unspecified");
                case "patientType" -> defaultLabel(r.patientType(), "Unspecified");
                case "unitName" -> defaultLabel(r.unitName(), "Unspecified");
                case "feeType" -> defaultLabel(r.feeType(), "Unspecified");
                case "orderDate" -> r.orderDateTime() != null ? r.orderDateTime().toLocalDate().toString() : "Unspecified";
                case "patient" -> r.patientName() + " (" + r.pmrn() + ")";
                default -> defaultLabel(r.labDepartment(), "General Lab");
            };
            String sub = switch (groupBy) {
                case "investigation" -> defaultLabel(r.labDepartment(), "");
                case "patient" -> defaultLabel(r.encounterNo(), "");
                default -> "";
            };
            SummaryAcc acc = groups.computeIfAbsent(key, k -> new SummaryAcc(k, sub));
            acc.orderIds.add(r.orderId());
            acc.testCount++;
            if ("PENDING".equalsIgnoreCase(r.status())) acc.pending++;
            else if ("COLLECTED".equalsIgnoreCase(r.status())) acc.collected++;
            else if ("ENTERED".equalsIgnoreCase(r.status())) acc.entered++;
            else if ("VERIFIED".equalsIgnoreCase(r.status())) acc.verified++;
            if ("BILLED".equalsIgnoreCase(r.billingStatus())) acc.billed++;
            else if ("FREE".equalsIgnoreCase(r.billingStatus())) acc.free++;
            if ("STAT".equalsIgnoreCase(r.priority())) acc.stat++;
        }
        return groups.values().stream()
            .map(SummaryAcc::toRow)
            .sorted(Comparator.comparingLong(LabOperationReportResponse.LabReportSummaryRow::testCount).reversed()
                .thenComparing(LabOperationReportResponse.LabReportSummaryRow::label))
            .toList();
    }

    private String resolveSpecialization(LabOrder o, OpConsultation c, IpAdmission a, Patient p) {
        if ("IP".equals(o.getEncounterType()) && a != null) return a.getSpecialization();
        if (c != null && c.getSpecialization() != null && !c.getSpecialization().isBlank()) return c.getSpecialization();
        return p.getSpecialization();
    }

    private String normalizeGroupBy(String groupBy) {
        if (groupBy == null || groupBy.isBlank()) return "labDepartment";
        return switch (groupBy) {
            case "labDepartment", "investigation", "sampleType", "testType", "status", "billingStatus",
                "priority", "specialization", "doctor", "wardName", "bedType", "patientType",
                "unitName", "feeType", "orderDate", "patient" -> groupBy;
            default -> "labDepartment";
        };
    }

    private String normalizeEncounter(String encounterType) {
        String upper = encounterType == null ? "OP" : encounterType.trim().toUpperCase();
        if (!"OP".equals(upper) && !"IP".equals(upper)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP");
        }
        return upper;
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "ALL";
        String upper = source.trim().toUpperCase();
        return switch (upper) {
            case "ACTUAL", "SYSTEM", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private String formatFullName(Patient p) {
        if (p == null) return "";
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    private String formatAddress(Patient p) {
        if (p == null) return "";
        Address addr = p.getAddressRecord();
        if (addr != null) {
            return Stream.of(addr.getAddressLine(), addr.getLocality(), addr.getVillage(), addr.getMandal(),
                    addr.getDistrict(), addr.getState(), addr.getCountry(), addr.getPin())
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
        }
        return Stream.of(p.getAddress(), p.getArea(), p.getCity(), p.getState(), p.getCountry())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(", "));
    }

    private boolean matchesAllAddressTokens(Patient patient, List<String> tokens) {
        if (patient == null) return false;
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
            if (!matched) return false;
        }
        return true;
    }

    private boolean matchesEquals(String filter, String actual) {
        String norm = trimToNull(filter);
        if (norm == null || "ALL".equalsIgnoreCase(norm)) return true;
        return actual != null && actual.trim().equalsIgnoreCase(norm);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle.toLowerCase());
    }

    private List<String> splitTokens(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a.trim();
        return b != null && !b.isBlank() ? b.trim() : null;
    }

    private String firstNonBlank(String a, String b, String fallback) {
        String r = firstNonBlank(a, b);
        return r != null ? r : fallback;
    }

    private String defaultLabel(String val, String fallback) {
        return val == null || val.isBlank() ? fallback : val;
    }

    private static class SummaryAcc {
        final String label;
        final String subLabel;
        final Set<Long> orderIds = new HashSet<>();
        long testCount = 0;
        long pending = 0;
        long collected = 0;
        long entered = 0;
        long verified = 0;
        long billed = 0;
        long free = 0;
        long stat = 0;

        SummaryAcc(String label, String subLabel) {
            this.label = label;
            this.subLabel = subLabel == null ? "" : subLabel;
        }

        LabOperationReportResponse.LabReportSummaryRow toRow() {
            return new LabOperationReportResponse.LabReportSummaryRow(
                label, subLabel, orderIds.size(), testCount, pending, collected, entered, verified, billed, free, stat
            );
        }
    }
}
