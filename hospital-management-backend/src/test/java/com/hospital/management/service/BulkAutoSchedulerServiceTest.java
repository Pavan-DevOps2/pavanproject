package com.hospital.management.service;

import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.entity.BulkAutoRunLog;
import com.hospital.management.entity.BulkAutoSchedule;
import com.hospital.management.entity.BulkAutoScheduleItem;
import com.hospital.management.repository.BulkAutoRunLogRepository;
import com.hospital.management.repository.BulkAutoScheduleRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkAutoSchedulerServiceTest {

    @Mock private BulkAutoScheduleRepository scheduleRepository;
    @Mock private BulkAutoRunLogRepository runLogRepository;
    @Mock private OpConsultationRepository consultationRepository;
    @Mock private OpDepartmentRepository opDepartmentRepository;
    @Mock private BulkRegistrationService bulkRegistrationService;

    private BulkAutoSchedulerService service;

    @BeforeEach
    void setUp() {
        service = new BulkAutoSchedulerService(
            scheduleRepository,
            runLogRepository,
            consultationRepository,
            opDepartmentRepository,
            bulkRegistrationService
        );
    }

    private BulkAutoSchedule sampleSchedule(int newM, int newF, int oldM, int oldF, int maxCap) {
        BulkAutoSchedule s = new BulkAutoSchedule();
        s.setId(1L);
        s.setName("Morning OP Pacing");
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(17, 0));
        s.setIntervalMinutes(15);
        s.setActiveDays("MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY");
        s.setMaxUnitsPerRun(maxCap);
        s.setEnabled(true);

        BulkAutoScheduleItem item = new BulkAutoScheduleItem();
        item.setId(10L);
        item.setSchedule(s);
        item.setSpecialization("Cardiology");
        item.setNewMaleTarget(newM);
        item.setNewFemaleTarget(newF);
        item.setOldMaleTarget(oldM);
        item.setOldFemaleTarget(oldF);
        s.setItems(List.of(item));
        return s;
    }

    @Test
    void skipsGenerationWhenWalkInsAlreadyMeetPacedTarget() {
        BulkAutoSchedule s = sampleSchedule(10, 10, 0, 0, 20); // target 20
        LocalDateTime noon = LocalDateTime.of(2026, 12, 8, 13, 0); // 50% of 09:00-17:00 -> expected 10

        when(consultationRepository.countGroupedBySpecializationAndSource(noon.toLocalDate()))
            .thenReturn(List.<Object[]>of(new Object[]{"Cardiology", "ACTUAL", 12L}));
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        BulkAutoRunLog log = service.executeScheduleInternal(s, noon, false);

        assertEquals("SKIPPED", log.getStatus());
        assertEquals(0, log.getGeneratedTotal());
        verify(bulkRegistrationService, never()).generateBulkPatients(any());
    }

    @Test
    void generatesMidWindowGapRespectingRatiosAndMaxCap() {
        BulkAutoSchedule s = sampleSchedule(10, 10, 10, 10, 8); // target 40, max 8 per tick
        LocalDateTime noon = LocalDateTime.of(2026, 12, 8, 13, 0); // 50% -> expected 20

        // 4 walk-ins exist -> gap = 16 -> capped to maxUnitsPerRun = 8
        when(consultationRepository.countGroupedBySpecializationAndSource(noon.toLocalDate()))
            .thenReturn(List.<Object[]>of(new Object[]{"Cardiology", "ACTUAL", 4L}));
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bulkRegistrationService.generateBulkPatients(any(BulkGenerationRequest.class)))
            .thenReturn(new BulkGenerationResponse(8, 4, 4, 4, 4, "SYSTEM", List.of()));

        BulkAutoRunLog log = service.executeScheduleInternal(s, noon, false);

        ArgumentCaptor<BulkGenerationRequest> captor = ArgumentCaptor.forClass(BulkGenerationRequest.class);
        verify(bulkRegistrationService).generateBulkPatients(captor.capture());

        BulkGenerationRequest req = captor.getValue();
        assertEquals(noon, req.registrationDateTime());
        assertEquals(1, req.items().size());
        assertEquals(8, req.items().get(0).totalCount());
        assertEquals(2, req.items().get(0).newMaleCount());
        assertEquals(2, req.items().get(0).newFemaleCount());
        assertEquals(2, req.items().get(0).oldMaleCount());
        assertEquals(2, req.items().get(0).oldFemaleCount());
        assertEquals("SUCCESS", log.getStatus());
        assertEquals(8, log.getGeneratedTotal());
    }

    @Test
    void closingWindowTickReachesFullDailyTarget() {
        BulkAutoSchedule s = sampleSchedule(5, 5, 0, 0, 20); // target 10
        LocalDateTime closing = LocalDateTime.of(2026, 12, 8, 16, 55); // within last 15m -> 100%

        when(consultationRepository.countGroupedBySpecializationAndSource(closing.toLocalDate()))
            .thenReturn(List.<Object[]>of(
                new Object[]{"Cardiology", "ACTUAL", 3L},
                new Object[]{"Cardiology", "SYSTEM", 4L}
            ));
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bulkRegistrationService.generateBulkPatients(any(BulkGenerationRequest.class)))
            .thenReturn(new BulkGenerationResponse(3, 3, 0, 2, 1, "SYSTEM", List.of()));

        BulkAutoRunLog log = service.executeScheduleInternal(s, closing, false);

        ArgumentCaptor<BulkGenerationRequest> captor = ArgumentCaptor.forClass(BulkGenerationRequest.class);
        verify(bulkRegistrationService).generateBulkPatients(captor.capture());
        assertEquals(3, captor.getValue().items().get(0).totalCount());
        assertEquals("SUCCESS", log.getStatus());
    }

    @Test
    void enforcesActiveDaysTimeWindowAndIntervalGuards() {
        BulkAutoSchedule s = sampleSchedule(5, 5, 0, 0, 20);
        // 2026-12-06 was a Sunday
        LocalDateTime sunday = LocalDateTime.of(2026, 12, 6, 11, 0);
        assertEquals(DayOfWeek.SUNDAY, sunday.getDayOfWeek());
        assertFalse(service.isDueForAutoRun(s, sunday));

        LocalDateTime tuesdayBefore = LocalDateTime.of(2026, 12, 8, 8, 30);
        assertFalse(service.isDueForAutoRun(s, tuesdayBefore));

        LocalDateTime tuesdayInside = LocalDateTime.of(2026, 12, 8, 11, 0);
        assertTrue(service.isDueForAutoRun(s, tuesdayInside));

        s.setLastRunAt(tuesdayInside.minusMinutes(10)); // < 15 min interval
        assertFalse(service.isDueForAutoRun(s, tuesdayInside));

        s.setLastRunAt(tuesdayInside.minusMinutes(15));
        assertTrue(service.isDueForAutoRun(s, tuesdayInside));
    }

    private BulkAutoScheduleItem deptItem(BulkAutoSchedule s, long id, String spec, int nm, int nf, int om, int of) {
        BulkAutoScheduleItem item = new BulkAutoScheduleItem();
        item.setId(id);
        item.setSchedule(s);
        item.setSpecialization(spec);
        item.setNewMaleTarget(nm);
        item.setNewFemaleTarget(nf);
        item.setOldMaleTarget(om);
        item.setOldFemaleTarget(of);
        return item;
    }

    @Test
    void catchUpTickSpreadsMaxCapAcrossAllPendingDeptsPrioritizedByCount() {
        BulkAutoSchedule s = sampleSchedule(0, 0, 0, 0, 20);
        s.setSpreadAcrossDepartments(true);
        s.setMinOldPercent(25);
        s.setItems(List.of(
            deptItem(s, 1L, "ENT", 4, 4, 1, 1),                // target 10 -> 50% gap = 5
            deptItem(s, 2L, "General Medicine", 30, 30, 10, 10), // target 80 -> 50% gap = 40
            deptItem(s, 3L, "General Surgery", 15, 15, 5, 5),  // target 40 -> 50% gap = 20
            deptItem(s, 4L, "Orthopedics", 8, 8, 2, 2)         // target 20 -> 50% gap = 10
        ));
        LocalDateTime noon = LocalDateTime.of(2026, 12, 8, 13, 0); // 50% pace

        when(consultationRepository.countGroupedBySpecializationAndSource(noon.toLocalDate())).thenReturn(List.of());
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bulkRegistrationService.generateBulkPatients(any(BulkGenerationRequest.class)))
            .thenReturn(new BulkGenerationResponse(20, 15, 5, 10, 10, "SYSTEM", List.of()));

        service.executeScheduleInternal(s, noon, false);

        ArgumentCaptor<BulkGenerationRequest> captor = ArgumentCaptor.forClass(BulkGenerationRequest.class);
        verify(bulkRegistrationService).generateBulkPatients(captor.capture());

        List<BulkGenerationRequest.SpecializationCount> items = captor.getValue().items();
        assertEquals(4, items.size(), "All 4 pending departments must receive allocations");
        int totalAllocated = items.stream().mapToInt(BulkGenerationRequest.SpecializationCount::totalCount).sum();
        assertEquals(20, totalAllocated);

        int genMed = items.stream().filter(i -> "General Medicine".equals(i.specialization())).findFirst().orElseThrow().totalCount();
        int genSurg = items.stream().filter(i -> "General Surgery".equals(i.specialization())).findFirst().orElseThrow().totalCount();
        int ent = items.stream().filter(i -> "ENT".equals(i.specialization())).findFirst().orElseThrow().totalCount();
        assertTrue(genMed > genSurg && genSurg >= ent && ent >= 1, "Higher-count pending departments prioritized");

        int totalOld = items.stream().mapToInt(i -> i.oldMaleCount() + i.oldFemaleCount()).sum();
        assertTrue(totalOld >= 5, "Must maintain >= 25% Old across batch");
    }

    @Test
    void smallTicksMaintainAtLeast25PercentOldWhenOldTargetAvailable() {
        BulkAutoSchedule s = sampleSchedule(7, 8, 3, 2, 20); // target 20 (15 New, 5 Old = 25% Old)
        s.setSpreadAcrossDepartments(true);
        s.setMinOldPercent(25);
        LocalDateTime later = LocalDateTime.of(2026, 12, 8, 13, 20); // 54% -> expected 11

        // 9 visits already exist today, 9 New and 0 Old -> small 2-unit tick needed!
        when(consultationRepository.countGroupedBySpecializationAndSource(later.toLocalDate()))
            .thenReturn(List.<Object[]>of(new Object[]{"Cardiology", "SYSTEM", "NEW", 9L}));
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bulkRegistrationService.generateBulkPatients(any(BulkGenerationRequest.class)))
            .thenReturn(new BulkGenerationResponse(2, 0, 2, 1, 1, "SYSTEM", List.of()));

        service.executeScheduleInternal(s, later, false);

        ArgumentCaptor<BulkGenerationRequest> captor = ArgumentCaptor.forClass(BulkGenerationRequest.class);
        verify(bulkRegistrationService).generateBulkPatients(captor.capture());

        BulkGenerationRequest.SpecializationCount item = captor.getValue().items().get(0);
        assertEquals(2, item.totalCount());
        assertEquals(2, item.oldMaleCount() + item.oldFemaleCount(), "Small tick catches up Old deficit to maintain >=25%");
    }

    @Test
    void doesNotForceOldWhenConfiguredOldTargetIsZeroOrExhausted() {
        BulkAutoSchedule s = sampleSchedule(10, 10, 0, 0, 20); // Old target = 0
        s.setMinOldPercent(25);
        LocalDateTime noon = LocalDateTime.of(2026, 12, 8, 13, 0);

        when(consultationRepository.countGroupedBySpecializationAndSource(noon.toLocalDate())).thenReturn(List.of());
        when(scheduleRepository.save(any(BulkAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(BulkAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bulkRegistrationService.generateBulkPatients(any(BulkGenerationRequest.class)))
            .thenReturn(new BulkGenerationResponse(10, 10, 0, 5, 5, "SYSTEM", List.of()));

        service.executeScheduleInternal(s, noon, false);

        ArgumentCaptor<BulkGenerationRequest> captor = ArgumentCaptor.forClass(BulkGenerationRequest.class);
        verify(bulkRegistrationService).generateBulkPatients(captor.capture());

        BulkGenerationRequest.SpecializationCount item = captor.getValue().items().get(0);
        assertEquals(10, item.totalCount());
        assertEquals(0, item.oldMaleCount() + item.oldFemaleCount(), "Zero Old when configured Old target is 0");
    }
}
