package com.hospital.management.service;

import com.hospital.management.dto.IpCaseSheetDossierResponse;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.BbBloodRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpBedTransfer;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.MedicationAdministration;
import com.hospital.management.entity.MedicationOrder;
import com.hospital.management.entity.NursingCarePlan;
import com.hospital.management.entity.NursingCareTask;
import com.hospital.management.entity.NursingVitalsRecord;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.repository.BbBloodIssueRepository;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.BbCrossmatchRepository;
import com.hospital.management.repository.BbTransfusionMonitorRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpBedTransferRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.MedicationAdministrationRepository;
import com.hospital.management.repository.MedicationOrderRepository;
import com.hospital.management.repository.NursingCarePlanRepository;
import com.hospital.management.repository.NursingCareTaskRepository;
import com.hospital.management.repository.NursingVitalsRecordRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpCaseSheetDossierServiceTest {

    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpBedTransferRepository transferRepository;
    @Mock private IpDailyRoundNoteRepository roundRepository;
    @Mock private NursingCarePlanRepository carePlanRepository;
    @Mock private NursingVitalsRecordRepository vitalsRepository;
    @Mock private NursingCareTaskRepository careTaskRepository;
    @Mock private MedicationOrderRepository medicationOrderRepository;
    @Mock private MedicationAdministrationRepository marRepository;
    @Mock private IpDietOrderRepository dietOrderRepository;
    @Mock private IpServiceOrderRepository serviceOrderRepository;
    @Mock private LabOrderRepository labOrderRepository;
    @Mock private LabOrderService labOrderService;
    @Mock private RadiologyOrderRepository radiologyOrderRepository;
    @Mock private RadiologyOrderService radiologyOrderService;
    @Mock private IpDischargeSummaryService dischargeSummaryService;
    @Mock private BbBloodRequestRepository bloodRequestRepository;
    @Mock private BbCrossmatchRepository crossmatchRepository;
    @Mock private BbBloodIssueRepository bloodIssueRepository;
    @Mock private BbTransfusionMonitorRepository transfusionRepository;

    private IpCaseSheetDossierService service;

    @BeforeEach
    void setUp() {
        service = new IpCaseSheetDossierService(
            admissionRepository,
            transferRepository,
            roundRepository,
            carePlanRepository,
            vitalsRepository,
            careTaskRepository,
            medicationOrderRepository,
            marRepository,
            dietOrderRepository,
            serviceOrderRepository,
            labOrderRepository,
            labOrderService,
            radiologyOrderRepository,
            radiologyOrderService,
            dischargeSummaryService
        );
        service.setBloodRequestRepository(bloodRequestRepository);
        service.setCrossmatchRepository(crossmatchRepository);
        service.setBloodIssueRepository(bloodIssueRepository);
        service.setTransfusionRepository(transfusionRepository);
    }

    @Test
    void buildsCompleteChronologicalDossierForIpid() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("UHID-101");
        p.setFirstName("Sita");
        p.setLastName("Devi");
        p.setAge(32);
        p.setGender("Female");

        LocalDateTime admitDt = LocalDateTime.of(2026, 12, 1, 9, 0);
        IpAdmission adm = new IpAdmission();
        adm.setId(10L);
        adm.setIpid("IP-20261201-0001");
        adm.setOpid("OP-20261201-0001");
        adm.setPmrn("UHID-101");
        adm.setPatient(p);
        adm.setAdmitDateTime(admitDt);
        adm.setDischargeDateTime(LocalDateTime.of(2026, 12, 3, 16, 0));
        adm.setStatus("DISCHARGED");
        adm.setSpecialization("General Medicine");
        adm.setDoctor("Dr. Anitha Rao");
        adm.setPatientType("General");
        adm.setAdmissionType("NORMAL");
        adm.setBedType("GENERAL BED");
        adm.setWardName("Female General Ward");
        adm.setBedNumber("FG-01");
        adm.setProvisionalDiagnosis("Dengue Fever");
        adm.setPlannedStayDays(3);

        IpBedTransfer transfer = new IpBedTransfer();
        transfer.setId(2L);
        transfer.setIpid(adm.getIpid());
        transfer.setPmrn(adm.getPmrn());
        transfer.setFromWardName("Casualty");
        transfer.setFromBedNumber("C-01");
        transfer.setToWardName("Female General Ward");
        transfer.setToBedNumber("FG-01");
        transfer.setTransferredAt(admitDt.plusHours(1));

        IpDailyRoundNote r2 = new IpDailyRoundNote();
        r2.setId(22L);
        r2.setIpAdmission(adm);
        r2.setIpid(adm.getIpid());
        r2.setPmrn(adm.getPmrn());
        r2.setRoundCode("RND-2");
        r2.setRoundDateTime(LocalDateTime.of(2026, 12, 2, 9, 0));
        r2.setRoundType("MORNING");
        r2.setDoctorName("Dr. Anitha Rao");
        r2.setSeverityFlag("STABLE");

        IpDailyRoundNote r1 = new IpDailyRoundNote();
        r1.setId(21L);
        r1.setIpAdmission(adm);
        r1.setIpid(adm.getIpid());
        r1.setPmrn(adm.getPmrn());
        r1.setRoundCode("RND-1");
        r1.setRoundDateTime(LocalDateTime.of(2026, 12, 1, 9, 30));
        r1.setRoundType("MORNING");
        r1.setDoctorName("Dr. Anitha Rao");
        r1.setSeverityFlag("STABLE");

        NursingCarePlan cp = new NursingCarePlan();
        cp.setId(31L);
        cp.setPlanCode("NCP-1");
        cp.setIpAdmission(adm);
        cp.setIpid(adm.getIpid());
        cp.setNursingDiagnosis("Hyperthermia");
        cp.setStatus("ACHIEVED");

        NursingVitalsRecord vit = new NursingVitalsRecord();
        vit.setId(41L);
        vit.setIpAdmission(adm);
        vit.setIpid(adm.getIpid());
        vit.setRecordedAt(LocalDateTime.of(2026, 12, 1, 14, 30));
        vit.setShift("EVENING");
        vit.setTempF(new BigDecimal("100.2"));

        NursingCareTask task = new NursingCareTask();
        task.setId(51L);
        task.setIpAdmission(adm);
        task.setIpid(adm.getIpid());
        task.setTitle("Day 1 Afternoon Monitoring");
        task.setDueAt(LocalDateTime.of(2026, 12, 1, 14, 30));
        task.setStatus("COMPLETED");

        MedicationOrder mo = new MedicationOrder();
        mo.setId(61L);
        mo.setOrderCode("MED-1");
        mo.setIpAdmission(adm);
        mo.setIpid(adm.getIpid());
        mo.setDrugName("Dolo 650");
        mo.setDose("650mg");
        mo.setRoute("ORAL");
        mo.setFrequency("TDS");

        MedicationAdministration mar = new MedicationAdministration();
        mar.setId(71L);
        mar.setMedicationOrder(mo);
        mar.setIpAdmission(adm);
        mar.setIpid(adm.getIpid());
        mar.setScheduledDate(LocalDate.of(2026, 12, 1));
        mar.setScheduledTimeLabel("14:00");
        mar.setActionStatus("GIVEN");

        IpDietOrder diet = new IpDietOrder();
        diet.setId(81L);
        diet.setDietCode("DT-1");
        diet.setIpAdmission(adm);
        diet.setIpid(adm.getIpid());
        diet.setDietType("SOFT");
        diet.setStatus("STOPPED");

        IpServiceOrder srv = new IpServiceOrder();
        srv.setId(91L);
        srv.setOrderCode("SRV-1");
        srv.setIpAdmission(adm);
        srv.setIpid(adm.getIpid());
        srv.setServiceName("IV Cannulation & Fluids");
        srv.setScheduledAt(admitDt);
        srv.setStatus("COMPLETED");

        LabOrder lo = new LabOrder();
        lo.setId(101L);
        LabOrderResponse loRes = new LabOrderResponse(
            101L, "LAB-1", "IP", 1L, "UHID-101", "Sita Devi", 32, "YEARS", "Female",
            null, "OP-20261201-0001", 10L, adm.getIpid(), "Female General Ward", "FG-01",
            "Dr. Anitha Rao", admitDt, "STAT", "BILLED", "CHG-1", "VERIFIED", "Fever workup",
            List.of()
        );

        RadiologyOrder ro = new RadiologyOrder();
        ro.setId(201L);
        RadiologyDtos.OrderResponse roRes = new RadiologyDtos.OrderResponse(
            201L, "RAD-1", "ACC-1", "IP", 1L, "UHID-101", "Sita Devi", 32, "YEARS", "Female",
            null, null, adm.getIpid(), "Female General Ward", "FG-01", "Dr. Anitha Rao",
            admitDt, "ROUTINE", "BILLED", "CHG-2", "Dengue screen", "VERIFIED", null, true, false, false, List.of()
        );

        BbBloodRequest br = new BbBloodRequest();
        br.setId(301L);
        br.setRequestCode("BBR-1");
        br.setIpid(adm.getIpid());
        br.setRequestDateTime(admitDt.plusHours(2));
        br.setPatientBloodGroup("O+");
        br.setComponentRequired("PLATELET_RDP");
        br.setUnitsRequested(2);
        br.setUnitsIssued(0);
        br.setStatus("SAMPLE_RECEIVED");

        IpDischargeSummaryResponse dsRes = IpDischargeSummaryResponse.from(adm, null, 0L, null, BigDecimal.ZERO, true);

        when(admissionRepository.findByIpidWithPatient(adm.getIpid())).thenReturn(Optional.of(adm));
        when(transferRepository.findByIpidOrderByTransferredAtDescIdDesc(adm.getIpid())).thenReturn(List.of(transfer));
        when(roundRepository.search(adm.getIpid(), null)).thenReturn(List.of(r2, r1));
        when(carePlanRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(cp));
        when(vitalsRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(vit));
        when(careTaskRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(task));
        when(medicationOrderRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(mo));
        when(marRepository.findByIpidOrdered(adm.getIpid())).thenReturn(List.of(mar));
        when(dietOrderRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(diet));
        when(serviceOrderRepository.search(adm.getIpid(), null, null)).thenReturn(List.of(srv));
        when(labOrderRepository.findByIpidWithDetails(adm.getIpid())).thenReturn(List.of(lo));
        when(labOrderService.getOrder(101L)).thenReturn(loRes);
        when(radiologyOrderRepository.findByIpidWithDetails(adm.getIpid())).thenReturn(List.of(ro));
        when(radiologyOrderService.getOrder(201L)).thenReturn(roRes);
        when(bloodRequestRepository.findByIpidOrderByRequestDateTimeAsc(adm.getIpid())).thenReturn(List.of(br));
        when(crossmatchRepository.findByIpidOrderByIdAsc(adm.getIpid())).thenReturn(List.of());
        when(bloodIssueRepository.findByIpidOrderByIssueDateTimeAsc(adm.getIpid())).thenReturn(List.of());
        when(transfusionRepository.findByIpidOrderByIdAsc(adm.getIpid())).thenReturn(List.of());
        when(dischargeSummaryService.getByIpid(adm.getIpid())).thenReturn(dsRes);

        IpCaseSheetDossierResponse dossier = service.getDossier(adm.getIpid());

        assertEquals("IP-20261201-0001", dossier.admission().ipid());
        assertEquals("Dengue Fever", dossier.provisionalDiagnosis());
        assertEquals(1, dossier.bedTransfers().size());
        assertEquals(2, dossier.doctorNotesByDate().size());
        assertEquals(LocalDate.of(2026, 12, 1), dossier.doctorNotesByDate().get(0).date());
        assertEquals(LocalDate.of(2026, 12, 2), dossier.doctorNotesByDate().get(1).date());
        assertEquals(1, dossier.nursingNotesByDate().size());
        assertEquals(1, dossier.nursingNotesByDate().get(0).vitalsAndShiftNotes().size());
        assertEquals(1, dossier.nursingNotesByDate().get(0).marLogs().size());
        assertEquals(3, dossier.investigationsOrdered().size());
        assertEquals(1, dossier.labReports().size());
        assertEquals(1, dossier.radiologyReports().size());
        assertEquals(1, dossier.bloodBankReports().requests().size());
        assertNotNull(dossier.dischargeSummary());
    }

    @Test
    void rejectsBlankOrMissingIpid() {
        ResponseStatusException badReq = assertThrows(ResponseStatusException.class, () -> service.getDossier("  "));
        assertEquals(400, badReq.getStatusCode().value());

        when(admissionRepository.findByIpidWithPatient("IP-MISSING")).thenReturn(Optional.empty());
        ResponseStatusException notFound = assertThrows(ResponseStatusException.class, () -> service.getDossier("IP-MISSING"));
        assertEquals(404, notFound.getStatusCode().value());
    }
}
