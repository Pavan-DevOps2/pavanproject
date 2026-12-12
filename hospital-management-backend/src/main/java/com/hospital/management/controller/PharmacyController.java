package com.hospital.management.controller;

import com.hospital.management.dto.*;
import com.hospital.management.service.PharmacyBillingService;
import com.hospital.management.service.PharmacyInventoryService;
import com.hospital.management.service.PharmacyMasterService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pharmacy")
public class PharmacyController {

    private final PharmacyMasterService masterService;
    private final PharmacyInventoryService inventoryService;
    private final PharmacyBillingService billingService;

    public PharmacyController(
        PharmacyMasterService masterService,
        PharmacyInventoryService inventoryService,
        PharmacyBillingService billingService
    ) {
        this.masterService = masterService;
        this.inventoryService = inventoryService;
        this.billingService = billingService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public PharmacyDashboardResponse getDashboard() {
        return inventoryService.getDashboard();
    }

    // ---- Suppliers ----

    @GetMapping("/suppliers")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public List<PharmacySupplierResponse> listSuppliers(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listSuppliers(q, activeOnly);
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public PharmacySupplierResponse createSupplier(@Valid @RequestBody PharmacySupplierRequest request) {
        return masterService.createSupplier(request);
    }

    @PutMapping("/suppliers/{id}")
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public PharmacySupplierResponse updateSupplier(
        @PathVariable Long id,
        @Valid @RequestBody PharmacySupplierRequest request
    ) {
        return masterService.updateSupplier(id, request);
    }

    @PostMapping("/suppliers/{id}/toggle-status")
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public PharmacySupplierResponse toggleSupplierStatus(@PathVariable Long id) {
        return masterService.toggleSupplierStatus(id);
    }

    // ---- Medicines ----

    @GetMapping("/medicines")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS', 'DOCTOR_WORKBENCH', 'OP_CONSULTATION', 'DOCTOR_ORDERS', 'OT_VIEW', 'OT_PREOP_PAC', 'OT_ANESTHESIA', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES')")
    public List<MedicineMasterResponse> listMedicines(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listMedicines(q, category, activeOnly);
    }

    @PostMapping("/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public MedicineMasterResponse createMedicine(@Valid @RequestBody MedicineMasterRequest request) {
        return masterService.createMedicine(request);
    }

    @PutMapping("/medicines/{id}")
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public MedicineMasterResponse updateMedicine(
        @PathVariable Long id,
        @Valid @RequestBody MedicineMasterRequest request
    ) {
        return masterService.updateMedicine(id, request);
    }

    @PostMapping("/medicines/{id}/toggle-status")
    @PreAuthorize("hasAuthority('PHARMACY_MASTER')")
    public MedicineMasterResponse toggleMedicineStatus(@PathVariable Long id) {
        return masterService.toggleMedicineStatus(id);
    }

    // ---- Stock / GRN / Movements ----

    @GetMapping("/stock/batches")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public LabPageResponse<MedicineStockBatchResponse> listBatches(
        @RequestParam(required = false) Long medicineId,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean inStockOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return inventoryService.listBatches(medicineId, q, inStockOnly, page, size);
    }

    @PostMapping("/stock/grn")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PHARMACY_STOCK')")
    public List<MedicineStockBatchResponse> receiveGrn(@Valid @RequestBody PharmacyGrnRequest request) {
        return inventoryService.receiveGrn(request);
    }

    @PostMapping("/stock/adjust")
    @PreAuthorize("hasAuthority('PHARMACY_STOCK')")
    public MedicineStockBatchResponse adjustStock(@Valid @RequestBody StockAdjustmentRequest request) {
        return inventoryService.adjustStock(request);
    }

    @GetMapping("/stock/movements")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_REPORTS')")
    public LabPageResponse<MedicineStockMovementResponse> listMovements(
        @RequestParam(required = false) Long medicineId,
        @RequestParam(required = false) String movementType,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return inventoryService.listMovements(medicineId, movementType, q, page, size);
    }

    // ---- Dispense / OP & Walk-In Billing / Returns ----

    @GetMapping("/op-prescriptions")
    @PreAuthorize("hasAnyAuthority('PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public List<OpPharmacyPrescriptionResponse> getOpPrescriptionsForBilling(
        @RequestParam(required = false) String opid,
        @RequestParam(required = false) String pmrn,
        @RequestParam(required = false) Long patientId
    ) {
        return billingService.getOpPrescriptionsForBilling(opid, pmrn, patientId);
    }

    @PostMapping("/sales")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacySaleResponse createSale(@Valid @RequestBody PharmacySaleRequest request) {
        return billingService.createSale(request);
    }

    @GetMapping("/sales")
    @PreAuthorize("hasAnyAuthority('PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public LabPageResponse<PharmacySaleResponse> searchSales(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String encounterType,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return billingService.searchSales(q, encounterType, status, fromDate, toDate, page, size);
    }

    @GetMapping("/sales/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public PharmacySaleResponse getSale(@PathVariable Long id) {
        return billingService.getSale(id);
    }

    @PostMapping("/sales/{id}/collect")
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacySaleResponse collectPayment(
        @PathVariable Long id,
        @Valid @RequestBody PharmacyPaymentRequest request
    ) {
        return billingService.collectPayment(id, request);
    }

    @PostMapping("/sales/{id}/return")
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacySaleResponse returnItems(
        @PathVariable Long id,
        @Valid @RequestBody PharmacyReturnRequest request
    ) {
        return billingService.returnItems(id, request);
    }

    // ---- IP Pharmacy Integration ----

    @GetMapping("/ip-context")
    @PreAuthorize("hasAnyAuthority('PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public PharmacyIpContextResponse getIpContext(@RequestParam String ipid) {
        return billingService.getIpContext(ipid);
    }

    @PostMapping("/ip-advances")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacyIpAdvanceResponse recordIpAdvance(@Valid @RequestBody PharmacyIpAdvanceRequest request) {
        return billingService.recordIpAdvance(request);
    }

    @PostMapping("/ip-advances/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'BILLING_CANCEL', 'PHARMACY_DISPENSE')")
    public PharmacyIpAdvanceResponse cancelIpAdvance(@PathVariable Long id) {
        return billingService.cancelIpAdvance(id);
    }

    @GetMapping("/ip-summary")
    @PreAuthorize("hasAnyAuthority('PHARMACY_DISPENSE', 'PHARMACY_REPORTS')")
    public PharmacyIpSummaryBillResponse getIpSummaryBill(@RequestParam String ipid) {
        return billingService.getIpSummaryBill(ipid);
    }

    @PostMapping("/ip-summary/settle")
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacyIpSummaryBillResponse settleIpSummaryDues(@Valid @RequestBody PharmacyIpSettleRequest request) {
        return billingService.settleIpSummaryDues(request);
    }

    @PostMapping("/ip-clearance")
    @PreAuthorize("hasAuthority('PHARMACY_DISPENSE')")
    public PharmacyIpContextResponse setDischargePharmacyCleared(
        @RequestParam String ipid,
        @RequestParam(defaultValue = "true") boolean cleared
    ) {
        return billingService.setDischargePharmacyCleared(ipid, cleared);
    }

    // ---- Reports ----

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyAuthority('PHARMACY_REPORTS', 'PHARMACY_DISPENSE', 'PHARMACY_STOCK')")
    public PharmacyReportResponse getReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return billingService.getReport(fromDate, toDate);
    }
}
