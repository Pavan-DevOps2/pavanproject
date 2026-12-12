package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MedicineMasterResponse;
import com.hospital.management.dto.PharmacyStoreDtos.*;
import com.hospital.management.service.PharmacyStoreService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/pharmacy/store")
public class PharmacyStoreController {

    private final PharmacyStoreService storeService;

    public PharmacyStoreController(PharmacyStoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public PharmacyStoreDashboardResponse getDashboard() {
        return storeService.getDashboard();
    }

    @GetMapping("/medicines/options")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_PREOP_PAC', 'OT_ANESTHESIA', 'OT_INTRAOP_NURSE', 'OT_SURGEON_NOTES', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public List<PharmacyMedicineOption> listMedicineOptions(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category
    ) {
        return storeService.listMedicineOptions(q, category);
    }

    @PostMapping("/medicines/quick")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK')")
    public MedicineMasterResponse createQuickMedicine(@Valid @RequestBody QuickMedicineRequest request) {
        return storeService.createQuickMedicine(request);
    }

    // ---- Purchase Orders ----

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public LabPageResponse<PharmacyPurchaseOrderResponse> listPurchaseOrders(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listPurchaseOrders(status, q, page, size);
    }

    @GetMapping("/purchase-orders/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public PharmacyPurchaseOrderResponse getPurchaseOrder(@PathVariable Long id) {
        return storeService.getPurchaseOrder(id);
    }

    @PostMapping("/purchase-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyPurchaseOrderResponse createPurchaseOrder(@Valid @RequestBody PharmacyPurchaseOrderRequest request) {
        return storeService.createPurchaseOrder(request);
    }

    @PostMapping("/purchase-orders/{id}/status")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyPurchaseOrderResponse updatePoStatus(@PathVariable Long id, @RequestParam String action) {
        return storeService.updatePoStatus(id, action);
    }

    // ---- Pharmacy Store GRNs ----

    @GetMapping("/grns")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public LabPageResponse<PharmacyGrnResponse> listGrns(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listGrns(storeId, fromDate, toDate, q, page, size);
    }

    @GetMapping("/grns/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public PharmacyGrnResponse getGrn(@PathVariable Long id) {
        return storeService.getGrn(id);
    }

    @GetMapping("/grns/{id}/invoice")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public PharmacyGrnInvoiceFileResponse getGrnInvoiceFile(@PathVariable Long id) {
        return storeService.getGrnInvoiceFile(id);
    }

    @PostMapping("/grns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyGrnResponse receiveGrn(@Valid @RequestBody PharmacyGrnRecordRequest request) {
        if (request.invoiceFileData() == null || request.invoiceFileData().isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vendor invoice file upload is mandatory (PDF/JPG/PNG, max 2 MB)"
            );
        }
        return storeService.receiveGrn(request);
    }

    @GetMapping("/locations")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public List<PharmacyLocationResponse> listLocations(
        @RequestParam(required = false) String storeType,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return storeService.listLocations(storeType, activeOnly);
    }

    @PostMapping("/locations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK')")
    public PharmacyLocationResponse createLocation(@Valid @RequestBody PharmacyLocationRequest request) {
        return storeService.createLocation(request);
    }

    @PutMapping("/locations/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK')")
    public PharmacyLocationResponse updateLocation(@PathVariable Long id, @Valid @RequestBody PharmacyLocationRequest request) {
        return storeService.updateLocation(id, request);
    }

    @PostMapping("/locations/{id}/toggle-status")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK')")
    public PharmacyLocationResponse toggleLocationStatus(@PathVariable Long id) {
        return storeService.toggleLocationStatus(id);
    }

    @PostMapping("/locations/sync-wards")
    @PreAuthorize("hasAnyAuthority('PHARMACY_MASTER', 'PHARMACY_STOCK')")
    public List<PharmacyLocationResponse> syncWardLocations() {
        return storeService.syncWardLocations();
    }

    @GetMapping("/stock/total")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public LabPageResponse<PharmacyTotalStockRow> getTotalHospitalStock(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getTotalHospitalStock(q, category, page, size);
    }

    @GetMapping("/stock/store-wise")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public LabPageResponse<PharmacyStoreWiseStockRow> getStoreWiseStock(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getStoreWiseStock(storeId, q, category, page, size);
    }

    @GetMapping("/stock/matrix")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public PharmacyMatrixResponse getItemStoreMatrix(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getItemStoreMatrix(q, category, page, size);
    }

    @GetMapping("/stock/batches")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public LabPageResponse<PharmacyBatchResponse> searchBatches(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) Long medicineId,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "true") boolean inStockOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.searchBatches(storeId, medicineId, q, inStockOnly, page, size);
    }

    @PostMapping("/stock/adjust")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyBatchResponse adjustStock(@Valid @RequestBody PharmacyStockAdjustRequest request) {
        return storeService.adjustStock(request);
    }

    @GetMapping("/par-levels")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public List<PharmacyParLevelResponse> listParLevels(
        @RequestParam(required = false) Long storeId,
        @RequestParam(defaultValue = "false") boolean belowParOnly
    ) {
        return storeService.listParLevels(storeId, belowParOnly);
    }

    @PostMapping("/par-levels")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyParLevelResponse upsertParLevel(@Valid @RequestBody PharmacyParLevelRequest request) {
        return storeService.upsertParLevel(request);
    }

    @GetMapping("/indents")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public LabPageResponse<PharmacyIndentResponse> listIndents(
        @RequestParam(required = false) Long requestingStoreId,
        @RequestParam(required = false) Long supplyingStoreId,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listIndents(requestingStoreId, supplyingStoreId, status, q, page, size);
    }

    @GetMapping("/indents/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public PharmacyIndentResponse getIndent(@PathVariable Long id) {
        return storeService.getIndent(id);
    }

    @PostMapping("/indents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH')")
    public PharmacyIndentResponse createIndent(@Valid @RequestBody PharmacyIndentRequest request) {
        return storeService.createIndent(request);
    }

    @PostMapping("/indents/below-par")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH')")
    public PharmacyIndentResponse generateBelowParIndent(
        @RequestParam Long storeId,
        @RequestParam(required = false) String remarks
    ) {
        return storeService.generateBelowParIndent(storeId, remarks);
    }

    @PostMapping("/indents/{id}/decide")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyIndentResponse decideIndent(@PathVariable Long id, @Valid @RequestBody PharmacyIndentDecisionRequest request) {
        return storeService.decideIndent(id, request);
    }

    @GetMapping("/issues")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public LabPageResponse<PharmacyIssueResponse> listIssues(
        @RequestParam(required = false) Long fromStoreId,
        @RequestParam(required = false) Long toStoreId,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listIssues(fromStoreId, toStoreId, status, q, page, size);
    }

    @GetMapping("/issues/{id}")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public PharmacyIssueResponse getIssue(@PathVariable Long id) {
        return storeService.getIssue(id);
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_MASTER')")
    public PharmacyIssueResponse issueStock(@Valid @RequestBody PharmacyIssueRequest request) {
        return storeService.issueStock(request);
    }

    @PostMapping("/issues/{id}/receive")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH')")
    public PharmacyIssueResponse receiveIssue(
        @PathVariable Long id,
        @RequestBody(required = false) PharmacyIssueReceiveRequest request
    ) {
        return storeService.receiveIssue(id, request);
    }

    @GetMapping("/consumptions")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH')")
    public LabPageResponse<PharmacyConsumptionResponse> listConsumptions(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listConsumptions(storeId, fromDate, toDate, q, page, size);
    }

    @PostMapping("/consumptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH')")
    public List<PharmacyConsumptionResponse> recordConsumption(@Valid @RequestBody PharmacyConsumptionRequest request) {
        return storeService.recordConsumption(request);
    }

    @GetMapping("/stock/movements")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_MASTER', 'PHARMACY_REPORTS')")
    public LabPageResponse<PharmacyStoreMovementResponse> searchMovements(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) Long medicineId,
        @RequestParam(required = false) String movementType,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.searchMovements(storeId, medicineId, movementType, q, page, size);
    }

    @GetMapping("/reports/expiry")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_REPORTS', 'PHARMACY_MASTER')")
    public List<PharmacyBatchResponse> getExpiryReport(
        @RequestParam(defaultValue = "90") int days,
        @RequestParam(required = false) Long storeId
    ) {
        return storeService.getExpiryReport(days, storeId);
    }

    @GetMapping("/reports/consumption-summary")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_REPORTS')")
    public List<PharmacyConsumptionSummaryRow> getConsumptionSummary(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getConsumptionSummary(storeId, fromDate, toDate);
    }

    @GetMapping("/reports/abc")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_REPORTS')")
    public List<PharmacyAbcRow> getAbcAnalysis(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getAbcAnalysis(storeId, fromDate, toDate);
    }

    @GetMapping("/reports/purchase-register")
    @PreAuthorize("hasAnyAuthority('PHARMACY_STOCK', 'PHARMACY_REPORTS', 'PHARMACY_MASTER')")
    public List<PharmacyGrnResponse> getPurchaseRegister(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getPurchaseRegister(fromDate, toDate);
    }
}
