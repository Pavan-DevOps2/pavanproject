package com.hospital.management.service;

import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BillingSeedService {
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceMasterRepository serviceRepository;
    private final ServiceMasterService serviceMasterService;

    public BillingSeedService(
        ServiceCategoryRepository categoryRepository,
        ServiceMasterRepository serviceRepository,
        ServiceMasterService serviceMasterService
    ) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.serviceMasterService = serviceMasterService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(40)
    @Transactional
    public void seedDefaultsIfMissing() {
        Map<String, ServiceCategory> categories = seedCategories();
        seedHospitalServices(categories);
        serviceMasterService.syncLabTestsToServices();
    }

    private Map<String, ServiceCategory> seedCategories() {
        record CatSeed(String code, String name, String desc, int order) {}
        List<CatSeed> seeds = List.of(
            new CatSeed("CONS", "Consultation", "OP & IP doctor consultation fees", 1),
            new CatSeed("LAB", "Laboratory", "Central laboratory diagnostic investigations", 2),
            new CatSeed("BED", "Ward & Bed Charges", "Daily inpatient ward & ICU bed rent", 3),
            new CatSeed("PROC", "Procedures", "Clinical, nursing, and minor procedures", 4),
            new CatSeed("RAD", "Radiology & Imaging", "X-Ray, Ultrasound, ECG & imaging", 5),
            new CatSeed("MISC", "Nursing & Consumables", "IV fluids, dressings, and disposables", 6)
        );
        Map<String, ServiceCategory> map = new HashMap<>();
        for (CatSeed seed : seeds) {
            ServiceCategory cat = categoryRepository.findByCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    ServiceCategory c = new ServiceCategory();
                    c.setCode(seed.code());
                    c.setName(seed.name());
                    c.setDescription(seed.desc());
                    c.setDisplayOrder(seed.order());
                    c.setActive(true);
                    return categoryRepository.save(c);
                });
            map.put(seed.code(), cat);
        }
        return map;
    }

    private void seedHospitalServices(Map<String, ServiceCategory> categories) {
        record SvcSeed(
            String code, String name, String catCode,
            String opRate, String ipGen, String ipSpl, String ipIcu
        ) {}
        List<SvcSeed> seeds = List.of(
            new SvcSeed("CONS-OP", "OP Consultation Fee", "CONS", "200.00", "200.00", "300.00", "400.00"),
            new SvcSeed("CONS-IP", "IP Doctor Daily Visit", "CONS", "300.00", "300.00", "500.00", "700.00"),
            new SvcSeed("BED-GEN", "General Ward Bed Charge (Per Day)", "BED", "0.00", "800.00", "1200.00", "2500.00"),
            new SvcSeed("BED-SEMI", "Semi-Private Bed Charge (Per Day)", "BED", "0.00", "1500.00", "1500.00", "2500.00"),
            new SvcSeed("BED-PVT", "Private Room Charge (Per Day)", "BED", "0.00", "2500.00", "2500.00", "3000.00"),
            new SvcSeed("BED-ICU", "ICU Bed Charge (Per Day)", "BED", "0.00", "4000.00", "4000.00", "4000.00"),
            new SvcSeed("PROC-ECG", "12-Lead ECG", "RAD", "250.00", "250.00", "350.00", "450.00"),
            new SvcSeed("RAD-XRAY", "Digital X-Ray Chest", "RAD", "450.00", "450.00", "550.00", "650.00"),
            new SvcSeed("PROC-DRESS", "Wound Dressing & Nursing Care", "PROC", "150.00", "150.00", "200.00", "300.00"),
            new SvcSeed("PROC-NEB", "Nebulization Session", "PROC", "100.00", "100.00", "150.00", "200.00"),
            new SvcSeed("MISC-IV", "IV Cannulation & Fluids", "MISC", "200.00", "250.00", "350.00", "450.00")
        );
        for (SvcSeed seed : seeds) {
            if (serviceRepository.existsByCodeIgnoreCase(seed.code())) continue;
            ServiceMaster s = new ServiceMaster();
            s.setCode(seed.code());
            s.setName(seed.name());
            s.setCategory(categories.get(seed.catCode()));
            s.setOpRate(new BigDecimal(seed.opRate()));
            s.setIpGeneralRate(new BigDecimal(seed.ipGen()));
            s.setIpSpecialRate(new BigDecimal(seed.ipSpl()));
            s.setIpIcuRate(new BigDecimal(seed.ipIcu()));
            s.setTaxPercent(BigDecimal.ZERO);
            s.setActive(true);
            serviceRepository.save(s);
        }
    }
}
