package com.hospital.management.service;

import com.hospital.management.dto.MedicineMasterRequest;
import com.hospital.management.dto.MedicineMasterResponse;
import com.hospital.management.dto.PharmacyGrnRequest;
import com.hospital.management.dto.PharmacySupplierRequest;
import com.hospital.management.dto.PharmacySupplierResponse;
import com.hospital.management.repository.MedicineMasterRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Order(25)
public class PharmacySeedService implements ApplicationListener<ApplicationReadyEvent> {

    private final MedicineMasterRepository medicineRepository;
    private final PharmacyMasterService masterService;
    private final PharmacyInventoryService inventoryService;

    public PharmacySeedService(
        MedicineMasterRepository medicineRepository,
        PharmacyMasterService masterService,
        PharmacyInventoryService inventoryService
    ) {
        this.medicineRepository = medicineRepository;
        this.masterService = masterService;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (medicineRepository.count() > 0) {
            return;
        }

        PharmacySupplierResponse sup1 = masterService.createSupplier(new PharmacySupplierRequest(
            "SUP-MEDLIFE", "MedLife Pharma Distributors", "Ramesh Kulkarni", "9848011223",
            "orders@medlifepharma.in", "36AABCM1234F1Z5", "DL-HYD-2025-1102",
            "Plot 42, IDA Nacharam, Hyderabad", "30 Days Credit"
        ));
        masterService.createSupplier(new PharmacySupplierRequest(
            "SUP-CARERX", "CareRx Surgical & Generics", "Anitha Nair", "9848022334",
            "dispatch@carerx.in", "36AABCC5678G1Z9", "DL-HYD-2025-2241",
            "Balanagar Industrial Estate, Hyderabad", "Net 15 Days"
        ));

        MedicineMasterResponse pcm = masterService.createMedicine(new MedicineMasterRequest(
            "MED-PCM500", "Dolo 650 (Paracetamol)", "Paracetamol 650mg", "TABLET",
            "Micro Labs", "3004", new BigDecimal("5.00"), "OTC", "TAB", 15, 50,
            new BigDecimal("2.50"), new BigDecimal("2.50")
        ));
        MedicineMasterResponse amox = masterService.createMedicine(new MedicineMasterRequest(
            "MED-AMX500", "Augmentin 625 Duo", "Amoxicillin + Clavulanic Acid", "TABLET",
            "GSK", "3004", new BigDecimal("12.00"), "H", "TAB", 10, 30,
            new BigDecimal("22.00"), new BigDecimal("20.00")
        ));
        MedicineMasterResponse pant = masterService.createMedicine(new MedicineMasterRequest(
            "MED-PAN40", "Pan 40", "Pantoprazole 40mg", "TABLET",
            "Alkem", "3004", new BigDecimal("5.00"), "H", "TAB", 15, 40,
            new BigDecimal("11.00"), new BigDecimal("10.00")
        ));
        MedicineMasterResponse ceft = masterService.createMedicine(new MedicineMasterRequest(
            "MED-CEF1G", "Monocef 1g Injection", "Ceftriaxone 1g", "INJECTION",
            "Aristo", "3004", new BigDecimal("12.00"), "H1", "VIAL", 1, 20,
            new BigDecimal("68.00"), new BigDecimal("65.00")
        ));
        MedicineMasterResponse ond = masterService.createMedicine(new MedicineMasterRequest(
            "MED-OND4", "Emeset 4mg Inj", "Ondansetron 2mg/ml", "INJECTION",
            "Cipla", "3004", new BigDecimal("12.00"), "H", "AMP", 1, 25,
            new BigDecimal("18.00"), new BigDecimal("16.50")
        ));
        MedicineMasterResponse ns = masterService.createMedicine(new MedicineMasterRequest(
            "MED-NS500", "Normal Saline 0.9% 500ml", "Sodium Chloride 0.9%", "IV_FLUID",
            "Otsuka", "3004", new BigDecimal("5.00"), "OTC", "BOTTLE", 1, 25,
            new BigDecimal("42.00"), new BigDecimal("40.00")
        ));
        MedicineMasterResponse azith = masterService.createMedicine(new MedicineMasterRequest(
            "MED-AZI500", "Azithral 500", "Azithromycin 500mg", "TABLET",
            "Alembic", "3004", new BigDecimal("12.00"), "H", "TAB", 5, 20,
            new BigDecimal("24.00"), new BigDecimal("22.00")
        ));
        MedicineMasterResponse syrup = masterService.createMedicine(new MedicineMasterRequest(
            "MED-ASCO", "Ascoril LS Syrup 100ml", "Ambroxol + Levosalbutamol", "SYRUP",
            "Glenmark", "3004", new BigDecimal("12.00"), "H", "BOTTLE", 1, 15,
            new BigDecimal("118.00"), new BigDecimal("112.00")
        ));

        LocalDate today = LocalDate.now();
        inventoryService.receiveGrn(new PharmacyGrnRequest(
            sup1.id(),
            "INV-SEED-2026-01",
            today,
            "Initial opening pharmacy stock",
            List.of(
                new PharmacyGrnRequest.Item(pcm.id(), "PCM-26A", today.plusDays(45), 120, new BigDecimal("1.40"), new BigDecimal("2.50"), new BigDecimal("2.50"), new BigDecimal("5.00")),
                new PharmacyGrnRequest.Item(pcm.id(), "PCM-27B", today.plusMonths(14), 300, new BigDecimal("1.35"), new BigDecimal("2.50"), new BigDecimal("2.50"), new BigDecimal("5.00")),
                new PharmacyGrnRequest.Item(amox.id(), "AMX-26A", today.plusMonths(10), 150, new BigDecimal("14.00"), new BigDecimal("22.00"), new BigDecimal("20.00"), new BigDecimal("12.00")),
                new PharmacyGrnRequest.Item(pant.id(), "PAN-26C", today.plusMonths(12), 200, new BigDecimal("6.20"), new BigDecimal("11.00"), new BigDecimal("10.00"), new BigDecimal("5.00")),
                new PharmacyGrnRequest.Item(ceft.id(), "CEF-26A", today.plusMonths(8), 45, new BigDecimal("42.00"), new BigDecimal("68.00"), new BigDecimal("65.00"), new BigDecimal("12.00")),
                new PharmacyGrnRequest.Item(ond.id(), "OND-26D", today.plusMonths(9), 60, new BigDecimal("9.50"), new BigDecimal("18.00"), new BigDecimal("16.50"), new BigDecimal("12.00")),
                new PharmacyGrnRequest.Item(ns.id(), "NS5-26E", today.plusMonths(18), 80, new BigDecimal("24.00"), new BigDecimal("42.00"), new BigDecimal("40.00"), new BigDecimal("5.00")),
                new PharmacyGrnRequest.Item(azith.id(), "AZI-26F", today.plusMonths(7), 12, new BigDecimal("15.00"), new BigDecimal("24.00"), new BigDecimal("22.00"), new BigDecimal("12.00")),
                new PharmacyGrnRequest.Item(syrup.id(), "ASC-26G", today.plusDays(60), 24, new BigDecimal("78.00"), new BigDecimal("118.00"), new BigDecimal("112.00"), new BigDecimal("12.00"))
            )
        ));
    }
}
