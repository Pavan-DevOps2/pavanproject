package com.hospital.management.service;

import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.ModelCaseDayNote;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModelCaseSheetSeedServiceTest {

    @Mock private ClinicalModelCaseSheetRepository caseSheetRepository;
    @Mock private LabTestRepository labTestRepository;
    @Mock private LabTestParameterRepository labTestParameterRepository;
    @Mock private RadiologyStudyRepository radiologyStudyRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;

    private ModelCaseSheetSeedService seedService;

    @BeforeEach
    void setUp() {
        seedService = new ModelCaseSheetSeedService(
            caseSheetRepository,
            labTestRepository,
            labTestParameterRepository,
            radiologyStudyRepository,
            serviceMasterRepository
        );
    }

    @Test
    void seedsFiveCaseSheetsPerTargetSpecialtyWithThreeShiftDailyNotes() {
        List<ClinicalModelCaseSheet> saved = new ArrayList<>();

        when(caseSheetRepository.existsByCaseSheetCodeIgnoreCase(anyString()))
            .thenAnswer(inv -> {
                String code = inv.getArgument(0);
                return saved.stream().anyMatch(s -> s.getCaseSheetCode().equalsIgnoreCase(code));
            });
        when(caseSheetRepository.save(any(ClinicalModelCaseSheet.class)))
            .thenAnswer(inv -> {
                ClinicalModelCaseSheet s = inv.getArgument(0);
                saved.add(s);
                return s;
            });
        when(labTestRepository.findByTestCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            LabTest t = new LabTest();
            t.setId(1L);
            t.setTestCode(inv.getArgument(0));
            t.setTestName("Test " + inv.getArgument(0));
            return Optional.of(t);
        });
        when(labTestParameterRepository.findByTestIdOrdered(any(), eq(false))).thenReturn(List.of());
        when(radiologyStudyRepository.findByStudyCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            RadiologyStudy r = new RadiologyStudy();
            r.setId(1L);
            r.setStudyCode(inv.getArgument(0));
            r.setStudyName("Study " + inv.getArgument(0));
            return Optional.of(r);
        });
        when(serviceMasterRepository.findByCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            ServiceMaster sm = new ServiceMaster();
            sm.setId(1L);
            sm.setCode(inv.getArgument(0));
            sm.setName("Service " + inv.getArgument(0));
            return Optional.of(sm);
        });

        seedService.seedModelCaseSheetsIfMissing();

        assertEquals(25, saved.size());

        Map<String, Long> countBySpec = saved.stream()
            .collect(Collectors.groupingBy(ClinicalModelCaseSheet::getSpecialization, Collectors.counting()));
        assertEquals(5L, countBySpec.get("General Medicine"));
        assertEquals(5L, countBySpec.get("General Surgery"));
        assertEquals(5L, countBySpec.get("ENT"));
        assertEquals(5L, countBySpec.get("Obst & Gynaec"));
        assertEquals(5L, countBySpec.get("Pediatrics"));

        for (ClinicalModelCaseSheet sheet : saved) {
            assertTrue(sheet.getMinStayDays() >= 1 && sheet.getMinStayDays() <= sheet.getMaxStayDays(), sheet.getCaseSheetCode());
            assertTrue(sheet.isMaleAllowed() || sheet.isFemaleAllowed(), sheet.getCaseSheetCode());
            assertFalse(sheet.getInvestigations().isEmpty(), "Investigations missing for " + sheet.getCaseSheetCode());
            assertFalse(sheet.getTreatments().isEmpty(), "Treatments missing for " + sheet.getCaseSheetCode());
            assertEquals(sheet.getMaxStayDays() * 3, sheet.getDayNotes().size(),
                "Expected 3 shifts per day for " + sheet.getCaseSheetCode());

            for (int day = 1; day <= sheet.getMaxStayDays(); day++) {
                int targetDay = day;
                Set<String> rounds = sheet.getDayNotes().stream()
                    .filter(dn -> dn.getDayNumber() == targetDay)
                    .map(ModelCaseDayNote::getRoundType)
                    .collect(Collectors.toSet());
                assertEquals(Set.of("MORNING", "EVENING", "NIGHT"), rounds,
                    "Missing shift on day " + day + " for " + sheet.getCaseSheetCode());
            }
        }

        // Second invocation must be idempotent
        seedService.seedModelCaseSheetsIfMissing();
        assertEquals(25, saved.size());
        verify(caseSheetRepository, times(25)).save(any(ClinicalModelCaseSheet.class));
    }
}
