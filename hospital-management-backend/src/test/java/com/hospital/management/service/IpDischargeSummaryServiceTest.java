package com.hospital.management.service;

import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpDischargeSummaryRequest;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpDischargeWorklistItemResponse;
import com.hospital.management.dto.IpDischargeWorklistPageResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpDischargeSummaryServiceTest {

    @Mock private IpDischargeSummaryRepository summaryRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpChargeRepository chargeRepository;
    @Mock private IpFinalBillRepository finalBillRepository;
    @Mock private IpAdmissionService ipAdmissionService;

    private IpDischargeSummaryService service;

    @BeforeEach
    void setUp() {
        service = new IpDischargeSummaryService(
            summaryRepository, admissionRepository, chargeRepository, finalBillRepository, ipAdmissionService
        );
    }

    private IpAdmission sampleAdmission(String status) {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-202612050001");
        p.setOpid("OP-202612050001");
        p.setTitle("Mrs");
        p.setFirstName("Anitha");
        p.setLastName("Rao");
        p.setAge(34);
        p.setGender("Female");
        p.setMobileNumber("9876543210");

        IpAdmission a = new IpAdmission();
        a.setId(22L);
        a.setIpid("IP-202612050001");
        a.setPmrn("PMRN-202612050001");
        a.setOpid("OP-202612050001");
        a.setPatient(p);
        a.setAdmitDateTime(LocalDateTime.now().minusDays(2));
        a.setStatus(status);
        a.setSpecialization("General Medicine");
        a.setDoctor("Dr. Arjun Consultant");
        a.setPatientType("General");
        a.setAdmissionType("NORMAL");
        a.setBedType("GENERAL BED");
        a.setWardName("GEN-WARD-1");
        a.setBedNumber("GEN-01");
        return a;
    }

    @Test
    void saveDraftComputesBillingClearanceAndReadyStatus() {
        IpAdmission adm = sampleAdmission("ADMITTED");
        IpFinalBill bill = new IpFinalBill();
        bill.setBillNo("IPFB-202612050001");
        bill.setDueAmount(BigDecimal.ZERO);

        when(admissionRepository.findByIpidWithPatient("IP-202612050001")).thenReturn(Optional.of(adm));
        when(summaryRepository.findByIpidWithAdmission("IP-202612050001")).thenReturn(Optional.empty());
        when(summaryRepository.findMaxSummaryCodeByPrefix(any())).thenReturn(Optional.empty());
        when(summaryRepository.existsBySummaryCode(any())).thenReturn(false);
        when(chargeRepository.findActiveUnbilledByAdmissionId(22L)).thenReturn(List.of());
        when(finalBillRepository.findByIpAdmissionIdOrderByIdDesc(22L)).thenReturn(List.of(bill));
        when(summaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> {
            IpDischargeSummary s = inv.getArgument(0);
            s.setId(5L);
            return s;
        });

        IpDischargeSummaryRequest req = new IpDischargeSummaryRequest(
            "IP-202612050001",
            "Acute Febrile Illness",
            "Viral Pyrexia (Resolved)",
            "Managed with IV fluids and antipyretics.",
            "None",
            "IMPROVED",
            "NORMAL",
            "Tab. Paracetamol 500mg SOS",
            "Soft diet, adequate hydration",
            LocalDate.now().plusDays(7),
            "Review in Medicine OPD",
            true,
            true,
            true,
            "Ready for discharge"
        );

        IpDischargeSummaryResponse res = service.saveDraft(req);

        assertTrue(res.summaryCode().startsWith("DS-"));
        assertEquals("READY_FOR_DISCHARGE", res.status());
        assertTrue(res.nursingCleared());
        assertTrue(res.billingCleared());
        assertTrue(res.finalBillSettled());
        assertEquals("IPFB-202612050001", res.latestFinalBillNo());
    }

    @Test
    void finalizeSummaryRequiresFinalDiagnosisAndCanDischargeToCleaning() {
        IpAdmission adm = sampleAdmission("ADMITTED");
        IpDischargeSummary draft = new IpDischargeSummary();
        draft.setId(5L);
        draft.setSummaryCode("DS-202612050001");
        draft.setIpAdmission(adm);
        draft.setIpid("IP-202612050001");
        draft.setPmrn("PMRN-202612050001");
        draft.setStatus("DRAFT");

        when(admissionRepository.findByIpidWithPatient("IP-202612050001")).thenReturn(Optional.of(adm));
        when(summaryRepository.findByIpidWithAdmission("IP-202612050001")).thenReturn(Optional.of(draft));

        assertThrows(ResponseStatusException.class, () ->
            service.finalizeSummary("IP-202612050001", true, "CLEANING")
        );

        draft.setFinalDiagnosis("Dengue Fever - Recovered");
        assertThrows(ResponseStatusException.class, () ->
            service.finalizeSummary("IP-202612050001", true, "CLEANING")
        );

        draft.setNursingCleared(true);
        draft.setBillingCleared(true);
        assertThrows(ResponseStatusException.class, () ->
            service.finalizeSummary("IP-202612050001", true, "CLEANING")
        );

        draft.setPharmacyCleared(true);
        when(summaryRepository.save(any(IpDischargeSummary.class))).thenAnswer(inv -> inv.getArgument(0));
        when(chargeRepository.findActiveUnbilledByAdmissionId(22L)).thenReturn(List.of());
        when(finalBillRepository.findByIpAdmissionIdOrderByIdDesc(22L)).thenReturn(List.of());
        when(ipAdmissionService.discharge("IP-202612050001", "CLEANING"))
            .thenReturn(IpAdmissionResponse.from(adm));

        IpDischargeSummaryResponse finalized = service.finalizeSummary("IP-202612050001", true, "CLEANING");

        assertEquals("FINALIZED", finalized.status());
        assertNotNull(finalized.finalizedAt());
        verify(ipAdmissionService).discharge("IP-202612050001", "CLEANING");
    }

    @Test
    void searchWorklistAppliesDefaultsCapsSizeConvertsDateBoundsAndSkipsBillingQueries() {
        IpDischargeWorklistItemResponse item = new IpDischargeWorklistItemResponse(
            22L,
            "IP-202612050001",
            "PMRN-202612050001",
            "Mrs  Anitha   Rao",
            "GEN-WARD-1",
            "GEN-01",
            "Dr. Arjun Consultant",
            "General Medicine",
            LocalDateTime.of(2026, 12, 2, 10, 0),
            null,
            "ADMITTED",
            null,
            null
        );
        PageRequest expectedPage = PageRequest.of(0, 50);
        when(summaryRepository.searchWorklist(
            any(), any(), any(), any(), any(), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(item), expectedPage, 1));

        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 5);
        IpDischargeWorklistPageResponse res = service.searchWorklist(
            "  Anitha ", null, "", from, to, -3, 120
        );

        assertEquals(0, res.page());
        assertEquals(50, res.size());
        assertEquals(1, res.totalElements());
        assertEquals(1, res.totalPages());
        assertEquals(1, res.items().size());
        assertEquals("Mrs Anitha Rao", res.items().get(0).patientName());
        assertEquals("NOT_STARTED", res.items().get(0).summaryStatus());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(summaryRepository).searchWorklist(
            eq("%anitha%"),
            eq("ADMITTED"),
            eq("ALL"),
            eq(LocalDateTime.of(2026, 12, 1, 0, 0)),
            eq(LocalDateTime.of(2026, 12, 6, 0, 0)),
            pageableCaptor.capture()
        );
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(50, pageableCaptor.getValue().getPageSize());
        verifyNoInteractions(chargeRepository, finalBillRepository);
    }

    @Test
    void searchWorklistValidatesDateRangeAndFilterEnums() {
        ResponseStatusException dateEx = assertThrows(ResponseStatusException.class, () ->
            service.searchWorklist("", "ADMITTED", "ALL", LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 5), 0, 20)
        );
        assertEquals(HttpStatus.BAD_REQUEST, dateEx.getStatusCode());

        ResponseStatusException admEx = assertThrows(ResponseStatusException.class, () ->
            service.searchWorklist("", "CANCELLED", "ALL", null, null, 0, 20)
        );
        assertEquals(HttpStatus.BAD_REQUEST, admEx.getStatusCode());

        ResponseStatusException sumEx = assertThrows(ResponseStatusException.class, () ->
            service.searchWorklist("", "ADMITTED", "UNKNOWN", null, null, 0, 20)
        );
        assertEquals(HttpStatus.BAD_REQUEST, sumEx.getStatusCode());

        verifyNoInteractions(summaryRepository);
    }
}
