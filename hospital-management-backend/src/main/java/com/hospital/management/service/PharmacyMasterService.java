package com.hospital.management.service;

import com.hospital.management.dto.*;
import com.hospital.management.entity.MedicineMaster;
import com.hospital.management.entity.PharmacySupplier;
import com.hospital.management.repository.MedicineMasterRepository;
import com.hospital.management.repository.MedicineStockBatchRepository;
import com.hospital.management.repository.PharmacySupplierRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PharmacyMasterService {

    private final PharmacySupplierRepository supplierRepository;
    private final MedicineMasterRepository medicineRepository;
    private final MedicineStockBatchRepository batchRepository;

    public PharmacyMasterService(
        PharmacySupplierRepository supplierRepository,
        MedicineMasterRepository medicineRepository,
        MedicineStockBatchRepository batchRepository
    ) {
        this.supplierRepository = supplierRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
    }

    @Transactional(readOnly = true)
    public List<PharmacySupplierResponse> listSuppliers(String q, boolean activeOnly) {
        return supplierRepository.search(trimToNull(q), activeOnly).stream()
            .map(this::toSupplierResponse)
            .toList();
    }

    @Transactional
    public PharmacySupplierResponse createSupplier(PharmacySupplierRequest req) {
        String code = req.supplierCode().trim().toUpperCase(Locale.ROOT);
        if (supplierRepository.existsBySupplierCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists: " + code);
        }
        PharmacySupplier supplier = new PharmacySupplier();
        applySupplier(supplier, code, req);
        return toSupplierResponse(supplierRepository.save(supplier));
    }

    @Transactional
    public PharmacySupplierResponse updateSupplier(Long id, PharmacySupplierRequest req) {
        PharmacySupplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
        String code = req.supplierCode().trim().toUpperCase(Locale.ROOT);
        if (!supplier.getSupplierCode().equalsIgnoreCase(code) && supplierRepository.existsBySupplierCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Supplier code already exists: " + code);
        }
        applySupplier(supplier, code, req);
        return toSupplierResponse(supplierRepository.save(supplier));
    }

    @Transactional
    public PharmacySupplierResponse toggleSupplierStatus(Long id) {
        PharmacySupplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier not found"));
        supplier.setActive(!supplier.isActive());
        return toSupplierResponse(supplierRepository.save(supplier));
    }

    @Transactional(readOnly = true)
    public List<MedicineMasterResponse> listMedicines(String q, String category, boolean activeOnly) {
        Map<Long, Integer> stockMap = loadAvailableStockMap();
        return medicineRepository.search(trimToNull(q), trimToNull(category), activeOnly).stream()
            .map(m -> toMedicineResponse(m, stockMap.getOrDefault(m.getId(), 0)))
            .toList();
    }

    @Transactional
    public MedicineMasterResponse createMedicine(MedicineMasterRequest req) {
        String code = req.itemCode().trim().toUpperCase(Locale.ROOT);
        if (medicineRepository.existsByItemCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Medicine item code already exists: " + code);
        }
        MedicineMaster med = new MedicineMaster();
        applyMedicine(med, code, req);
        MedicineMaster saved = medicineRepository.save(med);
        return toMedicineResponse(saved, 0);
    }

    @Transactional
    public MedicineMasterResponse updateMedicine(Long id, MedicineMasterRequest req) {
        MedicineMaster med = medicineRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
        String code = req.itemCode().trim().toUpperCase(Locale.ROOT);
        if (!med.getItemCode().equalsIgnoreCase(code) && medicineRepository.existsByItemCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Medicine item code already exists: " + code);
        }
        applyMedicine(med, code, req);
        MedicineMaster saved = medicineRepository.save(med);
        int avail = safeInt(batchRepository.sumAvailableForMedicine(saved.getId(), LocalDate.now()));
        return toMedicineResponse(saved, avail);
    }

    @Transactional
    public MedicineMasterResponse toggleMedicineStatus(Long id) {
        MedicineMaster med = medicineRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medicine not found"));
        med.setActive(!med.isActive());
        MedicineMaster saved = medicineRepository.save(med);
        int avail = safeInt(batchRepository.sumAvailableForMedicine(saved.getId(), LocalDate.now()));
        return toMedicineResponse(saved, avail);
    }

    public Map<Long, Integer> loadAvailableStockMap() {
        Map<Long, Integer> map = new HashMap<>();
        for (Object[] row : batchRepository.sumAvailableNonExpiredByMedicine(LocalDate.now())) {
            Long medId = (Long) row[0];
            Number sum = (Number) row[1];
            map.put(medId, sum == null ? 0 : sum.intValue());
        }
        return map;
    }

    public MedicineMasterResponse toMedicineResponse(MedicineMaster m, int availableQty) {
        int reorder = m.getReorderLevel() == null ? 0 : m.getReorderLevel();
        return new MedicineMasterResponse(
            m.getId(),
            m.getItemCode(),
            m.getName(),
            m.getGenericName(),
            m.getCategory(),
            m.getManufacturer(),
            m.getHsnCode(),
            scale2(m.getGstPercent()),
            m.getScheduleType(),
            m.getUnitName(),
            m.getPackSize(),
            reorder,
            scale2(m.getMrp()),
            scale2(m.getDefaultSaleRate()),
            availableQty,
            m.isActive() && availableQty <= reorder,
            m.isActive(),
            m.getUpdatedAt()
        );
    }

    private void applySupplier(PharmacySupplier s, String code, PharmacySupplierRequest req) {
        s.setSupplierCode(code);
        s.setName(req.name().trim());
        s.setContactPerson(trimToNull(req.contactPerson()));
        s.setPhone(trimToNull(req.phone()));
        s.setEmail(trimToNull(req.email()));
        s.setGstin(trimToNull(req.gstin()));
        s.setDrugLicenseNo(trimToNull(req.drugLicenseNo()));
        s.setAddress(trimToNull(req.address()));
        s.setPaymentTerms(trimToNull(req.paymentTerms()));
    }

    private void applyMedicine(MedicineMaster m, String code, MedicineMasterRequest req) {
        m.setItemCode(code);
        m.setName(req.name().trim());
        m.setGenericName(trimToNull(req.genericName()));
        m.setCategory(req.category().trim().toUpperCase(Locale.ROOT));
        m.setManufacturer(trimToNull(req.manufacturer()));
        m.setHsnCode(trimToNull(req.hsnCode()));
        m.setGstPercent(req.gstPercent() == null ? new BigDecimal("5.00") : scale2(req.gstPercent()));
        m.setScheduleType(defaultIfBlank(req.scheduleType(), "OTC").toUpperCase(Locale.ROOT));
        m.setUnitName(defaultIfBlank(req.unitName(), "TAB").toUpperCase(Locale.ROOT));
        m.setPackSize(req.packSize() == null ? 1 : req.packSize());
        m.setReorderLevel(req.reorderLevel() == null ? 20 : req.reorderLevel());
        m.setMrp(scale2(req.mrp()));
        m.setDefaultSaleRate(scale2(req.defaultSaleRate() == null ? req.mrp() : req.defaultSaleRate()));
    }

    private PharmacySupplierResponse toSupplierResponse(PharmacySupplier s) {
        return new PharmacySupplierResponse(
            s.getId(),
            s.getSupplierCode(),
            s.getName(),
            s.getContactPerson(),
            s.getPhone(),
            s.getEmail(),
            s.getGstin(),
            s.getDrugLicenseNo(),
            s.getAddress(),
            s.getPaymentTerms(),
            s.isActive(),
            s.getUpdatedAt()
        );
    }

    public static <T> LabPageResponse<T> paginate(List<T> items, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        int total = items.size();
        int fromIndex = safePage * safeSize;
        List<T> slice = fromIndex >= total ? List.of() : items.subList(fromIndex, Math.min(fromIndex + safeSize, total));
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        return new LabPageResponse<>(slice, safePage, safeSize, total, totalPages);
    }

    public static String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public static String defaultIfBlank(String s, String fallback) {
        String t = trimToNull(s);
        return t == null ? fallback : t;
    }

    public static BigDecimal scale2(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }

    public static int safeInt(Integer v) {
        return v == null ? 0 : v;
    }
}
