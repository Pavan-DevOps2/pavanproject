package com.hospital.management.service;

import com.hospital.management.dto.BulkIpGenerationRequest;
import com.hospital.management.dto.BulkIpGenerationResponse;
import com.hospital.management.dto.BulkIpSummaryResponse;
import com.hospital.management.dto.IpAutoDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAutoRunLog;
import com.hospital.management.entity.IpAutoSchedule;
import com.hospital.management.entity.IpAutoScheduleItem;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAutoRunLogRepository;
import com.hospital.management.repository.IpAutoScheduleRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.WardBedRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpAutoSchedulerServiceTest {

    @Mock private IpAutoScheduleRepository scheduleRepository;
    @Mock private IpAutoRunLogRepository runLogRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpWardRepository wardRepository;
    @Mock private WardBedRepository wardBedRepository;
    @Mock private IpAdmissionService ipAdmissionService;
    @Mock private BulkIpAdmissionService bulkIpAdmissionService;
    @Mock private ModelCaseSheetExecutionService caseSheetExecutionService;

    private IpAutoSchedulerService service;

    @BeforeEach
    void setUp() {
        service = new IpAutoSchedulerService(
            scheduleRepository,
            runLogRepository,
            admissionRepository,
            wardRepository,
            wardBedRepository,
            ipAdmissionService,
            bulkIpAdmissionService,
            caseSheetExecutionService
        );
    }

    @Test
    void rejectsUnsupportedOccupancyPercentage() {
        IpAutoDtos.IpAutoScheduleRequest req = new IpAutoDtos.IpAutoScheduleRequest(
            "Invalid Occ",
            LocalTime.of(8, 0),
            LocalTime.of(20, 0),
            30,
            List.of("MONDAY"),
            65,
            true,
            24,
            10,
            10,
            true,
            true,
            List.of(),
            true
        );
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.createSchedule(req));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void dischargesExpiredSystemAdmissionsAndTopsUpToMaintainTargetOccupancy() {
        IpWard ward = new IpWard();
        ward.setWardName("Male General Ward");
        ward.setDepartmentName("General Medicine");
        ward.setActive(true);
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(ward));

        // 10 active beds: 7 occupied (70%), 3 available -> target 80% needs 8 occupied
        List<WardBed> beds = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            WardBed b = new WardBed();
            b.setId((long) i);
            b.setWardName("Male General Ward");
            b.setBedNumber("MG-" + i);
            b.setStatus(i <= 7 ? "OCCUPIED" : "AVAILABLE");
            beds.add(b);
        }
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(beds);

        LocalDateTime runAt = LocalDateTime.of(2026, 12, 9, 19, 45);
        IpAdmission actualAdm = new IpAdmission();
        actualAdm.setIpid("IP-ACTUAL-1");
        actualAdm.setDataSource("ACTUAL");
        actualAdm.setStatus("ADMITTED");
        actualAdm.setAdmitDateTime(runAt.minusDays(10));

        IpAdmission expiredSystem = new IpAdmission();
        expiredSystem.setIpid("IP-SYS-1");
        expiredSystem.setDataSource("SYSTEM");
        expiredSystem.setStatus("ADMITTED");
        expiredSystem.setModelCaseSheetId(12L);
        expiredSystem.setAdmitDateTime(runAt.minusDays(4));
        expiredSystem.setExpectedDischargeAt(runAt.minusHours(2));

        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of(actualAdm, expiredSystem));
        when(admissionRepository.findForReport(any(), any())).thenReturn(List.of());
        when(bulkIpAdmissionService.getSummary(eq(true), any())).thenReturn(
            new BulkIpSummaryResponse(
                4L,
                2L,
                3L,
                List.of(new BulkIpSummaryResponse.DepartmentAvailability("General Medicine", 4L, 2L, 3L, 0L, 3L))
            )
        );
        when(bulkIpAdmissionService.generate(any(BulkIpGenerationRequest.class), eq(true))).thenAnswer(inv -> {
            BulkIpGenerationRequest req = inv.getArgument(0);
            int total = req.items().stream().mapToInt(i -> i.maleCount() + i.femaleCount()).sum();
            return new BulkIpGenerationResponse(total, total, 0, "SYSTEM", List.of());
        });
        when(scheduleRepository.save(any(IpAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(IpAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        IpAutoSchedule schedule = new IpAutoSchedule();
        schedule.setId(1L);
        schedule.setName("80% Occupancy Agent");
        schedule.setMinOccupancyPercent(80);
        schedule.setAutoDischargeEnabled(true);
        schedule.setCreateDischargeSummary(true);
        schedule.setMaxAdmissionsPerRun(5);
        schedule.setMaxDischargesPerRun(5);

        IpAutoRunLog result = service.executeScheduleInternal(schedule, runAt, true);

        assertEquals("SUCCESS", result.getStatus());
        assertEquals(1, result.getDischargedCount());
        assertEquals(1, result.getAdmittedCount());
        verify(caseSheetExecutionService).finalizeDischargeFromCaseSheet(expiredSystem);
        verify(ipAdmissionService).discharge("IP-SYS-1", "AVAILABLE");
        verify(ipAdmissionService, never()).discharge(eq("IP-ACTUAL-1"), anyString());
    }

    @Test
    void allocatesConfiguredDepartmentMaleAndFemaleTargets() {
        IpWard ward = new IpWard();
        ward.setWardName("General Ward");
        ward.setDepartmentName("Cardiology");
        ward.setActive(true);
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(ward));

        List<WardBed> beds = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            WardBed b = new WardBed();
            b.setId((long) i);
            b.setWardName("General Ward");
            b.setBedNumber("GW-" + i);
            b.setStatus(i <= 8 ? "OCCUPIED" : "AVAILABLE");
            beds.add(b);
        }
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(beds);
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());
        when(admissionRepository.findForReport(any(), any())).thenReturn(List.of());
        when(bulkIpAdmissionService.getSummary(eq(true), any())).thenReturn(
            new BulkIpSummaryResponse(
                3L,
                2L,
                2L,
                List.of(new BulkIpSummaryResponse.DepartmentAvailability("Cardiology", 3L, 2L, 1L, 1L, 2L))
            )
        );
        when(bulkIpAdmissionService.generate(any(BulkIpGenerationRequest.class), eq(true))).thenAnswer(inv -> {
            BulkIpGenerationRequest req = inv.getArgument(0);
            int m = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::maleCount).sum();
            int f = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::femaleCount).sum();
            return new BulkIpGenerationResponse(m + f, m, f, "SYSTEM", List.of());
        });
        when(scheduleRepository.save(any(IpAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(IpAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        IpAutoSchedule schedule = new IpAutoSchedule();
        schedule.setId(2L);
        schedule.setName("Cardiology Target Agent");
        schedule.setMinOccupancyPercent(80);
        schedule.setAutoDischargeEnabled(false);
        schedule.setMaxAdmissionsPerRun(5);
        schedule.setMaxDischargesPerRun(0);
        schedule.setPreferredDepartmentsCsv("Cardiology");

        IpAutoScheduleItem item = new IpAutoScheduleItem();
        item.setSchedule(schedule);
        item.setDepartment("Cardiology");
        item.setMaleTarget(1);
        item.setFemaleTarget(1);
        schedule.setItems(List.of(item));

        LocalDateTime closingRun = LocalDateTime.of(2026, 12, 9, 19, 45);
        IpAutoRunLog result = service.executeScheduleInternal(schedule, closingRun, true);

        assertEquals("SUCCESS", result.getStatus());
        assertEquals(2, result.getAdmittedCount());
        verify(bulkIpAdmissionService).generate(argThat(req ->
            req.items().size() == 1
                && "Cardiology".equals(req.items().get(0).department())
                && req.items().get(0).maleCount() == 1
                && req.items().get(0).femaleCount() == 1
        ), eq(true));
    }

    @Test
    void pacesDepartmentTargetsAcrossTwelveHourWindowInsteadOfAdmittingAllAtOnce() {
        IpWard ward = new IpWard();
        ward.setWardName("General Ward");
        ward.setDepartmentName("General Medicine");
        ward.setActive(true);
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(ward));

        // 20 beds, 5 occupied (25%), 15 available -> target 80% = 16 occupied (deficit = 11)
        List<WardBed> beds = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            WardBed b = new WardBed();
            b.setId((long) i);
            b.setWardName("General Ward");
            b.setBedNumber("GW-" + i);
            b.setStatus(i <= 5 ? "OCCUPIED" : "AVAILABLE");
            beds.add(b);
        }
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(beds);
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());

        List<IpAdmission> todayAdmissions = new ArrayList<>();
        when(admissionRepository.findForReport(any(), any())).thenAnswer(inv -> todayAdmissions);

        when(bulkIpAdmissionService.getSummary(eq(true), any())).thenReturn(
            new BulkIpSummaryResponse(
                10L,
                10L,
                15L,
                List.of(new BulkIpSummaryResponse.DepartmentAvailability("General Medicine", 10L, 10L, 8L, 7L, 15L))
            )
        );
        when(bulkIpAdmissionService.generate(any(BulkIpGenerationRequest.class), eq(true))).thenAnswer(inv -> {
            BulkIpGenerationRequest req = inv.getArgument(0);
            int m = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::maleCount).sum();
            int f = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::femaleCount).sum();
            int added = m + f;
            int marked = 0;
            for (WardBed b : beds) {
                if ("AVAILABLE".equals(b.getStatus()) && marked < added) {
                    b.setStatus("OCCUPIED");
                    marked++;
                }
            }
            for (int i = 0; i < m; i++) {
                todayAdmissions.add(systemAdmission("General Medicine", "Male"));
            }
            for (int i = 0; i < f; i++) {
                todayAdmissions.add(systemAdmission("General Medicine", "Female"));
            }
            return new BulkIpGenerationResponse(added, m, f, "SYSTEM", List.of());
        });
        when(scheduleRepository.save(any(IpAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(IpAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        IpAutoSchedule schedule = new IpAutoSchedule();
        schedule.setId(3L);
        schedule.setName("IP 80% Occupancy & Case-Sheet Agent");
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(20, 0));
        schedule.setIntervalMinutes(5);
        schedule.setMinOccupancyPercent(80);
        schedule.setAutoDischargeEnabled(false);
        schedule.setMaxAdmissionsPerRun(15);
        schedule.setMaxDischargesPerRun(0);
        schedule.setPreferredDepartmentsCsv("General Medicine");

        IpAutoScheduleItem item = new IpAutoScheduleItem();
        item.setSchedule(schedule);
        item.setDepartment("General Medicine");
        item.setMaleTarget(5);
        item.setFemaleTarget(5);
        schedule.setItems(List.of(item));

        // 12:39 is 279/720 = 38.75% through 08:00-20:00 -> expected = round(10 * 0.3875) = 4, NOT all 10
        IpAutoRunLog run1 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 12, 39), false);
        assertEquals("SUCCESS", run1.getStatus());
        assertEquals(4, run1.getAdmittedCount());

        // 5 minutes later at 12:44 (39.44%) -> expected is still 4 -> SKIPPED
        IpAutoRunLog run2 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 12, 44), false);
        assertEquals("SKIPPED", run2.getStatus());
        assertEquals(0, run2.getAdmittedCount());

        // At 13:24 (45.0%) -> expected = round(10 * 0.45) = 5 -> admits 1 more
        IpAutoRunLog run3 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 13, 24), false);
        assertEquals("SUCCESS", run3.getStatus());
        assertEquals(1, run3.getAdmittedCount());
        assertEquals(5, todayAdmissions.size());
    }

    @Test
    void pacesOccupancyDeficitAcrossWindowWhenNoExplicitDepartmentTargets() {
        IpWard ward = new IpWard();
        ward.setWardName("General Ward");
        ward.setDepartmentName("General Medicine");
        ward.setActive(true);
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(ward));

        // 20 beds, 6 occupied (30%), target 80% = 16 beds -> pre-existing deficit = 10
        List<WardBed> beds = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            WardBed b = new WardBed();
            b.setId((long) i);
            b.setWardName("General Ward");
            b.setBedNumber("GW-" + i);
            b.setStatus(i <= 6 ? "OCCUPIED" : "AVAILABLE");
            beds.add(b);
        }
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(beds);
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());

        List<IpAdmission> todayAdmissions = new ArrayList<>();
        when(admissionRepository.findForReport(any(), any())).thenAnswer(inv -> todayAdmissions);

        when(bulkIpAdmissionService.getSummary(eq(true), any())).thenReturn(
            new BulkIpSummaryResponse(
                10L,
                10L,
                14L,
                List.of(new BulkIpSummaryResponse.DepartmentAvailability("General Medicine", 10L, 10L, 7L, 7L, 14L))
            )
        );
        when(bulkIpAdmissionService.generate(any(BulkIpGenerationRequest.class), eq(true))).thenAnswer(inv -> {
            BulkIpGenerationRequest req = inv.getArgument(0);
            int m = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::maleCount).sum();
            int f = req.items().stream().mapToInt(BulkIpGenerationRequest.DepartmentGenderCount::femaleCount).sum();
            int added = m + f;
            // Occupy beds in mock to reflect the new admissions
            int marked = 0;
            for (WardBed b : beds) {
                if ("AVAILABLE".equals(b.getStatus()) && marked < added) {
                    b.setStatus("OCCUPIED");
                    marked++;
                }
            }
            for (int i = 0; i < m; i++) {
                todayAdmissions.add(systemAdmission("General Medicine", "Male"));
            }
            for (int i = 0; i < f; i++) {
                todayAdmissions.add(systemAdmission("General Medicine", "Female"));
            }
            return new BulkIpGenerationResponse(added, m, f, "SYSTEM", List.of());
        });
        when(scheduleRepository.save(any(IpAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(IpAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        IpAutoSchedule schedule = new IpAutoSchedule();
        schedule.setId(4L);
        schedule.setName("80% Occupancy Only Agent");
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(20, 0));
        schedule.setIntervalMinutes(5);
        schedule.setMinOccupancyPercent(80);
        schedule.setAutoDischargeEnabled(false);
        schedule.setMaxAdmissionsPerRun(15);
        schedule.setMaxDischargesPerRun(0);

        // At 08:36 (5% of 12h): round(10 * 0.05) = 1
        IpAutoRunLog run1 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 8, 36), false);
        assertEquals("SUCCESS", run1.getStatus());
        assertEquals(1, run1.getAdmittedCount());

        // At 08:41 (5.69% of 12h): round(10 * 0.0569) = 1, 1 already done today -> SKIPPED
        IpAutoRunLog run2 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 8, 41), false);
        assertEquals("SKIPPED", run2.getStatus());
        assertEquals(0, run2.getAdmittedCount());

        // At 14:00 (50% of 12h): round(10 * 0.50) = 5, 1 already done -> admits 4 (cum 5)
        IpAutoRunLog run3 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 14, 0), false);
        assertEquals("SUCCESS", run3.getStatus());
        assertEquals(4, run3.getAdmittedCount());

        // At 19:55 (closing tick, remaining <= 5 min -> 100%): completes all remaining 5 (cum 10 -> 80%)
        IpAutoRunLog run4 = service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 19, 55), false);
        assertEquals("SUCCESS", run4.getStatus());
        assertEquals(5, run4.getAdmittedCount());
        assertEquals(80.0, run4.getOccupancyAfterPct());
    }

    @Test
    void spreadsSinglePatientTicksAcrossMultipleDepartmentsAndGenders() {
        IpWard w1 = new IpWard();
        w1.setWardName("Cardio Ward");
        w1.setDepartmentName("Cardiology");
        w1.setActive(true);
        IpWard w2 = new IpWard();
        w2.setWardName("Med Ward");
        w2.setDepartmentName("General Medicine");
        w2.setActive(true);
        when(wardRepository.findAllByOrderByWardNameAsc()).thenReturn(List.of(w1, w2));

        List<WardBed> beds = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            WardBed b = new WardBed();
            b.setId((long) i);
            b.setWardName(i <= 5 ? "Cardio Ward" : "Med Ward");
            b.setBedNumber("B-" + i);
            b.setStatus("AVAILABLE");
            beds.add(b);
        }
        when(wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()).thenReturn(beds);
        when(admissionRepository.findByStatus("ADMITTED")).thenReturn(List.of());

        List<IpAdmission> todayAdmissions = new ArrayList<>();
        when(admissionRepository.findForReport(any(), any())).thenAnswer(inv -> todayAdmissions);

        when(bulkIpAdmissionService.getSummary(eq(true), any())).thenReturn(
            new BulkIpSummaryResponse(
                10L,
                10L,
                10L,
                List.of(
                    new BulkIpSummaryResponse.DepartmentAvailability("Cardiology", 5L, 5L, 5L, 5L, 5L),
                    new BulkIpSummaryResponse.DepartmentAvailability("General Medicine", 5L, 5L, 5L, 5L, 5L)
                )
            )
        );
        when(bulkIpAdmissionService.generate(any(BulkIpGenerationRequest.class), eq(true))).thenAnswer(inv -> {
            BulkIpGenerationRequest req = inv.getArgument(0);
            int totalM = 0;
            int totalF = 0;
            for (BulkIpGenerationRequest.DepartmentGenderCount it : req.items()) {
                for (int i = 0; i < it.maleCount(); i++) {
                    todayAdmissions.add(systemAdmission(it.department(), "Male"));
                    totalM++;
                }
                for (int i = 0; i < it.femaleCount(); i++) {
                    todayAdmissions.add(systemAdmission(it.department(), "Female"));
                    totalF++;
                }
            }
            return new BulkIpGenerationResponse(totalM + totalF, totalM, totalF, "SYSTEM", List.of());
        });
        when(scheduleRepository.save(any(IpAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(IpAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        IpAutoSchedule schedule = new IpAutoSchedule();
        schedule.setId(5L);
        schedule.setName("Multi-Dept Pacing");
        schedule.setStartTime(LocalTime.of(8, 0));
        schedule.setEndTime(LocalTime.of(20, 0));
        schedule.setIntervalMinutes(30);
        schedule.setMinOccupancyPercent(75);
        schedule.setAutoDischargeEnabled(false);
        schedule.setSpreadAcrossDepartments(true);
        schedule.setMaxAdmissionsPerRun(15);
        schedule.setMaxDischargesPerRun(0);

        IpAutoScheduleItem card = new IpAutoScheduleItem();
        card.setSchedule(schedule);
        card.setDepartment("Cardiology");
        card.setMaleTarget(2);
        card.setFemaleTarget(2);

        IpAutoScheduleItem med = new IpAutoScheduleItem();
        med.setSchedule(schedule);
        med.setDepartment("General Medicine");
        med.setMaleTarget(3);
        med.setFemaleTarget(3);
        schedule.setItems(List.of(card, med));

        // 10% -> 1 patient; 20% -> +1 patient (total 2 across two 1-patient ticks)
        service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 9, 12), false);
        service.executeScheduleInternal(schedule, LocalDateTime.of(2026, 12, 9, 10, 24), false);

        assertEquals(2, todayAdmissions.size());
        long distinctDepts = todayAdmissions.stream().map(IpAdmission::getSpecialization).distinct().count();
        assertEquals(2, distinctDepts, "Two 1-patient ticks should spread across both departments");
    }

    private IpAdmission systemAdmission(String department, String gender) {
        Patient p = new Patient();
        p.setGender(gender);
        IpAdmission adm = new IpAdmission();
        adm.setDataSource("SYSTEM");
        adm.setStatus("ADMITTED");
        adm.setSpecialization(department);
        adm.setPatient(p);
        return adm;
    }
}
