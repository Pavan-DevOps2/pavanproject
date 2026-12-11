package com.hospital.management.service;

import com.hospital.management.dto.CentralStoreDtos.*;
import com.hospital.management.entity.StoreLocation;
import com.hospital.management.entity.StoreSupplier;
import com.hospital.management.repository.StoreItemRepository;
import com.hospital.management.repository.StoreLocationRepository;
import com.hospital.management.repository.StoreStockBatchRepository;
import com.hospital.management.repository.StoreSupplierRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Order(30)
public class CentralStoreSeedService implements ApplicationListener<ApplicationReadyEvent> {

    private final StoreLocationRepository locationRepository;
    private final StoreItemRepository itemRepository;
    private final StoreStockBatchRepository batchRepository;
    private final StoreSupplierRepository supplierRepository;
    private final CentralStoreService storeService;

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    public CentralStoreSeedService(
        StoreLocationRepository locationRepository,
        StoreItemRepository itemRepository,
        StoreStockBatchRepository batchRepository,
        StoreSupplierRepository supplierRepository,
        CentralStoreService storeService
    ) {
        this.locationRepository = locationRepository;
        this.itemRepository = itemRepository;
        this.batchRepository = batchRepository;
        this.supplierRepository = supplierRepository;
        this.storeService = storeService;
    }

    @Override
    @Transactional
    public void onApplicationEvent(ApplicationReadyEvent event) {
        ensureDefaultStore("STR-CENTRAL", "Central Store (General Warehouse)", "CENTRAL", "Central Stores", true, false);
        ensureDefaultStore("STR-OT", "OT General Store", "OT", "Operation Theater", false, true);
        ensureDefaultStore("STR-LAB", "Central Lab General Store", "LAB", "Central Laboratory", false, true);
        ensureDefaultStore("STR-RAD", "Radiology General Store", "RADIOLOGY", "Radiology & Imaging", false, true);
        ensureDefaultStore("STR-MRD", "MRD & Stationery Store", "MRD", "Medical Records Department", false, true);
        ensureDefaultStore("STR-CSSD", "CSSD & Linen Store", "CSSD", "CSSD & Sterilization", false, true);

        // Pharmacy store is maintained separately under Pharmacy Module; deactivate legacy STR-PHARM & MEDICINE items in Central Store
        locationRepository.findByStoreCodeIgnoreCase("STR-PHARM").ifPresent(ph -> {
            if (ph.isActive()) {
                ph.setActive(false);
                locationRepository.save(ph);
            }
        });
        itemRepository.findAll().stream()
            .filter(i -> "MEDICINE".equalsIgnoreCase(i.getItemGroup()) && i.isActive())
            .forEach(i -> {
                i.setActive(false);
                itemRepository.save(i);
            });

        storeService.syncWardLocations();
        dropLegacyPharmacySupplierColumnsIfPresent();
        seedDefaultStoreSuppliers();

        if (itemRepository.searchList("", null, false).stream().anyMatch(i -> !"MEDICINE".equalsIgnoreCase(i.getItemGroup()))) {
            return;
        }

        StoreItemResponse gloves = storeService.createItem(new StoreItemRequest(
            "CONS-GLV-M", "Sterile Surgical Gloves (Size 7.5)", "Latex Powder-Free Pairs",
            "SURGICAL_CONSUMABLE", "GLOVES", null, "TopGlove Med", "4015",
            new BigDecimal("12.00"), "PAIR", 50, true, true, true, 100,
            new BigDecimal("18.00"), new BigDecimal("35.00"), new BigDecimal("30.00")
        ));
        StoreItemResponse syringe = storeService.createItem(new StoreItemRequest(
            "CONS-SYR-5", "Disposable Syringe 5ml with Needle", "Sterile Single-Use 24G",
            "SURGICAL_CONSUMABLE", "SYRINGE", null, "HMD Dispovan", "9018",
            new BigDecimal("12.00"), "NOS", 100, true, true, true, 200,
            new BigDecimal("3.80"), new BigDecimal("8.00"), new BigDecimal("7.00")
        ));
        StoreItemResponse cannula = storeService.createItem(new StoreItemRequest(
            "CONS-CAN-20", "IV Cannula 20G (Pink) with Wings", "Venflon / Vasofix Safety",
            "SURGICAL_CONSUMABLE", "IV_ACCESS", null, "B. Braun", "9018",
            new BigDecimal("12.00"), "NOS", 50, true, true, true, 80,
            new BigDecimal("28.00"), new BigDecimal("65.00"), new BigDecimal("55.00")
        ));
        StoreItemResponse ivSet = storeService.createItem(new StoreItemRequest(
            "CONS-IVSET", "Vented IV Infusion Set", "20 Drops/ml with Air Vent",
            "SURGICAL_CONSUMABLE", "IV_SET", null, "Romsons", "9018",
            new BigDecimal("12.00"), "NOS", 25, true, true, true, 100,
            new BigDecimal("16.00"), new BigDecimal("40.00"), new BigDecimal("35.00")
        ));
        StoreItemResponse gauze = storeService.createItem(new StoreItemRequest(
            "CONS-GAUZE", "Sterile Gauze Swab Pack (10x10cm)", "8-Ply Cotton Gauze (Pack of 10)",
            "SURGICAL_CONSUMABLE", "DRESSING", null, "Smith & Nephew", "3005",
            new BigDecimal("12.00"), "PACK", 20, true, true, false, 60,
            new BigDecimal("22.00"), new BigDecimal("45.00"), new BigDecimal("40.00")
        ));
        StoreItemResponse edta = storeService.createItem(new StoreItemRequest(
            "LAB-EDTA-3", "K2 EDTA Vacutainer Tube 3ml", "Lavender Top Hematology Tube",
            "LAB_REAGENT", "VACUTAINER", null, "BD Vacutainer", "9018",
            new BigDecimal("12.00"), "NOS", 100, true, true, false, 150,
            new BigDecimal("6.50"), new BigDecimal("12.00"), new BigDecimal("10.00")
        ));
        StoreItemResponse linen = storeService.createItem(new StoreItemRequest(
            "LIN-BEDSHEET", "Hospital Cotton Bedsheet (White)", "220 TC Bleached Linen",
            "LINEN_CSSD", "LINEN", null, "MediTextiles", "6302",
            new BigDecimal("5.00"), "NOS", 10, true, false, false, 30,
            new BigDecimal("240.00"), new BigDecimal("350.00"), new BigDecimal("350.00")
        ));
        StoreItemResponse mrdFolders = storeService.createItem(new StoreItemRequest(
            "STAT-CASE-FILE", "IPD Case Sheet Folder (Color-Coded)", "250 GSM Archival Folder with Fastener",
            "STATIONERY_PRINTING", "MRD_FILING", null, "CarePrint", "4820",
            new BigDecimal("12.00"), "NOS", 50, true, false, false, 150,
            new BigDecimal("14.00"), new BigDecimal("20.00"), new BigDecimal("20.00")
        ));
        StoreItemResponse a4Paper = storeService.createItem(new StoreItemRequest(
            "STAT-A4-REAM", "A4 Printing Paper 75 GSM (500 Sheets)", "Multi-purpose Office Ream",
            "STATIONERY_PRINTING", "OFFICE_SUPPLY", null, "JK Copier", "4802",
            new BigDecimal("12.00"), "REAM", 1, true, false, false, 40,
            new BigDecimal("210.00"), new BigDecimal("275.00"), new BigDecimal("275.00")
        ));

        if (batchRepository.count() > 0) {
            return;
        }

        StoreLocation central = locationRepository.findByStoreCodeIgnoreCase("STR-CENTRAL").orElse(null);
        StoreSupplier supplier = supplierRepository.findAll().stream().findFirst().orElse(null);
        if (central == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        storeService.receiveGrn(new StoreGrnRequest(
            null,
            supplier != null ? supplier.getId() : null,
            central.getId(),
            "INV-CS-2026-001",
            today,
            today,
            "Initial Central Store Opening Stock",
            List.of(
                new StoreGrnItemRequest(gloves.id(), null, "GLV-26A", today.plusMonths(18), 400, 0,
                    new BigDecimal("18.00"), new BigDecimal("35.00"), new BigDecimal("30.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(syringe.id(), null, "SYR-26B", today.plusMonths(24), 800, 0,
                    new BigDecimal("3.80"), new BigDecimal("8.00"), new BigDecimal("7.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(cannula.id(), null, "CAN-26C", today.plusMonths(20), 250, 0,
                    new BigDecimal("28.00"), new BigDecimal("65.00"), new BigDecimal("55.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(ivSet.id(), null, "IVS-26D", today.plusMonths(15), 300, 0,
                    new BigDecimal("16.00"), new BigDecimal("40.00"), new BigDecimal("35.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(gauze.id(), null, "GAU-26E", today.plusDays(45), 180, 0,
                    new BigDecimal("22.00"), new BigDecimal("45.00"), new BigDecimal("40.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(edta.id(), null, "EDT-26F", today.plusMonths(14), 500, 0,
                    new BigDecimal("6.50"), new BigDecimal("12.00"), new BigDecimal("10.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(linen.id(), null, "LIN-26G", null, 80, 0,
                    new BigDecimal("240.00"), new BigDecimal("350.00"), new BigDecimal("350.00"), new BigDecimal("5.00")),
                new StoreGrnItemRequest(mrdFolders.id(), null, "STAT-26H", null, 300, 0,
                    new BigDecimal("14.00"), new BigDecimal("20.00"), new BigDecimal("20.00"), new BigDecimal("12.00")),
                new StoreGrnItemRequest(a4Paper.id(), null, "A4-26J", null, 60, 0,
                    new BigDecimal("210.00"), new BigDecimal("275.00"), new BigDecimal("275.00"), new BigDecimal("12.00"))
            )
        ));

        // Seed sample Par Levels & initial issued stock for the first Ward + OT + Lab so Ward-Wise views show live data
        StoreLocation firstWard = locationRepository.findFiltered("WARD", true).stream().findFirst().orElse(null);
        StoreLocation otStore = locationRepository.findByStoreCodeIgnoreCase("STR-OT").orElse(null);
        if (firstWard != null) {
            storeService.upsertParLevel(new ParLevelRequest(firstWard.getId(), gloves.id(), 20, 40, 100));
            storeService.upsertParLevel(new ParLevelRequest(firstWard.getId(), syringe.id(), 30, 60, 150));
            storeService.upsertParLevel(new ParLevelRequest(firstWard.getId(), cannula.id(), 10, 20, 50));

            StoreIssueResponse wardIssue = storeService.issueStock(new StoreIssueRequest(
                null,
                central.getId(),
                firstWard.getId(),
                "DIRECT_TRANSFER",
                "Initial ward floor stock allocation",
                List.of(
                    new IssueLineRequest(null, gloves.id(), null, 50, null),
                    new IssueLineRequest(null, syringe.id(), null, 80, null),
                    new IssueLineRequest(null, cannula.id(), null, 25, null)
                )
            ));
            storeService.receiveIssue(wardIssue.id(), new StoreIssueReceiveRequest("Confirmed by Ward Incharge", null));
        }
        if (otStore != null) {
            storeService.upsertParLevel(new ParLevelRequest(otStore.getId(), gloves.id(), 30, 50, 120));
            StoreIssueResponse otIssue = storeService.issueStock(new StoreIssueRequest(
                null,
                central.getId(),
                otStore.getId(),
                "DIRECT_TRANSFER",
                "Initial OT Complex allocation",
                List.of(new IssueLineRequest(null, gloves.id(), null, 60, null))
            ));
            storeService.receiveIssue(otIssue.id(), new StoreIssueReceiveRequest("Received by OT Scrub Nurse", null));
        }
    }

    private void ensureDefaultStore(
        String code,
        String name,
        String type,
        String dept,
        boolean allowDirectGrn,
        boolean allowIndent
    ) {
        if (locationRepository.findByStoreCodeIgnoreCase(code).isPresent()) {
            return;
        }
        StoreLocation loc = new StoreLocation();
        loc.setStoreCode(code);
        loc.setStoreName(name);
        loc.setStoreType(type);
        loc.setDepartmentName(dept);
        loc.setCostCenterCode("CC-" + code);
        loc.setAllowDirectGrn(allowDirectGrn);
        loc.setAllowIndent(allowIndent);
        loc.setActive(true);
        locationRepository.save(loc);
    }

    private void seedDefaultStoreSuppliers() {
        if (supplierRepository.count() > 0) {
            return;
        }
        storeService.createSupplier(new StoreSupplierRequest(
            "CSUP-MEDTECH", "MedTech Surgical & Consumables", "Suresh Reddy", "9848033445",
            "sales@medtechsurgicals.in", "36AABCM9988K1Z2", "Autonagar, Hyderabad", "30 Days Credit"
        ));
        storeService.createSupplier(new StoreSupplierRequest(
            "CSUP-CAREPRINT", "CarePrint Stationery & Hospital Linen", "Meena Sharma", "9848044556",
            "orders@careprint.in", "36AABCC7766M1Z8", "Sanathnagar, Hyderabad", "Net 15 Days"
        ));
    }

    private void dropLegacyPharmacySupplierColumnsIfPresent() {
        if (jdbcTemplate == null) {
            return;
        }
        String[][] legacyFks = {
            {"store_purchase_orders", "fk_store_po_supplier"},
            {"store_grns", "fk_store_grn_supplier"},
            {"store_stock_batches", "fk_store_batch_supplier"}
        };
        for (String[] pair : legacyFks) {
            try {
                Integer cnt = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND CONSTRAINT_NAME = ?",
                    Integer.class, pair[0], pair[1]
                );
                if (cnt != null && cnt > 0) {
                    jdbcTemplate.execute("ALTER TABLE " + pair[0] + " DROP FOREIGN KEY " + pair[1]);
                }
            } catch (Exception ignored) {}
            try {
                Integer colCnt = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'supplier_id'",
                    Integer.class, pair[0]
                );
                if (colCnt != null && colCnt > 0) {
                    jdbcTemplate.execute("ALTER TABLE " + pair[0] + " MODIFY COLUMN supplier_id BIGINT NULL");
                }
            } catch (Exception ignored) {}
        }
    }
}
