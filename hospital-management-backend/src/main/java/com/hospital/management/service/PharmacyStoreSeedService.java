package com.hospital.management.service;

import com.hospital.management.entity.MedicineStockBatch;
import com.hospital.management.entity.PharmacyStoreLocation;
import com.hospital.management.repository.MedicineStockBatchRepository;
import com.hospital.management.repository.PharmacyStoreLocationRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Order(35)
public class PharmacyStoreSeedService implements ApplicationListener<ApplicationReadyEvent> {

    private final PharmacyStoreLocationRepository locationRepository;
    private final MedicineStockBatchRepository batchRepository;
    private final PharmacyStoreService storeService;

    public PharmacyStoreSeedService(
        PharmacyStoreLocationRepository locationRepository,
        MedicineStockBatchRepository batchRepository,
        PharmacyStoreService storeService
    ) {
        this.locationRepository = locationRepository;
        this.batchRepository = batchRepository;
        this.storeService = storeService;
    }

    @Override
    @Transactional
    public void onApplicationEvent(ApplicationReadyEvent event) {
        PharmacyStoreLocation main = ensureStore("PHARM-MAIN", "Main Pharmacy Store", "MAIN_PHARMACY", "Pharmacy", true, false);
        ensureStore("PHARM-OT", "OT Pharmacy Sub-Store", "OT", "Operation Theater", false, true);
        ensureStore("PHARM-LAB", "Lab Pharmacy & Reagent Sub-Store", "LAB", "Central Laboratory", false, true);
        ensureStore("PHARM-RAD", "Radiology Contrast & Med Sub-Store", "RADIOLOGY", "Radiology & Imaging", false, true);
        storeService.syncWardLocations();

        // Backfill any existing unlocated MedicineStockBatch rows to Main Pharmacy Store
        List<MedicineStockBatch> unlocated = batchRepository.findByStoreLocationIsNull();
        if (!unlocated.isEmpty()) {
            for (MedicineStockBatch b : unlocated) {
                b.setStoreLocation(main);
            }
            batchRepository.saveAll(unlocated);
        }
    }

    private PharmacyStoreLocation ensureStore(
        String code,
        String name,
        String type,
        String dept,
        boolean allowDirectGrn,
        boolean allowIndent
    ) {
        return locationRepository.findByStoreCodeIgnoreCase(code).orElseGet(() -> {
            PharmacyStoreLocation loc = new PharmacyStoreLocation();
            loc.setStoreCode(code);
            loc.setStoreName(name);
            loc.setStoreType(type);
            loc.setDepartmentName(dept);
            loc.setAllowDirectGrn(allowDirectGrn);
            loc.setAllowIndent(allowIndent);
            loc.setActive(true);
            return locationRepository.save(loc);
        });
    }
}
