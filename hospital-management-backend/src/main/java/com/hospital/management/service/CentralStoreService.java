package com.hospital.management.service;

import com.hospital.management.dto.CentralStoreDtos.*;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class CentralStoreService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_STORE_TYPES = Set.of(
        "CENTRAL", "WARD", "OT", "LAB", "RADIOLOGY", "MRD", "CSSD", "GENERAL"
    );
    private static final Set<String> VALID_ITEM_GROUPS = Set.of(
        "SURGICAL_CONSUMABLE", "IMPLANT", "LAB_REAGENT", "RADIOLOGY_SUPPLY",
        "LINEN_CSSD", "STATIONERY_PRINTING", "HOUSEKEEPING", "CUSTOM_GENERAL", "GENERAL"
    );
    private static final Set<String> ADJUSTMENT_TYPES = Set.of(
        "ADJUSTMENT_IN", "ADJUSTMENT_OUT", "DAMAGE", "EXPIRED_WRITEOFF"
    );
    private static final long MAX_INVOICE_BYTES = 2L * 1024L * 1024L; // 2 MB max upload
    private static final Set<String> ALLOWED_INVOICE_TYPES = Set.of(
        "application/pdf", "image/jpeg", "image/jpg", "image/png"
    );

    private final StoreLocationRepository locationRepository;
    private final StoreItemRepository itemRepository;
    private final StorePurchaseOrderRepository poRepository;
    private final StoreGrnRepository grnRepository;
    private final StoreStockBatchRepository batchRepository;
    private final StoreStockMovementRepository movementRepository;
    private final StoreParLevelRepository parLevelRepository;
    private final StoreIndentRepository indentRepository;
    private final StoreIssueRepository issueRepository;
    private final StoreWardConsumptionRepository consumptionRepository;
    private final StoreSupplierRepository supplierRepository;
    private final MedicineMasterRepository medicineRepository;
    private final IpWardRepository wardRepository;
    private final IpAdmissionRepository admissionRepository;
    private final ObjectProvider<IpBillingService> billingServiceProvider;

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    public CentralStoreService(
        StoreLocationRepository locationRepository,
        StoreItemRepository itemRepository,
        StorePurchaseOrderRepository poRepository,
        StoreGrnRepository grnRepository,
        StoreStockBatchRepository batchRepository,
        StoreStockMovementRepository movementRepository,
        StoreParLevelRepository parLevelRepository,
        StoreIndentRepository indentRepository,
        StoreIssueRepository issueRepository,
        StoreWardConsumptionRepository consumptionRepository,
        StoreSupplierRepository supplierRepository,
        MedicineMasterRepository medicineRepository,
        IpWardRepository wardRepository,
        IpAdmissionRepository admissionRepository,
        ObjectProvider<IpBillingService> billingServiceProvider
    ) {
        this.locationRepository = locationRepository;
        this.itemRepository = itemRepository;
        this.poRepository = poRepository;
        this.grnRepository = grnRepository;
        this.batchRepository = batchRepository;
        this.movementRepository = movementRepository;
        this.parLevelRepository = parLevelRepository;
        this.indentRepository = indentRepository;
        this.issueRepository = issueRepository;
        this.consumptionRepository = consumptionRepository;
        this.supplierRepository = supplierRepository;
        this.medicineRepository = medicineRepository;
        this.wardRepository = wardRepository;
        this.admissionRepository = admissionRepository;
        this.billingServiceProvider = billingServiceProvider;
    }

    // ---- Store Suppliers ----

    @Transactional(readOnly = true)
    public List<StoreSupplierResponse> listSuppliers(String q, boolean activeOnly) {
        return supplierRepository.search(trimToNull(q), activeOnly).stream()
            .map(this::toSupplierResponse)
            .toList();
    }

    @Transactional
    public StoreSupplierResponse createSupplier(StoreSupplierRequest req) {
        String code = req.supplierCode().trim().toUpperCase(Locale.ROOT);
        if (supplierRepository.existsBySupplierCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store supplier code already exists: " + code);
        }
        StoreSupplier s = new StoreSupplier();
        applySupplierFields(s, code, req);
        return toSupplierResponse(supplierRepository.save(s));
    }

    @Transactional
    public StoreSupplierResponse updateSupplier(Long id, StoreSupplierRequest req) {
        StoreSupplier s = supplierRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store supplier not found"));
        String code = req.supplierCode().trim().toUpperCase(Locale.ROOT);
        if (!s.getSupplierCode().equalsIgnoreCase(code) && supplierRepository.existsBySupplierCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store supplier code already exists: " + code);
        }
        applySupplierFields(s, code, req);
        return toSupplierResponse(supplierRepository.save(s));
    }

    @Transactional
    public StoreSupplierResponse toggleSupplierStatus(Long id) {
        StoreSupplier s = supplierRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store supplier not found"));
        s.setActive(!s.isActive());
        return toSupplierResponse(supplierRepository.save(s));
    }

    // ---- Store Locations & Sync ----

    @Transactional(readOnly = true)
    public List<StoreLocationResponse> listLocations(String storeType, boolean activeOnly) {
        return locationRepository.findFiltered(trimToNull(storeType), activeOnly).stream()
            .map(this::toLocationResponse)
            .toList();
    }

    @Transactional
    public StoreLocationResponse createLocation(StoreLocationRequest req) {
        String code = req.storeCode().trim().toUpperCase(Locale.ROOT);
        if (locationRepository.findByStoreCodeIgnoreCase(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store code already exists: " + code);
        }
        String type = req.storeType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_STORE_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported storeType: " + req.storeType());
        }
        StoreLocation loc = new StoreLocation();
        loc.setStoreCode(code);
        loc.setStoreName(req.storeName().trim());
        loc.setStoreType(type);
        if (req.wardId() != null) {
            IpWard ward = wardRepository.findById(req.wardId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
            loc.setWard(ward);
        }
        loc.setDepartmentName(trimToNull(req.departmentName()));
        loc.setCostCenterCode(trimToNull(req.costCenterCode()));
        loc.setAllowDirectGrn(req.allowDirectGrn() != null ? req.allowDirectGrn() : "CENTRAL".equals(type));
        loc.setAllowIndent(req.allowIndent() == null || req.allowIndent());
        loc.setActive(true);
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public StoreLocationResponse updateLocation(Long id, StoreLocationRequest req) {
        StoreLocation loc = locationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"));
        String type = req.storeType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_STORE_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported storeType: " + req.storeType());
        }
        loc.setStoreName(req.storeName().trim());
        loc.setStoreType(type);
        if (req.wardId() != null) {
            IpWard ward = wardRepository.findById(req.wardId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
            loc.setWard(ward);
        } else {
            loc.setWard(null);
        }
        loc.setDepartmentName(trimToNull(req.departmentName()));
        loc.setCostCenterCode(trimToNull(req.costCenterCode()));
        if (req.allowDirectGrn() != null) loc.setAllowDirectGrn(req.allowDirectGrn());
        if (req.allowIndent() != null) loc.setAllowIndent(req.allowIndent());
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public StoreLocationResponse toggleLocationStatus(Long id) {
        StoreLocation loc = locationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"));
        if ("CENTRAL".equals(loc.getStoreType()) && loc.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Central Store cannot be deactivated");
        }
        loc.setActive(!loc.isActive());
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public List<StoreLocationResponse> syncWardLocations() {
        List<StoreLocation> created = new ArrayList<>();
        for (IpWard ward : wardRepository.findAll()) {
            if (!ward.isActive()) continue;
            if (locationRepository.findByWardId(ward.getId()).isPresent()) continue;
            String slug = ward.getWardName().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
            if (slug.length() > 22) slug = slug.substring(0, 22);
            String code = "STR-W-" + slug;
            if (locationRepository.findByStoreCodeIgnoreCase(code).isPresent()) {
                code = "STR-WARD-" + ward.getId();
            }
            StoreLocation loc = new StoreLocation();
            loc.setStoreCode(code);
            loc.setStoreName(ward.getWardName() + " Store");
            loc.setStoreType("WARD");
            loc.setWard(ward);
            loc.setDepartmentName(ward.getDepartmentName());
            loc.setCostCenterCode("CC-" + code);
            loc.setAllowDirectGrn(false);
            loc.setAllowIndent(true);
            loc.setActive(true);
            created.add(locationRepository.save(loc));
        }
        return created.stream().map(this::toLocationResponse).toList();
    }

    // ---- Store Items & Medicine Bridge ----

    @Transactional(readOnly = true)
    public LabPageResponse<StoreItemResponse> listItems(String q, String itemGroup, boolean activeOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreItem> result = itemRepository.searchPage(trimOrEmpty(q), trimToNull(itemGroup), activeOnly, pageable);
        return LabPageResponse.from(result, this::toItemResponse);
    }

    @Transactional(readOnly = true)
    public List<StoreItemResponse> listItemOptions(String q, String itemGroup) {
        return itemRepository.searchList(trimOrEmpty(q), trimToNull(itemGroup), true).stream()
            .limit(200)
            .map(this::toItemResponse)
            .toList();
    }

    @Transactional
    public StoreItemResponse createItem(StoreItemRequest req) {
        String code = req.itemCode().trim().toUpperCase(Locale.ROOT);
        if (itemRepository.existsByItemCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item code already exists: " + code);
        }
        String group = req.itemGroup().trim().toUpperCase(Locale.ROOT);
        if ("MEDICINE".equals(group)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pharmacy medicines are managed separately in Pharmacy Store");
        }
        if (!VALID_ITEM_GROUPS.contains(group)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported itemGroup: " + req.itemGroup());
        }
        StoreItem item = new StoreItem();
        applyItemFields(item, code, req, group);
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public StoreItemResponse createCustomItem(CustomStoreItemRequest req) {
        String code = trimToNull(req.itemCode());
        if (code != null) {
            code = code.toUpperCase(Locale.ROOT);
            if (itemRepository.existsByItemCodeIgnoreCase(code)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Item code already exists: " + code);
            }
        } else {
            code = generateCustomGeneralItemCode();
        }
        String group = trimOrDefault(req.itemGroup(), "CUSTOM_GENERAL").toUpperCase(Locale.ROOT);
        if ("MEDICINE".equals(group)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pharmacy medicines are managed separately in Pharmacy Store");
        }
        if (!VALID_ITEM_GROUPS.contains(group)) {
            group = "CUSTOM_GENERAL";
        }
        StoreItem item = new StoreItem();
        item.setItemCode(code);
        item.setName(req.name().trim());
        item.setGenericOrSpec(trimToNull(req.genericOrSpec()));
        item.setItemGroup(group);
        item.setCategory(trimOrDefault(req.category(), group).toUpperCase(Locale.ROOT));
        item.setMedicine(null);
        item.setGstPercent(req.gstPercent() != null ? scale2(req.gstPercent()) : new BigDecimal("12.00"));
        item.setUom(trimOrDefault(req.uom(), "NOS").toUpperCase(Locale.ROOT));
        item.setPackSize(1);
        item.setTrackBatch(true);
        item.setTrackExpiry(false);
        item.setBillable(false);
        item.setCentralReorderLevel(req.centralReorderLevel() != null && req.centralReorderLevel() >= 0 ? req.centralReorderLevel() : 10);
        item.setPurchaseRate(req.purchaseRate() != null ? scale2(req.purchaseRate()) : BigDecimal.ZERO);
        item.setMrp(req.mrp() != null ? scale2(req.mrp()) : BigDecimal.ZERO);
        item.setSaleRate(req.saleRate() != null ? scale2(req.saleRate()) : item.getMrp());
        item.setActive(true);
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public StoreItemResponse updateItem(Long id, StoreItemRequest req) {
        StoreItem item = itemRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found"));
        String group = req.itemGroup().trim().toUpperCase(Locale.ROOT);
        if ("MEDICINE".equals(group)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pharmacy medicines are managed separately in Pharmacy Store");
        }
        if (!VALID_ITEM_GROUPS.contains(group)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported itemGroup: " + req.itemGroup());
        }
        applyItemFields(item, item.getItemCode(), req, group);
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public StoreItemResponse toggleItemStatus(Long id) {
        StoreItem item = itemRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found"));
        item.setActive(!item.isActive());
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public int syncMedicinesToStoreItems() {
        // Medicines are now maintained exclusively under Pharmacy Store
        return 0;
    }

    // ---- Purchase Orders ----

    @Transactional(readOnly = true)
    public LabPageResponse<PurchaseOrderResponse> listPurchaseOrders(String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StorePurchaseOrder> p = poRepository.search(trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, po -> toPoResponse(po, false));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrder(Long id) {
        StorePurchaseOrder po = poRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        return toPoResponse(po, true);
    }

    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest req) {
        StoreSupplier supplier = supplierRepository.findById(req.supplierId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
        StoreLocation store = resolveReceivingStore(req.storeLocationId());

        StorePurchaseOrder po = new StorePurchaseOrder();
        po.setPoNo(nextDailyCode("PO-", () -> poRepository.findMaxPoNoByPrefix("PO-" + LocalDate.now().format(DATE)), poRepository::existsByPoNoIgnoreCase));
        po.setSupplier(supplier);
        po.setStoreLocation(store);
        po.setPoDate(req.poDate() != null ? req.poDate() : LocalDate.now());
        po.setExpectedDate(req.expectedDate());
        String status = trimOrDefault(req.status(), "APPROVED").toUpperCase(Locale.ROOT);
        if (!Set.of("DRAFT", "APPROVED").contains(status)) {
            status = "APPROVED";
        }
        po.setStatus(status);
        if ("APPROVED".equals(status)) {
            po.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
            po.setApprovedAt(LocalDateTime.now());
        }
        po.setRemarks(trimToNull(req.remarks()));

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        for (PurchaseOrderItemRequest itemReq : req.items()) {
            StoreItem item = itemRepository.findById(itemReq.itemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found: " + itemReq.itemId()));
            BigDecimal rate = scale2(itemReq.unitRate());
            BigDecimal gstPct = itemReq.gstPercent() != null ? scale2(itemReq.gstPercent()) : scale2(item.getGstPercent());
            BigDecimal base = rate.multiply(BigDecimal.valueOf(itemReq.orderedQty()));
            BigDecimal gstAmt = base.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = base.add(gstAmt).setScale(2, RoundingMode.HALF_UP);

            StorePurchaseOrderItem line = new StorePurchaseOrderItem();
            line.setPurchaseOrder(po);
            line.setItem(item);
            line.setOrderedQty(itemReq.orderedQty());
            line.setReceivedQty(0);
            line.setUnitRate(rate);
            line.setGstPercent(gstPct);
            line.setLineTotal(lineTotal);
            po.getItems().add(line);

            total = total.add(lineTotal);
            totalGst = totalGst.add(gstAmt);
        }
        po.setTotalAmount(scale2(total));
        po.setGstAmount(scale2(totalGst));
        return toPoResponse(poRepository.save(po), true);
    }

    @Transactional
    public PurchaseOrderResponse updatePoStatus(Long id, String action) {
        StorePurchaseOrder po = poRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        String act = action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
        if ("APPROVE".equals(act)) {
            if (!"DRAFT".equals(po.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only DRAFT POs can be approved");
            }
            po.setStatus("APPROVED");
            po.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
            po.setApprovedAt(LocalDateTime.now());
        } else if ("CANCEL".equals(act)) {
            if ("RECEIVED".equals(po.getStatus()) || "PARTIAL_RECEIVED".equals(po.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot cancel PO with received stock");
            }
            po.setStatus("CANCELLED");
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported PO action: " + action);
        }
        return toPoResponse(poRepository.save(po), true);
    }

    // ---- GRN Receipt ----

    @Transactional(readOnly = true)
    public LabPageResponse<StoreGrnResponse> listGrns(Long storeId, LocalDate fromDate, LocalDate toDate, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreGrn> p = grnRepository.search(storeId, fromDate, toDate, trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, g -> toGrnResponse(g, false));
    }

    @Transactional(readOnly = true)
    public StoreGrnResponse getGrn(Long id) {
        StoreGrn grn = grnRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "GRN not found"));
        return toGrnResponse(grn, true);
    }

    @Transactional
    public StoreGrnResponse receiveGrn(StoreGrnRequest req) {
        LocalDate today = LocalDate.now();
        LocalDate receivedDate = req.receivedDate() != null ? req.receivedDate() : today;
        StorePurchaseOrder po = null;
        if (req.purchaseOrderId() != null) {
            po = poRepository.findByIdDetailed(req.purchaseOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
            if ("CANCELLED".equals(po.getStatus()) || "DRAFT".equals(po.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PO must be APPROVED before receiving GRN");
            }
        }

        StoreLocation store = req.storeLocationId() != null
            ? resolveReceivingStore(req.storeLocationId())
            : (po != null ? po.getStoreLocation() : resolveCentralStore());
        if (!store.isAllowDirectGrn()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                store.getStoreName() + " is not configured for direct vendor GRN. Receive into Central Store and issue via indent."
            );
        }

        StoreSupplier supplier = req.supplierId() != null
            ? supplierRepository.findById(req.supplierId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"))
            : (po != null ? po.getSupplier() : null);

        String grnNo = nextDailyCode("SGRN-", () -> grnRepository.findMaxGrnNoByPrefix("SGRN-" + today.format(DATE)), grnRepository::existsByGrnNoIgnoreCase);

        StoreGrn grn = new StoreGrn();
        grn.setGrnNo(grnNo);
        grn.setPurchaseOrder(po);
        grn.setSupplier(supplier);
        grn.setStoreLocation(store);
        grn.setInvoiceNo(trimToNull(req.invoiceNo()));
        grn.setInvoiceDate(req.invoiceDate());
        grn.setReceivedDate(receivedDate);
        grn.setRemarks(trimToNull(req.remarks()));
        if (trimToNull(req.invoiceFileData()) != null) {
            validateAndAttachInvoiceFile(grn, req.invoiceFileName(), req.invoiceFileType(), req.invoiceFileSize(), req.invoiceFileData());
        }

        Map<Long, StorePurchaseOrderItem> poItemsById = new HashMap<>();
        if (po != null) {
            for (StorePurchaseOrderItem pi : po.getItems()) {
                poItemsById.put(pi.getId(), pi);
            }
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;

        List<StoreStockBatch> createdBatches = new ArrayList<>();
        List<Integer> deltaList = new ArrayList<>();

        for (StoreGrnItemRequest itemReq : req.items()) {
            StoreItem item = itemRepository.findById(itemReq.itemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found: " + itemReq.itemId()));
            if (itemReq.expiryDate() != null && itemReq.expiryDate().isBefore(today)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot receive expired batch (" + itemReq.batchNo() + ") for " + item.getName()
                );
            }
            if (item.isTrackExpiry() && itemReq.expiryDate() == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Expiry date is required for " + item.getName()
                );
            }

            int freeQty = itemReq.freeQty() != null ? Math.max(0, itemReq.freeQty()) : 0;
            int totalQty = itemReq.receivedQty() + freeQty;
            String batchNo = itemReq.batchNo().trim().toUpperCase(Locale.ROOT);

            BigDecimal pRate = scale2(itemReq.purchaseRate());
            BigDecimal mrp = itemReq.mrp() != null ? scale2(itemReq.mrp()) : scale2(item.getMrp());
            BigDecimal saleRate = itemReq.saleRate() != null
                ? scale2(itemReq.saleRate())
                : (item.getSaleRate().signum() > 0 ? scale2(item.getSaleRate()) : mrp);
            BigDecimal gstPct = itemReq.gstPercent() != null ? scale2(itemReq.gstPercent()) : scale2(item.getGstPercent());

            BigDecimal baseAmt = pRate.multiply(BigDecimal.valueOf(itemReq.receivedQty()));
            BigDecimal gstAmt = baseAmt.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = baseAmt.add(gstAmt).setScale(2, RoundingMode.HALF_UP);

            StoreGrnItem grnItem = new StoreGrnItem();
            grnItem.setGrn(grn);
            grnItem.setItem(item);
            grnItem.setPoItemId(itemReq.poItemId());
            grnItem.setBatchNo(batchNo);
            grnItem.setExpiryDate(itemReq.expiryDate());
            grnItem.setReceivedQty(itemReq.receivedQty());
            grnItem.setFreeQty(freeQty);
            grnItem.setPurchaseRate(pRate);
            grnItem.setMrp(mrp);
            grnItem.setSaleRate(saleRate);
            grnItem.setGstPercent(gstPct);
            grnItem.setLineTotal(lineTotal);
            grn.getItems().add(grnItem);

            totalAmount = totalAmount.add(lineTotal);
            totalGst = totalGst.add(gstAmt);

            if (itemReq.poItemId() != null) {
                StorePurchaseOrderItem pi = poItemsById.get(itemReq.poItemId());
                if (pi != null) {
                    pi.setReceivedQty(pi.getReceivedQty() + itemReq.receivedQty());
                }
            }

            StoreStockBatch batch = new StoreStockBatch();
            batch.setStoreLocation(store);
            batch.setItem(item);
            batch.setSupplier(supplier);
            batch.setGrnNo(grnNo);
            batch.setReceivedDate(receivedDate);
            batch.setBatchNo(batchNo);
            batch.setExpiryDate(itemReq.expiryDate());
            batch.setReceivedQty(totalQty);
            batch.setAvailableQty(totalQty);
            batch.setPurchaseRate(pRate);
            batch.setMrp(mrp);
            batch.setSaleRate(saleRate);
            batch.setGstPercent(gstPct);
            batch.setActive(true);
            createdBatches.add(batchRepository.save(batch));
            deltaList.add(totalQty);
        }

        grn.setTotalAmount(scale2(totalAmount));
        grn.setGstAmount(scale2(totalGst));
        StoreGrn savedGrn = grnRepository.save(grn);

        for (int i = 0; i < createdBatches.size(); i++) {
            StoreStockBatch b = createdBatches.get(i);
            recordMovement(
                store, b.getItem(), b, null, "GRN_IN",
                deltaList.get(i), b.getAvailableQty(), grnNo, null,
                req.invoiceNo() != null ? "Invoice " + req.invoiceNo() : "GRN Receipt"
            );
        }

        if (po != null) {
            boolean allReceived = po.getItems().stream().allMatch(pi -> pi.getReceivedQty() >= pi.getOrderedQty());
            boolean anyReceived = po.getItems().stream().anyMatch(pi -> pi.getReceivedQty() > 0);
            po.setStatus(allReceived ? "RECEIVED" : (anyReceived ? "PARTIAL_RECEIVED" : po.getStatus()));
            poRepository.save(po);
        }

        return toGrnResponse(savedGrn, true);
    }

    // ---- 4 Stock Views: Total Hospital, Central, Ward-Wise, Item x Ward Matrix + Batches ----

    @Transactional(readOnly = true)
    public LabPageResponse<TotalHospitalStockRow> getTotalHospitalStock(String q, String itemGroup, int page, int size) {
        List<Object[]> rows = batchRepository.aggregateTotalHospitalStock(trimOrEmpty(q), trimToNull(itemGroup));
        Map<Long, Long> inTransitByItem = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByItem()) {
            inTransitByItem.put(((Number) tr[0]).longValue(), ((Number) tr[1]).longValue());
        }

        List<TotalHospitalStockRow> mapped = new ArrayList<>(rows.size());
        for (Object[] r : rows) {
            Long itemId = ((Number) r[0]).longValue();
            Integer reorder = r[6] != null ? ((Number) r[6]).intValue() : 25;
            long centralQty = toLong(r[7]);
            long pharmacyQty = toLong(r[8]);
            long wardQty = toLong(r[9]);
            long totalQty = toLong(r[10]);
            long inTransit = inTransitByItem.getOrDefault(itemId, 0L);
            String status = centralQty == 0
                ? (totalQty == 0 ? "OUT_OF_STOCK" : "CENTRAL_EMPTY")
                : (centralQty <= reorder ? "LOW_CENTRAL" : "OK");
            mapped.add(new TotalHospitalStockRow(
                itemId,
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                String.valueOf(r[3]),
                String.valueOf(r[4]),
                String.valueOf(r[5]),
                reorder,
                centralQty,
                pharmacyQty,
                wardQty,
                totalQty,
                inTransit,
                scale2(toMoney(r[11])),
                scale2(toMoney(r[12])),
                r[13] instanceof LocalDate d ? d : null,
                status
            ));
        }
        return paginateList(mapped, page, size);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<StoreWiseStockRow> getStoreWiseStock(Long storeId, String q, String itemGroup, int page, int size) {
        List<Object[]> rows = batchRepository.aggregateStoreWiseStock(storeId, trimOrEmpty(q), trimToNull(itemGroup));

        Map<String, StoreParLevel> parByKey = new HashMap<>();
        for (StoreParLevel p : parLevelRepository.findByStoreFiltered(storeId)) {
            parByKey.put(p.getStoreLocation().getId() + ":" + p.getItem().getId(), p);
        }
        Map<String, Long> inTransitByStoreItem = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByStoreAndItem()) {
            inTransitByStoreItem.put(((Number) tr[0]).longValue() + ":" + ((Number) tr[1]).longValue(), toLong(tr[2]));
        }

        List<StoreWiseStockRow> out = new ArrayList<>(rows.size());
        Set<String> seenKeys = new HashSet<>();
        for (Object[] r : rows) {
            Long locId = ((Number) r[0]).longValue();
            Long itemId = ((Number) r[4]).longValue();
            String key = locId + ":" + itemId;
            seenKeys.add(key);

            long onHand = toLong(r[9]);
            long inTransit = inTransitByStoreItem.getOrDefault(key, 0L);
            StoreParLevel par = parByKey.get(key);
            Integer minQ = par != null ? par.getMinQty() : null;
            Integer reorderQ = par != null ? par.getReorderQty() : null;
            Integer maxQ = par != null ? par.getMaxQty() : null;
            String parStatus = resolveParStatus(onHand, par);

            out.add(new StoreWiseStockRow(
                locId,
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                String.valueOf(r[3]),
                itemId,
                String.valueOf(r[5]),
                String.valueOf(r[6]),
                String.valueOf(r[7]),
                String.valueOf(r[8]),
                onHand,
                inTransit,
                minQ,
                reorderQ,
                maxQ,
                parStatus,
                scale2(toMoney(r[10])),
                scale2(toMoney(r[11])),
                r[12] instanceof LocalDate d ? d : null
            ));
        }

        // Also surface zero-stock items that have an active Par Level configured for this store
        if (storeId != null) {
            String queryLower = trimOrEmpty(q).toLowerCase(Locale.ROOT);
            String groupFilter = trimToNull(itemGroup);
            for (StoreParLevel par : parLevelRepository.findByStoreFiltered(storeId)) {
                String key = par.getStoreLocation().getId() + ":" + par.getItem().getId();
                if (seenKeys.contains(key)) continue;
                StoreItem item = par.getItem();
                if (groupFilter != null && !groupFilter.equalsIgnoreCase(item.getItemGroup())) continue;
                if (!queryLower.isEmpty()
                    && !item.getItemCode().toLowerCase(Locale.ROOT).contains(queryLower)
                    && !item.getName().toLowerCase(Locale.ROOT).contains(queryLower)) {
                    continue;
                }
                StoreLocation loc = par.getStoreLocation();
                out.add(new StoreWiseStockRow(
                    loc.getId(), loc.getStoreCode(), loc.getStoreName(), loc.getStoreType(),
                    item.getId(), item.getItemCode(), item.getName(), item.getItemGroup(), item.getUom(),
                    0L, inTransitByStoreItem.getOrDefault(key, 0L),
                    par.getMinQty(), par.getReorderQty(), par.getMaxQty(),
                    "CRITICAL", BigDecimal.ZERO, BigDecimal.ZERO, null
                ));
            }
        }

        return paginateList(out, page, size);
    }

    @Transactional(readOnly = true)
    public ItemMatrixResponse getItemStoreMatrix(String q, String itemGroup, int page, int size) {
        List<StoreLocationResponse> stores = listLocations(null, true);
        List<Object[]> storeItemAgg = batchRepository.aggregateStoreWiseStock(null, trimOrEmpty(q), trimToNull(itemGroup));

        Map<Long, Map<String, Long>> qtyByItemAndStore = new HashMap<>();
        for (Object[] r : storeItemAgg) {
            String storeCode = String.valueOf(r[1]);
            Long itemId = ((Number) r[4]).longValue();
            long qty = toLong(r[9]);
            qtyByItemAndStore.computeIfAbsent(itemId, k -> new HashMap<>()).put(storeCode, qty);
        }

        Map<Long, Long> inTransitByItem = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByItem()) {
            inTransitByItem.put(((Number) tr[0]).longValue(), toLong(tr[1]));
        }

        List<StoreItem> items = itemRepository.searchList(trimOrEmpty(q), trimToNull(itemGroup), true);
        List<ItemMatrixRow> matrixRows = new ArrayList<>(items.size());
        for (StoreItem item : items) {
            Map<String, Long> perStore = qtyByItemAndStore.getOrDefault(item.getId(), Map.of());
            long total = 0L;
            Map<String, Long> orderedMap = new LinkedHashMap<>();
            for (StoreLocationResponse st : stores) {
                long v = perStore.getOrDefault(st.storeCode(), 0L);
                orderedMap.put(st.storeCode(), v);
                total += v;
            }
            matrixRows.add(new ItemMatrixRow(
                item.getId(),
                item.getItemCode(),
                item.getName(),
                item.getItemGroup(),
                item.getUom(),
                orderedMap,
                total,
                inTransitByItem.getOrDefault(item.getId(), 0L)
            ));
        }

        return new ItemMatrixResponse(stores, paginateList(matrixRows, page, size));
    }

    @Transactional(readOnly = true)
    public LabPageResponse<StoreBatchResponse> searchBatches(
        Long storeId, Long itemId, String itemGroup, String q, boolean inStockOnly, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreStockBatch> res = batchRepository.searchBatches(
            storeId, itemId, trimToNull(itemGroup), trimOrEmpty(q), inStockOnly, pageable
        );
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(60);
        return LabPageResponse.from(res, b -> toBatchResponse(b, today, soon));
    }

    @Transactional
    public StoreBatchResponse adjustStock(StockAdjustmentRequest req) {
        String type = req.movementType().trim().toUpperCase(Locale.ROOT);
        if (!ADJUSTMENT_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported adjustment type: " + req.movementType());
        }
        StoreStockBatch batch = batchRepository.findByIdForUpdate(req.batchId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock batch not found"));
        int delta = "ADJUSTMENT_IN".equals(type) ? req.qty() : -req.qty();
        int nextQty = batch.getAvailableQty() + delta;
        if (nextQty < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient batch quantity for adjustment");
        }
        batch.setAvailableQty(nextQty);
        StoreStockBatch saved = batchRepository.save(batch);
        recordMovement(
            saved.getStoreLocation(), saved.getItem(), saved, null, type,
            delta, nextQty, "ADJ-" + LocalDate.now().format(DATE), null,
            trimOrDefault(req.remarks(), type)
        );
        LocalDate today = LocalDate.now();
        return toBatchResponse(saved, today, today.plusDays(60));
    }

    @Transactional(readOnly = true)
    public LabPageResponse<StoreMovementResponse> searchMovements(
        Long storeId, Long itemId, String movementType, String q, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreStockMovement> res = movementRepository.searchMovements(
            storeId, itemId, trimToNull(movementType), trimOrEmpty(q), pageable
        );
        return LabPageResponse.from(res, m -> new StoreMovementResponse(
            m.getId(),
            m.getStoreLocation().getId(),
            m.getStoreLocation().getStoreName(),
            m.getItem().getId(),
            m.getItem().getItemCode(),
            m.getItem().getName(),
            m.getBatch().getBatchNo(),
            m.getCounterpartyStore() != null ? m.getCounterpartyStore().getStoreName() : null,
            m.getMovementType(),
            m.getQtyChange(),
            m.getBalanceAfter(),
            m.getReferenceCode(),
            m.getIpid(),
            m.getRemarks(),
            m.getMovedAt(),
            m.getMovedBy()
        ));
    }

    // ---- Par Levels ----

    @Transactional(readOnly = true)
    public List<ParLevelResponse> listParLevels(Long storeId, boolean belowParOnly) {
        List<StoreParLevel> pars = parLevelRepository.findByStoreFiltered(storeId);
        List<ParLevelResponse> out = new ArrayList<>();
        for (StoreParLevel p : pars) {
            long current = Optional.ofNullable(
                batchRepository.sumAvailableQty(p.getStoreLocation().getId(), p.getItem().getId())
            ).orElse(0L);
            String status = resolveParStatus(current, p);
            if (belowParOnly && "OK".equals(status) || (belowParOnly && "OVERSTOCK".equals(status))) {
                continue;
            }
            long suggested = current <= p.getReorderQty()
                ? Math.max(0L, p.getMaxQty() - current)
                : 0L;
            out.add(new ParLevelResponse(
                p.getId(),
                p.getStoreLocation().getId(),
                p.getStoreLocation().getStoreCode(),
                p.getStoreLocation().getStoreName(),
                p.getStoreLocation().getStoreType(),
                p.getItem().getId(),
                p.getItem().getItemCode(),
                p.getItem().getName(),
                p.getItem().getUom(),
                p.getMinQty(),
                p.getReorderQty(),
                p.getMaxQty(),
                current,
                suggested,
                status
            ));
        }
        return out;
    }

    @Transactional
    public ParLevelResponse upsertParLevel(ParLevelRequest req) {
        if (req.maxQty() < req.reorderQty() || req.reorderQty() < req.minQty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Par level must satisfy minQty <= reorderQty <= maxQty"
            );
        }
        StoreLocation store = locationRepository.findById(req.storeLocationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"));
        StoreItem item = itemRepository.findById(req.itemId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found"));

        StoreParLevel par = parLevelRepository.findByStoreLocationIdAndItemId(store.getId(), item.getId())
            .orElseGet(StoreParLevel::new);
        par.setStoreLocation(store);
        par.setItem(item);
        par.setMinQty(req.minQty());
        par.setReorderQty(req.reorderQty());
        par.setMaxQty(req.maxQty());
        par.setActive(true);
        StoreParLevel saved = parLevelRepository.save(par);
        long current = Optional.ofNullable(batchRepository.sumAvailableQty(store.getId(), item.getId())).orElse(0L);
        return new ParLevelResponse(
            saved.getId(), store.getId(), store.getStoreCode(), store.getStoreName(), store.getStoreType(),
            item.getId(), item.getItemCode(), item.getName(), item.getUom(),
            saved.getMinQty(), saved.getReorderQty(), saved.getMaxQty(),
            current, current <= saved.getReorderQty() ? Math.max(0L, saved.getMaxQty() - current) : 0L,
            resolveParStatus(current, saved)
        );
    }

    // ---- Indents & FEFO Stock Issues ----

    @Transactional(readOnly = true)
    public LabPageResponse<StoreIndentResponse> listIndents(Long requestingStoreId, Long supplyingStoreId, String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreIndent> p = indentRepository.search(requestingStoreId, supplyingStoreId, trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, ind -> toIndentResponse(ind, false));
    }

    @Transactional(readOnly = true)
    public StoreIndentResponse getIndent(Long id) {
        StoreIndent indent = indentRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Indent not found"));
        return toIndentResponse(indent, true);
    }

    @Transactional
    public StoreIndentResponse createIndent(StoreIndentRequest req) {
        StoreLocation reqStore = locationRepository.findById(req.requestingStoreId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requesting store not found"));
        StoreLocation supStore = req.supplyingStoreId() != null
            ? locationRepository.findById(req.supplyingStoreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplying store not found"))
            : resolveCentralStore();
        if (reqStore.getId().equals(supStore.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Requesting store and supplying store must differ");
        }

        StoreIndent indent = new StoreIndent();
        indent.setIndentNo(nextDailyCode("IND-", () -> indentRepository.findMaxIndentNoByPrefix("IND-" + LocalDate.now().format(DATE)), indentRepository::existsByIndentNoIgnoreCase));
        indent.setRequestingStore(reqStore);
        indent.setSupplyingStore(supStore);
        indent.setPriority(trimOrDefault(req.priority(), "ROUTINE").toUpperCase(Locale.ROOT));
        indent.setIndentType(trimOrDefault(req.indentType(), "REPLENISHMENT").toUpperCase(Locale.ROOT));
        indent.setIpid(trimToNull(req.ipid()));
        indent.setStatus("SUBMITTED");
        indent.setRequestedBy(SecurityUtils.currentUsernameOrSystem());
        indent.setRequestedAt(LocalDateTime.now());
        indent.setRemarks(trimToNull(req.remarks()));

        for (IndentItemRequest lineReq : req.items()) {
            StoreIndentItem line = new StoreIndentItem();
            line.setIndent(indent);
            if (lineReq.itemId() != null) {
                StoreItem item = itemRepository.findById(lineReq.itemId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found: " + lineReq.itemId()));
                if ("MEDICINE".equalsIgnoreCase(item.getItemGroup())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medicines must be indented from Pharmacy Store: " + item.getName());
                }
                line.setItem(item);
                line.setCustomItem(false);
            } else {
                String customName = trimToNull(lineReq.customItemName());
                if (customName == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Either itemId or customItemName is required for each indent line");
                }
                line.setItem(null);
                line.setCustomItem(true);
                line.setCustomItemName(customName);
                line.setCustomUom(trimOrDefault(lineReq.customUom(), "NOS").toUpperCase(Locale.ROOT));
                line.setCustomSpec(trimToNull(lineReq.customSpec()));
            }
            line.setRequestedQty(lineReq.requestedQty());
            line.setApprovedQty(lineReq.requestedQty());
            line.setIssuedQty(0);
            line.setReceivedQty(0);
            line.setRemarks(trimToNull(lineReq.remarks()));
            indent.getItems().add(line);
        }

        return toIndentResponse(indentRepository.save(indent), true);
    }

    @Transactional
    public StoreIndentResponse convertCustomIndentItem(Long indentId, Long indentItemId, ConvertCustomIndentItemRequest req) {
        StoreIndent indent = indentRepository.findByIdDetailed(indentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Indent not found"));
        StoreIndentItem line = indent.getItems().stream()
            .filter(it -> it.getId().equals(indentItemId))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Indent item not found"));
        if (line.getItem() != null && !line.isCustomItem()) {
            return toIndentResponse(indent, true);
        }

        StoreItem resolved;
        if (req != null && req.mapToItemId() != null) {
            resolved = itemRepository.findById(req.mapToItemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target store item not found"));
            if ("MEDICINE".equalsIgnoreCase(resolved.getItemGroup())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot map General Store custom indent to a Pharmacy medicine");
            }
        } else {
            String customName = trimOrDefault(line.getCustomItemName(), "Custom General Item");
            String code = req != null && trimToNull(req.newItemCode()) != null
                ? req.newItemCode().trim().toUpperCase(Locale.ROOT)
                : generateCustomGeneralItemCode();
            if (itemRepository.existsByItemCodeIgnoreCase(code)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Item code already exists: " + code);
            }
            String group = req != null ? trimOrDefault(req.itemGroup(), "CUSTOM_GENERAL").toUpperCase(Locale.ROOT) : "CUSTOM_GENERAL";
            if (!VALID_ITEM_GROUPS.contains(group) || "MEDICINE".equals(group)) {
                group = "CUSTOM_GENERAL";
            }
            StoreItem created = new StoreItem();
            created.setItemCode(code);
            created.setName(customName);
            created.setGenericOrSpec(trimToNull(line.getCustomSpec()));
            created.setItemGroup(group);
            created.setCategory(group);
            created.setUom(req != null && trimToNull(req.uom()) != null
                ? req.uom().trim().toUpperCase(Locale.ROOT)
                : trimOrDefault(line.getCustomUom(), "NOS").toUpperCase(Locale.ROOT));
            created.setGstPercent(req != null && req.gstPercent() != null ? scale2(req.gstPercent()) : new BigDecimal("12.00"));
            created.setPurchaseRate(req != null && req.purchaseRate() != null ? scale2(req.purchaseRate()) : BigDecimal.ZERO);
            created.setMrp(req != null && req.mrp() != null ? scale2(req.mrp()) : BigDecimal.ZERO);
            created.setSaleRate(created.getMrp());
            created.setTrackBatch(true);
            created.setTrackExpiry(false);
            created.setBillable(false);
            created.setCentralReorderLevel(10);
            created.setActive(true);
            resolved = itemRepository.save(created);
        }

        line.setItem(resolved);
        line.setCustomItem(false);
        return toIndentResponse(indentRepository.save(indent), true);
    }

    @Transactional
    public StoreIndentResponse generateBelowParIndent(Long storeId, String remarks) {
        List<ParLevelResponse> below = listParLevels(storeId, true);
        List<IndentItemRequest> lines = below.stream()
            .filter(p -> p.suggestedIndentQty() > 0)
            .map(p -> new IndentItemRequest(p.itemId(), (int) p.suggestedIndentQty(), "Auto-filled from Par (" + p.parStatus() + ")"))
            .toList();
        if (lines.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No below-par items found for this store.");
        }
        return createIndent(new StoreIndentRequest(
            storeId,
            null,
            "ROUTINE",
            "REPLENISHMENT",
            null,
            trimOrDefault(remarks, "Auto-generated below-par replenishment indent"),
            lines
        ));
    }

    @Transactional
    public StoreIndentResponse decideIndent(Long id, IndentDecisionRequest req) {
        StoreIndent indent = indentRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Indent not found"));
        String action = req.action().trim().toUpperCase(Locale.ROOT);
        if ("APPROVE".equals(action)) {
            if (!"SUBMITTED".equals(indent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only SUBMITTED indents can be approved");
            }
            if (req.approvedLines() != null && !req.approvedLines().isEmpty()) {
                Map<Long, Integer> overrideByLine = new HashMap<>();
                for (IndentApproveLine al : req.approvedLines()) {
                    overrideByLine.put(al.indentItemId(), al.approvedQty());
                }
                for (StoreIndentItem item : indent.getItems()) {
                    if (overrideByLine.containsKey(item.getId())) {
                        item.setApprovedQty(overrideByLine.get(item.getId()));
                    }
                }
            }
            indent.setStatus("APPROVED");
            indent.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
            indent.setApprovedAt(LocalDateTime.now());
        } else if ("REJECT".equals(action) || "CANCEL".equals(action)) {
            if (List.of("ISSUED", "RECEIVED").contains(indent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot " + action + " an issued indent");
            }
            indent.setStatus("REJECT".equals(action) ? "REJECTED" : "CANCELLED");
            indent.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
            indent.setApprovedAt(LocalDateTime.now());
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported indent action: " + req.action());
        }
        if (trimToNull(req.remarks()) != null) {
            indent.setRemarks(req.remarks().trim());
        }
        return toIndentResponse(indentRepository.save(indent), true);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<StoreIssueResponse> listIssues(Long fromStoreId, Long toStoreId, String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreIssue> p = issueRepository.search(fromStoreId, toStoreId, trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, iss -> toIssueResponse(iss, false));
    }

    @Transactional(readOnly = true)
    public StoreIssueResponse getIssue(Long id) {
        StoreIssue issue = issueRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue record not found"));
        return toIssueResponse(issue, true);
    }

    /**
     * Dispatches stock from Central Store (or any store) to a destination Ward/Dept store using FEFO row-level locks.
     * Enters IN_TRANSIT status until destination ward confirms receipt.
     */
    @Transactional
    public StoreIssueResponse issueStock(StoreIssueRequest req) {
        LocalDate today = LocalDate.now();
        StoreIndent indent = null;
        if (req.indentId() != null) {
            indent = indentRepository.findByIdDetailed(req.indentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Indent not found"));
            if (List.of("REJECTED", "CANCELLED", "RECEIVED").contains(indent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot issue against indent in status: " + indent.getStatus());
            }
            if ("SUBMITTED".equals(indent.getStatus())) {
                indent.setStatus("APPROVED");
                indent.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
                indent.setApprovedAt(LocalDateTime.now());
            }
        }

        StoreLocation fromStore = req.fromStoreId() != null
            ? locationRepository.findById(req.fromStoreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source store not found"))
            : (indent != null ? indent.getSupplyingStore() : resolveCentralStore());
        StoreLocation toStore = locationRepository.findById(req.toStoreId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination store not found"));
        if (fromStore.getId().equals(toStore.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source and destination store must be different");
        }

        String issueType = trimOrDefault(req.issueType(), indent != null ? "INDENT_ISSUE" : "DIRECT_TRANSFER").toUpperCase(Locale.ROOT);
        String issueNo = nextDailyCode("ISS-", () -> issueRepository.findMaxIssueNoByPrefix("ISS-" + today.format(DATE)), issueRepository::existsByIssueNoIgnoreCase);

        StoreIssue issue = new StoreIssue();
        issue.setIssueNo(issueNo);
        issue.setIndent(indent);
        issue.setFromStore(fromStore);
        issue.setToStore(toStore);
        issue.setIssueType(issueType);
        issue.setStatus("IN_TRANSIT");
        issue.setDispatchedAt(LocalDateTime.now());
        issue.setDispatchedBy(SecurityUtils.currentUsernameOrSystem());
        issue.setRemarks(trimToNull(req.remarks()));

        Map<Long, StoreIndentItem> indentItemsById = new HashMap<>();
        if (indent != null) {
            for (StoreIndentItem ii : indent.getItems()) {
                indentItemsById.put(ii.getId(), ii);
            }
        }

        String movType = "RETURN_TO_CENTRAL".equals(issueType) ? "RETURN_OUT" : "TRANSFER_OUT";

        for (IssueLineRequest lineReq : req.items()) {
            if (lineReq.indentItemId() != null) {
                StoreIndentItem linked = indentItemsById.get(lineReq.indentItemId());
                if (linked != null && (linked.getItem() == null || linked.isCustomItem())) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Custom indent item '" + linked.getCustomItemName() + "' must be converted to a catalog item before issuing"
                    );
                }
            }
            StoreItem item = itemRepository.findById(lineReq.itemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found: " + lineReq.itemId()));

            int remaining = lineReq.qty();
            List<StoreStockBatch> batches;
            if (lineReq.batchId() != null) {
                StoreStockBatch explicit = batchRepository.findByIdForUpdate(lineReq.batchId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Batch not found: " + lineReq.batchId()));
                if (!explicit.getStoreLocation().getId().equals(fromStore.getId()) || !explicit.getItem().getId().equals(item.getId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected batch does not match source store and item");
                }
                batches = List.of(explicit);
            } else {
                batches = batchRepository.findAvailableBatchesFefoForUpdate(fromStore.getId(), item.getId(), today);
            }

            for (StoreStockBatch batch : batches) {
                if (remaining <= 0) break;
                int avail = batch.getAvailableQty();
                if (avail <= 0) continue;
                int take = Math.min(avail, remaining);
                batch.setAvailableQty(avail - take);
                batchRepository.save(batch);

                StoreIssueItem issItem = new StoreIssueItem();
                issItem.setIssue(issue);
                issItem.setIndentItemId(lineReq.indentItemId());
                issItem.setItem(item);
                issItem.setSourceBatch(batch);
                issItem.setBatchNo(batch.getBatchNo());
                issItem.setExpiryDate(batch.getExpiryDate());
                issItem.setIssuedQty(take);
                issItem.setReceivedQty(0);
                issItem.setDiscrepancyQty(0);
                issItem.setPurchaseRate(batch.getPurchaseRate());
                issItem.setMrp(batch.getMrp());
                issItem.setSaleRate(batch.getSaleRate());
                issItem.setGstPercent(batch.getGstPercent());
                issItem.setRemarks(trimToNull(lineReq.remarks()));
                issue.getItems().add(issItem);

                recordMovement(
                    fromStore, item, batch, toStore, movType,
                    -take, batch.getAvailableQty(), issueNo, indent != null ? indent.getIpid() : null,
                    "Issued to " + toStore.getStoreName()
                );
                remaining -= take;
            }

            if (remaining > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock in " + fromStore.getStoreName() + " for " + item.getName() + " (short by " + remaining + ")"
                );
            }

            if (lineReq.indentItemId() != null) {
                StoreIndentItem ii = indentItemsById.get(lineReq.indentItemId());
                if (ii != null) {
                    ii.setIssuedQty(ii.getIssuedQty() + lineReq.qty());
                }
            }
        }

        StoreIssue savedIssue = issueRepository.save(issue);
        if (indent != null) {
            boolean allIssued = indent.getItems().stream().allMatch(ii -> ii.getIssuedQty() >= Math.max(1, ii.getApprovedQty()));
            indent.setStatus(allIssued ? "ISSUED" : "PARTIAL_ISSUED");
            indentRepository.save(indent);
        }

        return toIssueResponse(savedIssue, true);
    }

    /**
     * Destination Ward/Store confirms receipt of IN_TRANSIT issue, adding stock into destination batch ledger.
     */
    @Transactional
    public StoreIssueResponse receiveIssue(Long issueId, StoreIssueReceiveRequest req) {
        StoreIssue issue = issueRepository.findByIdDetailed(issueId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue not found"));
        if (!"IN_TRANSIT".equals(issue.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only IN_TRANSIT issues can be received");
        }

        Map<Long, IssueReceiveLineRequest> lineOverrides = new HashMap<>();
        if (req != null && req.lines() != null) {
            for (IssueReceiveLineRequest lr : req.lines()) {
                lineOverrides.put(lr.issueItemId(), lr);
            }
        }

        boolean anyDiscrepancy = false;
        StoreLocation toStore = issue.getToStore();
        StoreLocation fromStore = issue.getFromStore();
        String movType = "RETURN_TO_CENTRAL".equals(issue.getIssueType()) ? "RETURN_IN" : "TRANSFER_IN";

        Map<Long, StoreIndentItem> indentItemsById = new HashMap<>();
        if (issue.getIndent() != null) {
            StoreIndent fullIndent = indentRepository.findByIdDetailed(issue.getIndent().getId()).orElse(null);
            if (fullIndent != null) {
                for (StoreIndentItem ii : fullIndent.getItems()) {
                    indentItemsById.put(ii.getId(), ii);
                }
            }
        }

        for (StoreIssueItem issItem : issue.getItems()) {
            IssueReceiveLineRequest ov = lineOverrides.get(issItem.getId());
            int recvQty = ov != null ? ov.receivedQty() : issItem.getIssuedQty();
            if (recvQty > issItem.getIssuedQty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Received qty cannot exceed issued qty for " + issItem.getItem().getName());
            }
            int discrepancy = issItem.getIssuedQty() - recvQty;
            if (discrepancy > 0) anyDiscrepancy = true;

            issItem.setReceivedQty(recvQty);
            issItem.setDiscrepancyQty(discrepancy);
            if (ov != null && trimToNull(ov.remarks()) != null) {
                issItem.setRemarks(ov.remarks().trim());
            }

            if (recvQty > 0) {
                StoreStockBatch targetBatch = batchRepository
                    .findFirstByStoreLocationIdAndItemIdAndBatchNoIgnoreCaseAndActiveTrue(
                        toStore.getId(), issItem.getItem().getId(), issItem.getBatchNo()
                    )
                    .orElseGet(() -> {
                        StoreStockBatch nb = new StoreStockBatch();
                        nb.setStoreLocation(toStore);
                        nb.setItem(issItem.getItem());
                        nb.setSupplier(issItem.getSourceBatch().getSupplier());
                        nb.setGrnNo(issue.getIssueNo());
                        nb.setReceivedDate(LocalDate.now());
                        nb.setBatchNo(issItem.getBatchNo());
                        nb.setExpiryDate(issItem.getExpiryDate());
                        nb.setReceivedQty(0);
                        nb.setAvailableQty(0);
                        nb.setPurchaseRate(issItem.getPurchaseRate());
                        nb.setMrp(issItem.getMrp());
                        nb.setSaleRate(issItem.getSaleRate());
                        nb.setGstPercent(issItem.getGstPercent());
                        nb.setActive(true);
                        return nb;
                    });
                targetBatch.setReceivedQty(targetBatch.getReceivedQty() + recvQty);
                targetBatch.setAvailableQty(targetBatch.getAvailableQty() + recvQty);
                StoreStockBatch savedTarget = batchRepository.save(targetBatch);
                issItem.setTargetBatch(savedTarget);

                recordMovement(
                    toStore, issItem.getItem(), savedTarget, fromStore, movType,
                    recvQty, savedTarget.getAvailableQty(), issue.getIssueNo(),
                    issue.getIndent() != null ? issue.getIndent().getIpid() : null,
                    "Received from " + fromStore.getStoreName()
                );
            }

            if (issItem.getIndentItemId() != null && indentItemsById.containsKey(issItem.getIndentItemId())) {
                StoreIndentItem ii = indentItemsById.get(issItem.getIndentItemId());
                ii.setReceivedQty(ii.getReceivedQty() + recvQty);
            }
        }

        issue.setStatus(anyDiscrepancy ? "DISCREPANCY" : "RECEIVED");
        issue.setReceivedAt(LocalDateTime.now());
        issue.setReceivedBy(SecurityUtils.currentUsernameOrSystem());
        if (req != null && trimToNull(req.remarks()) != null) {
            issue.setRemarks(req.remarks().trim());
        }
        StoreIssue savedIssue = issueRepository.save(issue);

        if (issue.getIndent() != null) {
            StoreIndent fullIndent = indentRepository.findByIdDetailed(issue.getIndent().getId()).orElse(null);
            if (fullIndent != null && "ISSUED".equals(fullIndent.getStatus())) {
                boolean allReceived = fullIndent.getItems().stream()
                    .allMatch(ii -> ii.getReceivedQty() >= ii.getIssuedQty());
                if (allReceived) {
                    fullIndent.setStatus("RECEIVED");
                }
                indentRepository.save(fullIndent);
            }
        }

        return toIssueResponse(savedIssue, true);
    }

    // ---- Ward Consumption & Optional IP Billing Link ----

    @Transactional(readOnly = true)
    public LabPageResponse<WardConsumptionResponse> listConsumptions(
        Long storeId, LocalDate fromDate, LocalDate toDate, String q, int page, int size
    ) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<StoreWardConsumption> p = consumptionRepository.search(storeId, fromDt, toDt, trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, this::toConsumptionResponse);
    }

    @Transactional
    public List<WardConsumptionResponse> recordConsumption(WardConsumptionRequest req) {
        LocalDate today = LocalDate.now();
        StoreLocation store = locationRepository.findById(req.storeLocationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"));
        StoreItem item = itemRepository.findById(req.itemId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store item not found"));

        String mode = trimOrDefault(req.consumptionMode(), item.isBillable() && trimToNull(req.ipid()) != null ? "PATIENT_BILLABLE" : "FLOOR_STOCK")
            .toUpperCase(Locale.ROOT);
        if (!Set.of("FLOOR_STOCK", "PATIENT_BILLABLE").contains(mode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported consumption mode: " + mode);
        }
        String ipid = trimToNull(req.ipid());
        if ("PATIENT_BILLABLE".equals(mode) && ipid == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID is required for PATIENT_BILLABLE consumption");
        }

        List<StoreStockBatch> batches;
        if (req.batchId() != null) {
            StoreStockBatch explicit = batchRepository.findByIdForUpdate(req.batchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Batch not found"));
            if (!explicit.getStoreLocation().getId().equals(store.getId()) || !explicit.getItem().getId().equals(item.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected batch does not match store and item");
            }
            batches = List.of(explicit);
        } else {
            batches = batchRepository.findAvailableBatchesFefoForUpdate(store.getId(), item.getId(), today);
        }

        int remaining = req.qty();
        List<WardConsumptionResponse> savedList = new ArrayList<>();
        String movType = "PATIENT_BILLABLE".equals(mode) ? "PATIENT_ISSUE" : "FLOOR_CONSUME";
        String sourceModule = trimOrDefault(req.sourceModule(), "STORE").toUpperCase(Locale.ROOT);

        for (StoreStockBatch batch : batches) {
            if (remaining <= 0) break;
            int avail = batch.getAvailableQty();
            if (avail <= 0) continue;
            int take = Math.min(avail, remaining);
            batch.setAvailableQty(avail - take);
            batchRepository.save(batch);

            BigDecimal unitCost = "PATIENT_BILLABLE".equals(mode) && batch.getSaleRate().signum() > 0
                ? batch.getSaleRate()
                : batch.getPurchaseRate();
            BigDecimal totalCost = unitCost.multiply(BigDecimal.valueOf(take)).setScale(2, RoundingMode.HALF_UP);

            String consNo = nextDailyCode("CONS-", () -> consumptionRepository.findMaxConsumptionNoByPrefix("CONS-" + today.format(DATE)), consumptionRepository::existsByConsumptionNoIgnoreCase);

            Long billedChargeId = null;
            if ("PATIENT_BILLABLE".equals(mode) && req.postToIpBilling() && ipid != null && billingServiceProvider != null) {
                IpBillingService billing = billingServiceProvider.getIfAvailable();
                IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid).orElse(null);
                if (billing != null && adm != null && !"CANCELLED".equalsIgnoreCase(adm.getStatus())) {
                    IpBillingLedgerResponse ledger = billing.postCharge(new IpChargeRequest(
                        adm.getId(),
                        null,
                        item.getName() + " (" + consNo + ")",
                        item.getItemCode(),
                        "Central Store Consumables",
                        take,
                        unitCost,
                        BigDecimal.ZERO,
                        "CENTRAL_STORE",
                        null,
                        "ROUTINE"
                    ));
                    if (ledger != null && ledger.charges() != null && !ledger.charges().isEmpty()) {
                        billedChargeId = ledger.charges().get(0).id();
                    }
                }
            }

            StoreWardConsumption cons = new StoreWardConsumption();
            cons.setConsumptionNo(consNo);
            cons.setStoreLocation(store);
            cons.setItem(item);
            cons.setBatch(batch);
            cons.setQty(take);
            cons.setUnitCost(scale2(unitCost));
            cons.setTotalCost(totalCost);
            cons.setConsumptionMode(mode);
            cons.setIpid(ipid);
            cons.setSourceModule(sourceModule);
            cons.setBilledChargeId(billedChargeId);
            cons.setRemarks(trimToNull(req.remarks()));
            StoreWardConsumption saved = consumptionRepository.save(cons);

            recordMovement(
                store, item, batch, null, movType,
                -take, batch.getAvailableQty(), consNo, ipid,
                trimOrDefault(req.remarks(), "Ward consumption (" + mode + ")")
            );

            savedList.add(toConsumptionResponse(saved));
            remaining -= take;
        }

        if (remaining > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Insufficient stock in " + store.getStoreName() + " for " + item.getName()
            );
        }
        return savedList;
    }

    // ---- Dashboard & Reports ----

    @Transactional(readOnly = true)
    public StoreDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(60);

        List<Object[]> sumRows = batchRepository.summarizeDashboardStock(today, soon);
        Object[] s = sumRows.isEmpty() ? new Object[6] : sumRows.get(0);

        long totalUnits = toLong(s[0]);
        BigDecimal totalVal = scale2(toMoney(s[1]));
        BigDecimal centralVal = scale2(toMoney(s[2]));
        BigDecimal subVal = scale2(toMoney(s[3]));
        long nearExpiryCount = toLong(s[4]);
        long expiredCount = toLong(s[5]);

        long pendingIndents = indentRepository.countByStatusIn(List.of("SUBMITTED", "APPROVED", "PARTIAL_ISSUED"));
        long inTransitIssues = issueRepository.countByStatus("IN_TRANSIT");
        long belowParCount = listParLevels(null, true).size();

        List<Object[]> totalRows = batchRepository.aggregateTotalHospitalStock("", null);
        long centralLowCount = totalRows.stream()
            .filter(r -> {
                long cQty = toLong(r[7]);
                int reorder = r[6] != null ? ((Number) r[6]).intValue() : 25;
                return cQty <= reorder;
            })
            .count();

        Map<Long, StoreValueRow> byStore = new LinkedHashMap<>();
        for (StoreLocation loc : locationRepository.findByActiveTrueOrderByStoreTypeAscStoreNameAsc()) {
            byStore.put(loc.getId(), new StoreValueRow(
                loc.getId(), loc.getStoreCode(), loc.getStoreName(), loc.getStoreType(), 0L, 0L, BigDecimal.ZERO
            ));
        }
        for (Object[] r : batchRepository.aggregateStoreWiseStock(null, "", null)) {
            Long locId = ((Number) r[0]).longValue();
            StoreValueRow prev = byStore.get(locId);
            if (prev != null) {
                byStore.put(locId, new StoreValueRow(
                    prev.storeLocationId(), prev.storeCode(), prev.storeName(), prev.storeType(),
                    prev.itemCount() + 1,
                    prev.totalQty() + toLong(r[9]),
                    scale2(prev.stockValue().add(toMoney(r[10])))
                ));
            }
        }

        return new StoreDashboardResponse(
            itemRepository.count(),
            locationRepository.findByActiveTrueOrderByStoreTypeAscStoreNameAsc().size(),
            totalUnits,
            totalVal,
            centralVal,
            subVal,
            pendingIndents,
            inTransitIssues,
            nearExpiryCount,
            expiredCount,
            belowParCount,
            centralLowCount,
            new ArrayList<>(byStore.values())
        );
    }

    @Transactional(readOnly = true)
    public List<StoreBatchResponse> getExpiryReport(int days, Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(Math.max(0, days));
        LocalDate soon = today.plusDays(60);
        return batchRepository.findExpiringBatches(cutoff, storeId).stream()
            .map(b -> toBatchResponse(b, today, soon))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<WardConsumptionSummaryRow> getWardConsumptionSummary(Long storeId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        return consumptionRepository.summarizeConsumptionByStore(storeId, fromDt, toDt).stream()
            .map(r -> new WardConsumptionSummaryRow(
                ((Number) r[0]).longValue(),
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                String.valueOf(r[3]),
                toLong(r[4]),
                toLong(r[5]),
                scale2(toMoney(r[6])),
                scale2(toMoney(r[7])),
                scale2(toMoney(r[8]))
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AbcItemRow> getAbcAnalysis(Long storeId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        List<Object[]> raw = consumptionRepository.summarizeConsumptionByItemAbc(storeId, fromDt, toDt);
        BigDecimal grandTotal = raw.stream()
            .map(r -> toMoney(r[6]))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        double cumPct = 0.0;
        List<AbcItemRow> out = new ArrayList<>(raw.size());
        for (Object[] r : raw) {
            BigDecimal cost = scale2(toMoney(r[6]));
            double share = grandTotal.signum() > 0
                ? cost.multiply(new BigDecimal("100")).divide(grandTotal, 2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
            cumPct = Math.min(100.0, Math.round((cumPct + share) * 100.0) / 100.0);
            String cls = cumPct <= 70.0 ? "A" : (cumPct <= 90.0 ? "B" : "C");
            out.add(new AbcItemRow(
                ((Number) r[0]).longValue(),
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                String.valueOf(r[3]),
                String.valueOf(r[4]),
                toLong(r[5]),
                cost,
                share,
                cumPct,
                cls
            ));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<StoreGrnResponse> getPurchaseRegister(LocalDate fromDate, LocalDate toDate) {
        return grnRepository.findForPurchaseRegister(fromDate, toDate).stream()
            .map(g -> toGrnResponse(g, false))
            .toList();
    }

    // ---- Helpers ----

    private String generateCustomGeneralItemCode() {
        long serial = itemRepository.count() + 1;
        String candidate = "GEN-CUST-" + String.format("%04d", serial);
        while (itemRepository.existsByItemCodeIgnoreCase(candidate)) {
            serial++;
            candidate = "GEN-CUST-" + String.format("%04d", serial);
        }
        return candidate;
    }

    @Transactional(readOnly = true)
    public StoreGrnInvoiceFileResponse getGrnInvoiceFile(Long grnId) {
        StoreGrn grn = grnRepository.findById(grnId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "GRN not found"));
        if (trimToNull(grn.getInvoiceFileData()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No invoice file uploaded for GRN " + grn.getGrnNo());
        }
        return new StoreGrnInvoiceFileResponse(
            grn.getId(),
            grn.getGrnNo(),
            grn.getInvoiceNo(),
            grn.getInvoiceFileName(),
            grn.getInvoiceFileType(),
            grn.getInvoiceFileSize(),
            grn.getInvoiceFileData()
        );
    }

    private void validateAndAttachInvoiceFile(
        StoreGrn grn,
        String fileName,
        String fileType,
        Long declaredSize,
        String fileData
    ) {
        String cleanData = fileData.trim();
        String base64Payload = cleanData.contains(",") ? cleanData.substring(cleanData.indexOf(',') + 1) : cleanData;
        long estimatedBytes = (long) Math.ceil(base64Payload.length() * 3.0 / 4.0);
        if ((declaredSize != null && declaredSize > MAX_INVOICE_BYTES) || estimatedBytes > MAX_INVOICE_BYTES + 64) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Uploaded invoice exceeds maximum limit of 2 MB"
            );
        }
        String normalizedType = trimToNull(fileType);
        if (normalizedType != null && !ALLOWED_INVOICE_TYPES.contains(normalizedType.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only PDF, JPG, or PNG invoice files are allowed"
            );
        }
        grn.setInvoiceFileName(trimOrDefault(fileName, "vendor-invoice.pdf"));
        grn.setInvoiceFileType(normalizedType != null ? normalizedType.toLowerCase(Locale.ROOT) : "application/pdf");
        grn.setInvoiceFileSize(declaredSize != null ? declaredSize : estimatedBytes);
        grn.setInvoiceFileData(cleanData);
    }

    private StoreLocation resolveCentralStore() {
        return locationRepository.findFirstByStoreTypeAndActiveTrueOrderByIdAsc("CENTRAL")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Central Store location not configured"));
    }

    private StoreLocation resolveReceivingStore(Long storeLocationId) {
        if (storeLocationId == null) {
            return resolveCentralStore();
        }
        return locationRepository.findById(storeLocationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"));
    }

    private void applyItemFields(StoreItem item, String code, StoreItemRequest req, String group) {
        item.setItemCode(code);
        item.setName(req.name().trim());
        item.setGenericOrSpec(trimToNull(req.genericOrSpec()));
        item.setItemGroup(group);
        item.setCategory(trimOrDefault(req.category(), group).toUpperCase(Locale.ROOT));
        if (req.medicineId() != null) {
            MedicineMaster med = medicineRepository.findById(req.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
            item.setMedicine(med);
        } else {
            item.setMedicine(null);
        }
        item.setManufacturer(trimToNull(req.manufacturer()));
        item.setHsnCode(trimToNull(req.hsnCode()));
        item.setGstPercent(req.gstPercent() != null ? scale2(req.gstPercent()) : new BigDecimal("12.00"));
        item.setUom(trimOrDefault(req.uom(), "NOS").toUpperCase(Locale.ROOT));
        item.setPackSize(req.packSize() != null && req.packSize() > 0 ? req.packSize() : 1);
        item.setTrackBatch(req.trackBatch() == null || req.trackBatch());
        item.setTrackExpiry(req.trackExpiry() == null || req.trackExpiry());
        item.setBillable(Boolean.TRUE.equals(req.isBillable()));
        item.setCentralReorderLevel(req.centralReorderLevel() != null && req.centralReorderLevel() >= 0 ? req.centralReorderLevel() : 25);
        item.setPurchaseRate(req.purchaseRate() != null ? scale2(req.purchaseRate()) : BigDecimal.ZERO);
        item.setMrp(req.mrp() != null ? scale2(req.mrp()) : BigDecimal.ZERO);
        item.setSaleRate(req.saleRate() != null ? scale2(req.saleRate()) : item.getMrp());
    }

    private void recordMovement(
        StoreLocation store,
        StoreItem item,
        StoreStockBatch batch,
        StoreLocation counterparty,
        String type,
        int qtyChange,
        int balanceAfter,
        String refCode,
        String ipid,
        String remarks
    ) {
        StoreStockMovement mov = new StoreStockMovement();
        mov.setStoreLocation(store);
        mov.setItem(item);
        mov.setBatch(batch);
        mov.setCounterpartyStore(counterparty);
        mov.setMovementType(type);
        mov.setQtyChange(qtyChange);
        mov.setBalanceAfter(balanceAfter);
        mov.setReferenceCode(refCode);
        mov.setIpid(ipid);
        mov.setRemarks(remarks);
        mov.setMovedAt(LocalDateTime.now());
        mov.setMovedBy(SecurityUtils.currentUsernameOrSystem());
        movementRepository.save(mov);
    }

    private String nextDailyCode(
        String basePrefix,
        java.util.function.Supplier<Optional<String>> maxSupplier,
        java.util.function.Predicate<String> existsCheck
    ) {
        String fullPrefix = basePrefix + LocalDate.now().format(DATE);
        if (sequenceService != null) {
            return sequenceService.nextDailyCode(fullPrefix, maxSupplier, existsCheck, 4);
        }
        long serial = 1L;
        Optional<String> maxCode = maxSupplier.get();
        if (maxCode.isPresent() && maxCode.get().startsWith(fullPrefix)) {
            try {
                serial = Long.parseLong(maxCode.get().substring(fullPrefix.length())) + 1L;
            } catch (NumberFormatException ignored) {
                serial = 1L;
            }
        }
        String candidate = fullPrefix + String.format("%04d", serial);
        while (existsCheck.test(candidate)) {
            serial++;
            candidate = fullPrefix + String.format("%04d", serial);
        }
        return candidate;
    }

    private String resolveParStatus(long onHand, StoreParLevel par) {
        if (par == null) return "UNSET";
        if (onHand <= par.getMinQty()) return "CRITICAL";
        if (onHand <= par.getReorderQty()) return "BELOW_PAR";
        if (onHand > par.getMaxQty()) return "OVERSTOCK";
        return "OK";
    }

    private <T> LabPageResponse<T> paginateList(List<T> all, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int from = safePage * safeSize;
        List<T> slice = from >= all.size()
            ? List.of()
            : all.subList(from, Math.min(all.size(), from + safeSize));
        int totalPages = all.isEmpty() ? 0 : (int) Math.ceil((double) all.size() / safeSize);
        return new LabPageResponse<>(slice, safePage, safeSize, all.size(), totalPages);
    }

    private void applySupplierFields(StoreSupplier s, String code, StoreSupplierRequest req) {
        s.setSupplierCode(code);
        s.setName(req.name().trim());
        s.setContactPerson(trimToNull(req.contactPerson()));
        s.setPhone(trimToNull(req.phone()));
        s.setEmail(trimToNull(req.email()));
        s.setGstin(trimToNull(req.gstin()));
        s.setAddress(trimToNull(req.address()));
        s.setPaymentTerms(trimToNull(req.paymentTerms()));
    }

    private StoreSupplierResponse toSupplierResponse(StoreSupplier s) {
        return new StoreSupplierResponse(
            s.getId(),
            s.getSupplierCode(),
            s.getName(),
            s.getContactPerson(),
            s.getPhone(),
            s.getEmail(),
            s.getGstin(),
            s.getAddress(),
            s.getPaymentTerms(),
            s.isActive()
        );
    }

    private StoreLocationResponse toLocationResponse(StoreLocation l) {
        return new StoreLocationResponse(
            l.getId(),
            l.getStoreCode(),
            l.getStoreName(),
            l.getStoreType(),
            l.getWard() != null ? l.getWard().getId() : null,
            l.getWard() != null ? l.getWard().getWardName() : null,
            l.getDepartmentName(),
            l.getCostCenterCode(),
            l.isAllowDirectGrn(),
            l.isAllowIndent(),
            l.isActive()
        );
    }

    private StoreItemResponse toItemResponse(StoreItem i) {
        return new StoreItemResponse(
            i.getId(), i.getItemCode(), i.getName(), i.getGenericOrSpec(),
            i.getItemGroup(), i.getCategory(),
            i.getMedicine() != null ? i.getMedicine().getId() : null,
            i.getManufacturer(), i.getHsnCode(), i.getGstPercent(), i.getUom(), i.getPackSize(),
            i.isTrackBatch(), i.isTrackExpiry(), i.isBillable(), i.getCentralReorderLevel(),
            i.getPurchaseRate(), i.getMrp(), i.getSaleRate(), i.isActive()
        );
    }

    private PurchaseOrderResponse toPoResponse(StorePurchaseOrder po, boolean includeItems) {
        List<PurchaseOrderItemResponse> itemDtos = includeItems
            ? po.getItems().stream().map(it -> new PurchaseOrderItemResponse(
                it.getId(), it.getItem().getId(), it.getItem().getItemCode(), it.getItem().getName(),
                it.getItem().getUom(), it.getOrderedQty(), it.getReceivedQty(),
                it.getUnitRate(), it.getGstPercent(), it.getLineTotal()
            )).toList()
            : List.of();
        return new PurchaseOrderResponse(
            po.getId(), po.getPoNo(),
            po.getSupplier().getId(), po.getSupplier().getName(),
            po.getStoreLocation().getId(), po.getStoreLocation().getStoreName(),
            po.getPoDate(), po.getExpectedDate(), po.getStatus(),
            po.getTotalAmount(), po.getGstAmount(), po.getRemarks(),
            po.getApprovedBy(), po.getApprovedAt(), itemDtos
        );
    }

    private StoreGrnResponse toGrnResponse(StoreGrn g, boolean includeItems) {
        List<StoreGrnItemResponse> itemDtos = includeItems
            ? g.getItems().stream().map(it -> new StoreGrnItemResponse(
                it.getId(), it.getItem().getId(), it.getItem().getItemCode(), it.getItem().getName(),
                it.getItem().getUom(), it.getPoItemId(), it.getBatchNo(), it.getExpiryDate(),
                it.getReceivedQty(), it.getFreeQty(), it.getPurchaseRate(), it.getMrp(),
                it.getSaleRate(), it.getGstPercent(), it.getLineTotal()
            )).toList()
            : List.of();
        return new StoreGrnResponse(
            g.getId(), g.getGrnNo(),
            g.getPurchaseOrder() != null ? g.getPurchaseOrder().getId() : null,
            g.getPurchaseOrder() != null ? g.getPurchaseOrder().getPoNo() : null,
            g.getSupplier() != null ? g.getSupplier().getId() : null,
            g.getSupplier() != null ? g.getSupplier().getName() : null,
            g.getStoreLocation().getId(), g.getStoreLocation().getStoreName(),
            g.getInvoiceNo(), g.getInvoiceDate(), g.getReceivedDate(),
            g.getTotalAmount(), g.getGstAmount(), g.getRemarks(), g.getCreatedBy(),
            g.getInvoiceFileName(), g.getInvoiceFileType(), g.getInvoiceFileSize(),
            g.getInvoiceFileData() != null && !g.getInvoiceFileData().isBlank(),
            itemDtos
        );
    }

    private StoreBatchResponse toBatchResponse(StoreStockBatch b, LocalDate today, LocalDate soon) {
        LocalDate exp = b.getExpiryDate();
        boolean expired = exp != null && exp.isBefore(today);
        boolean nearExp = exp != null && !expired && !exp.isAfter(soon);
        return new StoreBatchResponse(
            b.getId(),
            b.getStoreLocation().getId(),
            b.getStoreLocation().getStoreCode(),
            b.getStoreLocation().getStoreName(),
            b.getStoreLocation().getStoreType(),
            b.getItem().getId(),
            b.getItem().getItemCode(),
            b.getItem().getName(),
            b.getItem().getItemGroup(),
            b.getItem().getUom(),
            b.getSupplier() != null ? b.getSupplier().getName() : null,
            b.getGrnNo(),
            b.getReceivedDate(),
            b.getBatchNo(),
            exp,
            b.getReceivedQty(),
            b.getAvailableQty(),
            b.getPurchaseRate(),
            b.getMrp(),
            b.getSaleRate(),
            b.getGstPercent(),
            expired,
            nearExp
        );
    }

    private StoreIndentResponse toIndentResponse(StoreIndent ind, boolean includeItems) {
        List<IndentItemResponse> itemDtos = includeItems
            ? ind.getItems().stream().map(it -> {
                if (it.getItem() == null) {
                    return new IndentItemResponse(
                        it.getId(), null, "CUSTOM",
                        trimOrDefault(it.getCustomItemName(), "Custom Item"),
                        trimOrDefault(it.getCustomUom(), "NOS"),
                        true,
                        it.getCustomSpec(),
                        it.getRequestedQty(), it.getApprovedQty(),
                        it.getIssuedQty(), it.getReceivedQty(), 0L, it.getRemarks()
                    );
                }
                long supAvail = Optional.ofNullable(
                    batchRepository.sumAvailableQty(ind.getSupplyingStore().getId(), it.getItem().getId())
                ).orElse(0L);
                return new IndentItemResponse(
                    it.getId(), it.getItem().getId(), it.getItem().getItemCode(), it.getItem().getName(),
                    it.getItem().getUom(), it.isCustomItem(), it.getCustomSpec(),
                    it.getRequestedQty(), it.getApprovedQty(),
                    it.getIssuedQty(), it.getReceivedQty(), supAvail, it.getRemarks()
                );
            }).toList()
            : List.of();
        return new StoreIndentResponse(
            ind.getId(), ind.getIndentNo(),
            ind.getRequestingStore().getId(), ind.getRequestingStore().getStoreCode(),
            ind.getRequestingStore().getStoreName(), ind.getRequestingStore().getStoreType(),
            ind.getSupplyingStore().getId(), ind.getSupplyingStore().getStoreName(),
            ind.getPriority(), ind.getIndentType(), ind.getIpid(), ind.getStatus(),
            ind.getRequestedBy(), ind.getRequestedAt(), ind.getApprovedBy(), ind.getApprovedAt(),
            ind.getRemarks(), itemDtos
        );
    }

    private StoreIssueResponse toIssueResponse(StoreIssue iss, boolean includeItems) {
        List<StoreIssueItemResponse> itemDtos = includeItems
            ? iss.getItems().stream().map(it -> new StoreIssueItemResponse(
                it.getId(), it.getIndentItemId(), it.getItem().getId(), it.getItem().getItemCode(),
                it.getItem().getName(), it.getItem().getUom(),
                it.getSourceBatch().getId(),
                it.getTargetBatch() != null ? it.getTargetBatch().getId() : null,
                it.getBatchNo(), it.getExpiryDate(),
                it.getIssuedQty(), it.getReceivedQty(), it.getDiscrepancyQty(),
                it.getPurchaseRate(), it.getMrp(), it.getRemarks()
            )).toList()
            : List.of();
        return new StoreIssueResponse(
            iss.getId(), iss.getIssueNo(),
            iss.getIndent() != null ? iss.getIndent().getId() : null,
            iss.getIndent() != null ? iss.getIndent().getIndentNo() : null,
            iss.getFromStore().getId(), iss.getFromStore().getStoreName(),
            iss.getToStore().getId(), iss.getToStore().getStoreName(),
            iss.getIssueType(), iss.getStatus(),
            iss.getDispatchedAt(), iss.getDispatchedBy(),
            iss.getReceivedAt(), iss.getReceivedBy(),
            iss.getRemarks(), itemDtos
        );
    }

    private WardConsumptionResponse toConsumptionResponse(StoreWardConsumption c) {
        return new WardConsumptionResponse(
            c.getId(), c.getConsumptionNo(),
            c.getStoreLocation().getId(), c.getStoreLocation().getStoreName(),
            c.getItem().getId(), c.getItem().getItemCode(), c.getItem().getName(), c.getItem().getUom(),
            c.getBatch().getBatchNo(), c.getQty(), c.getUnitCost(), c.getTotalCost(),
            c.getConsumptionMode(), c.getIpid(), c.getSourceModule(), c.getBilledChargeId(),
            c.getRemarks(), c.getConsumedAt(), c.getConsumedBy()
        );
    }

    private static long toLong(Object v) {
        return v instanceof Number n ? n.longValue() : 0L;
    }

    private static BigDecimal toMoney(Object v) {
        if (v instanceof BigDecimal bd) return bd;
        if (v instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    private static BigDecimal scale2(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private static String trimToNull(String v) {
        if (v == null) return null;
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }

    private static String trimOrEmpty(String v) {
        return v == null ? "" : v.trim();
    }

    private static String trimOrDefault(String v, String fallback) {
        String t = trimToNull(v);
        return t != null ? t : fallback;
    }
}
