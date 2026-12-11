package com.hospital.management.service;

import com.hospital.management.dto.OpDashboardResponse;
import com.hospital.management.dto.OpDashboardResponse.CounterCollectionRow;
import com.hospital.management.dto.OpDashboardResponse.DailyTrendRow;
import com.hospital.management.dto.OpDashboardResponse.DoctorUnitRow;
import com.hospital.management.dto.OpDashboardResponse.FeeTypeRow;
import com.hospital.management.dto.OpDashboardResponse.GeographyRow;
import com.hospital.management.dto.OpDashboardResponse.GroupBreakdownRow;
import com.hospital.management.dto.OpDashboardResponse.RosterLoadRow;
import com.hospital.management.dto.OpDashboardRow;
import com.hospital.management.entity.OpDoctorSchedule;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDoctorScheduleRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

@Service
public class OpDashboardService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final OpConsultationRepository consultationRepository;
    private final OpDoctorScheduleRepository doctorScheduleRepository;

    public OpDashboardService(
        OpConsultationRepository consultationRepository,
        OpDoctorScheduleRepository doctorScheduleRepository
    ) {
        this.consultationRepository = consultationRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
    }

    @Transactional(readOnly = true)
    public OpDashboardResponse getDashboard(
        String type,
        String source,
        LocalDate fromDate,
        LocalDate toDate,
        String specialization,
        String doctor,
        String patientType,
        String unitName,
        String feeType,
        String caseType
    ) {
        String normType = normalizeType(type);
        String regTypeFilter = ("NEW".equals(normType) || "OLD".equals(normType)) ? normType : null;

        String normSource = normalizeSource(source);
        String sourceFilter = "ALL".equals(normSource) ? null : normSource;

        LocalDate effFrom = fromDate;
        LocalDate effTo = toDate;
        if (effFrom != null && effTo != null && effTo.isBefore(effFrom)) {
            effTo = effFrom;
        }

        String normSpec = trimToNull(specialization);
        String normDoc = trimToNull(doctor);
        String normPatType = trimToNull(patientType);
        String normUnit = trimToNull(unitName);
        String normFeeType = trimToNull(feeType);
        String normCaseType = trimToNull(caseType);

        List<Object[]> summaryRows = consultationRepository.summarizeDashboardMetrics(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        );
        if (!summaryRows.isEmpty()) {
            return buildDashboardFromSqlAggregates(
                summaryRows.get(0),
                normType,
                normSource,
                regTypeFilter,
                sourceFilter,
                effFrom,
                effTo,
                normSpec,
                normDoc,
                normPatType,
                normUnit,
                normFeeType,
                normCaseType
            );
        }

        List<OpDashboardRow> rows = consultationRepository.findForDashboard(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        );

        long totalCount = rows.size();
        Set<Long> uniquePatients = new HashSet<>();
        long newCount = 0;
        long oldCount = 0;
        long newMale = 0;
        long newFemale = 0;
        long newOther = 0;
        long oldMale = 0;
        long oldFemale = 0;
        long oldOther = 0;
        long actualCount = 0;
        long systemCount = 0;

        BigDecimal grossFee = BigDecimal.ZERO;
        BigDecimal totalCharity = BigDecimal.ZERO;
        BigDecimal netCollection = BigDecimal.ZERO;
        BigDecimal newNetCollection = BigDecimal.ZERO;
        BigDecimal oldNetCollection = BigDecimal.ZERO;
        long paidVisitCount = 0;
        long freeOrZeroFeeCount = 0;
        long discountedVisitCount = 0;

        long pediatricCount = 0;
        long adultCount = 0;
        long seniorCount = 0;
        long mlcCount = 0;
        long abhaLinkedCount = 0;
        long aadharLinkedCount = 0;

        Map<String, FeeAcc> feeMap = new LinkedHashMap<>();
        Map<String, GroupAcc> specMap = new LinkedHashMap<>();
        Map<String, DoctorUnitAcc> docUnitMap = new LinkedHashMap<>();
        Map<String, GroupAcc> patTypeMap = new LinkedHashMap<>();
        Map<String, GroupAcc> caseTypeMap = new LinkedHashMap<>();
        Map<String, CounterAcc> counterMap = new LinkedHashMap<>();
        Map<LocalDate, DailyAcc> dailyMap = new TreeMap<>();
        Map<String, GeoAcc> geoMap = new LinkedHashMap<>();

        for (OpDashboardRow r : rows) {
            if (r.patientId() != null) {
                uniquePatients.add(r.patientId());
            }

            boolean isNew = isNewVisit(r);
            boolean male = isMale(r.gender());
            boolean female = isFemale(r.gender());

            if (isNew) {
                newCount++;
                if (male) newMale++;
                else if (female) newFemale++;
                else newOther++;
            } else {
                oldCount++;
                if (male) oldMale++;
                else if (female) oldFemale++;
                else oldOther++;
            }

            if ("SYSTEM".equalsIgnoreCase(r.dataSource())) {
                systemCount++;
            } else {
                actualCount++;
            }

            BigDecimal fee = safeMoney(r.consultationFee());
            BigDecimal charity = safeMoney(r.charity());
            BigDecimal net = resolveNet(r.netAmount(), fee, charity);

            grossFee = grossFee.add(fee);
            totalCharity = totalCharity.add(charity);
            netCollection = netCollection.add(net);
            if (isNew) newNetCollection = newNetCollection.add(net);
            else oldNetCollection = oldNetCollection.add(net);

            String fType = nonBlankOr(r.feeType(), "Unspecified");
            if (net.compareTo(BigDecimal.ZERO) > 0 && !"Free".equalsIgnoreCase(fType)) {
                paidVisitCount++;
            } else {
                freeOrZeroFeeCount++;
            }
            if (charity.compareTo(BigDecimal.ZERO) > 0) {
                discountedVisitCount++;
            }

            Double equivYears = toEquivalentYears(r.age(), r.ageUnit());
            if (equivYears != null) {
                if (equivYears < 18.0) pediatricCount++;
                else if (equivYears < 60.0) adultCount++;
                else seniorCount++;
            }
            if (Boolean.TRUE.equals(r.mlc())) mlcCount++;
            if (trimToNull(r.abhaId()) != null) abhaLinkedCount++;
            if (trimToNull(r.aadharNumber()) != null) aadharLinkedCount++;

            feeMap.computeIfAbsent(fType, FeeAcc::new).add(isNew, fee, charity, net);
            specMap.computeIfAbsent(nonBlankOr(r.specialization(), "Unspecified"), GroupAcc::new)
                .add(r.patientId(), isNew, male, female, fee, charity, net);

            String docName = nonBlankOr(r.doctor(), "Unspecified");
            String specName = nonBlankOr(r.specialization(), "Unspecified");
            String unit = nonBlankOr(r.unitName(), "Unspecified");
            String docKey = docName + "||" + specName + "||" + unit;
            docUnitMap.computeIfAbsent(docKey, k -> new DoctorUnitAcc(docName, specName, unit))
                .add(isNew, fee, charity, net);

            patTypeMap.computeIfAbsent(nonBlankOr(r.patientType(), "Unspecified"), GroupAcc::new)
                .add(r.patientId(), isNew, male, female, fee, charity, net);
            caseTypeMap.computeIfAbsent(nonBlankOr(r.caseType(), "Unspecified"), GroupAcc::new)
                .add(r.patientId(), isNew, male, female, fee, charity, net);

            String actor = nonBlankOr(r.createdBy(), "SYSTEM");
            boolean isCash = "Cash".equalsIgnoreCase(fType);
            counterMap.computeIfAbsent(actor, CounterAcc::new)
                .add(isNew, fee, charity, net, isCash);

            if (r.registrationDate() != null) {
                dailyMap.computeIfAbsent(r.registrationDate(), DailyAcc::new).add(isNew, net);
            }

            String district = nonBlankOr(r.addrDistrict(), nonBlankOr(r.patientCity(), "Unspecified"));
            String mandal = nonBlankOr(r.addrMandal(), "—");
            String village = nonBlankOr(r.addrVillage(), "—");
            String geoKey = district + "||" + mandal + "||" + village;
            geoMap.computeIfAbsent(geoKey, k -> new GeoAcc(district, mandal, village))
                .add(r.patientId(), net);
        }

        BigDecimal averageNetFee = totalCount > 0
            ? netCollection.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP)
            : ZERO;

        Long previousTotalCount = null;
        BigDecimal previousNetCollection = null;
        if (effFrom != null && effTo != null) {
            long spanDays = ChronoUnit.DAYS.between(effFrom, effTo) + 1;
            LocalDate prevTo = effFrom.minusDays(1);
            LocalDate prevFrom = prevTo.minusDays(spanDays - 1);
            List<OpDashboardRow> prevRows = consultationRepository.findForDashboard(
                regTypeFilter, sourceFilter, prevFrom, prevTo,
                normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
            );
            previousTotalCount = (long) prevRows.size();
            BigDecimal prevNet = BigDecimal.ZERO;
            for (OpDashboardRow pr : prevRows) {
                BigDecimal pf = safeMoney(pr.consultationFee());
                BigDecimal pc = safeMoney(pr.charity());
                prevNet = prevNet.add(resolveNet(pr.netAmount(), pf, pc));
            }
            previousNetCollection = scaleMoney(prevNet);
        }

        List<FeeTypeRow> feeTypeBreakdown = feeMap.values().stream()
            .map(FeeAcc::toRow)
            .sorted(Comparator.comparingLong(FeeTypeRow::visitCount).reversed()
                .thenComparing(FeeTypeRow::feeType))
            .toList();

        List<GroupBreakdownRow> specializationBreakdown = toSortedGroupRows(specMap);
        List<GroupBreakdownRow> patientTypeBreakdown = toSortedGroupRows(patTypeMap);
        List<GroupBreakdownRow> caseTypeBreakdown = toSortedGroupRows(caseTypeMap);

        List<DoctorUnitRow> doctorUnitBreakdown = docUnitMap.values().stream()
            .map(DoctorUnitAcc::toRow)
            .sorted(Comparator.comparingLong(DoctorUnitRow::totalCount).reversed()
                .thenComparing(DoctorUnitRow::doctor))
            .toList();

        List<CounterCollectionRow> counterBreakdown = counterMap.values().stream()
            .map(CounterAcc::toRow)
            .sorted(Comparator.comparing(CounterCollectionRow::netCollection, Comparator.reverseOrder())
                .thenComparing(CounterCollectionRow::totalCount, Comparator.reverseOrder())
                .thenComparing(CounterCollectionRow::username))
            .toList();

        List<DailyTrendRow> dailyTrend = buildDailyTrend(dailyMap, effFrom, effTo);
        List<RosterLoadRow> todayRosterLoad = buildTodayRosterLoad(
            regTypeFilter, sourceFilter, normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        );

        List<GeographyRow> topGeography = geoMap.values().stream()
            .map(GeoAcc::toRow)
            .sorted(Comparator.comparingLong(GeographyRow::visitCount).reversed()
                .thenComparing(GeographyRow::district))
            .limit(12)
            .toList();

        return new OpDashboardResponse(
            effFrom,
            effTo,
            normSource,
            normType,
            totalCount,
            uniquePatients.size(),
            newCount,
            oldCount,
            newMale,
            newFemale,
            newOther,
            oldMale,
            oldFemale,
            oldOther,
            newMale + oldMale,
            newFemale + oldFemale,
            newOther + oldOther,
            actualCount,
            systemCount,
            previousTotalCount,
            previousNetCollection,
            scaleMoney(grossFee),
            scaleMoney(totalCharity),
            scaleMoney(netCollection),
            scaleMoney(newNetCollection),
            scaleMoney(oldNetCollection),
            averageNetFee,
            paidVisitCount,
            freeOrZeroFeeCount,
            discountedVisitCount,
            pediatricCount,
            adultCount,
            seniorCount,
            mlcCount,
            abhaLinkedCount,
            aadharLinkedCount,
            feeTypeBreakdown,
            specializationBreakdown,
            doctorUnitBreakdown,
            patientTypeBreakdown,
            caseTypeBreakdown,
            counterBreakdown,
            dailyTrend,
            todayRosterLoad,
            topGeography
        );
    }

    private List<DailyTrendRow> buildDailyTrend(Map<LocalDate, DailyAcc> dailyMap, LocalDate from, LocalDate to) {
        if (from != null && to != null) {
            long span = ChronoUnit.DAYS.between(from, to) + 1;
            if (span <= 62) {
                List<DailyTrendRow> filled = new ArrayList<>((int) span);
                for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                    DailyAcc acc = dailyMap.get(d);
                    filled.add(acc != null ? acc.toRow() : new DailyTrendRow(d, 0, 0, 0, ZERO));
                }
                return filled;
            }
        }
        return dailyMap.values().stream().map(DailyAcc::toRow).toList();
    }

    private List<RosterLoadRow> buildTodayRosterLoad(
        String regTypeFilter,
        String sourceFilter,
        String normSpec,
        String normDoc,
        String normPatType,
        String normUnit,
        String normFeeType,
        String normCaseType
    ) {
        LocalDate today = LocalDate.now();
        String todayDay = today.getDayOfWeek().name();

        List<OpDoctorSchedule> schedules = doctorScheduleRepository
            .findByActiveTrueOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc()
            .stream()
            .filter(s -> s.getDepartment() != null && s.getDepartment().isActive())
            .filter(s -> todayDay.equalsIgnoreCase(s.getDayOfWeek()) || "ALL".equalsIgnoreCase(s.getDayOfWeek()))
            .filter(s -> normSpec == null || normSpec.equalsIgnoreCase(s.getDepartment().getName()))
            .filter(s -> normDoc == null || normDoc.equalsIgnoreCase(s.getDoctorName()))
            .filter(s -> normUnit == null || normUnit.equalsIgnoreCase(s.getUnitName()))
            .toList();

        if (schedules.isEmpty()) {
            return List.of();
        }

        List<Object[]> todayAgg = consultationRepository.groupDashboardDoctorUnit(
            regTypeFilter, sourceFilter, today, today,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        );
        Map<String, RosterCounter> countsByKey = new HashMap<>();
        if (!todayAgg.isEmpty()) {
            for (Object[] row : todayAgg) {
                String doc = row[0] != null ? String.valueOf(row[0]) : "Unspecified";
                String spec = row[1] != null ? String.valueOf(row[1]) : "Unspecified";
                String unit = row[2] != null ? String.valueOf(row[2]) : "Unspecified";
                String key = normalizeKey(spec) + "||" + normalizeKey(doc) + "||" + normalizeKey(unit);
                RosterCounter counter = countsByKey.computeIfAbsent(key, k -> new RosterCounter());
                counter.newCount += toLong(row[3]);
                counter.oldCount += toLong(row[4]);
                counter.total += toLong(row[5]);
                counter.net = counter.net.add(toMoney(row[8]));
            }
        } else {
            List<OpDashboardRow> todayRows = consultationRepository.findForDashboard(
                regTypeFilter, sourceFilter, today, today,
                normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
            );
            for (OpDashboardRow r : todayRows) {
                String key = normalizeKey(r.specialization()) + "||" + normalizeKey(r.doctor()) + "||" + normalizeKey(r.unitName());
                BigDecimal fee = safeMoney(r.consultationFee());
                BigDecimal charity = safeMoney(r.charity());
                BigDecimal net = resolveNet(r.netAmount(), fee, charity);
                countsByKey.computeIfAbsent(key, k -> new RosterCounter()).add(isNewVisit(r), net);
            }
        }

        // Deduplicate if both ALL and specific day exist for same doctor+dept+unit
        Map<String, OpDoctorSchedule> deduped = new LinkedHashMap<>();
        for (OpDoctorSchedule s : schedules) {
            String key = normalizeKey(s.getDepartment().getName()) + "||"
                + normalizeKey(s.getDoctorName()) + "||" + normalizeKey(s.getUnitName());
            deduped.putIfAbsent(key, s);
        }

        return deduped.entrySet().stream()
            .map(entry -> {
                OpDoctorSchedule s = entry.getValue();
                RosterCounter c = countsByKey.getOrDefault(entry.getKey(), RosterCounter.EMPTY);
                return new RosterLoadRow(
                    s.getDepartment().getName(),
                    s.getDoctorName(),
                    s.getUnitName(),
                    scaleMoney(safeMoney(s.getConsultationFee())),
                    c.total,
                    c.newCount,
                    c.oldCount,
                    scaleMoney(c.net)
                );
            })
            .sorted(Comparator.comparingLong(RosterLoadRow::todayTotalCount).reversed()
                .thenComparing(RosterLoadRow::specialization)
                .thenComparing(RosterLoadRow::doctorName))
            .toList();
    }

    private List<GroupBreakdownRow> toSortedGroupRows(Map<String, GroupAcc> map) {
        return map.values().stream()
            .map(GroupAcc::toRow)
            .sorted(Comparator.comparingLong(GroupBreakdownRow::totalCount).reversed()
                .thenComparing(GroupBreakdownRow::groupKey))
            .toList();
    }

    private static boolean isNewVisit(OpDashboardRow r) {
        if (r.registrationType() != null) {
            return "NEW".equalsIgnoreCase(r.registrationType());
        }
        return r.opid() != null && r.opid().equals(r.patientOpid());
    }

    private static boolean isMale(String gender) {
        if (gender == null) return false;
        String g = gender.trim();
        return "Male".equalsIgnoreCase(g) || "M".equalsIgnoreCase(g);
    }

    private static boolean isFemale(String gender) {
        if (gender == null) return false;
        String g = gender.trim();
        return "Female".equalsIgnoreCase(g) || "F".equalsIgnoreCase(g);
    }

    private static Double toEquivalentYears(Integer age, String ageUnit) {
        if (age == null) return null;
        String unit = ageUnit == null ? "Y" : ageUnit.trim().toUpperCase(Locale.ROOT);
        return switch (unit) {
            case "M" -> age / 12.0;
            case "D" -> age / 365.0;
            default -> (double) age;
        };
    }

    private static BigDecimal safeMoney(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private static BigDecimal resolveNet(BigDecimal net, BigDecimal fee, BigDecimal charity) {
        if (net != null) return net;
        BigDecimal computed = fee.subtract(charity);
        return computed.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : computed;
    }

    private static BigDecimal scaleMoney(BigDecimal val) {
        return safeMoney(val).setScale(2, RoundingMode.HALF_UP);
    }

    private static String normalizeType(String type) {
        if (type == null || type.isBlank()) return "ALL";
        String upper = type.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "NEW", "OLD", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private static String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "ALL";
        String upper = source.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "ACTUAL", "SYSTEM", "ALL" -> upper;
            default -> "ALL";
        };
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nonBlankOr(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class FeeAcc {
        private final String feeType;
        private long visitCount;
        private long newCount;
        private long oldCount;
        private BigDecimal gross = BigDecimal.ZERO;
        private BigDecimal charity = BigDecimal.ZERO;
        private BigDecimal net = BigDecimal.ZERO;

        FeeAcc(String feeType) {
            this.feeType = feeType;
        }

        void add(boolean isNew, BigDecimal f, BigDecimal c, BigDecimal n) {
            visitCount++;
            if (isNew) newCount++;
            else oldCount++;
            gross = gross.add(f);
            charity = charity.add(c);
            net = net.add(n);
        }

        FeeTypeRow toRow() {
            return new FeeTypeRow(feeType, visitCount, newCount, oldCount, scaleMoney(gross), scaleMoney(charity), scaleMoney(net));
        }
    }

    private static final class GroupAcc {
        private final String key;
        private long total;
        private long newCount;
        private long oldCount;
        private long newMale;
        private long newFemale;
        private long oldMale;
        private long oldFemale;
        private final Set<Long> patients = new HashSet<>();
        private BigDecimal gross = BigDecimal.ZERO;
        private BigDecimal charity = BigDecimal.ZERO;
        private BigDecimal net = BigDecimal.ZERO;

        GroupAcc(String key) {
            this.key = key;
        }

        void add(Long patientId, boolean isNew, boolean male, boolean female, BigDecimal f, BigDecimal c, BigDecimal n) {
            total++;
            if (patientId != null) patients.add(patientId);
            if (isNew) {
                newCount++;
                if (male) newMale++;
                else if (female) newFemale++;
            } else {
                oldCount++;
                if (male) oldMale++;
                else if (female) oldFemale++;
            }
            gross = gross.add(f);
            charity = charity.add(c);
            net = net.add(n);
        }

        GroupBreakdownRow toRow() {
            return new GroupBreakdownRow(
                key, total, newCount, oldCount, newMale, newFemale, oldMale, oldFemale,
                patients.size(), scaleMoney(gross), scaleMoney(charity), scaleMoney(net)
            );
        }
    }

    private static final class DoctorUnitAcc {
        private final String doctor;
        private final String specialization;
        private final String unitName;
        private long newCount;
        private long oldCount;
        private long total;
        private BigDecimal gross = BigDecimal.ZERO;
        private BigDecimal charity = BigDecimal.ZERO;
        private BigDecimal net = BigDecimal.ZERO;

        DoctorUnitAcc(String doctor, String specialization, String unitName) {
            this.doctor = doctor;
            this.specialization = specialization;
            this.unitName = unitName;
        }

        void add(boolean isNew, BigDecimal f, BigDecimal c, BigDecimal n) {
            total++;
            if (isNew) newCount++;
            else oldCount++;
            gross = gross.add(f);
            charity = charity.add(c);
            net = net.add(n);
        }

        DoctorUnitRow toRow() {
            return new DoctorUnitRow(doctor, specialization, unitName, newCount, oldCount, total, scaleMoney(gross), scaleMoney(charity), scaleMoney(net));
        }
    }

    private static final class CounterAcc {
        private final String username;
        private long total;
        private long newCount;
        private long oldCount;
        private BigDecimal gross = BigDecimal.ZERO;
        private BigDecimal charity = BigDecimal.ZERO;
        private BigDecimal net = BigDecimal.ZERO;
        private BigDecimal cash = BigDecimal.ZERO;
        private BigDecimal nonCash = BigDecimal.ZERO;

        CounterAcc(String username) {
            this.username = username;
        }

        void add(boolean isNew, BigDecimal f, BigDecimal c, BigDecimal n, boolean isCash) {
            total++;
            if (isNew) newCount++;
            else oldCount++;
            gross = gross.add(f);
            charity = charity.add(c);
            net = net.add(n);
            if (isCash) cash = cash.add(n);
            else nonCash = nonCash.add(n);
        }

        CounterCollectionRow toRow() {
            return new CounterCollectionRow(
                username, total, newCount, oldCount,
                scaleMoney(gross), scaleMoney(charity), scaleMoney(net),
                scaleMoney(cash), scaleMoney(nonCash)
            );
        }
    }

    private static final class DailyAcc {
        private final LocalDate date;
        private long newCount;
        private long oldCount;
        private long total;
        private BigDecimal net = BigDecimal.ZERO;

        DailyAcc(LocalDate date) {
            this.date = date;
        }

        void add(boolean isNew, BigDecimal n) {
            total++;
            if (isNew) newCount++;
            else oldCount++;
            net = net.add(n);
        }

        DailyTrendRow toRow() {
            return new DailyTrendRow(date, newCount, oldCount, total, scaleMoney(net));
        }
    }

    private static final class RosterCounter {
        static final RosterCounter EMPTY = new RosterCounter();
        private long total;
        private long newCount;
        private long oldCount;
        private BigDecimal net = BigDecimal.ZERO;

        void add(boolean isNew, BigDecimal n) {
            total++;
            if (isNew) newCount++;
            else oldCount++;
            net = net.add(n);
        }
    }

    private static final class GeoAcc {
        private final String district;
        private final String mandal;
        private final String village;
        private long visitCount;
        private final Set<Long> patients = new HashSet<>();
        private BigDecimal net = BigDecimal.ZERO;

        GeoAcc(String district, String mandal, String village) {
            this.district = district;
            this.mandal = mandal;
            this.village = village;
        }

        void add(Long patientId, BigDecimal n) {
            visitCount++;
            if (patientId != null) patients.add(patientId);
            net = net.add(n);
        }

        GeographyRow toRow() {
            return new GeographyRow(district, mandal, village, visitCount, patients.size(), scaleMoney(net));
        }
    }

    private OpDashboardResponse buildDashboardFromSqlAggregates(
        Object[] s,
        String normType,
        String normSource,
        String regTypeFilter,
        String sourceFilter,
        LocalDate effFrom,
        LocalDate effTo,
        String normSpec,
        String normDoc,
        String normPatType,
        String normUnit,
        String normFeeType,
        String normCaseType
    ) {
        long totalCount = toLong(s[0]);
        long uniquePatientCount = toLong(s[1]);
        long newCount = toLong(s[2]);
        long oldCount = toLong(s[3]);
        long newMale = toLong(s[4]);
        long newFemale = toLong(s[5]);
        long newOther = Math.max(0L, newCount - newMale - newFemale);
        long oldMale = toLong(s[6]);
        long oldFemale = toLong(s[7]);
        long oldOther = Math.max(0L, oldCount - oldMale - oldFemale);
        long systemCount = toLong(s[8]);
        long actualCount = Math.max(0L, totalCount - systemCount);
        BigDecimal grossFee = toMoney(s[9]);
        BigDecimal totalCharity = toMoney(s[10]);
        BigDecimal netCollection = toMoney(s[11]);
        BigDecimal newNetCollection = toMoney(s[12]);
        BigDecimal oldNetCollection = toMoney(s[13]);
        long paidVisitCount = toLong(s[14]);
        long freeOrZeroFeeCount = Math.max(0L, totalCount - paidVisitCount);
        long discountedVisitCount = toLong(s[15]);
        long pediatricCount = toLong(s[16]);
        long adultCount = toLong(s[17]);
        long seniorCount = toLong(s[18]);
        long mlcCount = toLong(s[19]);
        long abhaLinkedCount = toLong(s[20]);
        long aadharLinkedCount = toLong(s[21]);

        BigDecimal averageNetFee = totalCount > 0
            ? netCollection.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP)
            : ZERO;

        Long previousTotalCount = null;
        BigDecimal previousNetCollection = null;
        if (effFrom != null && effTo != null) {
            long spanDays = ChronoUnit.DAYS.between(effFrom, effTo) + 1;
            LocalDate prevTo = effFrom.minusDays(1);
            LocalDate prevFrom = prevTo.minusDays(spanDays - 1);
            List<Object[]> prevSummary = consultationRepository.summarizeDashboardMetrics(
                regTypeFilter, sourceFilter, prevFrom, prevTo,
                normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
            );
            if (!prevSummary.isEmpty()) {
                previousTotalCount = toLong(prevSummary.get(0)[0]);
                previousNetCollection = scaleMoney(toMoney(prevSummary.get(0)[11]));
            } else {
                previousTotalCount = 0L;
                previousNetCollection = ZERO;
            }
        }

        List<FeeTypeRow> feeTypeBreakdown = consultationRepository.groupDashboardFeeType(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        ).stream()
            .map(row -> new FeeTypeRow(
                strOrDefault(row[0], "Unspecified"),
                toLong(row[1]),
                toLong(row[2]),
                toLong(row[3]),
                scaleMoney(toMoney(row[4])),
                scaleMoney(toMoney(row[5])),
                scaleMoney(toMoney(row[6]))
            ))
            .sorted(Comparator.comparingLong(FeeTypeRow::visitCount).reversed()
                .thenComparing(FeeTypeRow::feeType))
            .toList();

        List<GroupBreakdownRow> specializationBreakdown = toGroupRows(consultationRepository.groupDashboardByField(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType, "specialization"
        ));
        List<GroupBreakdownRow> patientTypeBreakdown = toGroupRows(consultationRepository.groupDashboardByField(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType, "patientType"
        ));
        List<GroupBreakdownRow> caseTypeBreakdown = toGroupRows(consultationRepository.groupDashboardByField(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType, "caseType"
        ));

        List<DoctorUnitRow> doctorUnitBreakdown = consultationRepository.groupDashboardDoctorUnit(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        ).stream()
            .map(row -> new DoctorUnitRow(
                strOrDefault(row[0], "Unspecified"),
                strOrDefault(row[1], "Unspecified"),
                strOrDefault(row[2], "Unspecified"),
                toLong(row[3]),
                toLong(row[4]),
                toLong(row[5]),
                scaleMoney(toMoney(row[6])),
                scaleMoney(toMoney(row[7])),
                scaleMoney(toMoney(row[8]))
            ))
            .sorted(Comparator.comparingLong(DoctorUnitRow::totalCount).reversed()
                .thenComparing(DoctorUnitRow::doctor))
            .toList();

        List<CounterCollectionRow> counterBreakdown = consultationRepository.groupDashboardCounter(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        ).stream()
            .map(row -> new CounterCollectionRow(
                strOrDefault(row[0], "SYSTEM"),
                toLong(row[1]),
                toLong(row[2]),
                toLong(row[3]),
                scaleMoney(toMoney(row[4])),
                scaleMoney(toMoney(row[5])),
                scaleMoney(toMoney(row[6])),
                scaleMoney(toMoney(row[7])),
                scaleMoney(toMoney(row[8]))
            ))
            .sorted(Comparator.comparing(CounterCollectionRow::netCollection, Comparator.reverseOrder())
                .thenComparing(CounterCollectionRow::totalCount, Comparator.reverseOrder())
                .thenComparing(CounterCollectionRow::username))
            .toList();

        Map<LocalDate, DailyAcc> dailyMap = new TreeMap<>();
        for (Object[] row : consultationRepository.groupDashboardDailyTrend(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        )) {
            if (row[0] instanceof LocalDate d) {
                DailyAcc acc = new DailyAcc(d);
                acc.newCount = toLong(row[1]);
                acc.oldCount = toLong(row[2]);
                acc.total = toLong(row[3]);
                acc.net = toMoney(row[4]);
                dailyMap.put(d, acc);
            }
        }
        List<DailyTrendRow> dailyTrend = buildDailyTrend(dailyMap, effFrom, effTo);
        List<RosterLoadRow> todayRosterLoad = buildTodayRosterLoad(
            regTypeFilter, sourceFilter, normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType
        );

        List<GeographyRow> topGeography = consultationRepository.groupDashboardGeography(
            regTypeFilter, sourceFilter, effFrom, effTo,
            normSpec, normDoc, normPatType, normUnit, normFeeType, normCaseType,
            PageRequest.of(0, 12)
        ).stream()
            .map(row -> new GeographyRow(
                strOrDefault(row[0], "Unspecified"),
                strOrDefault(row[1], "—"),
                strOrDefault(row[2], "—"),
                toLong(row[3]),
                toLong(row[4]),
                scaleMoney(toMoney(row[5]))
            ))
            .toList();

        return new OpDashboardResponse(
            effFrom,
            effTo,
            normSource,
            normType,
            totalCount,
            uniquePatientCount,
            newCount,
            oldCount,
            newMale,
            newFemale,
            newOther,
            oldMale,
            oldFemale,
            oldOther,
            newMale + oldMale,
            newFemale + oldFemale,
            newOther + oldOther,
            actualCount,
            systemCount,
            previousTotalCount,
            previousNetCollection,
            scaleMoney(grossFee),
            scaleMoney(totalCharity),
            scaleMoney(netCollection),
            scaleMoney(newNetCollection),
            scaleMoney(oldNetCollection),
            averageNetFee,
            paidVisitCount,
            freeOrZeroFeeCount,
            discountedVisitCount,
            pediatricCount,
            adultCount,
            seniorCount,
            mlcCount,
            abhaLinkedCount,
            aadharLinkedCount,
            feeTypeBreakdown,
            specializationBreakdown,
            doctorUnitBreakdown,
            patientTypeBreakdown,
            caseTypeBreakdown,
            counterBreakdown,
            dailyTrend,
            todayRosterLoad,
            topGeography
        );
    }

    private List<GroupBreakdownRow> toGroupRows(List<Object[]> rawRows) {
        return rawRows.stream()
            .map(row -> new GroupBreakdownRow(
                strOrDefault(row[0], "Unspecified"),
                toLong(row[1]),
                toLong(row[2]),
                toLong(row[3]),
                toLong(row[4]),
                toLong(row[5]),
                toLong(row[6]),
                toLong(row[7]),
                toLong(row[8]),
                scaleMoney(toMoney(row[9])),
                scaleMoney(toMoney(row[10])),
                scaleMoney(toMoney(row[11]))
            ))
            .sorted(Comparator.comparingLong(GroupBreakdownRow::totalCount).reversed()
                .thenComparing(GroupBreakdownRow::groupKey))
            .toList();
    }

    private static long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private static BigDecimal toMoney(Object val) {
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private static String strOrDefault(Object val, String fallback) {
        if (val == null) return fallback;
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? fallback : s;
    }
}
