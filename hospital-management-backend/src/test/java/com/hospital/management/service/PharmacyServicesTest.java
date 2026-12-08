package com.hospital.management.service;

import com.hospital.management.dto.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PharmacyServicesTest {

    @Mock private PharmacySupplierRepository supplierRepository;
    @Mock private MedicineMasterRepository medicineRepository;
    @Mock private MedicineStockBatchRepository batchRepository;
    @Mock private MedicineStockMovementRepository movementRepository;
    @Mock private PharmacySaleRepository saleRepository;
    @Mock private PharmacySaleItemRepository saleItemRepository;
    @Mock private PharmacyIpAdvanceRepository ipAdvanceRepository;
    @Mock private PharmacyPaymentRepository paymentRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private IpAdmissionRepository ipAdmissionRepository;
    @Mock private MedicationOrderRepository medicationOrderRepository;
    @Mock private IpDailyRoundNoteRepository roundNoteRepository;
    @Mock private IpDischargeSummaryRepository dischargeSummaryRepository;
    @Mock private IpBillingService ipBillingService;

    private PharmacyMasterService masterService;
    private PharmacyInventoryService inventoryService;
    private PharmacyBillingService billingService;

    @BeforeEach
    void setUp() {
        masterService = new PharmacyMasterService(supplierRepository, medicineRepository, batchRepository);
        inventoryService = new PharmacyInventoryService(
            medicineRepository,
            supplierRepository,
            batchRepository,
            movementRepository,
            saleRepository,
            masterService
        );
        billingService = new PharmacyBillingService(
            saleRepository,
            saleItemRepository,
            ipAdvanceRepository,
            paymentRepository,
            medicineRepository,
            batchRepository,
            patientRepository,
            ipAdmissionRepository,
            medicationOrderRepository,
            roundNoteRepository,
            dischargeSummaryRepository,
            ipBillingService,
            inventoryService,
            masterService
        );
    }

    private MedicineMaster sampleMed() {
        MedicineMaster m = new MedicineMaster();
        m.setId(1L);
        m.setItemCode("MED-PCM");
        m.setName("Dolo 650");
        m.setGenericName("Paracetamol");
        m.setCategory("TABLET");
        m.setUnitName("TAB");
        m.setGstPercent(new BigDecimal("5.00"));
        m.setMrp(new BigDecimal("10.00"));
        m.setDefaultSaleRate(new BigDecimal("10.00"));
        m.setReorderLevel(20);
        m.setActive(true);
        return m;
    }

    @Test
    void receiveGrnCreatesBatchAndRejectsExpiredBatch() {
        MedicineMaster med = sampleMed();
        PharmacySupplier sup = new PharmacySupplier();
        sup.setId(2L);
        sup.setSupplierCode("SUP-1");
        sup.setName("MedLife");

        when(supplierRepository.findById(2L)).thenReturn(Optional.of(sup));
        when(medicineRepository.findById(1L)).thenReturn(Optional.of(med));
        when(batchRepository.save(any())).thenAnswer(inv -> {
            MedicineStockBatch b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });

        List<MedicineStockBatchResponse> res = inventoryService.receiveGrn(new PharmacyGrnRequest(
            2L,
            "INV-101",
            LocalDate.now(),
            "Opening stock",
            List.of(new PharmacyGrnRequest.Item(
                1L, "b-101", LocalDate.now().plusDays(180), 50,
                new BigDecimal("6.00"), new BigDecimal("10.00"), new BigDecimal("10.00"), new BigDecimal("5.00")
            ))
        ));

        assertEquals(1, res.size());
        assertEquals("B-101", res.get(0).batchNo());
        assertEquals(50, res.get(0).availableQty());
        verify(movementRepository, times(1)).save(any(MedicineStockMovement.class));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            inventoryService.receiveGrn(new PharmacyGrnRequest(
                2L,
                "INV-EXP",
                LocalDate.now(),
                null,
                List.of(new PharmacyGrnRequest.Item(
                    1L, "EXP-1", LocalDate.now().minusDays(1), 10,
                    BigDecimal.ONE, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ZERO
                ))
            ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createOpSaleAllocatesFefoAcrossBatchesAndCalculatesGst() {
        MedicineMaster med = sampleMed();

        MedicineStockBatch earlier = new MedicineStockBatch();
        earlier.setId(11L);
        earlier.setMedicine(med);
        earlier.setBatchNo("EARLY-A");
        earlier.setExpiryDate(LocalDate.now().plusDays(30));
        earlier.setAvailableQty(4);
        earlier.setSaleRate(new BigDecimal("10.00"));
        earlier.setGstPercent(new BigDecimal("5.00"));
        earlier.setActive(true);

        MedicineStockBatch later = new MedicineStockBatch();
        later.setId(12L);
        later.setMedicine(med);
        later.setBatchNo("LATER-B");
        later.setExpiryDate(LocalDate.now().plusDays(120));
        later.setAvailableQty(10);
        later.setSaleRate(new BigDecimal("10.00"));
        later.setGstPercent(new BigDecimal("5.00"));
        later.setActive(true);

        Patient opPatient = new Patient();
        opPatient.setId(5L);
        opPatient.setPmrn("PMRN-005");
        opPatient.setOpid("OP-005");
        opPatient.setFirstName("Kiran");
        opPatient.setLastName("Kumar");
        opPatient.setMobileNumber("9876543210");
        opPatient.setDoctor("Dr. Mehta");

        when(patientRepository.findById(5L)).thenReturn(Optional.of(opPatient));
        when(medicineRepository.findById(1L)).thenReturn(Optional.of(med));
        when(batchRepository.findFefoAvailableBatches(eq(1L), any(LocalDate.class)))
            .thenReturn(List.of(earlier, later));
        when(saleRepository.findMaxBillNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(saleRepository.existsByBillNo(anyString())).thenReturn(false);

        AtomicLong itemIds = new AtomicLong(100);
        when(saleRepository.save(any())).thenAnswer(inv -> {
            PharmacySale s = inv.getArgument(0);
            if (s.getId() == null) s.setId(500L);
            return s;
        });
        when(saleItemRepository.save(any())).thenAnswer(inv -> {
            PharmacySaleItem it = inv.getArgument(0);
            if (it.getId() == null) it.setId(itemIds.incrementAndGet());
            return it;
        });

        ResponseStatusException walkinEx = assertThrows(ResponseStatusException.class, () ->
            billingService.createSale(new PharmacySaleRequest(
                "WALKIN", null, null, null, null, "Walkin", null, null, LocalDate.now(),
                BigDecimal.ZERO, null, "CASH", null,
                List.of(new PharmacySaleRequest.Line(1L, null, 1, null, null))
            ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, walkinEx.getStatusCode());

        PharmacySaleResponse sale = billingService.createSale(new PharmacySaleRequest(
            "OP",
            5L,
            "PMRN-005",
            "OP-005",
            null,
            null,
            null,
            null,
            LocalDate.now(),
            new BigDecimal("3.00"),
            new BigDecimal("50.00"),
            "CASH",
            null,
            List.of(new PharmacySaleRequest.Line(1L, null, 6, null, null))
        ));

        assertEquals(0, earlier.getAvailableQty());
        assertEquals(8, later.getAvailableQty());
        assertEquals(2, sale.items().size());
        assertEquals("EARLY-A", sale.items().get(0).batchNo());
        assertEquals(4, sale.items().get(0).quantity());
        assertEquals("LATER-B", sale.items().get(1).batchNo());
        assertEquals(2, sale.items().get(1).quantity());
        // 6 * 10 = 60 gross; 5% GST = 3.00; discount = 3.00 -> net = 60.00; paid = 50.00 -> due = 10.00
        assertEquals(new BigDecimal("60.00"), sale.grossAmount());
        assertEquals(new BigDecimal("3.00"), sale.taxAmount());
        assertEquals(new BigDecimal("60.00"), sale.netAmount());
        assertEquals(new BigDecimal("10.00"), sale.dueAmount());
        assertEquals("PARTIAL", sale.status());
    }

    @Test
    void createIpSaleUsesSeparatePharmacyAdvanceAndReturnRestoresAdvanceAndStock() {
        MedicineMaster med = sampleMed();
        MedicineStockBatch batch = new MedicineStockBatch();
        batch.setId(21L);
        batch.setMedicine(med);
        batch.setBatchNo("IP-BATCH-1");
        batch.setExpiryDate(LocalDate.now().plusDays(180));
        batch.setAvailableQty(20);
        batch.setSaleRate(new BigDecimal("10.00"));
        batch.setGstPercent(new BigDecimal("0.00"));
        batch.setActive(true);

        Patient patient = new Patient();
        patient.setId(7L);
        patient.setPmrn("PMRN-007");
        patient.setOpid("OP-007");
        patient.setFirstName("Raju");
        patient.setLastName("Kumar");
        patient.setMobileNumber("9000011111");

        IpAdmission admission = new IpAdmission();
        admission.setId(55L);
        admission.setIpid("IP-2026-001");
        admission.setPmrn("PMRN-007");
        admission.setOpid("OP-007");
        admission.setDoctor("Dr. Arjun");
        admission.setWardName("ICU");
        admission.setBedNumber("ICU-01");
        admission.setStatus("ADMITTED");
        admission.setPatient(patient);

        PharmacyIpAdvance adv = new PharmacyIpAdvance();
        adv.setId(1L);
        adv.setReceiptNo("PHA-20261208-0001");
        adv.setIpAdmission(admission);
        adv.setIpid("IP-2026-001");
        adv.setPatient(patient);
        adv.setEntryType("ADVANCE");
        adv.setAmount(new BigDecimal("100.00"));
        adv.setPaymentMode("CASH");

        when(ipAdmissionRepository.findByIpidWithPatient("IP-2026-001")).thenReturn(Optional.of(admission));
        when(ipAdvanceRepository.findByIpidOrderByDesc("IP-2026-001")).thenReturn(List.of(adv));
        when(ipAdvanceRepository.findMaxReceiptNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(ipAdvanceRepository.existsByReceiptNo(anyString())).thenReturn(false);
        when(ipAdvanceRepository.save(any())).thenAnswer(inv -> {
            PharmacyIpAdvance savedAdv = inv.getArgument(0);
            if (savedAdv.getId() == null) savedAdv.setId(2L);
            return savedAdv;
        });
        when(medicineRepository.findById(1L)).thenReturn(Optional.of(med));
        when(batchRepository.findFefoAvailableBatches(eq(1L), any(LocalDate.class))).thenReturn(List.of(batch));
        when(saleRepository.findMaxBillNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(saleRepository.existsByBillNo(anyString())).thenReturn(false);
        when(paymentRepository.findMaxReceiptNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(paymentRepository.existsByReceiptNo(anyString())).thenReturn(false);
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PharmacyIpAdvanceResponse advRes = billingService.recordIpAdvance(new PharmacyIpAdvanceRequest(
            "IP-2026-001", new BigDecimal("100.00"), "CASH", "ADVANCE", null, "Initial deposit"
        ));
        assertEquals(new BigDecimal("100.00"), advRes.amount());
        assertEquals("ADVANCE", advRes.entryType());

        PharmacySale[] storedSale = new PharmacySale[1];
        PharmacySaleItem[] storedItem = new PharmacySaleItem[1];
        when(saleRepository.findByIpidOrderByDesc("IP-2026-001")).thenAnswer(inv ->
            storedSale[0] == null ? List.of() : List.of(storedSale[0])
        );
        when(saleRepository.save(any())).thenAnswer(inv -> {
            PharmacySale s = inv.getArgument(0);
            if (s.getId() == null) s.setId(600L);
            storedSale[0] = s;
            return s;
        });
        when(saleItemRepository.save(any())).thenAnswer(inv -> {
            PharmacySaleItem it = inv.getArgument(0);
            if (it.getId() == null) it.setId(700L);
            storedItem[0] = it;
            return it;
        });

        PharmacySaleResponse ipSale = billingService.createSale(new PharmacySaleRequest(
            "IP", null, null, null, "IP-2026-001", null, null, null, LocalDate.now(),
            BigDecimal.ZERO, new BigDecimal("20.00"), "UPI", null,
            List.of(new PharmacySaleRequest.Line(1L, null, 15, null, null)),
            new BigDecimal("100.00"), null
        ));

        verifyNoInteractions(ipBillingService);
        assertEquals("PARTIAL", ipSale.status());
        assertEquals(new BigDecimal("150.00"), ipSale.netAmount());
        assertEquals(new BigDecimal("100.00"), ipSale.advanceAdjusted());
        assertEquals(new BigDecimal("20.00"), ipSale.paidAmount());
        assertEquals(new BigDecimal("30.00"), ipSale.dueAmount());
        assertNull(ipSale.items().get(0).billedIpChargeId());
        assertEquals(5, batch.getAvailableQty());

        when(saleRepository.findById(600L)).thenReturn(Optional.of(storedSale[0]));
        when(saleItemRepository.findBySaleId(600L)).thenReturn(List.of(storedItem[0]));

        PharmacySaleResponse collected = billingService.collectPayment(
            600L, new PharmacyPaymentRequest(new BigDecimal("30.00"), "CASH", "Remaining IP balance")
        );
        assertEquals("PAID", collected.status());
        assertEquals(new BigDecimal("50.00"), collected.paidAmount());
        assertEquals(BigDecimal.ZERO.setScale(2), collected.dueAmount());

        PharmacySaleResponse returned = billingService.returnItems(600L, new PharmacyReturnRequest(
            "Full unused strip returned",
            List.of(new PharmacyReturnRequest.Item(700L, 15))
        ));

        assertEquals(20, batch.getAvailableQty());
        assertEquals("RETURNED", returned.status());
        assertEquals(BigDecimal.ZERO.setScale(2), returned.advanceAdjusted());
    }

    @Test
    void settleIpSummaryDuesAppliesAdvanceAndCashFifoAcrossBills() {
        Patient patient = new Patient();
        patient.setId(7L);
        patient.setPmrn("PMRN-007");
        patient.setFirstName("Raju");
        patient.setLastName("Kumar");

        IpAdmission admission = new IpAdmission();
        admission.setId(55L);
        admission.setIpid("IP-2026-002");
        admission.setPmrn("PMRN-007");
        admission.setDoctor("Dr. Arjun");
        admission.setWardName("Ward A");
        admission.setBedNumber("A-2");
        admission.setStatus("ADMITTED");
        admission.setPatient(patient);

        PharmacyIpAdvance adv = new PharmacyIpAdvance();
        adv.setId(1L);
        adv.setReceiptNo("PHA-20261208-0001");
        adv.setIpAdmission(admission);
        adv.setIpid("IP-2026-002");
        adv.setPatient(patient);
        adv.setEntryType("ADVANCE");
        adv.setAmount(new BigDecimal("80.00"));
        adv.setPaymentMode("CASH");

        PharmacySale bill1 = new PharmacySale();
        bill1.setId(101L);
        bill1.setBillNo("PHM-20261208-0001");
        bill1.setEncounterType("IP");
        bill1.setIpid("IP-2026-002");
        bill1.setBillDate(LocalDate.now());
        bill1.setGrossAmount(new BigDecimal("50.00"));
        bill1.setNetAmount(new BigDecimal("50.00"));
        bill1.setDueAmount(new BigDecimal("50.00"));
        bill1.setStatus("DUE");

        PharmacySale bill2 = new PharmacySale();
        bill2.setId(102L);
        bill2.setBillNo("PHM-20261208-0002");
        bill2.setEncounterType("IP");
        bill2.setIpid("IP-2026-002");
        bill2.setBillDate(LocalDate.now());
        bill2.setGrossAmount(new BigDecimal("100.00"));
        bill2.setNetAmount(new BigDecimal("100.00"));
        bill2.setDueAmount(new BigDecimal("100.00"));
        bill2.setStatus("DUE");

        when(ipAdmissionRepository.findByIpidWithPatient("IP-2026-002")).thenReturn(Optional.of(admission));
        when(ipAdvanceRepository.findByIpidOrderByDesc("IP-2026-002")).thenReturn(List.of(adv));
        when(saleRepository.findByIpidOrderByDesc("IP-2026-002")).thenReturn(List.of(bill2, bill1));
        when(saleRepository.findOpenDueByIpidOrderByAsc("IP-2026-002")).thenReturn(List.of(bill1, bill2));
        when(saleItemRepository.findBySaleIds(anyList())).thenReturn(List.of());
        when(paymentRepository.findByIpidOrderByDesc("IP-2026-002")).thenReturn(List.of());
        when(paymentRepository.findMaxReceiptNoByPrefix(anyString())).thenReturn(Optional.empty());
        when(paymentRepository.existsByReceiptNo(anyString())).thenReturn(false);
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(saleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PharmacyIpSummaryBillResponse summary = billingService.settleIpSummaryDues(new PharmacyIpSettleRequest(
            "IP-2026-002", true, new BigDecimal("70.00"), "UPI", "Final pharmacy settlement"
        ));

        assertEquals("PAID", bill1.getStatus());
        assertEquals(new BigDecimal("50.00"), bill1.getAdvanceAdjusted());
        assertEquals("PAID", bill2.getStatus());
        assertEquals(new BigDecimal("30.00"), bill2.getAdvanceAdjusted());
        assertEquals(new BigDecimal("70.00"), bill2.getPaidAmount());
        assertEquals(BigDecimal.ZERO.setScale(2), summary.totalDueBalance());
        assertEquals(BigDecimal.ZERO.setScale(2), summary.availableAdvanceBalance());
    }

    @Test
    void setDischargePharmacyClearedUpdatesDraftSummary() {
        IpAdmission adm = new IpAdmission();
        adm.setId(55L);
        adm.setIpid("IP-2026-001");
        adm.setPmrn("PMRN-007");
        adm.setStatus("ADMITTED");
        adm.setWardName("Ward A");
        adm.setBedNumber("A-1");
        adm.setDoctor("Dr. Rao");
        Patient p = new Patient();
        p.setFirstName("Sita");
        p.setLastName("Devi");
        adm.setPatient(p);

        IpDischargeSummary ds = new IpDischargeSummary();
        ds.setSummaryCode("DS-001");
        ds.setStatus("DRAFT");
        ds.setIpid("IP-2026-001");
        ds.setIpAdmission(adm);
        ds.setPharmacyCleared(false);

        when(dischargeSummaryRepository.findByIpidWithAdmission("IP-2026-001")).thenReturn(Optional.of(ds));
        when(ipAdmissionRepository.findByIpidWithPatient("IP-2026-001")).thenReturn(Optional.of(adm));
        when(medicationOrderRepository.search("IP-2026-001", null, null)).thenReturn(List.of());
        when(roundNoteRepository.search("IP-2026-001", null)).thenReturn(List.of());
        when(saleRepository.findByIpidOrderByDesc("IP-2026-001")).thenReturn(List.of());
        when(ipAdvanceRepository.findByIpidOrderByDesc("IP-2026-001")).thenReturn(List.of());
        when(paymentRepository.findByIpidOrderByDesc("IP-2026-001")).thenReturn(List.of());

        PharmacyIpContextResponse ctx = billingService.setDischargePharmacyCleared("IP-2026-001", true);
        assertTrue(ds.isPharmacyCleared());
        assertTrue(ctx.pharmacyCleared());
    }
}
