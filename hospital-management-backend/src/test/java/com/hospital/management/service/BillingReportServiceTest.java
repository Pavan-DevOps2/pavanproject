package com.hospital.management.service;

import com.hospital.management.dto.IpBillingReportResponse;
import com.hospital.management.dto.OpBillingReportResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdvanceRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.OpBillItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillingReportServiceTest {

    @Mock private OpBillItemRepository opBillItemRepository;
    @Mock private IpChargeRepository ipChargeRepository;
    @Mock private IpAdvanceRepository ipAdvanceRepository;
    @Mock private IpFinalBillRepository ipFinalBillRepository;
    @Mock private LabTestRepository labTestRepository;

    private BillingReportService service;

    @BeforeEach
    void setUp() {
        service = new BillingReportService(
            opBillItemRepository,
            ipChargeRepository,
            ipAdvanceRepository,
            ipFinalBillRepository,
            labTestRepository
        );
    }

    @Test
    void opBillingReportDeduplicatesBillTotalsAndFiltersByLabDepartmentAndInvestigation() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-100");
        p.setTitle("Mr");
        p.setFirstName("Rohan");
        p.setLastName("Verma");
        p.setGender("Male");
        p.setCity("Hyderabad");

        OpConsultation visit = new OpConsultation();
        visit.setId(10L);
        visit.setOpid("OP-100");
        visit.setSpecialization("GENERAL MEDICINE");
        visit.setDoctor("Dr. Rao");
        visit.setPatientType("General");
        visit.setUnitName("Unit I");
        visit.setFeeType("Paid");
        visit.setCaseType("New");
        visit.setDataSource("ACTUAL");

        LabDepartment hem = new LabDepartment();
        hem.setId(2L);
        hem.setCode("HEM");
        hem.setName("Hematology");

        LabTest cbc = new LabTest();
        cbc.setId(5L);
        cbc.setTestCode("HEM001");
        cbc.setTestName("Complete Blood Count");
        cbc.setDepartment(hem);

        ServiceCategory labCat = new ServiceCategory();
        labCat.setCode("LAB");
        labCat.setName("Laboratory");

        ServiceMaster cbcSvc = new ServiceMaster();
        cbcSvc.setId(50L);
        cbcSvc.setCode("LAB-HEM001");
        cbcSvc.setName("Complete Blood Count");
        cbcSvc.setCategory(labCat);
        cbcSvc.setLabTest(cbc);

        OpBill bill = new OpBill();
        bill.setId(200L);
        bill.setBillNo("OPB-202612020001");
        bill.setBillDate(LocalDate.of(2026, 12, 2));
        bill.setPatient(p);
        bill.setPmrn("PMRN-100");
        bill.setConsultation(visit);
        bill.setOpid("OP-100");
        bill.setGrossAmount(new BigDecimal("800.00"));
        bill.setNetAmount(new BigDecimal("800.00"));
        bill.setPaidAmount(new BigDecimal("500.00"));
        bill.setDueAmount(new BigDecimal("300.00"));
        bill.setPaymentMode("UPI");
        bill.setStatus("PARTIAL");

        OpBillItem item1 = new OpBillItem();
        item1.setId(1001L);
        item1.setOpBill(bill);
        item1.setService(cbcSvc);
        item1.setItemCode("LAB-HEM001");
        item1.setItemName("Complete Blood Count");
        item1.setCategoryName("Laboratory");
        item1.setQuantity(1);
        item1.setUnitPrice(new BigDecimal("350.00"));
        item1.setNetAmount(new BigDecimal("350.00"));
        item1.setLabTestId(5L);

        OpBillItem item2 = new OpBillItem();
        item2.setId(1002L);
        item2.setOpBill(bill);
        item2.setItemCode("RAD-XRAY");
        item2.setItemName("Digital X-Ray Chest");
        item2.setCategoryName("Radiology & Imaging");
        item2.setQuantity(1);
        item2.setUnitPrice(new BigDecimal("450.00"));
        item2.setNetAmount(new BigDecimal("450.00"));

        when(labTestRepository.findAllWithDepartment()).thenReturn(List.of(cbc));
        when(opBillItemRepository.findForBillingReport(any(), any())).thenReturn(List.of(item1, item2));

        OpBillingReportResponse full = service.getOpBillingReport(
            null, null, null, null, null, null, null,
            null, null, null, null, null, null, null, null, null, null, null, null, null, null, "category"
        );

        assertEquals(1, full.activeBills());
        assertEquals(2, full.totalLineItems());
        assertEquals(0, new BigDecimal("800.00").compareTo(full.itemsNetAmount()));
        assertEquals(0, new BigDecimal("500.00").compareTo(full.totalPaidAmount()));
        assertEquals(0, new BigDecimal("300.00").compareTo(full.totalDueAmount()));
        assertEquals(2, full.breakdown().size());

        OpBillingReportResponse hemOnly = service.getOpBillingReport(
            null, null, null, null, "UPI", null, "Hematology",
            null, null, "Blood Count", "GENERAL MEDICINE", "Dr. Rao", null, null, null, null,
            "Male", "ACTUAL", "Hyderabad", true, true, "labDepartment"
        );

        assertEquals(1, hemOnly.totalLineItems());
        assertEquals(0, new BigDecimal("350.00").compareTo(hemOnly.itemsNetAmount()));
        assertEquals("Hematology", hemOnly.breakdown().get(0).label());
    }

    @Test
    void ipBillingReportAggregatesChargesAdvancesAndFinalBills() {
        Patient p = new Patient();
        p.setId(1L);
        p.setPmrn("PMRN-1");
        p.setTitle("Mrs");
        p.setFirstName("Priya");
        p.setLastName("Nair");
        p.setGender("Female");

        IpAdmission adm = new IpAdmission();
        adm.setId(20L);
        adm.setIpid("IP-20");
        adm.setOpid("OP-20");
        adm.setPmrn("PMRN-1");
        adm.setPatient(p);
        adm.setStatus("DISCHARGED");
        adm.setSpecialization("GENERAL SURGERY");
        adm.setSubDepartment("LAPAROSCOPY");
        adm.setDoctor("Dr. Mehta");
        adm.setWardName("ICU Ward");
        adm.setBedNumber("ICU-01");
        adm.setBedType("ICU");
        adm.setAdmissionType("EMERGENCY");
        adm.setPatientType("General");

        LabDepartment bio = new LabDepartment();
        bio.setId(3L);
        bio.setCode("BIO");
        bio.setName("Clinical Biochemistry");

        LabTest lft = new LabTest();
        lft.setId(8L);
        lft.setTestCode("BIO001");
        lft.setTestName("Liver Function Test");
        lft.setDepartment(bio);

        IpCharge c1 = new IpCharge();
        c1.setId(301L);
        c1.setIpAdmission(adm);
        c1.setPatient(p);
        c1.setIpid("IP-20");
        c1.setChargeDate(LocalDateTime.of(2026, 12, 2, 10, 0));
        c1.setItemCode("LAB-BIO001");
        c1.setDescription("Liver Function Test");
        c1.setCategoryName("Laboratory");
        c1.setSourceType("LAB");
        c1.setLabTestId(8L);
        c1.setQuantity(1);
        c1.setUnitPrice(new BigDecimal("600.00"));
        c1.setNetAmount(new BigDecimal("600.00"));
        c1.setFinalBillId(901L);

        IpCharge c2 = new IpCharge();
        c2.setId(302L);
        c2.setIpAdmission(adm);
        c2.setPatient(p);
        c2.setIpid("IP-20");
        c2.setChargeDate(LocalDateTime.of(2026, 12, 2, 11, 0));
        c2.setItemCode("BED-ICU");
        c2.setDescription("ICU Bed Charge");
        c2.setCategoryName("Ward & Bed Charges");
        c2.setSourceType("BED_RENT");
        c2.setQuantity(1);
        c2.setUnitPrice(new BigDecimal("4000.00"));
        c2.setNetAmount(new BigDecimal("4000.00"));

        IpAdvance adv = new IpAdvance();
        adv.setId(401L);
        adv.setReceiptNo("IPA-1");
        adv.setIpAdmission(adm);
        adv.setPatient(p);
        adv.setIpid("IP-20");
        adv.setEntryType("ADVANCE");
        adv.setPaymentMode("CARD");
        adv.setAmount(new BigDecimal("3000.00"));
        adv.setReceivedAt(LocalDateTime.of(2026, 12, 2, 9, 0));

        IpFinalBill fb = new IpFinalBill();
        fb.setId(901L);
        fb.setBillNo("IPF-1");
        fb.setIpAdmission(adm);
        fb.setPatient(p);
        fb.setIpid("IP-20");
        fb.setBillDate(LocalDate.of(2026, 12, 2));
        fb.setGrossAmount(new BigDecimal("4600.00"));
        fb.setNetAmount(new BigDecimal("4600.00"));
        fb.setAdvanceAdjusted(new BigDecimal("3000.00"));
        fb.setBalancePaid(new BigDecimal("1000.00"));
        fb.setDueAmount(new BigDecimal("600.00"));
        fb.setStatus("FINALIZED");

        when(labTestRepository.findAllWithDepartment()).thenReturn(List.of(lft));
        when(ipChargeRepository.findForBillingReport(any(), any())).thenReturn(List.of(c1, c2));
        when(ipAdvanceRepository.findForBillingReport(any(), any())).thenReturn(List.of(adv));
        when(ipFinalBillRepository.findForBillingReport(any(), any())).thenReturn(List.of(fb));

        IpBillingReportResponse res = service.getIpBillingReport(
            "CHARGES", null, null, null, "GENERAL SURGERY", "LAPAROSCOPY", "Dr. Mehta",
            "ICU Ward", "ICU", "DISCHARGED", "EMERGENCY", null, null, null, "Female", null,
            null, "Clinical Biochemistry", null, null, null, "LAB", "FINALIZED",
            null, null, null, true, false, null, "labDepartment"
        );

        assertEquals(1, res.activeChargeRows());
        assertEquals(0, new BigDecimal("600.00").compareTo(res.labChargesNet()));
        assertEquals(0, new BigDecimal("3000.00").compareTo(res.netAdvanceHeld()));
        assertEquals(0, new BigDecimal("600.00").compareTo(res.finalBillDue()));
        assertEquals("Clinical Biochemistry", res.breakdown().get(0).label());
    }
}
