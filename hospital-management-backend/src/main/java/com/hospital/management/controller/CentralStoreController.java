package com.hospital.management.controller;

import com.hospital.management.dto.CentralStoreDtos.*;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.service.CentralStoreService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/central-store")
public class CentralStoreController {

    private final CentralStoreService storeService;

    public CentralStoreController(CentralStoreService storeService) {
        this.storeService = storeService;
    }

    // ---- Dashboard ----

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS')")
    public StoreDashboardResponse getDashboard() {
        return storeService.getDashboard();
    }

    // ---- Store Locations ----

    @GetMapping("/locations")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public List<StoreLocationResponse> listLocations(
        @RequestParam(required = false) String storeType,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return storeService.listLocations(storeType, activeOnly);
    }

    @PostMapping("/locations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreLocationResponse createLocation(@Valid @RequestBody StoreLocationRequest request) {
        return storeService.createLocation(request);
    }

    @PutMapping("/locations/{id}")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreLocationResponse updateLocation(@PathVariable Long id, @Valid @RequestBody StoreLocationRequest request) {
        return storeService.updateLocation(id, request);
    }

    @PostMapping("/locations/{id}/toggle-status")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreLocationResponse toggleLocationStatus(@PathVariable Long id) {
        return storeService.toggleLocationStatus(id);
    }

    @PostMapping("/locations/sync-wards")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public List<StoreLocationResponse> syncWardLocations() {
        return storeService.syncWardLocations();
    }

    // ---- Store Suppliers ----

    @GetMapping("/suppliers")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_REPORTS')")
    public List<StoreSupplierResponse> listSuppliers(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return storeService.listSuppliers(q, activeOnly);
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreSupplierResponse createSupplier(@Valid @RequestBody StoreSupplierRequest request) {
        return storeService.createSupplier(request);
    }

    @PutMapping("/suppliers/{id}")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreSupplierResponse updateSupplier(@PathVariable Long id, @Valid @RequestBody StoreSupplierRequest request) {
        return storeService.updateSupplier(id, request);
    }

    @PostMapping("/suppliers/{id}/toggle-status")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreSupplierResponse toggleSupplierStatus(@PathVariable Long id) {
        return storeService.toggleSupplierStatus(id);
    }

    // ---- Store Items ----

    @GetMapping("/items")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public LabPageResponse<StoreItemResponse> listItems(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemGroup,
        @RequestParam(defaultValue = "false") boolean activeOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.listItems(q, itemGroup, activeOnly, page, size);
    }

    @GetMapping("/items/options")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public List<StoreItemResponse> listItemOptions(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemGroup
    ) {
        return storeService.listItemOptions(q, itemGroup);
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreItemResponse createItem(@Valid @RequestBody StoreItemRequest request) {
        return storeService.createItem(request);
    }

    @PostMapping("/items/custom")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreItemResponse createCustomItem(@Valid @RequestBody CustomStoreItemRequest request) {
        return storeService.createCustomItem(request);
    }

    @PutMapping("/items/{id}")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreItemResponse updateItem(@PathVariable Long id, @Valid @RequestBody StoreItemRequest request) {
        return storeService.updateItem(id, request);
    }

    @PostMapping("/items/{id}/toggle-status")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public StoreItemResponse toggleItemStatus(@PathVariable Long id) {
        return storeService.toggleItemStatus(id);
    }

    @PostMapping("/items/sync-medicines")
    @PreAuthorize("hasAuthority('STORE_MASTER')")
    public Map<String, Integer> syncMedicines() {
        return Map.of("syncedCount", storeService.syncMedicinesToStoreItems());
    }

    // ---- Purchase Orders ----

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_PROCUREMENT', 'STORE_MASTER', 'STORE_REPORTS')")
    public LabPageResponse<PurchaseOrderResponse> listPurchaseOrders(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return storeService.listPurchaseOrders(status, q, page, size);
    }

    @GetMapping("/purchase-orders/{id}")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_PROCUREMENT', 'STORE_MASTER', 'STORE_REPORTS')")
    public PurchaseOrderResponse getPurchaseOrder(@PathVariable Long id) {
        return storeService.getPurchaseOrder(id);
    }

    @PostMapping("/purchase-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STORE_PROCUREMENT')")
    public PurchaseOrderResponse createPurchaseOrder(@Valid @RequestBody PurchaseOrderRequest request) {
        return storeService.createPurchaseOrder(request);
    }

    @PostMapping("/purchase-orders/{id}/status")
    @PreAuthorize("hasAuthority('STORE_PROCUREMENT')")
    public PurchaseOrderResponse updatePoStatus(@PathVariable Long id, @RequestParam String action) {
        return storeService.updatePoStatus(id, action);
    }

    // ---- GRN Receipt ----

    @GetMapping("/grns")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_PROCUREMENT', 'STORE_MASTER', 'STORE_REPORTS')")
    public LabPageResponse<StoreGrnResponse> listGrns(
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
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_PROCUREMENT', 'STORE_MASTER', 'STORE_REPORTS')")
    public StoreGrnResponse getGrn(@PathVariable Long id) {
        return storeService.getGrn(id);
    }

    @GetMapping("/grns/{id}/invoice")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_PROCUREMENT', 'STORE_MASTER', 'STORE_REPORTS')")
    public StoreGrnInvoiceFileResponse getGrnInvoiceFile(@PathVariable Long id) {
        return storeService.getGrnInvoiceFile(id);
    }

    @PostMapping("/grns")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('STORE_PROCUREMENT')")
    public StoreGrnResponse receiveGrn(@Valid @RequestBody StoreGrnRequest request) {
        if (request.invoiceFileData() == null || request.invoiceFileData().isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Vendor invoice file upload is mandatory (PDF/JPG/PNG, max 2 MB)"
            );
        }
        return storeService.receiveGrn(request);
    }

    // ---- Stock Overview (4 Views) & Adjustments ----

    @GetMapping("/stock/total")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'PHARMACY_STOCK')")
    public LabPageResponse<TotalHospitalStockRow> getTotalHospitalStock(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemGroup,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getTotalHospitalStock(q, itemGroup, page, size);
    }

    @GetMapping("/stock/store-wise")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public LabPageResponse<StoreWiseStockRow> getStoreWiseStock(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemGroup,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getStoreWiseStock(storeId, q, itemGroup, page, size);
    }

    @GetMapping("/stock/matrix")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_REPORTS')")
    public ItemMatrixResponse getItemStoreMatrix(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String itemGroup,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.getItemStoreMatrix(q, itemGroup, page, size);
    }

    @GetMapping("/stock/batches")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE')")
    public LabPageResponse<StoreBatchResponse> searchBatches(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) Long itemId,
        @RequestParam(required = false) String itemGroup,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "true") boolean inStockOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.searchBatches(storeId, itemId, itemGroup, q, inStockOnly, page, size);
    }

    @PostMapping("/stock/adjust")
    @PreAuthorize("hasAnyAuthority('STORE_ISSUE', 'STORE_MASTER')")
    public StoreBatchResponse adjustStock(@Valid @RequestBody StockAdjustmentRequest request) {
        return storeService.adjustStock(request);
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS')")
    public LabPageResponse<StoreMovementResponse> searchMovements(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) Long itemId,
        @RequestParam(required = false) String movementType,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return storeService.searchMovements(storeId, itemId, movementType, q, page, size);
    }

    // ---- Par Levels ----

    @GetMapping("/par-levels")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_MASTER', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES')")
    public List<ParLevelResponse> listParLevels(
        @RequestParam(required = false) Long storeId,
        @RequestParam(defaultValue = "false") boolean belowParOnly
    ) {
        return storeService.listParLevels(storeId, belowParOnly);
    }

    @PostMapping("/par-levels")
    @PreAuthorize("hasAnyAuthority('STORE_MASTER', 'STORE_ISSUE')")
    public ParLevelResponse upsertParLevel(@Valid @RequestBody ParLevelRequest request) {
        return storeService.upsertParLevel(request);
    }

    // ---- Indents & FEFO Issues ----

    @GetMapping("/indents")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public LabPageResponse<StoreIndentResponse> listIndents(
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
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreIndentResponse getIndent(@PathVariable Long id) {
        return storeService.getIndent(id);
    }

    @PostMapping("/indents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('STORE_INDENT', 'STORE_ISSUE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreIndentResponse createIndent(@Valid @RequestBody StoreIndentRequest request) {
        return storeService.createIndent(request);
    }

    @PostMapping("/indents/below-par")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('STORE_INDENT', 'STORE_ISSUE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreIndentResponse generateBelowParIndent(
        @RequestParam Long storeId,
        @RequestParam(required = false) String remarks
    ) {
        return storeService.generateBelowParIndent(storeId, remarks);
    }

    @PostMapping("/indents/{indentId}/items/{indentItemId}/convert")
    @PreAuthorize("hasAnyAuthority('STORE_ISSUE', 'STORE_MASTER')")
    public StoreIndentResponse convertCustomIndentItem(
        @PathVariable Long indentId,
        @PathVariable Long indentItemId,
        @RequestBody(required = false) ConvertCustomIndentItemRequest request
    ) {
        return storeService.convertCustomIndentItem(indentId, indentItemId, request);
    }

    @PostMapping("/indents/{id}/decide")
    @PreAuthorize("hasAuthority('STORE_ISSUE')")
    public StoreIndentResponse decideIndent(@PathVariable Long id, @Valid @RequestBody IndentDecisionRequest request) {
        return storeService.decideIndent(id, request);
    }

    @GetMapping("/issues")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public LabPageResponse<StoreIssueResponse> listIssues(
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
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreIssueResponse getIssue(@PathVariable Long id) {
        return storeService.getIssue(id);
    }

    @PostMapping("/issues")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('STORE_ISSUE', 'STORE_INDENT')")
    public StoreIssueResponse issueStock(@Valid @RequestBody StoreIssueRequest request) {
        return storeService.issueStock(request);
    }

    @PostMapping("/issues/{id}/receive")
    @PreAuthorize("hasAnyAuthority('STORE_INDENT', 'STORE_ISSUE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS')")
    public StoreIssueResponse receiveIssue(
        @PathVariable Long id,
        @RequestBody(required = false) StoreIssueReceiveRequest request
    ) {
        return storeService.receiveIssue(id, request);
    }

    // ---- Ward Consumption ----

    @GetMapping("/consumptions")
    @PreAuthorize("hasAnyAuthority('STORE_VIEW', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'OT_VIEW', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_VIEW', 'RAD_WORKBENCH', 'MRD_VIEW', 'MRD_FILES')")
    public LabPageResponse<WardConsumptionResponse> listConsumptions(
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
    @PreAuthorize("hasAnyAuthority('STORE_INDENT', 'STORE_ISSUE', 'NURSING_CARE', 'OT_INTRAOP_NURSE', 'LAB_WORKBENCH', 'RAD_WORKBENCH', 'MRD_FILES', 'MRD_MASTERS')")
    public List<WardConsumptionResponse> recordConsumption(@Valid @RequestBody WardConsumptionRequest request) {
        return storeService.recordConsumption(request);
    }

    // ---- Reports ----

    @GetMapping("/reports/expiry")
    @PreAuthorize("hasAnyAuthority('STORE_REPORTS', 'STORE_VIEW', 'STORE_ISSUE', 'STORE_PROCUREMENT')")
    public List<StoreBatchResponse> getExpiryReport(
        @RequestParam(defaultValue = "90") int days,
        @RequestParam(required = false) Long storeId
    ) {
        return storeService.getExpiryReport(days, storeId);
    }

    @GetMapping("/reports/ward-consumption")
    @PreAuthorize("hasAnyAuthority('STORE_REPORTS', 'STORE_VIEW', 'STORE_ISSUE')")
    public List<WardConsumptionSummaryRow> getWardConsumptionSummary(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getWardConsumptionSummary(storeId, fromDate, toDate);
    }

    @GetMapping("/reports/abc")
    @PreAuthorize("hasAnyAuthority('STORE_REPORTS', 'STORE_VIEW')")
    public List<AbcItemRow> getAbcAnalysis(
        @RequestParam(required = false) Long storeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getAbcAnalysis(storeId, fromDate, toDate);
    }

    @GetMapping("/reports/purchase-register")
    @PreAuthorize("hasAnyAuthority('STORE_REPORTS', 'STORE_PROCUREMENT', 'STORE_VIEW')")
    public List<StoreGrnResponse> getPurchaseRegister(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return storeService.getPurchaseRegister(fromDate, toDate);
    }
}
