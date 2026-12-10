package com.hospital.management.service;

import com.hospital.management.dto.BulkInvestigationGenerateRequest;
import com.hospital.management.dto.BulkInvestigationGenerateResponse;
import com.hospital.management.dto.BulkInvestigationSummaryResponse;
import com.hospital.management.dto.BulkRadiologyDtos;
import com.hospital.management.dto.DiagnosticAutoDtos;
import com.hospital.management.entity.DiagnosticAutoRunLog;
import com.hospital.management.entity.DiagnosticAutoSchedule;
import com.hospital.management.entity.DiagnosticAutoScheduleItem;
import com.hospital.management.repository.DiagnosticAutoRunLogRepository;
import com.hospital.management.repository.DiagnosticAutoScheduleRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagnosticAutoSchedulerServiceTest {

    @Mock private DiagnosticAutoScheduleRepository scheduleRepository;
    @Mock private DiagnosticAutoRunLogRepository runLogRepository;
    @Mock private BulkInvestigationService bulkInvestigationService;
    @Mock private BulkRadiologyService bulkRadiologyService;
    @Mock private LabOrderTestRepository labOrderTestRepository;
    @Mock private RadiologyOrderItemRepository radiologyOrderItemRepository;

    private DiagnosticAutoSchedulerService service;

    @BeforeEach
    void setUp() {
        service = new DiagnosticAutoSchedulerService(
            scheduleRepository,
            runLogRepository,
            bulkInvestigationService,
            bulkRadiologyService
        );
        service.setLabOrderTestRepository(labOrderTestRepository);
        service.setRadiologyOrderItemRepository(radiologyOrderItemRepository);
    }

    @Test
    void schedulesOpLabOrdersAccordingToTargetCoverage() {
        List<BulkInvestigationSummaryResponse.EncounterCandidate> candidates = List.of(
            new BulkInvestigationSummaryResponse.EncounterCandidate(1L, 10L, "UHID-1", "OP-1", "A", 30, "Y", "Male", "General Medicine", "Dr. A", null, null, "SYSTEM", LocalDate.now(), false),
            new BulkInvestigationSummaryResponse.EncounterCandidate(2L, 11L, "UHID-2", "OP-2", "B", 28, "Y", "Female", "General Medicine", "Dr. A", null, null, "SYSTEM", LocalDate.now(), false)
        );
        when(bulkInvestigationService.getSummary(eq("OP"), eq("SYSTEM"), any(), any(), isNull(), isNull()))
            .thenReturn(new BulkInvestigationSummaryResponse("OP", 2, 0L, 2L, candidates, List.of()));
        when(bulkInvestigationService.generate(any(BulkInvestigationGenerateRequest.class)))
            .thenReturn(new BulkInvestigationGenerateResponse("OP", 2, 2, 2, 4, List.of()));
        when(scheduleRepository.save(any(DiagnosticAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(DiagnosticAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        DiagnosticAutoSchedule s = new DiagnosticAutoSchedule();
        s.setId(1L);
        s.setName("OP Lab Agent");
        s.setDiagnosticType("LAB");
        s.setEncounterType("OP");
        s.setSourceFilter("SYSTEM");
        s.setStartTime(LocalTime.of(8, 0));
        s.setEndTime(LocalTime.of(18, 0));
        s.setTargetCoveragePercent(100);
        s.setMaxOrdersPerRun(10);
        s.setPickMode("ALL_SELECTED");
        s.setItemIdsCsv("101,102");

        DiagnosticAutoRunLog logRow = service.executeScheduleInternal(s, LocalDateTime.of(LocalDate.now(), LocalTime.of(19, 0)), true);
        assertEquals("SUCCESS", logRow.getStatus());
        assertEquals(2, logRow.getOrdersCreated());
        assertEquals(4, logRow.getItemsReported());
    }

    @Test
    void schedulesIpRadiologyOrders() {
        List<BulkInvestigationSummaryResponse.EncounterCandidate> candidates = List.of(
            new BulkInvestigationSummaryResponse.EncounterCandidate(5L, 20L, "UHID-5", "IP-5", "C", 40, "Y", "Male", "General Medicine", "Dr. B", "Ward", "B-1", "SYSTEM", LocalDate.now(), false)
        );
        when(bulkRadiologyService.getSummary(eq("IP"), eq("SYSTEM"), any(), any(), isNull(), isNull()))
            .thenReturn(new BulkRadiologyDtos.SummaryResponse("IP", 1, 0L, 1L, candidates, List.of()));
        when(bulkRadiologyService.generate(any(BulkRadiologyDtos.GenerateRequest.class)))
            .thenReturn(new BulkRadiologyDtos.GenerateResponse("IP", 1, 1, 1, 1, List.of()));
        when(scheduleRepository.save(any(DiagnosticAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(DiagnosticAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        DiagnosticAutoSchedule s = new DiagnosticAutoSchedule();
        s.setId(2L);
        s.setName("IP Rad Agent");
        s.setDiagnosticType("RADIOLOGY");
        s.setEncounterType("IP");
        s.setSourceFilter("SYSTEM");
        s.setStartTime(LocalTime.of(8, 0));
        s.setEndTime(LocalTime.of(18, 0));
        s.setTargetCoveragePercent(100);
        s.setMaxOrdersPerRun(5);
        s.setPickMode("ALL_SELECTED");
        s.setItemIdsCsv("201");

        DiagnosticAutoRunLog logRow = service.executeScheduleInternal(s, LocalDateTime.of(LocalDate.now(), LocalTime.of(19, 0)), true);
        assertEquals("SUCCESS", logRow.getStatus());
        assertEquals(1, logRow.getOrdersCreated());
    }

    @Test
    void executesPerInvestigationMaleFemaleCountsWithWindowPacingAndTodaySubtraction() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 9, 13, 0); // 50% of 09:00-17:00
        List<BulkInvestigationSummaryResponse.EncounterCandidate> candidates = new ArrayList<>();
        for (long i = 1; i <= 5; i++) {
            candidates.add(new BulkInvestigationSummaryResponse.EncounterCandidate(
                i, 100L + i, "UHID-M" + i, "OP-M" + i, "Male " + i, 30, "Y", "Male",
                "General Medicine", "Dr. A", null, null, "SYSTEM", noon.toLocalDate(), false
            ));
        }
        for (long i = 6; i <= 10; i++) {
            candidates.add(new BulkInvestigationSummaryResponse.EncounterCandidate(
                i, 100L + i, "UHID-F" + i, "OP-F" + i, "Female " + i, 28, "Y", "Female",
                "General Medicine", "Dr. A", null, null, "SYSTEM", noon.toLocalDate(), false
            ));
        }

        // CBC (101) target: 6M/4F (10 total -> 50% expected = 5). 2M/1F (3) already done today -> gap = 2
        when(labOrderTestRepository.countInRangeByTestGenderAndSource(eq("OP"), any(), any())).thenReturn(List.<Object[]>of(
            new Object[]{101L, "Male", "ACTUAL", null, "ACTUAL", 2L},
            new Object[]{101L, "Female", "SYSTEM", null, "SYSTEM", 1L}
        ));
        when(bulkInvestigationService.getSummary(eq("OP"), eq("SYSTEM"), any(), any(), isNull(), isNull()))
            .thenReturn(new BulkInvestigationSummaryResponse("OP", 10, 0L, 10L, candidates, List.of()));
        when(bulkInvestigationService.generate(any(BulkInvestigationGenerateRequest.class))).thenAnswer(inv -> {
            BulkInvestigationGenerateRequest req = inv.getArgument(0);
            int n = req.encounterIds().size();
            return new BulkInvestigationGenerateResponse("OP", n, n, n, n, List.of());
        });
        when(scheduleRepository.save(any(DiagnosticAutoSchedule.class))).thenAnswer(inv -> inv.getArgument(0));
        when(runLogRepository.save(any(DiagnosticAutoRunLog.class))).thenAnswer(inv -> inv.getArgument(0));

        DiagnosticAutoSchedule s = new DiagnosticAutoSchedule();
        s.setId(3L);
        s.setName("OP Lab Count Agent");
        s.setDiagnosticType("LAB");
        s.setEncounterType("OP");
        s.setSourceFilter("SYSTEM");
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(17, 0));
        s.setIntervalMinutes(15);
        s.setMinOrdersPerRun(10);
        s.setMaxOrdersPerRun(10);
        s.setSpreadAcrossItems(true);
        s.setSkipExisting(true);

        DiagnosticAutoScheduleItem cbc = new DiagnosticAutoScheduleItem();
        cbc.setSchedule(s);
        cbc.setItemId(101L);
        cbc.setItemName("Complete Blood Count");
        cbc.setMaleTarget(6);
        cbc.setFemaleTarget(4);
        s.setItems(List.of(cbc));

        DiagnosticAutoRunLog result = service.executeScheduleInternal(s, noon, false);

        assertEquals("SUCCESS", result.getStatus());
        assertEquals(2, result.getOrdersCreated());
        assertEquals(2, result.getItemsReported());
        ArgumentCaptor<BulkInvestigationGenerateRequest> captor = ArgumentCaptor.forClass(BulkInvestigationGenerateRequest.class);
        verify(bulkInvestigationService).generate(captor.capture());
        assertEquals(List.of(101L), captor.getValue().testIds());
        assertEquals(2, captor.getValue().encounterIds().size());
    }

    @Test
    void usesMinMaxOrdersPerRunRangeAndComputesTodayProgress() {
        DiagnosticAutoSchedule s = new DiagnosticAutoSchedule();
        s.setId(4L);
        s.setName("Radiology Count Agent");
        s.setDiagnosticType("RADIOLOGY");
        s.setEncounterType("IP");
        s.setMinOrdersPerRun(5);
        s.setMaxOrdersPerRun(12);

        DiagnosticAutoScheduleItem xray = new DiagnosticAutoScheduleItem();
        xray.setSchedule(s);
        xray.setItemId(201L);
        xray.setItemName("Chest X-Ray PA");
        xray.setMaleTarget(5);
        xray.setFemaleTarget(5);
        s.setItems(List.of(xray));

        Set<Integer> caps = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            int cap = service.resolveRunCap(s, 0.5);
            assertTrue(cap >= 5 && cap <= 12);
            caps.add(cap);
        }
        assertTrue(caps.size() > 1, "Run cap should vary within [minOrdersPerRun, maxOrdersPerRun]");
        assertEquals(12, service.resolveRunCap(s, 1.0), "Closing tick uses maxOrdersPerRun");

        when(scheduleRepository.findById(4L)).thenReturn(Optional.of(s));
        when(radiologyOrderItemRepository.countInRangeByStudyGenderAndSource(eq("IP"), any(), any())).thenReturn(List.<Object[]>of(
            new Object[]{201L, "Male", null, "ACTUAL", "ACTUAL", 2L},
            new Object[]{201L, "Female", null, "SYSTEM", "SYSTEM", 3L}
        ));

        DiagnosticAutoDtos.ScheduleProgressResponse progress = service.getTodayProgress(4L);
        assertEquals(10, progress.totalDailyTarget());
        assertEquals(2L, progress.totalActualToday());
        assertEquals(3L, progress.totalSystemToday());
        assertEquals(5L, progress.totalOrderedToday());
        assertEquals(5L, progress.totalRemainingGap());
        assertEquals(1, progress.investigations().size());
        assertEquals("Chest X-Ray PA", progress.investigations().get(0).itemName());
    }

    @Test
    void rejectsMinOrdersGreaterThanMaxOrders() {
        DiagnosticAutoDtos.DiagnosticAutoScheduleRequest req = new DiagnosticAutoDtos.DiagnosticAutoScheduleRequest(
            "Invalid Range",
            "LAB",
            "OP",
            "SYSTEM",
            LocalTime.of(9, 0),
            LocalTime.of(17, 0),
            15,
            List.of("MONDAY"),
            null,
            12,
            8,
            true,
            null,
            null,
            null,
            null,
            true,
            null,
            null,
            true,
            List.of(new DiagnosticAutoDtos.ItemTargetRequest(101L, "CBC", 5, 5))
        );
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.createSchedule(req));
        assertEquals(400, ex.getStatusCode().value());
    }
}
