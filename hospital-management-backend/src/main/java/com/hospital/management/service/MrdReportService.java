package com.hospital.management.service;

import com.hospital.management.dto.MrdDtos.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class MrdReportService {

    private final MrdFileRecordRepository fileRepository;
    private final MrdFileDeficiencyRepository deficiencyRepository;
    private final MrdFileMovementRepository movementRepository;
    private final MrdEncounterDiagnosisRepository diagnosisRepository;
    private final MrdMlcRegisterRepository mlcRepository;
    private final MrdBirthRecordRepository birthRepository;
    private final MrdDeathRecordRepository deathRepository;
    private final MrdReleaseRequestRepository roiRepository;
    private final IpAdmissionRepository ipAdmissionRepository;
    private final IpDischargeSummaryRepository dischargeSummaryRepository;
    private final WardBedRepository wardBedRepository;

    public MrdReportService(
        MrdFileRecordRepository fileRepository,
        MrdFileDeficiencyRepository deficiencyRepository,
        MrdFileMovementRepository movementRepository,
        MrdEncounterDiagnosisRepository diagnosisRepository,
        MrdMlcRegisterRepository mlcRepository,
        MrdBirthRecordRepository birthRepository,
        MrdDeathRecordRepository deathRepository,
        MrdReleaseRequestRepository roiRepository,
        IpAdmissionRepository ipAdmissionRepository,
        IpDischargeSummaryRepository dischargeSummaryRepository,
        WardBedRepository wardBedRepository
    ) {
        this.fileRepository = fileRepository;
        this.deficiencyRepository = deficiencyRepository;
        this.movementRepository = movementRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.mlcRepository = mlcRepository;
        this.birthRepository = birthRepository;
        this.deathRepository = deathRepository;
        this.roiRepository = roiRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.wardBedRepository = wardBedRepository;
    }

    @Transactional(readOnly = true)
    public MrdDashboardResponse getDashboard(String patientSource) {
        String source = "ACTUAL".equalsIgnoreCase(patientSource) ? "ACTUAL" : "ALL";
        List<MrdFileRecord> files = fileRepository.findAllBySource(source);

        Set<Long> receivedAdmIds = new HashSet<>();
        long deficient = 0;
        long readyCoding = 0;
        long codedArchived = 0;
        long checkedOut = 0;
        for (MrdFileRecord f : files) {
            if (f.getIpAdmission() != null) receivedAdmIds.add(f.getIpAdmission().getId());
            String st = f.getStatus() != null ? f.getStatus().toUpperCase() : "";
            if ("DEFICIENT".equals(st)) deficient++;
            else if ("READY_FOR_CODING".equals(st) || "RECEIVED".equals(st)) readyCoding++;
            else if ("CODED".equals(st) || "ARCHIVED".equals(st)) codedArchived++;
            if ("CHECKED_OUT".equalsIgnoreCase(f.getCurrentMovementStatus())) checkedOut++;
        }

        long pendingReceipt = 0;
        for (IpAdmission a : ipAdmissionRepository.findDischargedInRange(null, null)) {
            if (receivedAdmIds.contains(a.getId())) continue;
            String admSource = a.getDataSource() != null ? a.getDataSource() : "ACTUAL";
            if ("ACTUAL".equals(source) && !"ACTUAL".equalsIgnoreCase(admSource)) continue;
            pendingReceipt++;
        }

        LocalDate today = LocalDate.now();
        long overdueMovements = movementRepository.findAllWithFile("CHECKED_OUT").stream()
            .filter(m -> matchesSource(m.getMrdFile(), source))
            .filter(m -> m.getDueDate() != null && m.getDueDate().isBefore(today))
            .count();

        long openMlc = mlcRepository.findAll().stream()
            .filter(m -> matchesSource(m.getDataSource(), source))
            .filter(m -> !"CLOSED".equalsIgnoreCase(m.getStatus()))
            .count();

        long births = birthRepository.findAll().stream()
            .filter(b -> matchesSource(b.getDataSource(), source))
            .count();

        long deaths = deathRepository.findAll().stream()
            .filter(d -> matchesSource(d.getDataSource(), source))
            .count();

        long pendingRoi = roiRepository.findAll().stream()
            .filter(r -> matchesSource(r.getDataSource(), source))
            .filter(r -> "REQUESTED".equalsIgnoreCase(r.getStatus()) || "APPROVED".equalsIgnoreCase(r.getStatus()))
            .count();

        return new MrdDashboardResponse(
            pendingReceipt,
            files.size(),
            deficient,
            readyCoding,
            codedArchived,
            checkedOut,
            overdueMovements,
            openMlc,
            births,
            deaths,
            pendingRoi
        );
    }

    @Transactional(readOnly = true)
    public MrdAnalyticsResponse getAnalytics(LocalDate fromDate, LocalDate toDate, String patientSource) {
        LocalDate from = fromDate != null ? fromDate : LocalDate.now().minusDays(29);
        LocalDate to = toDate != null ? toDate : LocalDate.now();
        if (to.isBefore(from)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        String source = "ACTUAL".equalsIgnoreCase(patientSource) ? "ACTUAL" : "ALL";
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.plusDays(1).atStartOfDay().minusNanos(1);

        List<IpAdmission> discharged = ipAdmissionRepository.findDischargedInRange(fromDt, toDt).stream()
            .filter(a -> matchesSource(a.getDataSource(), source))
            .toList();

        double totalStayDays = 0.0;
        for (IpAdmission a : discharged) {
            if (a.getAdmitDateTime() != null && a.getDischargeDateTime() != null) {
                long hours = Math.max(1L, Duration.between(a.getAdmitDateTime(), a.getDischargeDateTime()).toHours());
                totalStayDays += Math.max(1.0, hours / 24.0);
            }
        }
        double alos = discharged.isEmpty() ? 0.0 : round2(totalStayDays / discharged.size());

        long totalBeds = Math.max(1L, wardBedRepository.count());
        long periodDays = Math.max(1L, ChronoUnit.DAYS.between(from, to) + 1L);

        // Compute patient-days overlap across all admissions active or discharged in [fromDt, toDt]
        List<IpAdmission> allAdms = ipAdmissionRepository.findAll().stream()
            .filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus()))
            .filter(a -> matchesSource(a.getDataSource(), source))
            .toList();
        double patientDays = 0.0;
        for (IpAdmission a : allAdms) {
            if (a.getAdmitDateTime() == null) continue;
            LocalDateTime endDt = a.getDischargeDateTime() != null ? a.getDischargeDateTime() : LocalDateTime.now();
            LocalDateTime effStart = a.getAdmitDateTime().isAfter(fromDt) ? a.getAdmitDateTime() : fromDt;
            LocalDateTime effEnd = endDt.isBefore(toDt) ? endDt : toDt;
            if (effEnd.isAfter(effStart)) {
                patientDays += Math.max(0.5, Duration.between(effStart, effEnd).toHours() / 24.0);
            }
        }
        double borPct = round2(Math.min(100.0, (patientDays / (totalBeds * (double) periodDays)) * 100.0));

        Map<String, IpDischargeSummary> dsMap = new HashMap<>();
        for (IpDischargeSummary ds : dischargeSummaryRepository.search("", "ALL")) {
            dsMap.put(ds.getIpid().toUpperCase(), ds);
        }

        long lamaDama = 0;
        long dischargeDeaths = 0;
        for (IpAdmission a : discharged) {
            IpDischargeSummary ds = dsMap.get(a.getIpid().toUpperCase());
            if (ds == null) continue;
            String dt = ds.getDischargeType() != null ? ds.getDischargeType().toUpperCase() : "";
            String cond = ds.getConditionOnDischarge() != null ? ds.getConditionOnDischarge().toUpperCase() : "";
            if ("LAMA".equals(dt) || "DAMA".equals(dt) || "LAMA".equals(cond) || "DAMA".equals(cond)) {
                lamaDama++;
            }
            if ("EXPIRED".equals(dt) || "EXPIRED".equals(cond)) {
                dischargeDeaths++;
            }
        }

        long deathRegCount = deathRepository.findAll().stream()
            .filter(d -> matchesSource(d.getDataSource(), source))
            .filter(d -> d.getDeathDateTime() != null && !d.getDeathDateTime().isBefore(fromDt) && !d.getDeathDateTime().isAfter(toDt))
            .count();
        long deaths = Math.max(deathRegCount, dischargeDeaths);
        double deathRate = discharged.isEmpty() ? 0.0 : round2((deaths * 100.0) / discharged.size());
        double lamaRate = discharged.isEmpty() ? 0.0 : round2((lamaDama * 100.0) / discharged.size());

        List<MrdFileRecord> filesInPeriod = fileRepository.findAllBySource(source).stream()
            .filter(f -> f.getReceivedAt() != null && !f.getReceivedAt().isBefore(fromDt) && !f.getReceivedAt().isAfter(toDt))
            .toList();
        long filesCoded = filesInPeriod.stream()
            .filter(f -> "CODED".equalsIgnoreCase(f.getStatus()) || "ARCHIVED".equalsIgnoreCase(f.getStatus()))
            .count();

        long mlcCount = mlcRepository.findAll().stream()
            .filter(m -> matchesSource(m.getDataSource(), source))
            .filter(m -> m.getCreatedAt() != null && !m.getCreatedAt().isBefore(fromDt) && !m.getCreatedAt().isAfter(toDt))
            .count();

        long birthCount = birthRepository.findAll().stream()
            .filter(b -> matchesSource(b.getDataSource(), source))
            .filter(b -> b.getBirthDateTime() != null && !b.getBirthDateTime().isBefore(fromDt) && !b.getBirthDateTime().isAfter(toDt))
            .count();

        List<TopIcdRow> topDiagnoses = diagnosisRepository.countTopDiagnoses(fromDt, toDt, source).stream()
            .limit(15)
            .map(row -> new TopIcdRow((String) row[0], (String) row[1], ((Number) row[2]).longValue()))
            .toList();

        LocalDate today = LocalDate.now();
        List<FileMovementResponse> overdueMovements = movementRepository.findAllWithFile("CHECKED_OUT").stream()
            .filter(m -> matchesSource(m.getMrdFile(), source))
            .filter(m -> m.getDueDate() != null && m.getDueDate().isBefore(today))
            .map(FileMovementResponse::from)
            .toList();

        List<DeficiencyResponse> openDefs = deficiencyRepository.findAllWithFile("OPEN").stream()
            .filter(d -> matchesSource(d.getMrdFile(), source))
            .limit(50)
            .map(DeficiencyResponse::from)
            .toList();

        return new MrdAnalyticsResponse(
            from,
            to,
            source,
            discharged.size(),
            filesInPeriod.size(),
            filesCoded,
            alos,
            borPct,
            wardBedRepository.count(),
            deaths,
            deathRate,
            lamaDama,
            lamaRate,
            mlcCount,
            birthCount,
            openDefs.size(),
            overdueMovements.size(),
            topDiagnoses,
            overdueMovements,
            openDefs
        );
    }

    private boolean matchesSource(MrdFileRecord file, String source) {
        if ("ALL".equalsIgnoreCase(source) || file == null) return true;
        return matchesSource(file.getDataSource(), source);
    }

    private boolean matchesSource(String itemSource, String source) {
        if ("ALL".equalsIgnoreCase(source)) return true;
        String eff = itemSource != null ? itemSource : "ACTUAL";
        return source.equalsIgnoreCase(eff);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
