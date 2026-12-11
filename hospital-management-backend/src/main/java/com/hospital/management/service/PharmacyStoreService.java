package com.hospital.management.service;

import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MedicineMasterRequest;
import com.hospital.management.dto.MedicineMasterResponse;
import com.hospital.management.dto.PharmacyStoreDtos.*;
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
public class PharmacyStoreService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_STORE_TYPES = Set.of("MAIN_PHARMACY", "WARD", "OT", "LAB", "RADIOLOGY");
    private static final Set<String> ADJUSTMENT_TYPES = Set.of("ADJUSTMENT_IN", "ADJUSTMENT_OUT", "DAMAGE", "EXPIRED_WRITE_OFF");
    private static final long MAX_INVOICE_BYTES = 2L * 1024L * 1024L; // 2 MB max upload
    private static final Set<String> ALLOWED_INVOICE_TYPES = Set.of(
        "application/pdf", "image/jpeg", "image/jpg", "image/png"
    );

    private final PharmacyStoreLocationRepository locationRepository;
    private final MedicineMasterRepository medicineRepository;
    private final MedicineStockBatchRepository batchRepository;
    private final MedicineStockMovementRepository movementRepository;
    private final PharmacyParLevelRepository parLevelRepository;
    private final PharmacyIndentRepository indentRepository;
    private final PharmacyIssueRepository issueRepository;
    private final PharmacyStoreConsumptionRepository consumptionRepository;
    private final PharmacySupplierRepository supplierRepository;
    private final PharmacyPurchaseOrderRepository poRepository;
    private final PharmacyGrnRepository grnRepository;
    private final PharmacyMasterService masterService;
    private final IpWardRepository wardRepository;
    private final IpAdmissionRepository admissionRepository;
    private final ObjectProvider<IpBillingService> billingServiceProvider;

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    public PharmacyStoreService(
        PharmacyStoreLocationRepository locationRepository,
        MedicineMasterRepository medicineRepository,
        MedicineStockBatchRepository batchRepository,
        MedicineStockMovementRepository movementRepository,
        PharmacyParLevelRepository parLevelRepository,
        PharmacyIndentRepository indentRepository,
        PharmacyIssueRepository issueRepository,
        PharmacyStoreConsumptionRepository consumptionRepository,
        PharmacySupplierRepository supplierRepository,
        PharmacyPurchaseOrderRepository poRepository,
        PharmacyGrnRepository grnRepository,
        PharmacyMasterService masterService,
        IpWardRepository wardRepository,
        IpAdmissionRepository admissionRepository,
        ObjectProvider<IpBillingService> billingServiceProvider
    ) {
        this.locationRepository = locationRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.movementRepository = movementRepository;
        this.parLevelRepository = parLevelRepository;
        this.indentRepository = indentRepository;
        this.issueRepository = issueRepository;
        this.consumptionRepository = consumptionRepository;
        this.supplierRepository = supplierRepository;
        this.poRepository = poRepository;
        this.grnRepository = grnRepository;
        this.masterService = masterService;
        this.wardRepository = wardRepository;
        this.admissionRepository = admissionRepository;
        this.billingServiceProvider = billingServiceProvider;
    }

    // ---- Locations & Medicine Options ----

    @Transactional(readOnly = true)
    public List<PharmacyMedicineOption> listMedicineOptions(String q, String category) {
        LocalDate today = LocalDate.now();
        Map<Long, Integer> mainStock = new HashMap<>();
        for (Object[] row : batchRepository.sumAvailableNonExpiredByMedicine(today)) {
            if (row[0] instanceof Number idNum) {
                mainStock.put(idNum.longValue(), row[1] instanceof Number n ? n.intValue() : 0);
            }
        }
        return medicineRepository.search(trimToNull(q), trimToNull(category), true).stream()
            .limit(200)
            .map(m -> new PharmacyMedicineOption(
                m.getId(),
                m.getItemCode(),
                m.getName(),
                m.getGenericName(),
                m.getCategory(),
                m.getUnitName(),
                m.getMrp(),
                m.getDefaultSaleRate(),
                m.getGstPercent(),
                mainStock.getOrDefault(m.getId(), 0)
            ))
            .toList();
    }

    @Transactional
    public MedicineMasterResponse createQuickMedicine(QuickMedicineRequest req) {
        String code = trimToNull(req.itemCode());
        if (code == null) {
            long seq = medicineRepository.count() + 1;
            code = "MED-CUST-" + String.format("%04d", seq);
            while (medicineRepository.existsByItemCodeIgnoreCase(code)) {
                seq++;
                code = "MED-CUST-" + String.format("%04d", seq);
            }
        } else {
            code = code.toUpperCase(Locale.ROOT);
        }
        String category = trimOrDefault(req.category(), "TABLET").toUpperCase(Locale.ROOT);
        BigDecimal mrp = req.mrp() != null ? scale2(req.mrp()) : BigDecimal.ZERO;
        BigDecimal saleRate = req.defaultSaleRate() != null ? scale2(req.defaultSaleRate()) : mrp;
        BigDecimal gst = req.gstPercent() != null ? scale2(req.gstPercent()) : new BigDecimal("5.00");
        return masterService.createMedicine(new MedicineMasterRequest(
            code,
            req.name().trim(),
            trimToNull(req.genericName()),
            category,
            trimToNull(req.manufacturer()),
            trimOrDefault(req.hsnCode(), "3004"),
            gst,
            trimOrDefault(req.scheduleType(), "OTC").toUpperCase(Locale.ROOT),
            trimOrDefault(req.unitName(), "TAB").toUpperCase(Locale.ROOT),
            req.packSize() != null && req.packSize() > 0 ? req.packSize() : 1,
            req.reorderLevel() != null && req.reorderLevel() >= 0 ? req.reorderLevel() : 20,
            mrp,
            saleRate
        ));
    }

    // ---- Purchase Orders ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyPurchaseOrderResponse> listPurchaseOrders(String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<PharmacyPurchaseOrder> p = poRepository.search(trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, po -> toPoResponse(po, false));
    }

    @Transactional(readOnly = true)
    public PharmacyPurchaseOrderResponse getPurchaseOrder(Long id) {
        PharmacyPurchaseOrder po = poRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
        return toPoResponse(po, true);
    }

    @Transactional
    public PharmacyPurchaseOrderResponse createPurchaseOrder(PharmacyPurchaseOrderRequest req) {
        PharmacySupplier supplier = supplierRepository.findById(req.supplierId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
        PharmacyStoreLocation store = req.storeLocationId() != null
            ? locationRepository.findById(req.storeLocationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"))
            : resolveMainPharmacyStore();

        PharmacyPurchaseOrder po = new PharmacyPurchaseOrder();
        po.setPoNo(nextDailyCode("PPO-", () -> poRepository.findMaxPoNoByPrefix("PPO-" + LocalDate.now().format(DATE)), poRepository::existsByPoNoIgnoreCase));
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
        for (PharmacyPurchaseOrderItemRequest itemReq : req.items()) {
            MedicineMaster med = medicineRepository.findById(itemReq.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + itemReq.medicineId()));
            BigDecimal rate = scale2(itemReq.unitRate());
            BigDecimal gstPct = itemReq.gstPercent() != null ? scale2(itemReq.gstPercent()) : scale2(med.getGstPercent());
            BigDecimal base = rate.multiply(BigDecimal.valueOf(itemReq.orderedQty()));
            BigDecimal gstAmt = base.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = base.add(gstAmt).setScale(2, RoundingMode.HALF_UP);

            PharmacyPurchaseOrderItem line = new PharmacyPurchaseOrderItem();
            line.setPurchaseOrder(po);
            line.setMedicine(med);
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
    public PharmacyPurchaseOrderResponse updatePoStatus(Long id, String action) {
        PharmacyPurchaseOrder po = poRepository.findByIdDetailed(id)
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

    // ---- Pharmacy Store GRN ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyGrnResponse> listGrns(Long storeId, LocalDate fromDate, LocalDate toDate, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<PharmacyGrn> p = grnRepository.search(storeId, fromDate, toDate, trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, g -> toGrnResponse(g, false));
    }

    @Transactional(readOnly = true)
    public PharmacyGrnResponse getGrn(Long id) {
        PharmacyGrn grn = grnRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "GRN not found"));
        return toGrnResponse(grn, true);
    }

    @Transactional(readOnly = true)
    public PharmacyGrnInvoiceFileResponse getGrnInvoiceFile(Long id) {
        PharmacyGrn grn = grnRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "GRN not found"));
        if (grn.getInvoiceFileData() == null || grn.getInvoiceFileData().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No invoice file uploaded for GRN " + grn.getGrnNo());
        }
        return new PharmacyGrnInvoiceFileResponse(
            grn.getId(),
            grn.getGrnNo(),
            grn.getInvoiceFileName(),
            grn.getInvoiceFileType(),
            grn.getInvoiceFileSize(),
            grn.getInvoiceFileData()
        );
    }

    @Transactional
    public PharmacyGrnResponse receiveGrn(PharmacyGrnRecordRequest req) {
        LocalDate today = LocalDate.now();
        LocalDate receivedDate = req.receivedDate() != null ? req.receivedDate() : today;
        PharmacyPurchaseOrder po = null;
        if (req.purchaseOrderId() != null) {
            po = poRepository.findByIdDetailed(req.purchaseOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase order not found"));
            if ("CANCELLED".equals(po.getStatus()) || "DRAFT".equals(po.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "PO must be APPROVED before receiving GRN");
            }
        }

        PharmacyStoreLocation store = req.storeLocationId() != null
            ? locationRepository.findById(req.storeLocationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store location not found"))
            : (po != null ? po.getStoreLocation() : resolveMainPharmacyStore());
        if (!store.isAllowDirectGrn()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                store.getStoreName() + " is not configured for direct vendor GRN. Receive into Main Pharmacy and issue via indent."
            );
        }

        PharmacySupplier supplier = req.supplierId() != null
            ? supplierRepository.findById(req.supplierId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"))
            : (po != null ? po.getSupplier() : null);

        String grnNo = nextDailyCode("PGRN-", () -> grnRepository.findMaxGrnNoByPrefix("PGRN-" + today.format(DATE)), grnRepository::existsByGrnNoIgnoreCase);

        PharmacyGrn grn = new PharmacyGrn();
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

        Map<Long, PharmacyPurchaseOrderItem> poItemsById = new HashMap<>();
        if (po != null) {
            for (PharmacyPurchaseOrderItem pi : po.getItems()) {
                poItemsById.put(pi.getId(), pi);
            }
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;

        List<MedicineStockBatch> createdBatches = new ArrayList<>();
        List<Integer> deltaList = new ArrayList<>();

        for (PharmacyGrnRecordItemRequest itemReq : req.items()) {
            MedicineMaster med = medicineRepository.findById(itemReq.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + itemReq.medicineId()));
            if (itemReq.expiryDate().isBefore(today)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot receive expired batch (" + itemReq.batchNo() + ") for " + med.getName()
                );
            }

            int freeQty = itemReq.freeQty() != null ? Math.max(0, itemReq.freeQty()) : 0;
            int totalQty = itemReq.receivedQty() + freeQty;
            String batchNo = itemReq.batchNo().trim().toUpperCase(Locale.ROOT);

            BigDecimal pRate = scale2(itemReq.purchaseRate());
            BigDecimal mrp = itemReq.mrp() != null ? scale2(itemReq.mrp()) : scale2(med.getMrp());
            BigDecimal saleRate = itemReq.saleRate() != null
                ? scale2(itemReq.saleRate())
                : (med.getDefaultSaleRate() != null && med.getDefaultSaleRate().signum() > 0 ? scale2(med.getDefaultSaleRate()) : mrp);
            BigDecimal gstPct = itemReq.gstPercent() != null ? scale2(itemReq.gstPercent()) : scale2(med.getGstPercent());

            BigDecimal baseAmt = pRate.multiply(BigDecimal.valueOf(itemReq.receivedQty()));
            BigDecimal gstAmt = baseAmt.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = baseAmt.add(gstAmt).setScale(2, RoundingMode.HALF_UP);

            PharmacyGrnItem grnItem = new PharmacyGrnItem();
            grnItem.setGrn(grn);
            grnItem.setMedicine(med);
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
                PharmacyPurchaseOrderItem pi = poItemsById.get(itemReq.poItemId());
                if (pi != null) {
                    pi.setReceivedQty(pi.getReceivedQty() + itemReq.receivedQty());
                }
            }

            MedicineStockBatch batch = new MedicineStockBatch();
            batch.setMedicine(med);
            batch.setStoreLocation(store);
            batch.setSupplier(supplier);
            batch.setInvoiceNo(trimOrDefault(req.invoiceNo(), grnNo));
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
        PharmacyGrn savedGrn = grnRepository.save(grn);

        for (int i = 0; i < createdBatches.size(); i++) {
            MedicineStockBatch b = createdBatches.get(i);
            recordMovement(
                store, b.getMedicine(), b, null, "GRN",
                deltaList.get(i), b.getAvailableQty(), grnNo,
                req.invoiceNo() != null && !req.invoiceNo().isBlank() ? "Invoice " + req.invoiceNo().trim() : trimToNull(req.remarks())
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

    // ---- Bin Card / Movements & Purchase Register ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyStoreMovementResponse> searchMovements(
        Long storeId,
        Long medicineId,
        String movementType,
        String q,
        int page,
        int size
    ) {
        List<PharmacyStoreMovementResponse> all = movementRepository
            .searchByStore(storeId, medicineId, trimToNull(movementType), trimToNull(q))
            .stream()
            .map(mv -> new PharmacyStoreMovementResponse(
                mv.getId(),
                mv.getStoreLocation() != null ? mv.getStoreLocation().getId() : null,
                mv.getStoreLocation() != null ? mv.getStoreLocation().getStoreName() : "Main Pharmacy Store",
                mv.getCounterpartyStore() != null ? mv.getCounterpartyStore().getStoreName() : null,
                mv.getMedicine().getId(),
                mv.getMedicine().getItemCode(),
                mv.getMedicine().getName(),
                mv.getMedicine().getUnitName(),
                mv.getBatch().getBatchNo(),
                mv.getMovementType(),
                mv.getQtyChange(),
                mv.getBalanceAfter(),
                mv.getReferenceCode(),
                mv.getRemarks(),
                mv.getMovedAt(),
                mv.getMovedBy()
            ))
            .toList();
        return paginateList(all, page, size);
    }

    @Transactional(readOnly = true)
    public List<PharmacyGrnResponse> getPurchaseRegister(LocalDate fromDate, LocalDate toDate) {
        return grnRepository.findForPurchaseRegister(fromDate, toDate).stream()
            .map(g -> toGrnResponse(g, false))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<PharmacyLocationResponse> listLocations(String storeType, boolean activeOnly) {
        return locationRepository.findFiltered(trimToNull(storeType), activeOnly).stream()
            .map(this::toLocationResponse)
            .toList();
    }

    @Transactional
    public PharmacyLocationResponse createLocation(PharmacyLocationRequest req) {
        String code = req.storeCode().trim().toUpperCase(Locale.ROOT);
        if (locationRepository.findByStoreCodeIgnoreCase(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pharmacy store code already exists: " + code);
        }
        String type = req.storeType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_STORE_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported storeType: " + req.storeType());
        }
        PharmacyStoreLocation loc = new PharmacyStoreLocation();
        loc.setStoreCode(code);
        loc.setStoreName(req.storeName().trim());
        loc.setStoreType(type);
        if (req.wardId() != null) {
            IpWard ward = wardRepository.findById(req.wardId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
            loc.setWard(ward);
        }
        loc.setDepartmentName(trimToNull(req.departmentName()));
        loc.setAllowDirectGrn(req.allowDirectGrn() != null ? req.allowDirectGrn() : "MAIN_PHARMACY".equals(type));
        loc.setAllowIndent(req.allowIndent() == null || req.allowIndent());
        loc.setActive(true);
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public PharmacyLocationResponse updateLocation(Long id, PharmacyLocationRequest req) {
        PharmacyStoreLocation loc = locationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy store location not found"));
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
        if (req.allowDirectGrn() != null) loc.setAllowDirectGrn(req.allowDirectGrn());
        if (req.allowIndent() != null) loc.setAllowIndent(req.allowIndent());
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public PharmacyLocationResponse toggleLocationStatus(Long id) {
        PharmacyStoreLocation loc = locationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy store location not found"));
        if ("MAIN_PHARMACY".equals(loc.getStoreType()) && loc.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Main Pharmacy Store cannot be deactivated");
        }
        loc.setActive(!loc.isActive());
        return toLocationResponse(locationRepository.save(loc));
    }

    @Transactional
    public List<PharmacyLocationResponse> syncWardLocations() {
        List<PharmacyStoreLocation> created = new ArrayList<>();
        for (IpWard ward : wardRepository.findAll()) {
            if (!ward.isActive()) continue;
            if (locationRepository.findByWardId(ward.getId()).isPresent()) continue;
            String slug = ward.getWardName().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
            if (slug.length() > 20) slug = slug.substring(0, 20);
            String code = "PHARM-W-" + slug;
            if (locationRepository.findByStoreCodeIgnoreCase(code).isPresent()) {
                code = "PHARM-WARD-" + ward.getId();
            }
            PharmacyStoreLocation loc = new PharmacyStoreLocation();
            loc.setStoreCode(code);
            loc.setStoreName(ward.getWardName() + " Pharmacy Store");
            loc.setStoreType("WARD");
            loc.setWard(ward);
            loc.setDepartmentName(ward.getDepartmentName());
            loc.setAllowDirectGrn(false);
            loc.setAllowIndent(true);
            loc.setActive(true);
            created.add(locationRepository.save(loc));
        }
        return created.stream().map(this::toLocationResponse).toList();
    }

    // ---- 4 Stock Views + Adjustments ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyTotalStockRow> getTotalHospitalStock(String q, String category, int page, int size) {
        List<Object[]> rows = batchRepository.aggregateTotalHospitalMedicineStock(trimOrEmpty(q), trimToNull(category));
        Map<Long, Long> inTransitByMed = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByMedicine()) {
            inTransitByMed.put(((Number) tr[0]).longValue(), toLong(tr[1]));
        }

        List<PharmacyTotalStockRow> mapped = new ArrayList<>(rows.size());
        for (Object[] r : rows) {
            Long medId = ((Number) r[0]).longValue();
            int reorder = r[5] != null ? ((Number) r[5]).intValue() : 20;
            long mainQty = toLong(r[6]);
            long wardQty = toLong(r[7]);
            long deptQty = toLong(r[8]);
            long totalQty = toLong(r[9]);
            long inTransit = inTransitByMed.getOrDefault(medId, 0L);
            String status = mainQty == 0
                ? (totalQty == 0 ? "OUT_OF_STOCK" : "MAIN_EMPTY")
                : (mainQty <= reorder ? "LOW_MAIN" : "OK");
            mapped.add(new PharmacyTotalStockRow(
                medId,
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                r[3] != null ? String.valueOf(r[3]) : "GENERAL",
                r[4] != null ? String.valueOf(r[4]) : "NOS",
                reorder,
                mainQty,
                wardQty,
                deptQty,
                totalQty,
                inTransit,
                scale2(toMoney(r[10])),
                scale2(toMoney(r[11])),
                r[12] instanceof LocalDate d ? d : null,
                status
            ));
        }
        return paginateList(mapped, page, size);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyStoreWiseStockRow> getStoreWiseStock(Long storeId, String q, String category, int page, int size) {
        List<Object[]> rows = batchRepository.aggregateStoreWiseMedicineStock(storeId, trimOrEmpty(q), trimToNull(category));

        Map<String, PharmacyParLevel> parByKey = new HashMap<>();
        for (PharmacyParLevel p : parLevelRepository.findByStoreFiltered(storeId)) {
            parByKey.put(p.getStoreLocation().getId() + ":" + p.getMedicine().getId(), p);
        }
        Map<String, Long> inTransitByStoreMed = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByStoreAndMedicine()) {
            inTransitByStoreMed.put(((Number) tr[0]).longValue() + ":" + ((Number) tr[1]).longValue(), toLong(tr[2]));
        }

        List<PharmacyStoreWiseStockRow> out = new ArrayList<>(rows.size());
        Set<String> seenKeys = new HashSet<>();
        for (Object[] r : rows) {
            Long locId = ((Number) r[0]).longValue();
            Long medId = ((Number) r[4]).longValue();
            String key = locId + ":" + medId;
            seenKeys.add(key);

            long onHand = toLong(r[9]);
            long inTransit = inTransitByStoreMed.getOrDefault(key, 0L);
            PharmacyParLevel par = parByKey.get(key);
            out.add(new PharmacyStoreWiseStockRow(
                locId,
                String.valueOf(r[1]),
                String.valueOf(r[2]),
                String.valueOf(r[3]),
                medId,
                String.valueOf(r[5]),
                String.valueOf(r[6]),
                r[7] != null ? String.valueOf(r[7]) : "GENERAL",
                r[8] != null ? String.valueOf(r[8]) : "NOS",
                onHand,
                inTransit,
                par != null ? par.getMinQty() : null,
                par != null ? par.getReorderQty() : null,
                par != null ? par.getMaxQty() : null,
                resolveParStatus(onHand, par),
                scale2(toMoney(r[10])),
                scale2(toMoney(r[11])),
                r[12] instanceof LocalDate d ? d : null
            ));
        }

        if (storeId != null) {
            String queryLower = trimOrEmpty(q).toLowerCase(Locale.ROOT);
            String catFilter = trimToNull(category);
            for (PharmacyParLevel par : parLevelRepository.findByStoreFiltered(storeId)) {
                String key = par.getStoreLocation().getId() + ":" + par.getMedicine().getId();
                if (seenKeys.contains(key)) continue;
                MedicineMaster med = par.getMedicine();
                if (catFilter != null && !catFilter.equalsIgnoreCase(med.getCategory())) continue;
                if (!queryLower.isEmpty()
                    && !med.getItemCode().toLowerCase(Locale.ROOT).contains(queryLower)
                    && !med.getName().toLowerCase(Locale.ROOT).contains(queryLower)) {
                    continue;
                }
                PharmacyStoreLocation loc = par.getStoreLocation();
                out.add(new PharmacyStoreWiseStockRow(
                    loc.getId(), loc.getStoreCode(), loc.getStoreName(), loc.getStoreType(),
                    med.getId(), med.getItemCode(), med.getName(),
                    med.getCategory(), med.getUnitName(),
                    0L, inTransitByStoreMed.getOrDefault(key, 0L),
                    par.getMinQty(), par.getReorderQty(), par.getMaxQty(),
                    "CRITICAL", BigDecimal.ZERO, BigDecimal.ZERO, null
                ));
            }
        }

        return paginateList(out, page, size);
    }

    @Transactional(readOnly = true)
    public PharmacyMatrixResponse getItemStoreMatrix(String q, String category, int page, int size) {
        List<PharmacyLocationResponse> stores = listLocations(null, true);
        List<Object[]> agg = batchRepository.aggregateStoreWiseMedicineStock(null, trimOrEmpty(q), trimToNull(category));

        Map<Long, Map<String, Long>> qtyByMedAndStore = new HashMap<>();
        for (Object[] r : agg) {
            String storeCode = String.valueOf(r[1]);
            Long medId = ((Number) r[4]).longValue();
            qtyByMedAndStore.computeIfAbsent(medId, k -> new HashMap<>()).put(storeCode, toLong(r[9]));
        }

        Map<Long, Long> inTransitByMed = new HashMap<>();
        for (Object[] tr : issueRepository.sumInTransitByMedicine()) {
            inTransitByMed.put(((Number) tr[0]).longValue(), toLong(tr[1]));
        }

        List<MedicineMaster> meds = medicineRepository.search(trimToNull(q), trimToNull(category), true);
        List<PharmacyMatrixRow> rows = new ArrayList<>(meds.size());
        for (MedicineMaster med : meds) {
            Map<String, Long> perStore = qtyByMedAndStore.getOrDefault(med.getId(), Map.of());
            long total = 0L;
            Map<String, Long> ordered = new LinkedHashMap<>();
            for (PharmacyLocationResponse st : stores) {
                long v = perStore.getOrDefault(st.storeCode(), 0L);
                ordered.put(st.storeCode(), v);
                total += v;
            }
            rows.add(new PharmacyMatrixRow(
                med.getId(), med.getItemCode(), med.getName(), med.getCategory(), med.getUnitName(),
                ordered, total, inTransitByMed.getOrDefault(med.getId(), 0L)
            ));
        }
        return new PharmacyMatrixResponse(stores, paginateList(rows, page, size));
    }

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyBatchResponse> searchBatches(Long storeId, Long medicineId, String q, boolean inStockOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<MedicineStockBatch> res = batchRepository.searchStoreBatches(storeId, medicineId, trimOrEmpty(q), inStockOnly, pageable);
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(90);
        return LabPageResponse.from(res, b -> toBatchResponse(b, today, soon));
    }

    @Transactional
    public PharmacyBatchResponse adjustStock(PharmacyStockAdjustRequest req) {
        String type = req.movementType().trim().toUpperCase(Locale.ROOT);
        if (!ADJUSTMENT_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported adjustment type: " + req.movementType());
        }
        MedicineStockBatch batch = batchRepository.findByIdForUpdate(req.batchId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine stock batch not found"));
        int delta = "ADJUSTMENT_IN".equals(type) ? req.qty() : -req.qty();
        int nextQty = batch.getAvailableQty() + delta;
        if (nextQty < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient batch quantity for adjustment");
        }
        batch.setAvailableQty(nextQty);
        MedicineStockBatch saved = batchRepository.save(batch);
        recordMovement(
            saved.getStoreLocation(), saved.getMedicine(), saved, null, type,
            delta, nextQty, "PHADJ-" + LocalDate.now().format(DATE), trimOrDefault(req.remarks(), type)
        );
        LocalDate today = LocalDate.now();
        return toBatchResponse(saved, today, today.plusDays(90));
    }

    // ---- Par Levels ----

    @Transactional(readOnly = true)
    public List<PharmacyParLevelResponse> listParLevels(Long storeId, boolean belowParOnly) {
        List<PharmacyParLevel> pars = parLevelRepository.findByStoreFiltered(storeId);
        List<PharmacyParLevelResponse> out = new ArrayList<>();
        for (PharmacyParLevel p : pars) {
            boolean isMain = "MAIN_PHARMACY".equalsIgnoreCase(p.getStoreLocation().getStoreType());
            long current = Optional.ofNullable(
                batchRepository.sumAvailableQtyInStore(p.getStoreLocation().getId(), isMain, p.getMedicine().getId())
            ).orElse(0L);
            String status = resolveParStatus(current, p);
            if (belowParOnly && ("OK".equals(status) || "OVERSTOCK".equals(status))) {
                continue;
            }
            long suggested = current <= p.getReorderQty() ? Math.max(0L, p.getMaxQty() - current) : 0L;
            out.add(new PharmacyParLevelResponse(
                p.getId(),
                p.getStoreLocation().getId(),
                p.getStoreLocation().getStoreCode(),
                p.getStoreLocation().getStoreName(),
                p.getStoreLocation().getStoreType(),
                p.getMedicine().getId(),
                p.getMedicine().getItemCode(),
                p.getMedicine().getName(),
                p.getMedicine().getUnitName(),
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
    public PharmacyParLevelResponse upsertParLevel(PharmacyParLevelRequest req) {
        if (req.maxQty() < req.reorderQty() || req.reorderQty() < req.minQty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Par level must satisfy minQty <= reorderQty <= maxQty");
        }
        PharmacyStoreLocation store = locationRepository.findById(req.storeLocationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy store location not found"));
        MedicineMaster med = medicineRepository.findById(req.medicineId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));

        PharmacyParLevel par = parLevelRepository.findByStoreLocationIdAndMedicineId(store.getId(), med.getId())
            .orElseGet(PharmacyParLevel::new);
        par.setStoreLocation(store);
        par.setMedicine(med);
        par.setMinQty(req.minQty());
        par.setReorderQty(req.reorderQty());
        par.setMaxQty(req.maxQty());
        par.setActive(true);
        PharmacyParLevel saved = parLevelRepository.save(par);
        boolean isMain = "MAIN_PHARMACY".equalsIgnoreCase(store.getStoreType());
        long current = Optional.ofNullable(batchRepository.sumAvailableQtyInStore(store.getId(), isMain, med.getId())).orElse(0L);
        return new PharmacyParLevelResponse(
            saved.getId(), store.getId(), store.getStoreCode(), store.getStoreName(), store.getStoreType(),
            med.getId(), med.getItemCode(), med.getName(), med.getUnitName(),
            saved.getMinQty(), saved.getReorderQty(), saved.getMaxQty(),
            current, current <= saved.getReorderQty() ? Math.max(0L, saved.getMaxQty() - current) : 0L,
            resolveParStatus(current, saved)
        );
    }

    // ---- Indents & FEFO Dispatches ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyIndentResponse> listIndents(Long requestingStoreId, Long supplyingStoreId, String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<PharmacyIndent> p = indentRepository.search(requestingStoreId, supplyingStoreId, trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, ind -> toIndentResponse(ind, false));
    }

    @Transactional(readOnly = true)
    public PharmacyIndentResponse getIndent(Long id) {
        PharmacyIndent indent = indentRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy indent not found"));
        return toIndentResponse(indent, true);
    }

    @Transactional
    public PharmacyIndentResponse createIndent(PharmacyIndentRequest req) {
        PharmacyStoreLocation reqStore = locationRepository.findById(req.requestingStoreId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requesting pharmacy store not found"));
        PharmacyStoreLocation supStore = req.supplyingStoreId() != null
            ? locationRepository.findById(req.supplyingStoreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplying pharmacy store not found"))
            : resolveMainPharmacyStore();
        if (reqStore.getId().equals(supStore.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Requesting store and supplying store must differ");
        }

        PharmacyIndent indent = new PharmacyIndent();
        indent.setIndentNo(nextDailyCode("PHIND-", () -> indentRepository.findMaxIndentNoByPrefix("PHIND-" + LocalDate.now().format(DATE)), indentRepository::existsByIndentNoIgnoreCase));
        indent.setRequestingStore(reqStore);
        indent.setSupplyingStore(supStore);
        indent.setPriority(trimOrDefault(req.priority(), "ROUTINE").toUpperCase(Locale.ROOT));
        indent.setIndentType(trimOrDefault(req.indentType(), "REPLENISHMENT").toUpperCase(Locale.ROOT));
        indent.setIpid(trimToNull(req.ipid()));
        indent.setStatus("SUBMITTED");
        indent.setRequestedBy(SecurityUtils.currentUsernameOrSystem());
        indent.setRequestedAt(LocalDateTime.now());
        indent.setRemarks(trimToNull(req.remarks()));

        for (PharmacyIndentItemRequest lineReq : req.items()) {
            MedicineMaster med = medicineRepository.findById(lineReq.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + lineReq.medicineId()));
            PharmacyIndentItem line = new PharmacyIndentItem();
            line.setIndent(indent);
            line.setMedicine(med);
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
    public PharmacyIndentResponse generateBelowParIndent(Long storeId, String remarks) {
        List<PharmacyParLevelResponse> below = listParLevels(storeId, true);
        List<PharmacyIndentItemRequest> lines = below.stream()
            .filter(p -> p.suggestedIndentQty() > 0)
            .map(p -> new PharmacyIndentItemRequest(p.medicineId(), (int) p.suggestedIndentQty(), "Auto-filled from Par (" + p.parStatus() + ")"))
            .toList();
        if (lines.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No below-par medicines found for this store.");
        }
        return createIndent(new PharmacyIndentRequest(
            storeId, null, "ROUTINE", "REPLENISHMENT", null,
            trimOrDefault(remarks, "Auto-generated below-par pharmacy indent"), lines
        ));
    }

    @Transactional
    public PharmacyIndentResponse decideIndent(Long id, PharmacyIndentDecisionRequest req) {
        PharmacyIndent indent = indentRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy indent not found"));
        String action = req.action().trim().toUpperCase(Locale.ROOT);
        if ("APPROVE".equals(action)) {
            if (!"SUBMITTED".equals(indent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only SUBMITTED indents can be approved");
            }
            if (req.approvedLines() != null && !req.approvedLines().isEmpty()) {
                Map<Long, Integer> ov = new HashMap<>();
                for (PharmacyIndentApproveLine al : req.approvedLines()) {
                    ov.put(al.indentItemId(), al.approvedQty());
                }
                for (PharmacyIndentItem item : indent.getItems()) {
                    if (ov.containsKey(item.getId())) {
                        item.setApprovedQty(ov.get(item.getId()));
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
    public LabPageResponse<PharmacyIssueResponse> listIssues(Long fromStoreId, Long toStoreId, String status, String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<PharmacyIssue> p = issueRepository.search(fromStoreId, toStoreId, trimToNull(status), trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, iss -> toIssueResponse(iss, false));
    }

    @Transactional(readOnly = true)
    public PharmacyIssueResponse getIssue(Long id) {
        PharmacyIssue iss = issueRepository.findByIdDetailed(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy issue not found"));
        return toIssueResponse(iss, true);
    }

    @Transactional
    public PharmacyIssueResponse issueStock(PharmacyIssueRequest req) {
        LocalDate today = LocalDate.now();
        PharmacyIndent indent = null;
        if (req.indentId() != null) {
            indent = indentRepository.findByIdDetailed(req.indentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy indent not found"));
            if (List.of("REJECTED", "CANCELLED", "RECEIVED").contains(indent.getStatus())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot issue against indent in status: " + indent.getStatus());
            }
            if ("SUBMITTED".equals(indent.getStatus())) {
                indent.setStatus("APPROVED");
                indent.setApprovedBy(SecurityUtils.currentUsernameOrSystem());
                indent.setApprovedAt(LocalDateTime.now());
            }
        }

        PharmacyStoreLocation fromStore = req.fromStoreId() != null
            ? locationRepository.findById(req.fromStoreId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source pharmacy store not found"))
            : (indent != null ? indent.getSupplyingStore() : resolveMainPharmacyStore());
        PharmacyStoreLocation toStore = locationRepository.findById(req.toStoreId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination pharmacy store not found"));
        if (fromStore.getId().equals(toStore.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Source and destination store must differ");
        }

        String issueType = trimOrDefault(req.issueType(), indent != null ? "INDENT_ISSUE" : "DIRECT_TRANSFER").toUpperCase(Locale.ROOT);
        String issueNo = nextDailyCode("PHISS-", () -> issueRepository.findMaxIssueNoByPrefix("PHISS-" + today.format(DATE)), issueRepository::existsByIssueNoIgnoreCase);

        PharmacyIssue issue = new PharmacyIssue();
        issue.setIssueNo(issueNo);
        issue.setIndent(indent);
        issue.setFromStore(fromStore);
        issue.setToStore(toStore);
        issue.setIssueType(issueType);
        issue.setStatus("IN_TRANSIT");
        issue.setDispatchedAt(LocalDateTime.now());
        issue.setDispatchedBy(SecurityUtils.currentUsernameOrSystem());
        issue.setRemarks(trimToNull(req.remarks()));

        Map<Long, PharmacyIndentItem> indentItemsById = new HashMap<>();
        if (indent != null) {
            for (PharmacyIndentItem ii : indent.getItems()) {
                indentItemsById.put(ii.getId(), ii);
            }
        }

        boolean isMainFrom = "MAIN_PHARMACY".equalsIgnoreCase(fromStore.getStoreType());
        String movType = "RETURN_TO_PHARMACY".equals(issueType) ? "RETURN_OUT" : "TRANSFER_OUT";

        for (PharmacyIssueLineRequest lineReq : req.items()) {
            MedicineMaster med = medicineRepository.findById(lineReq.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + lineReq.medicineId()));

            int remaining = lineReq.qty();
            List<MedicineStockBatch> batches;
            if (lineReq.batchId() != null) {
                MedicineStockBatch explicit = batchRepository.findByIdForUpdate(lineReq.batchId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Batch not found: " + lineReq.batchId()));
                batches = List.of(explicit);
            } else {
                batches = batchRepository.findAvailableBatchesInStoreFefoForUpdate(fromStore.getId(), isMainFrom, med.getId(), today);
            }

            for (MedicineStockBatch batch : batches) {
                if (remaining <= 0) break;
                if (batch.getStoreLocation() == null && isMainFrom) {
                    batch.setStoreLocation(fromStore);
                }
                int avail = batch.getAvailableQty();
                if (avail <= 0) continue;
                int take = Math.min(avail, remaining);
                batch.setAvailableQty(avail - take);
                batchRepository.save(batch);

                PharmacyIssueItem issItem = new PharmacyIssueItem();
                issItem.setIssue(issue);
                issItem.setIndentItemId(lineReq.indentItemId());
                issItem.setMedicine(med);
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
                    fromStore, med, batch, toStore, movType,
                    -take, batch.getAvailableQty(), issueNo, "Issued to " + toStore.getStoreName()
                );
                remaining -= take;
            }

            if (remaining > 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock in " + fromStore.getStoreName() + " for " + med.getName() + " (short by " + remaining + ")"
                );
            }

            if (lineReq.indentItemId() != null && indentItemsById.containsKey(lineReq.indentItemId())) {
                PharmacyIndentItem ii = indentItemsById.get(lineReq.indentItemId());
                ii.setIssuedQty(ii.getIssuedQty() + lineReq.qty());
            }
        }

        PharmacyIssue savedIssue = issueRepository.save(issue);
        if (indent != null) {
            boolean allIssued = indent.getItems().stream().allMatch(ii -> ii.getIssuedQty() >= Math.max(1, ii.getApprovedQty()));
            indent.setStatus(allIssued ? "ISSUED" : "PARTIAL_ISSUED");
            indentRepository.save(indent);
        }

        return toIssueResponse(savedIssue, true);
    }

    @Transactional
    public PharmacyIssueResponse receiveIssue(Long issueId, PharmacyIssueReceiveRequest req) {
        PharmacyIssue issue = issueRepository.findByIdDetailed(issueId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy issue not found"));
        if (!"IN_TRANSIT".equals(issue.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only IN_TRANSIT issues can be received");
        }

        Map<Long, PharmacyIssueReceiveLineRequest> overrides = new HashMap<>();
        if (req != null && req.lines() != null) {
            for (PharmacyIssueReceiveLineRequest lr : req.lines()) {
                overrides.put(lr.issueItemId(), lr);
            }
        }

        boolean anyDiscrepancy = false;
        PharmacyStoreLocation toStore = issue.getToStore();
        PharmacyStoreLocation fromStore = issue.getFromStore();
        String movType = "RETURN_TO_PHARMACY".equals(issue.getIssueType()) ? "RETURN_IN" : "TRANSFER_IN";

        Map<Long, PharmacyIndentItem> indentItemsById = new HashMap<>();
        if (issue.getIndent() != null) {
            PharmacyIndent fullIndent = indentRepository.findByIdDetailed(issue.getIndent().getId()).orElse(null);
            if (fullIndent != null) {
                for (PharmacyIndentItem ii : fullIndent.getItems()) {
                    indentItemsById.put(ii.getId(), ii);
                }
            }
        }

        for (PharmacyIssueItem issItem : issue.getItems()) {
            PharmacyIssueReceiveLineRequest ov = overrides.get(issItem.getId());
            int recvQty = ov != null ? ov.receivedQty() : issItem.getIssuedQty();
            if (recvQty > issItem.getIssuedQty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Received qty cannot exceed issued qty");
            }
            int discrepancy = issItem.getIssuedQty() - recvQty;
            if (discrepancy > 0) anyDiscrepancy = true;

            issItem.setReceivedQty(recvQty);
            issItem.setDiscrepancyQty(discrepancy);
            if (ov != null && trimToNull(ov.remarks()) != null) {
                issItem.setRemarks(ov.remarks().trim());
            }

            if (recvQty > 0) {
                MedicineStockBatch targetBatch = batchRepository
                    .findFirstByStoreLocationIdAndMedicineIdAndBatchNoIgnoreCaseAndActiveTrue(
                        toStore.getId(), issItem.getMedicine().getId(), issItem.getBatchNo()
                    )
                    .orElseGet(() -> {
                        MedicineStockBatch nb = new MedicineStockBatch();
                        nb.setStoreLocation(toStore);
                        nb.setMedicine(issItem.getMedicine());
                        nb.setSupplier(issItem.getSourceBatch().getSupplier());
                        nb.setInvoiceNo(issue.getIssueNo());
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
                MedicineStockBatch savedTarget = batchRepository.save(targetBatch);
                issItem.setTargetBatch(savedTarget);

                recordMovement(
                    toStore, issItem.getMedicine(), savedTarget, fromStore, movType,
                    recvQty, savedTarget.getAvailableQty(), issue.getIssueNo(),
                    "Received from " + fromStore.getStoreName()
                );
            }

            if (issItem.getIndentItemId() != null && indentItemsById.containsKey(issItem.getIndentItemId())) {
                PharmacyIndentItem ii = indentItemsById.get(issItem.getIndentItemId());
                ii.setReceivedQty(ii.getReceivedQty() + recvQty);
            }
        }

        issue.setStatus(anyDiscrepancy ? "DISCREPANCY" : "RECEIVED");
        issue.setReceivedAt(LocalDateTime.now());
        issue.setReceivedBy(SecurityUtils.currentUsernameOrSystem());
        if (req != null && trimToNull(req.remarks()) != null) {
            issue.setRemarks(req.remarks().trim());
        }
        PharmacyIssue savedIssue = issueRepository.save(issue);

        if (issue.getIndent() != null) {
            PharmacyIndent fullIndent = indentRepository.findByIdDetailed(issue.getIndent().getId()).orElse(null);
            if (fullIndent != null && "ISSUED".equals(fullIndent.getStatus())) {
                boolean allReceived = fullIndent.getItems().stream().allMatch(ii -> ii.getReceivedQty() >= ii.getIssuedQty());
                if (allReceived) {
                    fullIndent.setStatus("RECEIVED");
                }
                indentRepository.save(fullIndent);
            }
        }

        return toIssueResponse(savedIssue, true);
    }

    // ---- Consumption ----

    @Transactional(readOnly = true)
    public LabPageResponse<PharmacyConsumptionResponse> listConsumptions(Long storeId, LocalDate fromDate, LocalDate toDate, String q, int page, int size) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        Page<PharmacyStoreConsumption> p = consumptionRepository.search(storeId, fromDt, toDt, trimOrEmpty(q), pageable);
        return LabPageResponse.from(p, this::toConsumptionResponse);
    }

    @Transactional
    public List<PharmacyConsumptionResponse> recordConsumption(PharmacyConsumptionRequest req) {
        LocalDate today = LocalDate.now();
        PharmacyStoreLocation store = locationRepository.findById(req.storeLocationId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacy store location not found"));
        MedicineMaster med = medicineRepository.findById(req.medicineId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));

        String mode = trimOrDefault(req.consumptionMode(), trimToNull(req.ipid()) != null ? "PATIENT_BILLABLE" : "FLOOR_STOCK")
            .toUpperCase(Locale.ROOT);
        if (!Set.of("FLOOR_STOCK", "PATIENT_BILLABLE").contains(mode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported consumption mode: " + mode);
        }
        String ipid = trimToNull(req.ipid());
        if ("PATIENT_BILLABLE".equals(mode) && ipid == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IPID is required for PATIENT_BILLABLE consumption");
        }

        boolean isMain = "MAIN_PHARMACY".equalsIgnoreCase(store.getStoreType());
        List<MedicineStockBatch> batches;
        if (req.batchId() != null) {
            MedicineStockBatch explicit = batchRepository.findByIdForUpdate(req.batchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Batch not found"));
            batches = List.of(explicit);
        } else {
            batches = batchRepository.findAvailableBatchesInStoreFefoForUpdate(store.getId(), isMain, med.getId(), today);
        }

        int remaining = req.qty();
        List<PharmacyConsumptionResponse> savedList = new ArrayList<>();
        String movType = "PATIENT_BILLABLE".equals(mode) ? "PATIENT_ISSUE" : "FLOOR_CONSUME";
        String sourceModule = trimOrDefault(req.sourceModule(), "PHARMACY_SUBSTORE").toUpperCase(Locale.ROOT);

        for (MedicineStockBatch batch : batches) {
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
            String consNo = nextDailyCode("PHCONS-", () -> consumptionRepository.findMaxConsumptionNoByPrefix("PHCONS-" + today.format(DATE)), consumptionRepository::existsByConsumptionNoIgnoreCase);

            Long billedChargeId = null;
            if ("PATIENT_BILLABLE".equals(mode) && req.postToIpBilling() && ipid != null && billingServiceProvider != null) {
                IpBillingService billing = billingServiceProvider.getIfAvailable();
                IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid).orElse(null);
                if (billing != null && adm != null && !"CANCELLED".equalsIgnoreCase(adm.getStatus())) {
                    IpBillingLedgerResponse ledger = billing.postCharge(new IpChargeRequest(
                        adm.getId(), null, med.getName() + " (" + consNo + ")", med.getItemCode(),
                        "PHARMACY", take, unitCost, BigDecimal.ZERO, "PHARMACY_STORE", null, "ROUTINE"
                    ));
                    if (ledger != null && ledger.charges() != null && !ledger.charges().isEmpty()) {
                        billedChargeId = ledger.charges().get(0).id();
                    }
                }
            }

            PharmacyStoreConsumption cons = new PharmacyStoreConsumption();
            cons.setConsumptionNo(consNo);
            cons.setStoreLocation(store);
            cons.setMedicine(med);
            cons.setBatch(batch);
            cons.setQty(take);
            cons.setUnitCost(scale2(unitCost));
            cons.setTotalCost(totalCost);
            cons.setConsumptionMode(mode);
            cons.setIpid(ipid);
            cons.setSourceModule(sourceModule);
            cons.setBilledChargeId(billedChargeId);
            cons.setRemarks(trimToNull(req.remarks()));
            PharmacyStoreConsumption saved = consumptionRepository.save(cons);

            recordMovement(store, med, batch, null, movType, -take, batch.getAvailableQty(), consNo, trimOrDefault(req.remarks(), mode));
            savedList.add(toConsumptionResponse(saved));
            remaining -= take;
        }

        if (remaining > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient pharmacy stock in " + store.getStoreName() + " for " + med.getName());
        }
        return savedList;
    }

    // ---- Dashboard & Reports ----

    @Transactional(readOnly = true)
    public PharmacyStoreDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(90);

        List<Object[]> sumRows = batchRepository.summarizePharmacyStoreDashboardStock(today, soon);
        Object[] s = sumRows.isEmpty() ? new Object[6] : sumRows.get(0);

        long totalUnits = toLong(s[0]);
        BigDecimal totalVal = scale2(toMoney(s[1]));
        BigDecimal mainVal = scale2(toMoney(s[2]));
        BigDecimal subVal = scale2(toMoney(s[3]));
        long nearExpiryCount = toLong(s[4]);
        long expiredCount = toLong(s[5]);

        long pendingIndents = indentRepository.countByStatusIn(List.of("SUBMITTED", "APPROVED", "PARTIAL_ISSUED"));
        long inTransitIssues = issueRepository.countByStatus("IN_TRANSIT");
        long belowParCount = listParLevels(null, true).size();

        List<Object[]> totalRows = batchRepository.aggregateTotalHospitalMedicineStock("", null);
        long mainLowCount = totalRows.stream()
            .filter(r -> {
                long mQty = toLong(r[6]);
                int reorder = r[5] != null ? ((Number) r[5]).intValue() : 20;
                return mQty <= reorder;
            })
            .count();

        Map<Long, PharmacyStoreValueRow> byStore = new LinkedHashMap<>();
        List<PharmacyStoreLocation> activeStores = locationRepository.findByActiveTrueOrderByStoreTypeAscStoreNameAsc();
        for (PharmacyStoreLocation loc : activeStores) {
            byStore.put(loc.getId(), new PharmacyStoreValueRow(
                loc.getId(), loc.getStoreCode(), loc.getStoreName(), loc.getStoreType(), 0L, 0L, BigDecimal.ZERO
            ));
        }
        for (Object[] r : batchRepository.aggregateStoreWiseMedicineStock(null, "", null)) {
            Long locId = ((Number) r[0]).longValue();
            PharmacyStoreValueRow prev = byStore.get(locId);
            if (prev != null) {
                byStore.put(locId, new PharmacyStoreValueRow(
                    prev.storeLocationId(), prev.storeCode(), prev.storeName(), prev.storeType(),
                    prev.itemCount() + 1, prev.totalQty() + toLong(r[9]),
                    scale2(prev.stockValue().add(toMoney(r[10])))
                ));
            }
        }

        return new PharmacyStoreDashboardResponse(
            medicineRepository.search(null, null, true).size(),
            activeStores.size(),
            totalUnits, totalVal, mainVal, subVal,
            pendingIndents, inTransitIssues, nearExpiryCount, expiredCount,
            belowParCount, mainLowCount, new ArrayList<>(byStore.values())
        );
    }

    @Transactional(readOnly = true)
    public List<PharmacyBatchResponse> getExpiryReport(int days, Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(Math.max(0, days));
        LocalDate soon = today.plusDays(90);
        return batchRepository.findExpiringBatchesInStore(cutoff, storeId).stream()
            .map(b -> toBatchResponse(b, today, soon))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<PharmacyConsumptionSummaryRow> getConsumptionSummary(Long storeId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        return consumptionRepository.summarizeConsumptionByStore(storeId, fromDt, toDt).stream()
            .map(r -> new PharmacyConsumptionSummaryRow(
                ((Number) r[0]).longValue(), String.valueOf(r[1]), String.valueOf(r[2]), String.valueOf(r[3]),
                toLong(r[4]), toLong(r[5]), scale2(toMoney(r[6])), scale2(toMoney(r[7])), scale2(toMoney(r[8]))
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<PharmacyAbcRow> getAbcAnalysis(Long storeId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.plusDays(1).atStartOfDay().minusNanos(1) : null;
        List<Object[]> raw = consumptionRepository.summarizeConsumptionByMedicineAbc(storeId, fromDt, toDt);
        BigDecimal grandTotal = raw.stream().map(r -> toMoney(r[6])).reduce(BigDecimal.ZERO, BigDecimal::add);

        double cumPct = 0.0;
        List<PharmacyAbcRow> out = new ArrayList<>(raw.size());
        for (Object[] r : raw) {
            BigDecimal cost = scale2(toMoney(r[6]));
            double share = grandTotal.signum() > 0
                ? cost.multiply(new BigDecimal("100")).divide(grandTotal, 2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
            cumPct = Math.min(100.0, Math.round((cumPct + share) * 100.0) / 100.0);
            String cls = cumPct <= 70.0 ? "A" : (cumPct <= 90.0 ? "B" : "C");
            out.add(new PharmacyAbcRow(
                ((Number) r[0]).longValue(), String.valueOf(r[1]), String.valueOf(r[2]),
                r[3] != null ? String.valueOf(r[3]) : "GENERAL",
                r[4] != null ? String.valueOf(r[4]) : "NOS",
                toLong(r[5]), cost, share, cumPct, cls
            ));
        }
        return out;
    }

    // ---- Helpers ----

    private PharmacyStoreLocation resolveMainPharmacyStore() {
        return locationRepository.findFirstByStoreTypeAndActiveTrueOrderByIdAsc("MAIN_PHARMACY")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Main Pharmacy Store location not configured"));
    }

    private void recordMovement(
        PharmacyStoreLocation store,
        MedicineMaster med,
        MedicineStockBatch batch,
        PharmacyStoreLocation counterparty,
        String type,
        int qtyChange,
        int balanceAfter,
        String refCode,
        String remarks
    ) {
        MedicineStockMovement mv = new MedicineStockMovement();
        mv.setMedicine(med);
        mv.setBatch(batch);
        mv.setStoreLocation(store);
        mv.setCounterpartyStore(counterparty);
        mv.setMovementType(type);
        mv.setQtyChange(qtyChange);
        mv.setBalanceAfter(balanceAfter);
        mv.setReferenceCode(refCode);
        mv.setRemarks(remarks);
        mv.setMovedAt(LocalDateTime.now());
        mv.setMovedBy(SecurityUtils.currentUsernameOrSystem());
        movementRepository.save(mv);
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

    private String resolveParStatus(long onHand, PharmacyParLevel par) {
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
        List<T> slice = from >= all.size() ? List.of() : all.subList(from, Math.min(all.size(), from + safeSize));
        int totalPages = all.isEmpty() ? 0 : (int) Math.ceil((double) all.size() / safeSize);
        return new LabPageResponse<>(slice, safePage, safeSize, all.size(), totalPages);
    }

    private PharmacyLocationResponse toLocationResponse(PharmacyStoreLocation l) {
        return new PharmacyLocationResponse(
            l.getId(), l.getStoreCode(), l.getStoreName(), l.getStoreType(),
            l.getWard() != null ? l.getWard().getId() : null,
            l.getWard() != null ? l.getWard().getWardName() : null,
            l.getDepartmentName(), l.isAllowDirectGrn(), l.isAllowIndent(), l.isActive()
        );
    }

    private void validateAndAttachInvoiceFile(
        PharmacyGrn grn,
        String fileName,
        String fileType,
        Long fileSize,
        String fileData
    ) {
        String cleanData = fileData.trim();
        String lowerType = fileType != null ? fileType.trim().toLowerCase(Locale.ROOT) : "";
        if (lowerType.isEmpty() && cleanData.startsWith("data:")) {
            int semi = cleanData.indexOf(';');
            if (semi > 5) {
                lowerType = cleanData.substring(5, semi).toLowerCase(Locale.ROOT);
            }
        }
        if (!ALLOWED_INVOICE_TYPES.contains(lowerType)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid vendor invoice file type. Allowed: PDF, JPG, PNG"
            );
        }
        String base64Part = cleanData.contains(",") ? cleanData.substring(cleanData.indexOf(',') + 1) : cleanData;
        long estimatedBytes = (base64Part.length() * 3L) / 4L;
        if ((fileSize != null && fileSize > MAX_INVOICE_BYTES) || estimatedBytes > MAX_INVOICE_BYTES) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vendor invoice file exceeds maximum allowed size of 2 MB"
            );
        }
        grn.setInvoiceFileName(trimOrDefault(fileName, "vendor-invoice"));
        grn.setInvoiceFileType(lowerType);
        grn.setInvoiceFileSize(fileSize != null && fileSize > 0 ? fileSize : estimatedBytes);
        grn.setInvoiceFileData(cleanData);
    }

    private PharmacyPurchaseOrderResponse toPoResponse(PharmacyPurchaseOrder po, boolean includeItems) {
        List<PharmacyPurchaseOrderItemResponse> itemDtos = includeItems
            ? po.getItems().stream().map(it -> new PharmacyPurchaseOrderItemResponse(
                it.getId(), it.getMedicine().getId(), it.getMedicine().getItemCode(), it.getMedicine().getName(),
                it.getMedicine().getUnitName(), it.getOrderedQty(), it.getReceivedQty(),
                it.getUnitRate(), it.getGstPercent(), it.getLineTotal()
            )).toList()
            : List.of();
        return new PharmacyPurchaseOrderResponse(
            po.getId(), po.getPoNo(),
            po.getSupplier().getId(), po.getSupplier().getName(),
            po.getStoreLocation().getId(), po.getStoreLocation().getStoreName(),
            po.getPoDate(), po.getExpectedDate(), po.getStatus(),
            po.getTotalAmount(), po.getGstAmount(), po.getRemarks(),
            po.getApprovedBy(), po.getApprovedAt(), itemDtos
        );
    }

    private PharmacyGrnResponse toGrnResponse(PharmacyGrn g, boolean includeItems) {
        List<PharmacyGrnItemResponse> itemDtos = includeItems
            ? g.getItems().stream().map(it -> new PharmacyGrnItemResponse(
                it.getId(), it.getMedicine().getId(), it.getMedicine().getItemCode(), it.getMedicine().getName(),
                it.getMedicine().getUnitName(), it.getPoItemId(), it.getBatchNo(), it.getExpiryDate(),
                it.getReceivedQty(), it.getFreeQty(), it.getPurchaseRate(), it.getMrp(),
                it.getSaleRate(), it.getGstPercent(), it.getLineTotal()
            )).toList()
            : List.of();
        return new PharmacyGrnResponse(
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

    private PharmacyBatchResponse toBatchResponse(MedicineStockBatch b, LocalDate today, LocalDate soon) {
        LocalDate exp = b.getExpiryDate();
        boolean expired = exp != null && exp.isBefore(today);
        boolean nearExp = exp != null && !expired && !exp.isAfter(soon);
        PharmacyStoreLocation loc = b.getStoreLocation();
        return new PharmacyBatchResponse(
            b.getId(),
            loc != null ? loc.getId() : null,
            loc != null ? loc.getStoreCode() : "PHARM-MAIN",
            loc != null ? loc.getStoreName() : "Main Pharmacy Store",
            loc != null ? loc.getStoreType() : "MAIN_PHARMACY",
            b.getMedicine().getId(),
            b.getMedicine().getItemCode(),
            b.getMedicine().getName(),
            b.getMedicine().getCategory(),
            b.getMedicine().getUnitName(),
            b.getSupplier() != null ? b.getSupplier().getName() : null,
            b.getInvoiceNo(),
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

    private PharmacyIndentResponse toIndentResponse(PharmacyIndent ind, boolean includeItems) {
        boolean isMainSup = "MAIN_PHARMACY".equalsIgnoreCase(ind.getSupplyingStore().getStoreType());
        List<PharmacyIndentItemResponse> itemDtos = includeItems
            ? ind.getItems().stream().map(it -> {
                long supAvail = Optional.ofNullable(
                    batchRepository.sumAvailableQtyInStore(ind.getSupplyingStore().getId(), isMainSup, it.getMedicine().getId())
                ).orElse(0L);
                return new PharmacyIndentItemResponse(
                    it.getId(), it.getMedicine().getId(), it.getMedicine().getItemCode(),
                    it.getMedicine().getName(), it.getMedicine().getUnitName(),
                    it.getRequestedQty(), it.getApprovedQty(), it.getIssuedQty(), it.getReceivedQty(),
                    supAvail, it.getRemarks()
                );
            }).toList()
            : List.of();
        return new PharmacyIndentResponse(
            ind.getId(), ind.getIndentNo(),
            ind.getRequestingStore().getId(), ind.getRequestingStore().getStoreCode(),
            ind.getRequestingStore().getStoreName(), ind.getRequestingStore().getStoreType(),
            ind.getSupplyingStore().getId(), ind.getSupplyingStore().getStoreName(),
            ind.getPriority(), ind.getIndentType(), ind.getIpid(), ind.getStatus(),
            ind.getRequestedBy(), ind.getRequestedAt(), ind.getApprovedBy(), ind.getApprovedAt(),
            ind.getRemarks(), itemDtos
        );
    }

    private PharmacyIssueResponse toIssueResponse(PharmacyIssue iss, boolean includeItems) {
        List<PharmacyIssueItemResponse> itemDtos = includeItems
            ? iss.getItems().stream().map(it -> new PharmacyIssueItemResponse(
                it.getId(), it.getIndentItemId(), it.getMedicine().getId(),
                it.getMedicine().getItemCode(), it.getMedicine().getName(), it.getMedicine().getUnitName(),
                it.getSourceBatch().getId(), it.getTargetBatch() != null ? it.getTargetBatch().getId() : null,
                it.getBatchNo(), it.getExpiryDate(),
                it.getIssuedQty(), it.getReceivedQty(), it.getDiscrepancyQty(),
                it.getPurchaseRate(), it.getMrp(), it.getRemarks()
            )).toList()
            : List.of();
        return new PharmacyIssueResponse(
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

    private PharmacyConsumptionResponse toConsumptionResponse(PharmacyStoreConsumption c) {
        return new PharmacyConsumptionResponse(
            c.getId(), c.getConsumptionNo(),
            c.getStoreLocation().getId(), c.getStoreLocation().getStoreName(),
            c.getMedicine().getId(), c.getMedicine().getItemCode(), c.getMedicine().getName(),
            c.getMedicine().getUnitName(), c.getBatch().getBatchNo(), c.getQty(),
            c.getUnitCost(), c.getTotalCost(), c.getConsumptionMode(),
            c.getIpid(), c.getSourceModule(), c.getBilledChargeId(),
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
