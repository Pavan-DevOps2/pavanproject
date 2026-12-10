package com.hospital.management.service;

import com.hospital.management.dto.BedStatusResponse;
import com.hospital.management.dto.IpDashboardResponse;
import com.hospital.management.dto.IpDashboardResponse.AdvisedAdmissionRow;
import com.hospital.management.dto.IpDashboardResponse.DailyTrendRow;
import com.hospital.management.dto.IpDashboardResponse.DoctorUnitRow;
import com.hospital.management.dto.IpDashboardResponse.GroupBreakdownRow;
import com.hospital.management.dto.IpDashboardResponse.WardBedSummaryRow;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.OpClinicalConsultation;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.OpClinicalConsultationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class IpDashboardService {

    private final IpAdmissionRepository admissionRepository;
    private final OpClinicalConsultationRepository clinicalRepository;
    private final IpAdmissionService ipAdmissionService;

    public IpDashboardService(
        IpAdmissionRepository admissionRepository,
        OpClinicalConsultationRepository clinicalRepository,
        IpAdmissionService ipAdmissionService
    ) {
        this.admissionRepository = admissionRepository;
        this.clinicalRepository = clinicalRepository;
        this.ipAdmissionService = ipAdmissionService;
    }

    @Transactional(readOnly = true)
    public IpDashboardResponse getDashboard(
        String source,
        LocalDate fromDate,
        LocalDate toDate,
        String specialization,
        String doctor,
        String unitName,
        String wardName,
        String status,
        String admissionType,
        String feeType
    ) {
        String normSource = normalizeSource(source);
        LocalDate effFrom = fromDate;
        LocalDate effTo = toDate;
        if (effFrom != null && effTo != null && effTo.isBefore(effFrom)) {
            effTo = effFrom;
        }

        LocalDateTime fromDt = effFrom != null ? effFrom.atStartOfDay() : null;
        LocalDateTime toDt = effTo != null ? effTo.atTime(LocalTime.MAX) : null;

        String specFilter = trimToNull(specialization);
        String docFilter = trimToNull(doctor);
        String unitFilter = trimToNull(unitName);
        String wardFilter = trimToNull(wardName);
        String statusFilter = trimToNull(status);
        String admTypeFilter = trimToNull(admissionType);
        String feeTypeFilter = trimToNull(feeType);

        List<IpAdmission> periodAdmissions = admissionRepository.findForReport(fromDt, toDt).stream()
            .filter(a -> matchesNonDateFilters(a, normSource, specFilter, docFilter, unitFilter, wardFilter, statusFilter, admTypeFilter, feeTypeFilter))
            .toList();

        List<IpAdmission> activeCensus = admissionRepository.search("", "ADMITTED").stream()
            .filter(a -> matchesNonDateFilters(a, normSource, specFilter, docFilter, unitFilter, wardFilter, null, admTypeFilter, feeTypeFilter))
            .toList();

        List<IpAdmission> dischargedInRange = admissionRepository.findDischargedInRange(fromDt, toDt).stream()
            .filter(a -> matchesNonDateFilters(a, normSource, specFilter, docFilter, unitFilter, wardFilter, statusFilter, admTypeFilter, feeTypeFilter))
            .toList();

        long totalAdmissions = periodAdmissions.size();
        Set<Long> uniquePatients = new HashSet<>();
        long periodActiveCount = 0;
        long cancelledInPeriodCount = 0;
        long maleCount = 0;
        long femaleCount = 0;
        long otherCount = 0;
        long actualCount = 0;
        long systemCount = 0;
        long emergencyCount = 0;
        long mlcCount = 0;
        long abhaLinkedCount = 0;
        long aadharLinkedCount = 0;

        for (IpAdmission a : periodAdmissions) {
            if (a.getPatient() != null && a.getPatient().getId() != null) {
                uniquePatients.add(a.getPatient().getId());
            }
            String st = upper(a.getStatus());
            if ("ADMITTED".equals(st)) periodActiveCount++;
            else if ("CANCELLED".equals(st)) cancelledInPeriodCount++;

            String gender = upper(a.getPatient() != null ? a.getPatient().getGender() : null);
            if ("MALE".equals(gender) || "M".equals(gender)) maleCount++;
            else if ("FEMALE".equals(gender) || "F".equals(gender)) femaleCount++;
            else otherCount++;

            if ("SYSTEM".equalsIgnoreCase(a.getDataSource())) systemCount++;
            else actualCount++;

            if ("EMERGENCY".equalsIgnoreCase(a.getAdmissionType())) emergencyCount++;
            if (Boolean.TRUE.equals(a.getMlc()) || "MLC".equalsIgnoreCase(a.getAdmissionType())) mlcCount++;
            if (hasText(a.getAbhaId())) abhaLinkedCount++;
            if (hasText(a.getAadharNumber())) aadharLinkedCount++;
        }

        long activeAdmittedCount = activeCensus.size();
        long highFallRiskActiveCount = activeCensus.stream()
            .filter(a -> "HIGH".equalsIgnoreCase(a.getFallRiskLevel()))
            .count();
        long isolationActiveCount = activeCensus.stream()
            .filter(a -> hasText(a.getIsolationPrecautions()) && !"NONE".equalsIgnoreCase(a.getIsolationPrecautions()))
            .count();

        Long previousTotalAdmissions = null;
        if (effFrom != null && effTo != null) {
            long spanDays = ChronoUnit.DAYS.between(effFrom, effTo) + 1;
            LocalDate prevTo = effFrom.minusDays(1);
            LocalDate prevFrom = prevTo.minusDays(spanDays - 1);
            List<IpAdmission> prevRows = admissionRepository.findForReport(
                prevFrom.atStartOfDay(),
                prevTo.atTime(LocalTime.MAX)
            );
            previousTotalAdmissions = prevRows.stream()
                .filter(a -> matchesNonDateFilters(a, normSource, specFilter, docFilter, unitFilter, wardFilter, statusFilter, admTypeFilter, feeTypeFilter))
                .count();
        }

        BedStatusResponse bedStatus = ipAdmissionService.getBedStatus(wardFilter, null, null);
        List<WardBedSummaryRow> wardOccupancy = bedStatus.wards().stream()
            .filter(w -> wardFilter == null || wardFilter.equalsIgnoreCase(w.wardName()))
            .filter(w -> specFilter == null || specFilter.equalsIgnoreCase(w.specialization()))
            .map(w -> new WardBedSummaryRow(
                w.wardName(),
                w.specialization(),
                w.total(),
                w.available(),
                w.occupied(),
                w.toBeAvailable(),
                w.cleaning(),
                w.maintenance()
            ))
            .toList();

        List<AdvisedAdmissionRow> advisedAdmissions = buildAdvisedAdmissions(specFilter, docFilter, unitFilter);
        long pendingAdvisedCount = advisedAdmissions.stream().filter(r -> !r.alreadyAdmitted()).count();

        List<GroupBreakdownRow> specializationBreakdown = buildGroupBreakdown(
            periodAdmissions,
            a -> fallback(a.getSpecialization(), "Unspecified")
        );
        List<DoctorUnitRow> doctorUnitBreakdown = buildDoctorUnitBreakdown(periodAdmissions);
        List<GroupBreakdownRow> wardBreakdown = buildGroupBreakdown(
            periodAdmissions,
            a -> fallback(a.getWardName(), "Unspecified")
        );
        List<GroupBreakdownRow> admissionTypeBreakdown = buildGroupBreakdown(
            periodAdmissions,
            a -> fallback(a.getAdmissionType(), "NORMAL")
        );
        List<GroupBreakdownRow> patientTypeBreakdown = buildGroupBreakdown(
            periodAdmissions,
            a -> fallback(a.getPatientType(), "General")
        );
        List<DailyTrendRow> dailyTrend = buildDailyTrend(periodAdmissions, dischargedInRange);

        return new IpDashboardResponse(
            effFrom,
            effTo,
            normSource,
            totalAdmissions,
            uniquePatients.size(),
            activeAdmittedCount,
            periodActiveCount,
            dischargedInRange.size(),
            cancelledInPeriodCount,
            maleCount,
            femaleCount,
            otherCount,
            actualCount,
            systemCount,
            previousTotalAdmissions,
            emergencyCount,
            mlcCount,
            abhaLinkedCount,
            aadharLinkedCount,
            highFallRiskActiveCount,
            isolationActiveCount,
            bedStatus.totalBeds(),
            bedStatus.availableBeds(),
            bedStatus.occupiedBeds(),
            bedStatus.toBeAvailableBeds(),
            bedStatus.cleaningBeds(),
            bedStatus.maintenanceBeds(),
            pendingAdvisedCount,
            advisedAdmissions,
            wardOccupancy,
            specializationBreakdown,
            doctorUnitBreakdown,
            wardBreakdown,
            admissionTypeBreakdown,
            patientTypeBreakdown,
            dailyTrend
        );
    }

    private List<AdvisedAdmissionRow> buildAdvisedAdmissions(String specFilter, String docFilter, String unitFilter) {
        List<OpClinicalConsultation> advised = clinicalRepository.findAdmissionAdvised();
        if (advised.isEmpty()) return List.of();

        Set<String> opids = advised.stream()
            .map(OpClinicalConsultation::getOpid)
            .filter(IpDashboardService::hasText)
            .map(s -> s.trim().toUpperCase(Locale.ROOT))
            .collect(Collectors.toSet());
        Set<Long> patientIds = advised.stream()
            .map(oc -> oc.getOpConsultation() != null && oc.getOpConsultation().getPatient() != null
                ? oc.getOpConsultation().getPatient().getId()
                : null)
            .filter(id -> id != null)
            .collect(Collectors.toSet());

        Map<String, String> ipidByOpid = new HashMap<>();
        Map<Long, String> activeIpidByPatient = new HashMap<>();
        if (!opids.isEmpty() || !patientIds.isEmpty()) {
            List<IpAdmission> existing = admissionRepository.findNonCancelledByOpidsOrPatientIds(
                opids.isEmpty() ? List.of("__NONE__") : opids,
                patientIds.isEmpty() ? List.of(-1L) : patientIds
            );
            for (IpAdmission adm : existing) {
                if (hasText(adm.getOpid())) {
                    ipidByOpid.putIfAbsent(adm.getOpid().trim().toUpperCase(Locale.ROOT), adm.getIpid());
                }
                if ("ADMITTED".equalsIgnoreCase(adm.getStatus()) && adm.getPatient() != null && adm.getPatient().getId() != null) {
                    activeIpidByPatient.putIfAbsent(adm.getPatient().getId(), adm.getIpid());
                }
            }
        }

        List<AdvisedAdmissionRow> rows = new ArrayList<>();
        for (OpClinicalConsultation oc : advised) {
            OpConsultation c = oc.getOpConsultation();
            Patient p = c != null ? c.getPatient() : null;
            String spec = c != null ? c.getSpecialization() : null;
            String doc = c != null ? c.getDoctor() : null;
            String unit = c != null ? c.getUnitName() : null;

            if (specFilter != null && (spec == null || !specFilter.equalsIgnoreCase(spec.trim()))) continue;
            if (docFilter != null && (doc == null || !docFilter.equalsIgnoreCase(doc.trim()))) continue;
            if (unitFilter != null && (unit == null || !unitFilter.equalsIgnoreCase(unit.trim()))) continue;

            String opidKey = hasText(oc.getOpid()) ? oc.getOpid().trim().toUpperCase(Locale.ROOT) : "";
            Long pid = p != null ? p.getId() : null;
            String existingIpid = ipidByOpid.get(opidKey);
            if (existingIpid == null && pid != null) {
                existingIpid = activeIpidByPatient.get(pid);
            }

            rows.add(new AdvisedAdmissionRow(
                oc.getOpid(),
                pid,
                p != null ? p.getPmrn() : null,
                formatPatientName(p),
                p != null ? p.getAge() : null,
                p != null ? p.getAgeUnit() : null,
                p != null ? p.getGender() : null,
                p != null ? p.getMobileNumber() : null,
                doc,
                spec,
                unit,
                c != null ? c.getRegistrationDate() : null,
                oc.getUpdatedAt(),
                oc.getProvisionalDiagnosis(),
                oc.getAdmissionAdviceNotes(),
                existingIpid != null,
                existingIpid
            ));
        }
        return rows;
    }

    private List<GroupBreakdownRow> buildGroupBreakdown(List<IpAdmission> rows, Function<IpAdmission, String> keyFn) {
        Map<String, GroupAccumulator> map = new HashMap<>();
        for (IpAdmission a : rows) {
            String key = keyFn.apply(a);
            map.computeIfAbsent(key, k -> new GroupAccumulator(k)).accept(a);
        }
        return map.values().stream()
            .sorted(Comparator.comparingLong(GroupAccumulator::total).reversed().thenComparing(acc -> acc.key))
            .map(GroupAccumulator::toRow)
            .toList();
    }

    private List<DoctorUnitRow> buildDoctorUnitBreakdown(List<IpAdmission> rows) {
        Map<String, DoctorAccumulator> map = new HashMap<>();
        for (IpAdmission a : rows) {
            String doc = fallback(a.getDoctor(), "Unspecified");
            String spec = fallback(a.getSpecialization(), "Unspecified");
            String unit = fallback(a.getUnitName(), "—");
            String key = doc + "\u0000" + spec + "\u0000" + unit;
            map.computeIfAbsent(key, k -> new DoctorAccumulator(doc, spec, unit)).accept(a);
        }
        return map.values().stream()
            .sorted(Comparator.comparingLong(DoctorAccumulator::total).reversed().thenComparing(d -> d.doctor))
            .map(DoctorAccumulator::toRow)
            .toList();
    }

    private List<DailyTrendRow> buildDailyTrend(List<IpAdmission> admissions, List<IpAdmission> discharges) {
        TreeMap<LocalDate, long[]> map = new TreeMap<>();
        for (IpAdmission a : admissions) {
            if (a.getAdmitDateTime() == null) continue;
            LocalDate d = a.getAdmitDateTime().toLocalDate();
            map.computeIfAbsent(d, k -> new long[2])[0]++;
        }
        for (IpAdmission d : discharges) {
            if (d.getDischargeDateTime() == null) continue;
            LocalDate dt = d.getDischargeDateTime().toLocalDate();
            map.computeIfAbsent(dt, k -> new long[2])[1]++;
        }
        return map.entrySet().stream()
            .map(e -> new DailyTrendRow(e.getKey(), e.getValue()[0], e.getValue()[1]))
            .toList();
    }

    private static boolean matchesNonDateFilters(
        IpAdmission a,
        String normSource,
        String specFilter,
        String docFilter,
        String unitFilter,
        String wardFilter,
        String statusFilter,
        String admTypeFilter,
        String feeTypeFilter
    ) {
        if (!"ALL".equals(normSource)) {
            String ds = hasText(a.getDataSource()) ? a.getDataSource().trim().toUpperCase(Locale.ROOT) : "ACTUAL";
            if (!normSource.equals(ds)) return false;
        }
        if (specFilter != null) {
            boolean matchesSpec = specFilter.equalsIgnoreCase(trimToEmpty(a.getSpecialization()))
                || specFilter.equalsIgnoreCase(trimToEmpty(a.getSubDepartment()));
            if (!matchesSpec) return false;
        }
        if (docFilter != null && !docFilter.equalsIgnoreCase(trimToEmpty(a.getDoctor()))) return false;
        if (unitFilter != null && !unitFilter.equalsIgnoreCase(trimToEmpty(a.getUnitName()))) return false;
        if (wardFilter != null && !wardFilter.equalsIgnoreCase(trimToEmpty(a.getWardName()))) return false;
        if (statusFilter != null && !statusFilter.equalsIgnoreCase(trimToEmpty(a.getStatus()))) return false;
        if (admTypeFilter != null && !admTypeFilter.equalsIgnoreCase(trimToEmpty(a.getAdmissionType()))) return false;
        if (feeTypeFilter != null && !feeTypeFilter.equalsIgnoreCase(trimToEmpty(a.getFeeType()))) return false;
        return true;
    }

    private static String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "ALL";
        String up = source.trim().toUpperCase(Locale.ROOT);
        if ("ACTUAL".equals(up) || "SYSTEM".equals(up)) return up;
        return "ALL";
    }

    private static String formatPatientName(Patient p) {
        if (p == null) return "—";
        StringBuilder sb = new StringBuilder();
        if (hasText(p.getTitle())) sb.append(p.getTitle().trim()).append(" ");
        if (hasText(p.getFirstName())) sb.append(p.getFirstName().trim()).append(" ");
        if (hasText(p.getLastName())) sb.append(p.getLastName().trim());
        String full = sb.toString().trim();
        return full.isEmpty() ? "—" : full;
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String trimToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String trimToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    private static String fallback(String s, String def) {
        return hasText(s) ? s.trim() : def;
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static final class GroupAccumulator {
        final String key;
        long total;
        long admitted;
        long discharged;
        long cancelled;
        long male;
        long female;
        final Set<Long> uniquePatients = new HashSet<>();

        GroupAccumulator(String key) {
            this.key = key;
        }

        void accept(IpAdmission a) {
            total++;
            String st = upper(a.getStatus());
            if ("ADMITTED".equals(st)) admitted++;
            else if ("DISCHARGED".equals(st)) discharged++;
            else if ("CANCELLED".equals(st)) cancelled++;

            String g = upper(a.getPatient() != null ? a.getPatient().getGender() : null);
            if ("MALE".equals(g) || "M".equals(g)) male++;
            else if ("FEMALE".equals(g) || "F".equals(g)) female++;

            if (a.getPatient() != null && a.getPatient().getId() != null) {
                uniquePatients.add(a.getPatient().getId());
            }
        }

        long total() {
            return total;
        }

        GroupBreakdownRow toRow() {
            return new GroupBreakdownRow(key, total, admitted, discharged, cancelled, male, female, uniquePatients.size());
        }
    }

    private static final class DoctorAccumulator {
        final String doctor;
        final String specialization;
        final String unitName;
        long total;
        long admitted;
        long discharged;
        long cancelled;
        long male;
        long female;

        DoctorAccumulator(String doctor, String specialization, String unitName) {
            this.doctor = doctor;
            this.specialization = specialization;
            this.unitName = unitName;
        }

        void accept(IpAdmission a) {
            total++;
            String st = upper(a.getStatus());
            if ("ADMITTED".equals(st)) admitted++;
            else if ("DISCHARGED".equals(st)) discharged++;
            else if ("CANCELLED".equals(st)) cancelled++;

            String g = upper(a.getPatient() != null ? a.getPatient().getGender() : null);
            if ("MALE".equals(g) || "M".equals(g)) male++;
            else if ("FEMALE".equals(g) || "F".equals(g)) female++;
        }

        long total() {
            return total;
        }

        DoctorUnitRow toRow() {
            return new DoctorUnitRow(doctor, specialization, unitName, total, admitted, discharged, cancelled, male, female);
        }
    }
}
