package com.hospital.management.service;

import com.hospital.management.dto.IpAdvanceRequest;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpFinalBillPaymentRequest;
import com.hospital.management.dto.IpFinalizeBillRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.OpBillPaymentRequest;
import com.hospital.management.dto.OpBillRequest;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.ServiceMasterRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpPayment;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpAdvanceRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpPaymentRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServicesTest {

    @Mock private ServiceCategoryRepository categoryRepository;
    @Mock private ServiceMasterRepository serviceRepository;
    @Mock private LabTestRepository labTestRepository;
    @Mock private OpBillRepository opBillRepository;
    @Mock private OpBillItemRepository opBillItemRepository;
    @Mock private OpPaymentRepository opPaymentRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private OpConsultationRepository consultationRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpChargeRepository ipChargeRepository;
    @Mock private IpAdvanceRepository ipAdvanceRepository;
    @Mock private IpFinalBillRepository ipFinalBillRepository;

    private ServiceMasterService serviceMasterService;
    private OpBillingService opBillingService;
    private IpBillingService ipBillingService;

    @BeforeEach
    void setUp() {
        serviceMasterService = new ServiceMasterService(categoryRepository, serviceRepository, labTestRepository);
        opBillingService = new OpBillingService(
            opBillRepository, opBillItemRepository, opPaymentRepository,
            patientRepository, consultationRepository, serviceRepository
        );
        ipBillingService = new IpBillingService(
            admissionRepository, ipChargeRepository, ipAdvanceRepository, ipFinalBillRepository, serviceRepository
        );
    }

    @Test
    void serviceMasterSyncsLabTestsAndRejectsDuplicateCodes() {
        when(serviceRepository.existsByCodeIgnoreCase("PROC-ECG")).thenReturn(true);
        ResponseStatusException dupEx = assertThrows(ResponseStatusException.class, () ->
            serviceMasterService.create(new ServiceMasterRequest(
                "proc-ecg", "ECG", 1L, null, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ZERO, "Cash", true
            ))
        );
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatusCode());

        ServiceCategory labCat = new ServiceCategory();
        labCat.setId(2L);
        labCat.setCode("LAB");
        labCat.setName("Laboratory");

        LabTest cbc = new LabTest();
        cbc.setId(5L);
        cbc.setTestCode("HEM001");
        cbc.setTestName("Complete Blood Count (CBC)");
        cbc.setTestPrice(new BigDecimal("350.00"));
        cbc.setActive(true);

        when(categoryRepository.findByCodeIgnoreCase("LAB")).thenReturn(Optional.of(labCat));
        when(labTestRepository.findAll()).thenReturn(List.of(cbc));
        when(serviceRepository.findByLabTestId(5L)).thenReturn(Optional.empty());
        when(serviceRepository.existsByCodeIgnoreCase("LAB-HEM001")).thenReturn(false);
        when(serviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        int created = serviceMasterService.syncLabTestsToServices();
        assertEquals(1, created);
    }

    @Test
    void opBillingCalculatesPartialDueAndCollectsBalancePayment() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-1");
        p.setTitle("Mr");
        p.setFirstName("Aarav");
        p.setLastName("Sharma");
        p.setAge(30);
        p.setAgeUnit("Y");
        p.setGender("Male");

        OpConsultation visit = new OpConsultation();
        visit.setId(2L);
        visit.setOpid("OP-1");

        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        when(consultationRepository.findByOpid("OP-1")).thenReturn(Optional.of(visit));
        when(opBillRepository.findMaxBillNoByPrefix(any())).thenReturn(Optional.empty());
        when(opPaymentRepository.findMaxReceiptNoByPrefix(any())).thenReturn(Optional.empty());
        when(opBillRepository.save(any())).thenAnswer(inv -> {
            OpBill b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });
        when(opBillItemRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(opPaymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OpBillResponse res = opBillingService.createBill(new OpBillRequest(
            1L, "OP-1", new BigDecimal("50.00"), BigDecimal.ZERO, new BigDecimal("200.00"),
            "CASH", null, "Partial",
            List.of(new OpBillRequest.OpBillItemRequest(
                null, "CBC Test", "LAB-HEM001", "Laboratory", 1, new BigDecimal("350.00"), BigDecimal.ZERO, 5L
            ))
        ));

        assertEquals(new BigDecimal("300.00"), res.netAmount());
        assertEquals(new BigDecimal("200.00"), res.paidAmount());
        assertEquals(new BigDecimal("100.00"), res.dueAmount());
        assertEquals("PARTIAL", res.status());
        assertEquals(1, res.payments().size());

        OpBill stored = new OpBill();
        stored.setId(10L);
        stored.setBillNo(res.billNo());
        stored.setPatient(p);
        stored.setPmrn("PMRN-1");
        stored.setOpid("OP-1");
        stored.setNetAmount(new BigDecimal("300.00"));
        stored.setPaidAmount(new BigDecimal("200.00"));
        stored.setDueAmount(new BigDecimal("100.00"));
        stored.setStatus("PARTIAL");

        when(opBillRepository.findDetailedById(10L)).thenReturn(Optional.of(stored));
        when(opBillItemRepository.findByOpBillIdOrdered(10L)).thenReturn(List.of());
        when(opPaymentRepository.findByOpBillIdOrderByIdAsc(10L)).thenReturn(List.of());

        OpBillResponse settled = opBillingService.collectPayment(
            10L, new OpBillPaymentRequest(new BigDecimal("100.00"), "UPI", "UPI123", "Full settlement")
        );
        assertEquals("PAID", settled.status());
        assertEquals(0, settled.dueAmount().compareTo(BigDecimal.ZERO));
    }

    @Test
    void ipBillingFinalizesUnbilledChargesAgainstAdvances() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-1");
        p.setTitle("Mrs");
        p.setFirstName("Priya");
        p.setLastName("Nair");

        IpAdmission adm = new IpAdmission();
        adm.setId(20L);
        adm.setIpid("IP-20");
        adm.setPmrn("PMRN-1");
        adm.setPatient(p);
        adm.setStatus("ADMITTED");
        adm.setWardName("ICU Ward");
        adm.setBedNumber("ICU-01");
        adm.setBedType("ICU");

        IpCharge c1 = new IpCharge();
        c1.setId(101L);
        c1.setIpAdmission(adm);
        c1.setIpid("IP-20");
        c1.setPatient(p);
        c1.setDescription("ICU Bed Charge");
        c1.setQuantity(1);
        c1.setUnitPrice(new BigDecimal("4000.00"));
        c1.setNetAmount(new BigDecimal("4000.00"));
        c1.setChargeDate(LocalDateTime.now());

        IpAdvance adv = new IpAdvance();
        adv.setId(201L);
        adv.setReceiptNo("IPA-202612020001");
        adv.setIpAdmission(adm);
        adv.setIpid("IP-20");
        adv.setPatient(p);
        adv.setAmount(new BigDecimal("2500.00"));
        adv.setEntryType("ADVANCE");
        adv.setReceivedAt(LocalDateTime.now());

        when(admissionRepository.findById(20L)).thenReturn(Optional.of(adm));
        when(ipChargeRepository.findActiveUnbilledByAdmissionId(20L)).thenReturn(List.of(c1));
        when(ipAdvanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(20L)).thenReturn(List.of(adv));
        when(ipFinalBillRepository.findByIpAdmissionIdOrderByIdDesc(20L)).thenReturn(List.of());
        when(ipFinalBillRepository.findMaxBillNoByPrefix(any())).thenReturn(Optional.empty());
        when(ipAdvanceRepository.findMaxReceiptNoByPrefix(any())).thenReturn(Optional.empty());
        when(ipFinalBillRepository.save(any())).thenAnswer(inv -> {
            IpFinalBill b = inv.getArgument(0);
            b.setId(301L);
            return b;
        });
        when(ipChargeRepository.findByAdmissionIdOrdered(20L)).thenReturn(List.of(c1));

        IpBillingLedgerResponse ledger = ipBillingService.finalizeBill(
            new IpFinalizeBillRequest(
                20L, new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("1000.00"), "CASH", null, "Discharge"
            )
        );

        assertEquals(301L, c1.getFinalBillId());
        verify(ipFinalBillRepository).save(argThat(b ->
            b.getNetAmount().compareTo(new BigDecimal("3500.00")) == 0
                && b.getAdvanceAdjusted().compareTo(new BigDecimal("2500.00")) == 0
                && b.getBalancePaid().compareTo(new BigDecimal("1000.00")) == 0
                && b.getDueAmount().compareTo(BigDecimal.ZERO) == 0
                && "SETTLED".equals(b.getStatus())
                && "CASH".equals(b.getPaymentMode())
        ));
        assertNotNull(ledger);
    }

    @Test
    void ipBillingCollectsDueSupportsInsuranceSplitAndVoidsFinalBill() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-1");
        p.setTitle("Mr");
        p.setFirstName("Kiran");
        p.setLastName("Kumar");

        IpAdmission adm = new IpAdmission();
        adm.setId(21L);
        adm.setIpid("IP-21");
        adm.setPmrn("PMRN-1");
        adm.setPatient(p);
        adm.setStatus("ADMITTED");
        adm.setFeeType("INSURANCE");

        IpCharge c1 = new IpCharge();
        c1.setId(102L);
        c1.setIpAdmission(adm);
        c1.setIpid("IP-21");
        c1.setPatient(p);
        c1.setDescription("ICU Surgery Package");
        c1.setQuantity(1);
        c1.setUnitPrice(new BigDecimal("5000.00"));
        c1.setNetAmount(new BigDecimal("5000.00"));
        c1.setFinalBillId(302L);
        c1.setChargeDate(LocalDateTime.now());

        IpAdvance adv = new IpAdvance();
        adv.setId(202L);
        adv.setReceiptNo("IPA-202612100001");
        adv.setIpAdmission(adm);
        adv.setIpid("IP-21");
        adv.setPatient(p);
        adv.setAmount(new BigDecimal("1000.00"));
        adv.setEntryType("ADVANCE");
        adv.setReceivedAt(LocalDateTime.now());

        IpFinalBill bill = new IpFinalBill();
        bill.setId(302L);
        bill.setBillNo("IPB-202612100001");
        bill.setIpAdmission(adm);
        bill.setIpid("IP-21");
        bill.setPatient(p);
        bill.setGrossAmount(new BigDecimal("5000.00"));
        bill.setDiscountAmount(new BigDecimal("200.00"));
        bill.setCharityAmount(BigDecimal.ZERO);
        bill.setNetAmount(new BigDecimal("4800.00"));
        bill.setSponsorAmount(new BigDecimal("3000.00"));
        bill.setAdvanceAdjusted(new BigDecimal("1000.00"));
        bill.setBalancePaid(BigDecimal.ZERO);
        bill.setDueAmount(new BigDecimal("800.00"));
        bill.setFeeType("INSURANCE");
        bill.setStatus("PARTIAL");

        when(admissionRepository.findById(21L)).thenReturn(Optional.of(adm));
        when(ipAdvanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(21L)).thenReturn(List.of(adv));
        when(ipFinalBillRepository.findByIpAdmissionIdOrderByIdDesc(21L)).thenReturn(List.of(bill));

        ResponseStatusException refundEx = assertThrows(ResponseStatusException.class, () ->
            ipBillingService.recordAdvance(
                new IpAdvanceRequest(21L, new BigDecimal("100.00"), "CASH", "REFUND", null, "Invalid refund")
            )
        );
        assertEquals(HttpStatus.BAD_REQUEST, refundEx.getStatusCode());

        when(ipFinalBillRepository.findDetailedById(302L)).thenReturn(Optional.of(bill));
        when(ipAdvanceRepository.findMaxReceiptNoByPrefix(any())).thenReturn(Optional.empty());
        when(ipChargeRepository.findByAdmissionIdOrdered(21L)).thenReturn(List.of(c1));

        IpAdvance settlement = new IpAdvance();
        settlement.setId(203L);
        settlement.setReceiptNo("IPA-202612100002");
        settlement.setIpAdmission(adm);
        settlement.setIpid("IP-21");
        settlement.setPatient(p);
        settlement.setFinalBillId(302L);
        settlement.setAmount(new BigDecimal("800.00"));
        settlement.setEntryType("SETTLEMENT");
        settlement.setPaymentMode("UPI");
        settlement.setReceivedAt(LocalDateTime.now());

        when(ipAdvanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(21L))
            .thenReturn(List.of(adv, settlement));

        IpBillingLedgerResponse updated = ipBillingService.collectFinalBillPayment(
            302L, new IpFinalBillPaymentRequest(new BigDecimal("800.00"), "UPI", "UTR99", "Settled")
        );

        assertEquals("SETTLED", bill.getStatus());
        assertEquals("UPI", bill.getPaymentMode());
        assertEquals(0, bill.getDueAmount().compareTo(BigDecimal.ZERO));
        assertEquals(0, updated.totalBillDiscounts().compareTo(new BigDecimal("200.00")));
        assertEquals(0, updated.totalBillSponsor().compareTo(new BigDecimal("3000.00")));
        assertEquals(0, updated.availableAdvance().compareTo(BigDecimal.ZERO));
        assertEquals(0, updated.estimatedNetDue().compareTo(BigDecimal.ZERO));
        assertEquals(0, updated.totalFinalBillDue().compareTo(BigDecimal.ZERO));

        when(ipChargeRepository.findByFinalBillIdOrdered(302L)).thenReturn(List.of(c1));
        ipBillingService.cancelFinalBill(302L);
        assertEquals("CANCELLED", bill.getStatus());
        assertNull(c1.getFinalBillId());
        assertTrue(settlement.isCancelled());
    }

    @Test
    void opAndIpBillingAutoQueueBilledLabTestsToLaboratoryWorklists() {
        LabOrderService labOrderService = mock(LabOrderService.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<LabOrderService> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(labOrderService);
        opBillingService.setLabOrderServiceProvider(provider);
        ipBillingService.setLabOrderServiceProvider(provider);

        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-1");
        p.setTitle("Mr");
        p.setFirstName("Aarav");
        p.setLastName("Sharma");

        OpConsultation visit = new OpConsultation();
        visit.setId(2L);
        visit.setOpid("OP-1");
        visit.setDoctor("Dr. Rao");

        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        when(consultationRepository.findByOpid("OP-1")).thenReturn(Optional.of(visit));
        when(opBillRepository.findMaxBillNoByPrefix(any())).thenReturn(Optional.empty());
        when(opPaymentRepository.findMaxReceiptNoByPrefix(any())).thenReturn(Optional.empty());
        when(opBillRepository.save(any())).thenAnswer(inv -> {
            OpBill b = inv.getArgument(0);
            b.setId(15L);
            return b;
        });
        when(opBillItemRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        when(opPaymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OpBillResponse billRes = opBillingService.createBill(new OpBillRequest(
            1L, "OP-1", BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("350.00"),
            "CASH", null, "Lab bill",
            List.of(new OpBillRequest.OpBillItemRequest(
                null, "CBC", "LAB-HEM001", "Laboratory", 1, new BigDecimal("350.00"), BigDecimal.ZERO, 5L
            ))
        ));

        verify(labOrderService).createOrder(argThat(req ->
            "OP".equals(req.encounterType())
                && "BILLED".equals(req.billingStatus())
                && billRes.billNo().equals(req.billRefNo())
                && "Dr. Rao".equals(req.orderingDoctor())
                && "ROUTINE".equals(req.priority())
                && Boolean.FALSE.equals(req.postChargeToIp())
                && List.of(5L).equals(req.testIds())
        ));

        IpAdmission adm = new IpAdmission();
        adm.setId(20L);
        adm.setIpid("IP-20");
        adm.setOpid("OP-1");
        adm.setPmrn("PMRN-1");
        adm.setPatient(p);
        adm.setStatus("ADMITTED");
        adm.setDoctor("Dr. Mehta");
        adm.setWardName("General");
        adm.setBedNumber("G-01");
        adm.setBedType("GENERAL");

        when(admissionRepository.findById(20L)).thenReturn(Optional.of(adm));
        when(ipChargeRepository.save(any())).thenAnswer(inv -> {
            IpCharge chg = inv.getArgument(0);
            chg.setId(501L);
            return chg;
        });
        when(ipChargeRepository.findByAdmissionIdOrdered(20L)).thenReturn(List.of());
        when(ipAdvanceRepository.findByIpAdmissionIdOrderByReceivedAtDescIdDesc(20L)).thenReturn(List.of());
        when(ipFinalBillRepository.findByIpAdmissionIdOrderByIdDesc(20L)).thenReturn(List.of());

        ipBillingService.postCharge(new IpChargeRequest(
            20L, null, "Complete Blood Count", "LAB-HEM001", "Laboratory",
            1, new BigDecimal("350.00"), BigDecimal.ZERO, "LAB", 5L, "STAT"
        ));

        verify(labOrderService).createOrder(argThat(req ->
            "IP".equals(req.encounterType())
                && "BILLED".equals(req.billingStatus())
                && "CHG-501".equals(req.billRefNo())
                && "STAT".equals(req.priority())
                && "Dr. Mehta".equals(req.orderingDoctor())
                && Boolean.FALSE.equals(req.postChargeToIp())
                && List.of(5L).equals(req.testIds())
        ));
    }
}
