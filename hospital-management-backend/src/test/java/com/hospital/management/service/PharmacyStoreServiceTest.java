package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MedicineMasterRequest;
import com.hospital.management.dto.MedicineMasterResponse;
import com.hospital.management.dto.PharmacyStoreDtos.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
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
class PharmacyStoreServiceTest {

    @Mock private PharmacyStoreLocationRepository locationRepository;
    @Mock private MedicineMasterRepository medicineRepository;
    @Mock private MedicineStockBatchRepository batchRepository;
    @Mock private MedicineStockMovementRepository movementRepository;
    @Mock private PharmacyParLevelRepository parLevelRepository;
    @Mock private PharmacyIndentRepository indentRepository;
    @Mock private PharmacyIssueRepository issueRepository;
    @Mock private PharmacyStoreConsumptionRepository consumptionRepository;
    @Mock private PharmacySupplierRepository supplierRepository;
    @Mock private PharmacyPurchaseOrderRepository poRepository;
    @Mock private PharmacyGrnRepository grnRepository;
    @Mock private PharmacyMasterService masterService;
    @Mock private IpWardRepository wardRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private ObjectProvider<IpBillingService> billingServiceProvider;

    private PharmacyStoreService service;

    @BeforeEach
    void setUp() {
        service = new PharmacyStoreService(
            locationRepository,
            medicineRepository,
            batchRepository,
            movementRepository,
            parLevelRepository,
            indentRepository,
            issueRepository,
            consumptionRepository,
            supplierRepository,
            poRepository,
            grnRepository,
            masterService,
            wardRepository,
            admissionRepository,
            billingServiceProvider
        );
    }

    private PharmacyStoreLocation mainStore() {
        PharmacyStoreLocation l = new PharmacyStoreLocation();
        l.setId(1L);
        l.setStoreCode("PHARM-MAIN");
        l.setStoreName("Main Pharmacy Store");
        l.setStoreType("MAIN_PHARMACY");
        l.setAllowDirectGrn(true);
        l.setAllowIndent(false);
        l.setActive(true);
        return l;
    }

    private MedicineMaster med() {
        MedicineMaster m = new MedicineMaster();
        m.setId(10L);
        m.setItemCode("MED-DOLO");
        m.setName("Dolo 650");
        m.setCategory("TABLET");
        m.setUnitName("TAB");
        m.setGstPercent(new BigDecimal("5.00"));
        m.setMrp(new BigDecimal("3.00"));
        m.setDefaultSaleRate(new BigDecimal("2.80"));
        m.setActive(true);
        return m;
    }

    private PharmacySupplier supplier() {
        PharmacySupplier s = new PharmacySupplier();
        s.setId(5L);
        s.setSupplierCode("SUP-MEDLIFE");
        s.setName("MedLife Pharma");
        s.setActive(true);
        return s;
    }

    @Test
    void createPurchaseOrderAndReceiveGrnUpdatesBatchAndPoStatus() {
        PharmacyStoreLocation main = mainStore();
        MedicineMaster dolo = med();
        PharmacySupplier sup = supplier();

        when(supplierRepository.findById(5L)).thenReturn(Optional.of(sup));
        when(locationRepository.findById(1L)).thenReturn(Optional.of(main));
        when(medicineRepository.findById(10L)).thenReturn(Optional.of(dolo));
        when(poRepository.findMaxPoNoByPrefix(any())).thenReturn(Optional.empty());
        when(poRepository.existsByPoNoIgnoreCase(any())).thenReturn(false);
        when(poRepository.save(any(PharmacyPurchaseOrder.class))).thenAnswer(inv -> {
            PharmacyPurchaseOrder po = inv.getArgument(0);
            if (po.getId() == null) po.setId(20L);
            if (!po.getItems().isEmpty() && po.getItems().get(0).getId() == null) {
                po.getItems().get(0).setId(201L);
            }
            return po;
        });

        PharmacyPurchaseOrderResponse poRes = service.createPurchaseOrder(new PharmacyPurchaseOrderRequest(
            5L, 1L, LocalDate.now(), LocalDate.now().plusDays(3), "APPROVED", "Monthly stock",
            List.of(new PharmacyPurchaseOrderItemRequest(10L, 100, new BigDecimal("1.50"), new BigDecimal("5.00")))
        ));

        assertEquals(20L, poRes.id());
        assertEquals("APPROVED", poRes.status());
        assertEquals(new BigDecimal("157.50"), poRes.totalAmount());
        assertEquals(new BigDecimal("7.50"), poRes.gstAmount());

        PharmacyPurchaseOrder savedPo = new PharmacyPurchaseOrder();
        savedPo.setId(20L);
        savedPo.setPoNo(poRes.poNo());
        savedPo.setSupplier(sup);
        savedPo.setStoreLocation(main);
        savedPo.setStatus("APPROVED");
        PharmacyPurchaseOrderItem poItem = new PharmacyPurchaseOrderItem();
        poItem.setId(201L);
        poItem.setPurchaseOrder(savedPo);
        poItem.setMedicine(dolo);
        poItem.setOrderedQty(100);
        poItem.setReceivedQty(0);
        savedPo.getItems().add(poItem);

        when(poRepository.findByIdDetailed(20L)).thenReturn(Optional.of(savedPo));
        when(grnRepository.findMaxGrnNoByPrefix(any())).thenReturn(Optional.empty());
        when(grnRepository.existsByGrnNoIgnoreCase(any())).thenReturn(false);
        when(batchRepository.save(any(MedicineStockBatch.class))).thenAnswer(inv -> {
            MedicineStockBatch b = inv.getArgument(0);
            b.setId(300L);
            return b;
        });
        when(grnRepository.save(any(PharmacyGrn.class))).thenAnswer(inv -> {
            PharmacyGrn g = inv.getArgument(0);
            g.setId(77L);
            return g;
        });

        PharmacyGrnResponse grnRes = service.receiveGrn(new PharmacyGrnRecordRequest(
            20L, 5L, 1L, "INV-889", LocalDate.now(), LocalDate.now(), "Received",
            List.of(new PharmacyGrnRecordItemRequest(
                10L, 201L, "dolo-99", LocalDate.now().plusMonths(12), 100, 10,
                new BigDecimal("1.50"), new BigDecimal("3.00"), new BigDecimal("2.80"), new BigDecimal("5.00")
            )),
            "invoice.pdf", "application/pdf", 120L, "data:application/pdf;base64,JVBERi0xLjQ="
        ));

        assertEquals(77L, grnRes.id());
        assertEquals(new BigDecimal("157.50"), grnRes.totalAmount());
        assertTrue(grnRes.hasInvoiceFile());
        assertEquals("RECEIVED", savedPo.getStatus());
        assertEquals(100, poItem.getReceivedQty());
        verify(movementRepository).save(any(MedicineStockMovement.class));
    }

    @Test
    void receiveGrnRejectsNonDirectGrnSubStoreAndExpiredBatch() {
        PharmacyStoreLocation ward = new PharmacyStoreLocation();
        ward.setId(2L);
        ward.setStoreCode("PHARM-ICU");
        ward.setStoreName("ICU Pharmacy");
        ward.setStoreType("WARD");
        ward.setAllowDirectGrn(false);
        when(locationRepository.findById(2L)).thenReturn(Optional.of(ward));

        PharmacyGrnRecordRequest blocked = new PharmacyGrnRecordRequest(
            null, null, 2L, "INV-1", LocalDate.now(), LocalDate.now(), null,
            List.of(new PharmacyGrnRecordItemRequest(
                10L, null, "B1", LocalDate.now().plusMonths(6), 10, 0,
                BigDecimal.ONE, null, null, null
            )),
            "inv.pdf", "application/pdf", 50L, "data:application/pdf;base64,JVBERi0xLjQ="
        );
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.receiveGrn(blocked));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        PharmacyStoreLocation main = mainStore();
        when(locationRepository.findById(1L)).thenReturn(Optional.of(main));
        when(medicineRepository.findById(10L)).thenReturn(Optional.of(med()));
        when(grnRepository.findMaxGrnNoByPrefix(any())).thenReturn(Optional.empty());
        when(grnRepository.existsByGrnNoIgnoreCase(any())).thenReturn(false);

        PharmacyGrnRecordRequest expiredReq = new PharmacyGrnRecordRequest(
            null, null, 1L, "INV-2", LocalDate.now(), LocalDate.now(), null,
            List.of(new PharmacyGrnRecordItemRequest(
                10L, null, "EXP1", LocalDate.now().minusDays(2), 10, 0,
                BigDecimal.ONE, null, null, null
            )),
            "inv.pdf", "application/pdf", 50L, "data:application/pdf;base64,JVBERi0xLjQ="
        );
        ResponseStatusException expEx = assertThrows(ResponseStatusException.class, () -> service.receiveGrn(expiredReq));
        assertEquals(HttpStatus.BAD_REQUEST, expEx.getStatusCode());
    }

    @Test
    void createQuickMedicineAutoGeneratesCodeAndDelegates() {
        when(medicineRepository.count()).thenReturn(2L);
        when(medicineRepository.existsByItemCodeIgnoreCase("MED-CUST-0003")).thenReturn(false);
        when(masterService.createMedicine(any(MedicineMasterRequest.class))).thenAnswer(inv -> {
            MedicineMasterRequest req = inv.getArgument(0);
            return new MedicineMasterResponse(
                99L, req.itemCode(), req.name(), req.genericName(), req.category(),
                req.manufacturer(), req.hsnCode(), req.gstPercent(), req.scheduleType(),
                req.unitName(), req.packSize(), req.reorderLevel(), req.mrp(),
                req.defaultSaleRate(), 0, true, true, LocalDateTime.now()
            );
        });

        MedicineMasterResponse created = service.createQuickMedicine(new QuickMedicineRequest(
            null, "Montair LC", "Montelukast + Levocetirizine", "TABLET",
            "Cipla", null, new BigDecimal("12.00"), "H", "TAB", 10, 20,
            new BigDecimal("21.00"), null
        ));

        assertEquals("MED-CUST-0003", created.itemCode());
        assertEquals("Montair LC", created.name());
        assertEquals(new BigDecimal("21.00"), created.defaultSaleRate());
    }
}
