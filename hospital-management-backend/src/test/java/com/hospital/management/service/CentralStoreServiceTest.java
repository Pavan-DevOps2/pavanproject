package com.hospital.management.service;

import com.hospital.management.dto.CentralStoreDtos.*;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CentralStoreServiceTest {

    @Mock private StoreLocationRepository locationRepository;
    @Mock private StoreItemRepository itemRepository;
    @Mock private StorePurchaseOrderRepository poRepository;
    @Mock private StoreGrnRepository grnRepository;
    @Mock private StoreStockBatchRepository batchRepository;
    @Mock private StoreStockMovementRepository movementRepository;
    @Mock private StoreParLevelRepository parLevelRepository;
    @Mock private StoreIndentRepository indentRepository;
    @Mock private StoreIssueRepository issueRepository;
    @Mock private StoreWardConsumptionRepository consumptionRepository;
    @Mock private StoreSupplierRepository supplierRepository;
    @Mock private MedicineMasterRepository medicineRepository;
    @Mock private IpWardRepository wardRepository;
    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private ObjectProvider<IpBillingService> billingServiceProvider;
    @Mock private IpBillingService ipBillingService;

    private CentralStoreService service;

    @BeforeEach
    void setUp() {
        service = new CentralStoreService(
            locationRepository,
            itemRepository,
            poRepository,
            grnRepository,
            batchRepository,
            movementRepository,
            parLevelRepository,
            indentRepository,
            issueRepository,
            consumptionRepository,
            supplierRepository,
            medicineRepository,
            wardRepository,
            admissionRepository,
            billingServiceProvider
        );
    }

    private StoreLocation store(long id, String code, String name, String type, boolean allowDirectGrn) {
        StoreLocation l = new StoreLocation();
        l.setId(id);
        l.setStoreCode(code);
        l.setStoreName(name);
        l.setStoreType(type);
        l.setAllowDirectGrn(allowDirectGrn);
        l.setActive(true);
        return l;
    }

    private StoreItem item(long id, String code, String name, boolean billable) {
        StoreItem i = new StoreItem();
        i.setId(id);
        i.setItemCode(code);
        i.setName(name);
        i.setItemGroup("SURGICAL_CONSUMABLE");
        i.setCategory("CONSUMABLE");
        i.setUom("NOS");
        i.setGstPercent(new BigDecimal("12.00"));
        i.setPurchaseRate(new BigDecimal("20.00"));
        i.setMrp(new BigDecimal("40.00"));
        i.setSaleRate(new BigDecimal("35.00"));
        i.setBillable(billable);
        i.setCentralReorderLevel(25);
        i.setActive(true);
        return i;
    }

    @Test
    void receiveGrnCreatesBatchAndRejectsNonDirectGrnWardStore() {
        StoreLocation wardStore = store(2L, "STR-W-ICU", "ICU Store", "WARD", false);
        when(locationRepository.findById(2L)).thenReturn(Optional.of(wardStore));

        StoreGrnRequest blockedReq = new StoreGrnRequest(
            null, null, 2L, "INV-1", LocalDate.now(), LocalDate.now(), null,
            List.of(new StoreGrnItemRequest(10L, null, "B1", LocalDate.now().plusMonths(6), 10, 0,
                new BigDecimal("20.00"), null, null, null))
        );
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.receiveGrn(blockedReq));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());

        StoreLocation central = store(1L, "STR-CENTRAL", "Central Store", "CENTRAL", true);
        StoreItem gloves = item(10L, "CONS-GLV", "Sterile Gloves", true);
        when(locationRepository.findById(1L)).thenReturn(Optional.of(central));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(gloves));
        when(grnRepository.findMaxGrnNoByPrefix(any())).thenReturn(Optional.empty());
        when(grnRepository.existsByGrnNoIgnoreCase(any())).thenReturn(false);
        when(batchRepository.save(any(StoreStockBatch.class))).thenAnswer(inv -> {
            StoreStockBatch b = inv.getArgument(0);
            b.setId(100L);
            return b;
        });
        when(grnRepository.save(any(StoreGrn.class))).thenAnswer(inv -> {
            StoreGrn g = inv.getArgument(0);
            g.setId(50L);
            return g;
        });

        StoreGrnResponse res = service.receiveGrn(new StoreGrnRequest(
            null, null, 1L, "INV-2026-99", LocalDate.now(), LocalDate.now(), "Opening",
            List.of(new StoreGrnItemRequest(10L, null, "b1", LocalDate.now().plusMonths(12), 50, 5,
                new BigDecimal("20.00"), new BigDecimal("40.00"), new BigDecimal("35.00"), new BigDecimal("12.00")))
        ));

        assertEquals(50L, res.id());
        assertEquals(new BigDecimal("1120.00"), res.totalAmount());
        assertEquals(new BigDecimal("120.00"), res.gstAmount());
        verify(movementRepository).save(any(StoreStockMovement.class));
    }

    @Test
    void twoStepFefoIssueAndWardReceiptUpdatesBothStores() {
        StoreLocation central = store(1L, "STR-CENTRAL", "Central Store", "CENTRAL", true);
        StoreLocation icu = store(2L, "STR-ICU", "ICU Store", "WARD", false);
        StoreItem cannula = item(11L, "CONS-CAN", "IV Cannula 20G", true);

        StoreStockBatch earlyBatch = new StoreStockBatch();
        earlyBatch.setId(201L);
        earlyBatch.setStoreLocation(central);
        earlyBatch.setItem(cannula);
        earlyBatch.setBatchNo("EXP-SOON");
        earlyBatch.setExpiryDate(LocalDate.now().plusDays(30));
        earlyBatch.setReceivedQty(15);
        earlyBatch.setAvailableQty(15);
        earlyBatch.setPurchaseRate(new BigDecimal("25.00"));
        earlyBatch.setMrp(new BigDecimal("50.00"));
        earlyBatch.setSaleRate(new BigDecimal("45.00"));
        earlyBatch.setGstPercent(new BigDecimal("12.00"));

        StoreStockBatch laterBatch = new StoreStockBatch();
        laterBatch.setId(202L);
        laterBatch.setStoreLocation(central);
        laterBatch.setItem(cannula);
        laterBatch.setBatchNo("EXP-LATER");
        laterBatch.setExpiryDate(LocalDate.now().plusMonths(10));
        laterBatch.setReceivedQty(40);
        laterBatch.setAvailableQty(40);
        laterBatch.setPurchaseRate(new BigDecimal("25.00"));
        laterBatch.setMrp(new BigDecimal("50.00"));
        laterBatch.setSaleRate(new BigDecimal("45.00"));
        laterBatch.setGstPercent(new BigDecimal("12.00"));

        when(locationRepository.findById(1L)).thenReturn(Optional.of(central));
        when(locationRepository.findById(2L)).thenReturn(Optional.of(icu));
        when(itemRepository.findById(11L)).thenReturn(Optional.of(cannula));
        when(issueRepository.findMaxIssueNoByPrefix(any())).thenReturn(Optional.empty());
        when(issueRepository.existsByIssueNoIgnoreCase(any())).thenReturn(false);
        when(batchRepository.findAvailableBatchesFefoForUpdate(eq(1L), eq(11L), any()))
            .thenReturn(List.of(earlyBatch, laterBatch));
        when(batchRepository.save(any(StoreStockBatch.class))).thenAnswer(inv -> inv.getArgument(0));
        when(issueRepository.save(any(StoreIssue.class))).thenAnswer(inv -> {
            StoreIssue iss = inv.getArgument(0);
            iss.setId(300L);
            AtomicLong itemSeq = new AtomicLong(1L);
            iss.getItems().forEach(it -> {
                if (it.getId() == null) it.setId(itemSeq.getAndIncrement());
            });
            return iss;
        });

        // Issue 25 units -> takes 15 from EXP-SOON + 10 from EXP-LATER
        StoreIssueResponse dispatched = service.issueStock(new StoreIssueRequest(
            null, 1L, 2L, "DIRECT_TRANSFER", "ICU replenish",
            List.of(new IssueLineRequest(null, 11L, null, 25, null))
        ));

        assertEquals("IN_TRANSIT", dispatched.status());
        assertEquals(0, earlyBatch.getAvailableQty());
        assertEquals(30, laterBatch.getAvailableQty());
        assertEquals(2, dispatched.items().size());

        // Ward confirms receipt -> adds 25 units into ICU batches
        StoreIssue storedIssue = new StoreIssue();
        storedIssue.setId(300L);
        storedIssue.setIssueNo(dispatched.issueNo());
        storedIssue.setFromStore(central);
        storedIssue.setToStore(icu);
        storedIssue.setIssueType("DIRECT_TRANSFER");
        storedIssue.setStatus("IN_TRANSIT");
        StoreIssueItem ii1 = new StoreIssueItem();
        ii1.setId(1L);
        ii1.setIssue(storedIssue);
        ii1.setItem(cannula);
        ii1.setSourceBatch(earlyBatch);
        ii1.setBatchNo("EXP-SOON");
        ii1.setExpiryDate(earlyBatch.getExpiryDate());
        ii1.setIssuedQty(15);
        ii1.setPurchaseRate(earlyBatch.getPurchaseRate());
        ii1.setMrp(earlyBatch.getMrp());
        ii1.setSaleRate(earlyBatch.getSaleRate());
        ii1.setGstPercent(earlyBatch.getGstPercent());
        StoreIssueItem ii2 = new StoreIssueItem();
        ii2.setId(2L);
        ii2.setIssue(storedIssue);
        ii2.setItem(cannula);
        ii2.setSourceBatch(laterBatch);
        ii2.setBatchNo("EXP-LATER");
        ii2.setExpiryDate(laterBatch.getExpiryDate());
        ii2.setIssuedQty(10);
        ii2.setPurchaseRate(laterBatch.getPurchaseRate());
        ii2.setMrp(laterBatch.getMrp());
        ii2.setSaleRate(laterBatch.getSaleRate());
        ii2.setGstPercent(laterBatch.getGstPercent());
        storedIssue.setItems(List.of(ii1, ii2));

        when(issueRepository.findByIdDetailed(300L)).thenReturn(Optional.of(storedIssue));
        when(batchRepository.findFirstByStoreLocationIdAndItemIdAndBatchNoIgnoreCaseAndActiveTrue(eq(2L), eq(11L), any()))
            .thenReturn(Optional.empty());

        StoreIssueResponse received = service.receiveIssue(300L, new StoreIssueReceiveRequest("OK", null));
        assertEquals("RECEIVED", received.status());
        assertEquals(15, ii1.getReceivedQty());
        assertEquals(10, ii2.getReceivedQty());
        verify(movementRepository, times(4)).save(any(StoreStockMovement.class)); // 2 TRANSFER_OUT + 2 TRANSFER_IN
    }

    @Test
    void generateBelowParIndentTargetsMaxQtyAndPatientConsumptionPostsIpCharge() {
        StoreLocation central = store(1L, "STR-CENTRAL", "Central Store", "CENTRAL", true);
        StoreLocation icu = store(2L, "STR-ICU", "ICU Store", "WARD", false);
        StoreItem gloves = item(10L, "CONS-GLV", "Sterile Gloves", true);

        StoreParLevel par = new StoreParLevel();
        par.setId(5L);
        par.setStoreLocation(icu);
        par.setItem(gloves);
        par.setMinQty(10);
        par.setReorderQty(20);
        par.setMaxQty(50);

        when(parLevelRepository.findByStoreFiltered(2L)).thenReturn(List.of(par));
        when(batchRepository.sumAvailableQty(2L, 10L)).thenReturn(8L); // below min -> suggest 50 - 8 = 42
        when(locationRepository.findById(2L)).thenReturn(Optional.of(icu));
        when(locationRepository.findFirstByStoreTypeAndActiveTrueOrderByIdAsc("CENTRAL")).thenReturn(Optional.of(central));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(gloves));
        when(indentRepository.findMaxIndentNoByPrefix(any())).thenReturn(Optional.empty());
        when(indentRepository.existsByIndentNoIgnoreCase(any())).thenReturn(false);
        when(indentRepository.save(any(StoreIndent.class))).thenAnswer(inv -> {
            StoreIndent ind = inv.getArgument(0);
            ind.setId(77L);
            return ind;
        });

        StoreIndentResponse autoInd = service.generateBelowParIndent(2L, null);
        assertEquals(1, autoInd.items().size());
        assertEquals(42, autoInd.items().get(0).requestedQty());

        // Patient billable consumption posts IP charge
        StoreStockBatch icuBatch = new StoreStockBatch();
        icuBatch.setId(88L);
        icuBatch.setStoreLocation(icu);
        icuBatch.setItem(gloves);
        icuBatch.setBatchNo("B-ICU");
        icuBatch.setAvailableQty(10);
        icuBatch.setPurchaseRate(new BigDecimal("20.00"));
        icuBatch.setSaleRate(new BigDecimal("35.00"));

        IpAdmission adm = new IpAdmission();
        adm.setId(99L);
        adm.setIpid("IP-20261211001");
        adm.setStatus("ADMITTED");

        when(batchRepository.findAvailableBatchesFefoForUpdate(eq(2L), eq(10L), any())).thenReturn(List.of(icuBatch));
        when(batchRepository.save(any(StoreStockBatch.class))).thenAnswer(inv -> inv.getArgument(0));
        when(consumptionRepository.findMaxConsumptionNoByPrefix(any())).thenReturn(Optional.empty());
        when(consumptionRepository.existsByConsumptionNoIgnoreCase(any())).thenReturn(false);
        when(billingServiceProvider.getIfAvailable()).thenReturn(ipBillingService);
        when(admissionRepository.findByIpidWithPatient("IP-20261211001")).thenReturn(Optional.of(adm));
        when(consumptionRepository.save(any(StoreWardConsumption.class))).thenAnswer(inv -> {
            StoreWardConsumption c = inv.getArgument(0);
            c.setId(501L);
            return c;
        });

        List<WardConsumptionResponse> cons = service.recordConsumption(new WardConsumptionRequest(
            2L, 10L, null, 2, "PATIENT_BILLABLE", "IP-20261211001", "NURSING", true, "Dressing"
        ));

        assertEquals(1, cons.size());
        assertEquals(8, icuBatch.getAvailableQty());
        ArgumentCaptor<IpChargeRequest> chargeCaptor = ArgumentCaptor.forClass(IpChargeRequest.class);
        verify(ipBillingService).postCharge(chargeCaptor.capture());
        assertEquals(99L, chargeCaptor.getValue().ipAdmissionId());
        assertEquals(2, chargeCaptor.getValue().quantity());
        assertEquals(new BigDecimal("35.00"), chargeCaptor.getValue().unitPrice());
    }

    @Test
    void aggregatesTotalHospitalStockAcrossCentralPharmacyAndWards() {
        Object[] row = new Object[] {
            10L, "CONS-GLV", "Sterile Gloves", "SURGICAL_CONSUMABLE", "GLOVES", "PAIR", 25,
            200L, 40L, 60L, 300L, new BigDecimal("5400.00"), new BigDecimal("10500.00"),
            LocalDate.now().plusMonths(10)
        };
        when(batchRepository.aggregateTotalHospitalStock("", null)).thenReturn(List.<Object[]>of(row));
        when(issueRepository.sumInTransitByItem()).thenReturn(List.<Object[]>of(new Object[]{10L, 15L}));

        LabPageResponse<TotalHospitalStockRow> page = service.getTotalHospitalStock("", null, 0, 20);
        assertEquals(1, page.content().size());
        TotalHospitalStockRow r = page.content().get(0);
        assertEquals(200L, r.centralQty());
        assertEquals(40L, r.pharmacyQty());
        assertEquals(60L, r.wardAndDeptQty());
        assertEquals(300L, r.totalOnHandQty());
        assertEquals(15L, r.inTransitQty());
        assertEquals("OK", r.stockStatus());
    }

    @Test
    void createsAndListsDedicatedCentralStoreSuppliers() {
        when(supplierRepository.existsBySupplierCodeIgnoreCase("CSUP-01")).thenReturn(false);
        when(supplierRepository.save(any(StoreSupplier.class))).thenAnswer(inv -> {
            StoreSupplier s = inv.getArgument(0);
            s.setId(88L);
            return s;
        });

        StoreSupplierResponse created = service.createSupplier(new StoreSupplierRequest(
            "csup-01", "MedTech General Supplies", "Ravi", "9876543210",
            "sales@medtech.in", "36AABCM0001Z1Z", "Hyderabad", "30 Days"
        ));

        assertEquals(88L, created.id());
        assertEquals("CSUP-01", created.supplierCode());
        assertTrue(created.active());
    }
}
