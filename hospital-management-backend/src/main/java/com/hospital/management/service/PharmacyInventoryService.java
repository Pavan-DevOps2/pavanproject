package com.hospital.management.service;

import com.hospital.management.dto.*;
import com.hospital.management.entity.MedicineMaster;
import com.hospital.management.entity.MedicineStockBatch;
import com.hospital.management.entity.MedicineStockMovement;
import com.hospital.management.entity.PharmacySale;
import com.hospital.management.entity.PharmacyStoreLocation;
import com.hospital.management.entity.PharmacySupplier;
import com.hospital.management.repository.MedicineMasterRepository;
import com.hospital.management.repository.MedicineStockBatchRepository;
import com.hospital.management.repository.MedicineStockMovementRepository;
import com.hospital.management.repository.PharmacySaleRepository;
import com.hospital.management.repository.PharmacyStoreLocationRepository;
import com.hospital.management.repository.PharmacySupplierRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.hospital.management.service.PharmacyMasterService.*;

@Service
public class PharmacyInventoryService {

    private static final Set<String> ADJUSTMENT_TYPES = Set.of(
        "ADJUSTMENT_IN", "ADJUSTMENT_OUT", "DAMAGE", "EXPIRED_WRITE_OFF"
    );

    private final MedicineMasterRepository medicineRepository;
    private final PharmacySupplierRepository supplierRepository;
    private final MedicineStockBatchRepository batchRepository;
    private final MedicineStockMovementRepository movementRepository;
    private final PharmacySaleRepository saleRepository;
    private final PharmacyMasterService masterService;

    @Autowired(required = false)
    private PharmacyStoreLocationRepository pharmStoreLocationRepository;

    public PharmacyInventoryService(
        MedicineMasterRepository medicineRepository,
        PharmacySupplierRepository supplierRepository,
        MedicineStockBatchRepository batchRepository,
        MedicineStockMovementRepository movementRepository,
        PharmacySaleRepository saleRepository,
        PharmacyMasterService masterService
    ) {
        this.medicineRepository = medicineRepository;
        this.supplierRepository = supplierRepository;
        this.batchRepository = batchRepository;
        this.movementRepository = movementRepository;
        this.saleRepository = saleRepository;
        this.masterService = masterService;
    }

    @Transactional
    public List<MedicineStockBatchResponse> receiveGrn(PharmacyGrnRequest req) {
        LocalDate today = LocalDate.now();
        LocalDate receivedDate = req.receivedDate() == null ? today : req.receivedDate();
        PharmacySupplier supplier = req.supplierId() == null ? null : supplierRepository.findById(req.supplierId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));

        String invoiceNo = defaultIfBlank(
            req.invoiceNo(),
            "GRN-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
        );

        List<MedicineStockBatchResponse> savedList = new ArrayList<>();
        PharmacyStoreLocation mainStore = pharmStoreLocationRepository != null
            ? pharmStoreLocationRepository.findFirstByStoreTypeAndActiveTrueOrderByIdAsc("MAIN_PHARMACY").orElse(null)
            : null;
        for (PharmacyGrnRequest.Item item : req.items()) {
            MedicineMaster med = medicineRepository.findById(item.medicineId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found: " + item.medicineId()));
            if (item.expiryDate().isBefore(today)) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot receive expired batch (" + item.batchNo() + ") for " + med.getName()
                );
            }

            MedicineStockBatch batch = new MedicineStockBatch();
            batch.setMedicine(med);
            batch.setStoreLocation(mainStore);
            batch.setSupplier(supplier);
            batch.setInvoiceNo(invoiceNo);
            batch.setReceivedDate(receivedDate);
            batch.setBatchNo(item.batchNo().trim().toUpperCase(Locale.ROOT));
            batch.setExpiryDate(item.expiryDate());
            batch.setReceivedQty(item.quantity());
            batch.setAvailableQty(item.quantity());
            batch.setPurchaseRate(scale2(item.purchaseRate()));
            BigDecimal effectiveMrp = item.mrp() != null ? item.mrp() : med.getMrp();
            BigDecimal effectiveSaleRate = item.saleRate() != null
                ? item.saleRate()
                : (med.getDefaultSaleRate() != null && med.getDefaultSaleRate().signum() > 0 ? med.getDefaultSaleRate() : effectiveMrp);
            BigDecimal effectiveGst = item.gstPercent() != null ? item.gstPercent() : med.getGstPercent();
            batch.setMrp(scale2(effectiveMrp));
            batch.setSaleRate(scale2(effectiveSaleRate));
            batch.setGstPercent(scale2(effectiveGst));
            batch.setActive(true);

            MedicineStockBatch saved = batchRepository.save(batch);
            recordMovement(
                med,
                saved,
                "GRN",
                item.quantity(),
                saved.getAvailableQty(),
                invoiceNo,
                trimToNull(req.remarks())
            );
            savedList.add(toBatchResponse(saved, today));
        }
        return savedList;
    }

    @Transactional
    public MedicineStockBatchResponse adjustStock(StockAdjustmentRequest req) {
        String type = req.movementType().trim().toUpperCase(Locale.ROOT);
        if (!ADJUSTMENT_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid stock adjustment type: " + type);
        }
        int delta = req.qtyDelta() == null ? 0 : req.qtyDelta();
        if (delta == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity delta cannot be zero");
        }
        if ("ADJUSTMENT_IN".equals(type) && delta < 0) {
            delta = Math.abs(delta);
        } else if (!"ADJUSTMENT_IN".equals(type) && delta > 0) {
            delta = -delta;
        }

        MedicineStockBatch batch = batchRepository.findById(req.batchId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock batch not found"));

        int newAvailable = batch.getAvailableQty() + delta;
        if (newAvailable < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Adjustment exceeds available batch quantity (" + batch.getAvailableQty() + ")"
            );
        }

        batch.setAvailableQty(newAvailable);
        MedicineStockBatch saved = batchRepository.save(batch);
        recordMovement(
            saved.getMedicine(),
            saved,
            type,
            delta,
            newAvailable,
            "ADJ-" + saved.getBatchNo(),
            trimToNull(req.remarks())
        );
        return toBatchResponse(saved, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public LabPageResponse<MedicineStockBatchResponse> listBatches(
        Long medicineId,
        String q,
        boolean inStockOnly,
        int page,
        int size
    ) {
        LocalDate today = LocalDate.now();
        List<MedicineStockBatchResponse> list = batchRepository.searchBatches(medicineId, trimToNull(q), inStockOnly)
            .stream()
            .map(b -> toBatchResponse(b, today))
            .toList();
        return paginate(list, page, size);
    }

    @Transactional(readOnly = true)
    public LabPageResponse<MedicineStockMovementResponse> listMovements(
        Long medicineId,
        String movementType,
        String q,
        int page,
        int size
    ) {
        List<MedicineStockMovementResponse> list = movementRepository
            .search(medicineId, trimToNull(movementType), trimToNull(q))
            .stream()
            .map(this::toMovementResponse)
            .toList();
        return paginate(list, page, size);
    }

    @Transactional(readOnly = true)
    public PharmacyDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDate cutoff90 = today.plusDays(90);

        List<MedicineMaster> activeMeds = medicineRepository.search(null, null, true);
        Map<Long, Integer> stockMap = masterService.loadAvailableStockMap();
        List<MedicineMasterResponse> lowStockMeds = activeMeds.stream()
            .map(m -> masterService.toMedicineResponse(m, stockMap.getOrDefault(m.getId(), 0)))
            .filter(MedicineMasterResponse::lowStock)
            .toList();

        long totalStockUnits = stockMap.values().stream().mapToLong(Integer::longValue).sum();
        List<MedicineStockBatchResponse> expiringOrExpired = batchRepository.findExpiringOrExpired(cutoff90)
            .stream()
            .map(b -> toBatchResponse(b, today))
            .toList();

        long expiringSoonCount = expiringOrExpired.stream().filter(b -> !b.expired() && b.expiringSoon()).count();
        long expiredWithStockCount = expiringOrExpired.stream().filter(MedicineStockBatchResponse::expired).count();

        List<PharmacySale> todaySales = saleRepository.search(null, null, null, today, today)
            .stream()
            .filter(s -> !"CANCELLED".equalsIgnoreCase(s.getStatus()) && !"RETURNED".equalsIgnoreCase(s.getStatus()))
            .toList();

        BigDecimal todayNet = todaySales.stream()
            .map(PharmacySale::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal todayCollected = todaySales.stream()
            .map(PharmacySale::getPaidAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        long todayIpIssues = todaySales.stream()
            .filter(s -> "IP".equalsIgnoreCase(s.getEncounterType()))
            .count();

        long activeSuppliers = supplierRepository.search(null, true).size();

        return new PharmacyDashboardResponse(
            activeMeds.size(),
            activeSuppliers,
            totalStockUnits,
            lowStockMeds.size(),
            expiringSoonCount,
            expiredWithStockCount,
            todaySales.size(),
            scale2(todayNet),
            scale2(todayCollected),
            todayIpIssues,
            lowStockMeds.stream().limit(20).toList(),
            expiringOrExpired.stream().limit(25).toList()
        );
    }

    public void recordMovement(
        MedicineMaster med,
        MedicineStockBatch batch,
        String movementType,
        int qtyChange,
        int balanceAfter,
        String referenceCode,
        String remarks
    ) {
        MedicineStockMovement mv = new MedicineStockMovement();
        mv.setMedicine(med);
        mv.setBatch(batch);
        mv.setStoreLocation(batch != null ? batch.getStoreLocation() : null);
        mv.setMovementType(movementType);
        mv.setQtyChange(qtyChange);
        mv.setBalanceAfter(balanceAfter);
        mv.setReferenceCode(referenceCode);
        mv.setRemarks(remarks);
        movementRepository.save(mv);
    }

    public MedicineStockBatchResponse toBatchResponse(MedicineStockBatch b, LocalDate today) {
        LocalDate exp = b.getExpiryDate();
        boolean expired = exp != null && exp.isBefore(today);
        boolean expiringSoon = exp != null && !expired && !exp.isAfter(today.plusDays(90));
        return new MedicineStockBatchResponse(
            b.getId(),
            b.getMedicine().getId(),
            b.getMedicine().getItemCode(),
            b.getMedicine().getName(),
            b.getMedicine().getGenericName(),
            b.getMedicine().getCategory(),
            b.getMedicine().getUnitName(),
            b.getSupplier() != null ? b.getSupplier().getId() : null,
            b.getSupplier() != null ? b.getSupplier().getName() : null,
            b.getInvoiceNo(),
            b.getReceivedDate(),
            b.getBatchNo(),
            exp,
            b.getReceivedQty(),
            b.getAvailableQty(),
            scale2(b.getPurchaseRate()),
            scale2(b.getMrp()),
            scale2(b.getSaleRate()),
            scale2(b.getGstPercent()),
            expired,
            expiringSoon,
            b.isActive()
        );
    }

    private MedicineStockMovementResponse toMovementResponse(MedicineStockMovement mv) {
        return new MedicineStockMovementResponse(
            mv.getId(),
            mv.getMedicine().getId(),
            mv.getMedicine().getItemCode(),
            mv.getMedicine().getName(),
            mv.getBatch().getId(),
            mv.getBatch().getBatchNo(),
            mv.getMovementType(),
            mv.getQtyChange(),
            mv.getBalanceAfter(),
            mv.getReferenceCode(),
            mv.getRemarks(),
            mv.getMovedAt(),
            mv.getMovedBy()
        );
    }
}
