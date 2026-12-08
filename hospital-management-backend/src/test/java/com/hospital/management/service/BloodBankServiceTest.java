package com.hospital.management.service;

import com.hospital.management.dto.BloodBankDtos.*;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.entity.BbBloodCollection;
import com.hospital.management.entity.BbBloodIssue;
import com.hospital.management.entity.BbBloodRequest;
import com.hospital.management.entity.BbBloodReturn;
import com.hospital.management.entity.BbComponentUnit;
import com.hospital.management.entity.BbCrossmatch;
import com.hospital.management.entity.BbDonor;
import com.hospital.management.entity.BbLabScreening;
import com.hospital.management.entity.BbTransfusionMonitor;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.BbBloodCollectionRepository;
import com.hospital.management.repository.BbBloodIssueRepository;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.BbBloodReturnRepository;
import com.hospital.management.repository.BbComponentUnitRepository;
import com.hospital.management.repository.BbCrossmatchRepository;
import com.hospital.management.repository.BbDonorRepository;
import com.hospital.management.repository.BbLabScreeningRepository;
import com.hospital.management.repository.BbTransfusionMonitorRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BloodBankServiceTest {

    @Mock private BbDonorRepository donorRepository;
    @Mock private BbBloodCollectionRepository collectionRepository;
    @Mock private BbLabScreeningRepository labScreeningRepository;
    @Mock private BbComponentUnitRepository componentUnitRepository;
    @Mock private BbBloodRequestRepository bloodRequestRepository;
    @Mock private BbCrossmatchRepository crossmatchRepository;
    @Mock private BbBloodIssueRepository bloodIssueRepository;
    @Mock private BbTransfusionMonitorRepository transfusionRepository;
    @Mock private BbBloodReturnRepository returnRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private ObjectProvider<IpBillingService> billingServiceProvider;
    @Mock private IpBillingService ipBillingService;

    private BloodBankService service;

    @BeforeEach
    void setUp() {
        service = new BloodBankService(
            donorRepository,
            collectionRepository,
            labScreeningRepository,
            componentUnitRepository,
            bloodRequestRepository,
            crossmatchRepository,
            bloodIssueRepository,
            transfusionRepository,
            returnRepository,
            patientRepository,
            admissionRepository,
            serviceMasterRepository,
            billingServiceProvider
        );
    }

    private BbDonor sampleFitDonor() {
        BbDonor d = new BbDonor();
        d.setId(1L);
        d.setDonorCode("BBD-202612070001");
        d.setFullName("Ravi Kumar");
        d.setAge(29);
        d.setGender("Male");
        d.setMobileNumber("9876543210");
        d.setBloodGroup("O+");
        d.setDeferralStatus("FIT");
        return d;
    }

    private BbBloodCollection sampleCollection(BbDonor donor) {
        BbBloodCollection c = new BbBloodCollection();
        c.setId(10L);
        c.setDonationCode("DON-202612070001");
        c.setDonor(donor);
        c.setBloodGroup("O+");
        c.setDonationType("WHOLE_BLOOD");
        c.setCollectionDateTime(LocalDateTime.now());
        c.setCollectionBagNumber("BAG-001");
        c.setBagType("TRIPLE");
        c.setCollectionVolumeMl(450);
        c.setCollectionStatus("COMPLETED");
        c.setLabStatus("PENDING");
        return c;
    }

    private BbComponentUnit sampleUnit(BbBloodCollection col, String status) {
        BbComponentUnit u = new BbComponentUnit();
        u.setId(20L);
        u.setComponentBagNumber("CMP-202612070001");
        u.setCollection(col);
        u.setParentBagNumber("BAG-001");
        u.setBloodGroup("O+");
        u.setComponentType("PRBC");
        u.setVolumeMl(280);
        u.setCollectionDateTime(LocalDateTime.now());
        u.setPreparationDateTime(LocalDateTime.now());
        u.setExpiryDateTime(LocalDateTime.now().plusDays(40));
        u.setStockStatus(status);
        return u;
    }

    private BbBloodRequest sampleIpRequest() {
        Patient p = new Patient();
        p.setId(5L);
        p.setPmrn("PMRN-202612070005");
        p.setFirstName("Lakshmi");
        p.setLastName("Devi");
        p.setAge(42);
        p.setGender("Female");

        IpAdmission adm = new IpAdmission();
        adm.setId(15L);
        adm.setIpid("IP-202612070015");
        adm.setOpid("OP-001");
        adm.setPmrn("PMRN-202612070005");
        adm.setPatient(p);
        adm.setWardName("ICU-1");
        adm.setBedType("ICU");
        adm.setBedNumber("ICU-02");
        adm.setSpecialization("Critical Care");
        adm.setDoctor("Dr. Arjun");

        BbBloodRequest req = new BbBloodRequest();
        req.setId(30L);
        req.setRequestCode("BBR-202612070001");
        req.setPatientScope("IP");
        req.setPatient(p);
        req.setIpAdmission(adm);
        req.setPmrn(p.getPmrn());
        req.setIpid(adm.getIpid());
        req.setPatientName("Lakshmi Devi");
        req.setPatientBloodGroup("O+");
        req.setComponentRequired("PRBC");
        req.setUnitsRequested(1);
        req.setUnitsIssued(0);
        req.setPriority("ROUTINE");
        req.setSampleDecision("ACCEPTED");
        req.setStatus("SAMPLE_RECEIVED");
        return req;
    }

    @Test
    void deferredDonorCannotDonateBlood() {
        BbDonor deferred = sampleFitDonor();
        deferred.setDeferralStatus("TEMPORARY_DEFERRED");
        when(donorRepository.findById(1L)).thenReturn(Optional.of(deferred));

        assertThrows(ResponseStatusException.class, () -> service.recordCollection(
            new CollectionRequest(
                1L, "WHOLE_BLOOD", LocalDateTime.now(), "BAG-999", "TRIPLE",
                450, "Nurse A", "Left Arm", "None", "COMPLETED"
            )
        ));
    }

    @Test
    void reactiveTtiBlocksSuitableStatus() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        when(collectionRepository.findDetailedById(10L)).thenReturn(Optional.of(col));

        assertThrows(ResponseStatusException.class, () -> service.recordLabScreening(
            new LabScreeningRequest(
                10L, "SMP-10", "O", "POSITIVE",
                "REACTIVE", "NON_REACTIVE", "NON_REACTIVE", "NON_REACTIVE", "NON_REACTIVE",
                "ELISA", "LOT-1", "Tech", "Patho", "SUITABLE"
            )
        ));
    }

    @Test
    void issueIpBloodPostsServiceChargeToIpLedger() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        col.setLabStatus("SUITABLE");
        BbComponentUnit unit = sampleUnit(col, "RESERVED");
        BbBloodRequest req = sampleIpRequest();

        BbCrossmatch xm = new BbCrossmatch();
        xm.setId(40L);
        xm.setCrossmatchCode("XM-202612070001");
        xm.setBloodRequest(req);
        xm.setComponentUnit(unit);
        xm.setPatientBloodGroup("O+");
        xm.setDonorBloodGroup("O+");
        xm.setComponentRequired("PRBC");
        xm.setCrossmatchResult("COMPATIBLE");
        xm.setStatus("RESERVED");

        ServiceCategory cat = new ServiceCategory();
        cat.setId(1L);
        cat.setName("Blood Bank");
        ServiceMaster svc = new ServiceMaster();
        svc.setId(99L);
        svc.setCode("BB-CROSSMATCH");
        svc.setName("Blood Crossmatch & Processing Fee");
        svc.setCategory(cat);
        svc.setIpGeneralRate(new BigDecimal("1200.00"));
        svc.setIpIcuRate(new BigDecimal("1500.00"));

        when(crossmatchRepository.findDetailedById(40L)).thenReturn(Optional.of(xm));
        when(bloodIssueRepository.findMaxCodeByPrefix(anyString())).thenReturn(Optional.empty());
        when(bloodIssueRepository.existsByIssueCode(anyString())).thenReturn(false);
        when(billingServiceProvider.getIfAvailable()).thenReturn(ipBillingService);
        when(serviceMasterRepository.findDetailedById(99L)).thenReturn(Optional.of(svc));

        IpBillingLedgerResponse.IpChargeDto postedCharge = new IpBillingLedgerResponse.IpChargeDto(
            701L, LocalDateTime.now(), 99L, svc.getCode(), svc.getName(), "Blood Bank",
            "ICU-1", "ICU-02", 1, new BigDecimal("1500.00"), BigDecimal.ZERO, new BigDecimal("1500.00"),
            "BLOOD_BANK", null, null, false
        );
        when(ipBillingService.postCharge(any())).thenReturn(
            new IpBillingLedgerResponse(
                15L, "IP-202612070015", "PMRN-202612070005", "OP-001", "Lakshmi Devi",
                42, "Y", "Female", null, "ADMITTED", "ICU-1", "ICU-02", "ICU",
                "Critical Care", "Dr. Arjun", LocalDateTime.now(),
                new BigDecimal("1500.00"), BigDecimal.ZERO, new BigDecimal("1500.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1500.00"), BigDecimal.ZERO,
                List.of(postedCharge), List.of(), List.of()
            )
        );
        when(bloodIssueRepository.save(any(BbBloodIssue.class))).thenAnswer(inv -> {
            BbBloodIssue saved = inv.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        BloodIssueResponse res = service.issueBloodUnit(new BloodIssueCreateRequest(40L, "Ward Nurse", true, 99L));

        assertEquals(701L, res.billedChargeId());
        assertEquals("ISSUED", res.issueStatus());
        assertEquals("ISSUED", unit.getStockStatus());
        verify(ipBillingService).postCharge(any());
    }

    @Test
    void transfusionAbortedReactionMovesBagToQuarantine() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        BbComponentUnit unit = sampleUnit(col, "ISSUED");
        BbBloodRequest req = sampleIpRequest();
        BbBloodIssue issue = new BbBloodIssue();
        issue.setId(50L);
        issue.setIssueCode("BBI-202612070001");
        issue.setBloodRequest(req);
        issue.setComponentUnit(unit);
        issue.setIssueStatus("ISSUED");

        when(bloodIssueRepository.findDetailedById(50L)).thenReturn(Optional.of(issue));
        when(transfusionRepository.findMaxCodeByPrefix(anyString())).thenReturn(Optional.empty());
        when(transfusionRepository.existsByTransfusionCode(anyString())).thenReturn(false);
        when(transfusionRepository.save(any(BbTransfusionMonitor.class))).thenAnswer(inv -> inv.getArgument(0));

        TransfusionMonitorResponse res = service.recordTransfusion(new TransfusionMonitorRequest(
            50L, LocalDateTime.now(), LocalDateTime.now().plusMinutes(15), "Nurse Priya", "Dr. Arjun",
            new BigDecimal("36.7"), 78, "120/80", 16, 99,
            new BigDecimal("38.6"), 112, "95/60", 22, 94,
            null, null, null, null, null,
            true, "MODERATE", "Febrile chills noticed", "ABORTED_REACTION"
        ));

        assertTrue(res.reactionOccurred());
        assertEquals("QUARANTINE", unit.getStockStatus());
    }

    @Test
    void bloodReturnSupportsBothAutoCancelAndManualIpBillingModes() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        BbComponentUnit unit = sampleUnit(col, "ISSUED");
        BbBloodRequest req = sampleIpRequest();
        req.setUnitsIssued(1);

        BbBloodIssue issueAutoCancel = new BbBloodIssue();
        issueAutoCancel.setId(50L);
        issueAutoCancel.setIssueCode("BBI-202612070001");
        issueAutoCancel.setBloodRequest(req);
        issueAutoCancel.setComponentUnit(unit);
        issueAutoCancel.setIssueStatus("ISSUED");
        issueAutoCancel.setBilledChargeId(701L);
        issueAutoCancel.setChargeCancelled(false);

        when(bloodIssueRepository.findDetailedById(50L)).thenReturn(Optional.of(issueAutoCancel));
        when(returnRepository.findMaxCodeByPrefix(anyString())).thenReturn(Optional.empty());
        when(returnRepository.existsByReturnCode(anyString())).thenReturn(false);
        when(billingServiceProvider.getIfAvailable()).thenReturn(ipBillingService);
        when(returnRepository.save(any(BbBloodReturn.class))).thenAnswer(inv -> inv.getArgument(0));

        BloodReturnResponse retAuto = service.recordBloodReturn(new BloodReturnRequest(
            50L, "Nurse A", "OT Cancelled", "INTACT", "2-6C maintained",
            "Cold box", "Verified intact", "RE_ENTRY_AVAILABLE", true
        ));

        assertTrue(retAuto.chargeCancelled());
        assertEquals("AVAILABLE", unit.getStockStatus());
        verify(ipBillingService).cancelCharge(701L);

        // Second check: cancelPostedIpCharge = false leaves IpCharge manual
        unit.setStockStatus("ISSUED");
        req.setUnitsIssued(1);
        BbBloodIssue issueManual = new BbBloodIssue();
        issueManual.setId(51L);
        issueManual.setIssueCode("BBI-202612070002");
        issueManual.setBloodRequest(req);
        issueManual.setComponentUnit(unit);
        issueManual.setIssueStatus("ISSUED");
        issueManual.setBilledChargeId(702L);
        issueManual.setChargeCancelled(false);

        when(bloodIssueRepository.findDetailedById(51L)).thenReturn(Optional.of(issueManual));

        BloodReturnResponse retManual = service.recordBloodReturn(new BloodReturnRequest(
            51L, "Nurse B", "Delay", "INTACT", "4C", "Cold box", "Hold for review", "QUARANTINE", false
        ));

        assertFalse(retManual.chargeCancelled());
        assertEquals("QUARANTINE", unit.getStockStatus());
        verify(ipBillingService, never()).cancelCharge(702L);
    }

    @Test
    void dashboardIncludesDiscardUnitsAndOtherBloodGroupMatrix() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        BbComponentUnit availOther = sampleUnit(col, "AVAILABLE");
        availOther.setBloodGroup("Other");
        availOther.setComponentType("WASHED_RBC");

        BbComponentUnit discardedUnit = sampleUnit(col, "DISCARDED");
        discardedUnit.setId(21L);
        discardedUnit.setBloodGroup("O+");

        when(componentUnitRepository.search(null, null, "ALL", "ALL"))
            .thenReturn(List.of(availOther, discardedUnit));
        when(collectionRepository.countByCollectionDateTimeBetween(any(), any())).thenReturn(1L);
        when(bloodIssueRepository.countByIssueDateTimeBetween(any(), any())).thenReturn(0L);
        when(bloodRequestRepository.search(null, "ALL")).thenReturn(List.of());

        DashboardResponse dash = service.getDashboard();

        assertEquals(1L, dash.availableUnits());
        assertEquals(1L, dash.discardUnits());
        StockMatrixRow otherRow = dash.stockMatrix().stream()
            .filter(r -> "Other".equals(r.bloodGroup()))
            .findFirst()
            .orElseThrow();
        assertEquals(1L, otherRow.totalAvailable());
        assertEquals(1L, otherRow.byComponent().get("WASHED_RBC"));
        assertTrue(otherRow.byComponent().containsKey("OTHERS"));
    }

    @Test
    void syphilisPositiveOrMalariaFoundBlocksSuitableStatus() {
        BbBloodCollection col = sampleCollection(sampleFitDonor());
        when(collectionRepository.findDetailedById(10L)).thenReturn(Optional.of(col));

        assertThrows(ResponseStatusException.class, () -> service.recordLabScreening(
            new LabScreeningRequest(
                10L, "SMP-10", "O", "POSITIVE",
                "NON_REACTIVE", "NON_REACTIVE", "NON_REACTIVE", "POSITIVE", "NOT_FOUND",
                "ELISA", "LOT-1", "Tech", "Patho", "SUITABLE"
            )
        ));

        assertThrows(ResponseStatusException.class, () -> service.recordLabScreening(
            new LabScreeningRequest(
                10L, "SMP-10", "O", "POSITIVE",
                "NON_REACTIVE", "NON_REACTIVE", "NON_REACTIVE", "NEGATIVE", "FOUND",
                "ELISA", "LOT-1", "Tech", "Patho", "SUITABLE"
            )
        ));
    }

    @Test
    void invalidAadhaarLengthRejectedForDonor() {
        assertThrows(ResponseStatusException.class, () -> service.registerDonor(
            new DonorRequest(
                "Ravi Kumar", null, 28, "Male", "9876543210", "Hyderabad", "O+",
                "Aadhaar", "123456", "VOLUNTARY", false, null,
                null, null, null, null, null, "FIT", null, null
            )
        ));
    }

    @Test
    void missingIdProofRejectedForDonor() {
        assertThrows(ResponseStatusException.class, () -> service.registerDonor(
            new DonorRequest(
                "Ravi Kumar", null, 28, "Male", "9876543210", "Hyderabad", "O+",
                "", "123456789012", "VOLUNTARY", false, null,
                null, null, null, null, null, "FIT", null, null
            )
        ));
        assertThrows(ResponseStatusException.class, () -> service.registerDonor(
            new DonorRequest(
                "Ravi Kumar", null, 28, "Male", "9876543210", "Hyderabad", "O+",
                "PAN", "", "VOLUNTARY", false, null,
                null, null, null, null, null, "FIT", null, null
            )
        ));
    }
}
