package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class PharmacyStoreDtos {

    public record PharmacyLocationRequest(
        @NotBlank(message = "Store code is required") String storeCode,
        @NotBlank(message = "Store name is required") String storeName,
        @NotBlank(message = "Store type is required") String storeType,
        Long wardId,
        String departmentName,
        Boolean allowDirectGrn,
        Boolean allowIndent
    ) {}

    public record PharmacyLocationResponse(
        Long id,
        String storeCode,
        String storeName,
        String storeType,
        Long wardId,
        String wardName,
        String departmentName,
        boolean allowDirectGrn,
        boolean allowIndent,
        boolean active
    ) {}

    public record PharmacyBatchResponse(
        Long id,
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long medicineId,
        String itemCode,
        String medicineName,
        String category,
        String unitName,
        String supplierName,
        String invoiceNo,
        String grnNo,
        LocalDate receivedDate,
        String batchNo,
        LocalDate expiryDate,
        Integer receivedQty,
        Integer availableQty,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        BigDecimal gstPercent,
        boolean expired,
        boolean nearExpiry
    ) {}

    public record PharmacyTotalStockRow(
        Long medicineId,
        String itemCode,
        String medicineName,
        String category,
        String unitName,
        Integer mainReorderLevel,
        long mainPharmacyQty,
        long wardQty,
        long deptSubStoreQty,
        long totalOnHandQty,
        long inTransitQty,
        BigDecimal totalPurchaseValue,
        BigDecimal totalMrpValue,
        LocalDate nearestExpiry,
        String stockStatus
    ) {}

    public record PharmacyStoreWiseStockRow(
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long medicineId,
        String itemCode,
        String medicineName,
        String category,
        String unitName,
        long onHandQty,
        long inTransitQty,
        Integer minQty,
        Integer reorderQty,
        Integer maxQty,
        String parStatus,
        BigDecimal purchaseValue,
        BigDecimal mrpValue,
        LocalDate nearestExpiry
    ) {}

    public record PharmacyMatrixRow(
        Long medicineId,
        String itemCode,
        String medicineName,
        String category,
        String unitName,
        Map<String, Long> storeQuantities,
        long totalQty,
        long inTransitQty
    ) {}

    public record PharmacyMatrixResponse(
        List<PharmacyLocationResponse> stores,
        LabPageResponse<PharmacyMatrixRow> page
    ) {}

    public record PharmacyStockAdjustRequest(
        @NotNull Long batchId,
        @NotBlank String movementType, // ADJUSTMENT_IN | ADJUSTMENT_OUT | DAMAGE | EXPIRED_WRITE_OFF
        @NotNull @Min(1) Integer qty,
        String remarks
    ) {}

    public record PharmacyParLevelRequest(
        @NotNull Long storeLocationId,
        @NotNull Long medicineId,
        @NotNull @Min(0) Integer minQty,
        @NotNull @Min(1) Integer reorderQty,
        @NotNull @Min(1) Integer maxQty
    ) {}

    public record PharmacyParLevelResponse(
        Long id,
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        Integer minQty,
        Integer reorderQty,
        Integer maxQty,
        long currentQty,
        long suggestedIndentQty,
        String parStatus
    ) {}

    public record PharmacyIndentItemRequest(
        @NotNull Long medicineId,
        @NotNull @Min(1) Integer requestedQty,
        String remarks
    ) {}

    public record PharmacyIndentRequest(
        @NotNull Long requestingStoreId,
        Long supplyingStoreId,
        String priority,
        String indentType,
        String ipid,
        String remarks,
        @NotEmpty List<@Valid PharmacyIndentItemRequest> items
    ) {}

    public record PharmacyIndentItemResponse(
        Long id,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        Integer requestedQty,
        Integer approvedQty,
        Integer issuedQty,
        Integer receivedQty,
        long supplyingStoreAvailableQty,
        String remarks
    ) {}

    public record PharmacyIndentResponse(
        Long id,
        String indentNo,
        Long requestingStoreId,
        String requestingStoreCode,
        String requestingStoreName,
        String requestingStoreType,
        Long supplyingStoreId,
        String supplyingStoreName,
        String priority,
        String indentType,
        String ipid,
        String status,
        String requestedBy,
        LocalDateTime requestedAt,
        String approvedBy,
        LocalDateTime approvedAt,
        String remarks,
        List<PharmacyIndentItemResponse> items
    ) {}

    public record PharmacyIndentDecisionRequest(
        @NotBlank String action, // APPROVE | REJECT | CANCEL
        String remarks,
        List<PharmacyIndentApproveLine> approvedLines
    ) {}

    public record PharmacyIndentApproveLine(
        @NotNull Long indentItemId,
        @NotNull @Min(0) Integer approvedQty
    ) {}

    public record PharmacyIssueLineRequest(
        Long indentItemId,
        @NotNull Long medicineId,
        Long batchId,
        @NotNull @Min(1) Integer qty,
        String remarks
    ) {}

    public record PharmacyIssueRequest(
        Long indentId,
        Long fromStoreId,
        @NotNull Long toStoreId,
        String issueType, // INDENT_ISSUE | DIRECT_TRANSFER | RETURN_TO_PHARMACY
        String remarks,
        @NotEmpty List<@Valid PharmacyIssueLineRequest> items
    ) {}

    public record PharmacyIssueReceiveLineRequest(
        @NotNull Long issueItemId,
        @NotNull @Min(0) Integer receivedQty,
        String remarks
    ) {}

    public record PharmacyIssueReceiveRequest(
        String remarks,
        List<@Valid PharmacyIssueReceiveLineRequest> lines
    ) {}

    public record PharmacyIssueItemResponse(
        Long id,
        Long indentItemId,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        Long sourceBatchId,
        Long targetBatchId,
        String batchNo,
        LocalDate expiryDate,
        Integer issuedQty,
        Integer receivedQty,
        Integer discrepancyQty,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        String remarks
    ) {}

    public record PharmacyIssueResponse(
        Long id,
        String issueNo,
        Long indentId,
        String indentNo,
        Long fromStoreId,
        String fromStoreName,
        Long toStoreId,
        String toStoreName,
        String issueType,
        String status,
        LocalDateTime dispatchedAt,
        String dispatchedBy,
        LocalDateTime receivedAt,
        String receivedBy,
        String remarks,
        List<PharmacyIssueItemResponse> items
    ) {}

    public record PharmacyConsumptionRequest(
        @NotNull Long storeLocationId,
        @NotNull Long medicineId,
        Long batchId,
        @NotNull @Min(1) Integer qty,
        String consumptionMode, // FLOOR_STOCK | PATIENT_BILLABLE
        String ipid,
        String sourceModule,
        boolean postToIpBilling,
        String remarks
    ) {}

    public record PharmacyConsumptionResponse(
        Long id,
        String consumptionNo,
        Long storeLocationId,
        String storeName,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        String batchNo,
        Integer qty,
        BigDecimal unitCost,
        BigDecimal totalCost,
        String consumptionMode,
        String ipid,
        String sourceModule,
        Long billedChargeId,
        String remarks,
        LocalDateTime consumedAt,
        String consumedBy
    ) {}

    public record PharmacyStoreValueRow(
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        long itemCount,
        long totalQty,
        BigDecimal stockValue
    ) {}

    public record PharmacyStoreDashboardResponse(
        long totalActiveMedicines,
        long totalActiveStores,
        long totalUnitsOnHand,
        BigDecimal totalHospitalPharmacyValue,
        BigDecimal mainPharmacyStockValue,
        BigDecimal subStoresStockValue,
        long pendingIndentsCount,
        long inTransitIssuesCount,
        long nearExpiryBatchCount,
        long expiredBatchCount,
        long belowParCount,
        long mainLowStockCount,
        List<PharmacyStoreValueRow> storeValueBreakdown
    ) {}

    public record PharmacyConsumptionSummaryRow(
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        long entryCount,
        long totalQty,
        BigDecimal totalCost,
        BigDecimal billableCost,
        BigDecimal floorStockCost
    ) {}

    public record PharmacyAbcRow(
        Long medicineId,
        String itemCode,
        String medicineName,
        String category,
        String unitName,
        long totalQty,
        BigDecimal totalCost,
        double valueSharePct,
        double cumulativePct,
        String abcClass
    ) {}

    public record PharmacyMedicineOption(
        Long id,
        String itemCode,
        String name,
        String genericName,
        String category,
        String unitName,
        BigDecimal mrp,
        BigDecimal defaultSaleRate,
        BigDecimal gstPercent,
        long mainPharmacyAvailableQty
    ) {}

    public record QuickMedicineRequest(
        String itemCode,
        @NotBlank(message = "Medicine name is required") String name,
        String genericName,
        String category,
        String manufacturer,
        String hsnCode,
        BigDecimal gstPercent,
        String scheduleType,
        String unitName,
        Integer packSize,
        Integer reorderLevel,
        BigDecimal mrp,
        BigDecimal defaultSaleRate
    ) {}

    // ---- Purchase Orders ----

    public record PharmacyPurchaseOrderItemRequest(
        @NotNull(message = "Medicine is required") Long medicineId,
        @NotNull @Min(1) Integer orderedQty,
        @NotNull @DecimalMin("0.0") BigDecimal unitRate,
        BigDecimal gstPercent
    ) {}

    public record PharmacyPurchaseOrderRequest(
        @NotNull(message = "Supplier is required") Long supplierId,
        Long storeLocationId,
        LocalDate poDate,
        LocalDate expectedDate,
        String status,
        String remarks,
        @NotEmpty(message = "At least one PO item is required") List<@Valid PharmacyPurchaseOrderItemRequest> items
    ) {}

    public record PharmacyPurchaseOrderItemResponse(
        Long id,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        Integer orderedQty,
        Integer receivedQty,
        BigDecimal unitRate,
        BigDecimal gstPercent,
        BigDecimal lineTotal
    ) {}

    public record PharmacyPurchaseOrderResponse(
        Long id,
        String poNo,
        Long supplierId,
        String supplierName,
        Long storeLocationId,
        String storeName,
        LocalDate poDate,
        LocalDate expectedDate,
        String status,
        BigDecimal totalAmount,
        BigDecimal gstAmount,
        String remarks,
        String approvedBy,
        LocalDateTime approvedAt,
        List<PharmacyPurchaseOrderItemResponse> items
    ) {}

    // ---- Pharmacy Store GRN ----

    public record PharmacyGrnRecordItemRequest(
        @NotNull(message = "Medicine is required") Long medicineId,
        Long poItemId,
        @NotBlank(message = "Batch number is required") String batchNo,
        @NotNull(message = "Expiry date is required") LocalDate expiryDate,
        @NotNull @Min(1) Integer receivedQty,
        Integer freeQty,
        @NotNull @DecimalMin("0.0") BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        BigDecimal gstPercent
    ) {}

    public record PharmacyGrnRecordRequest(
        Long purchaseOrderId,
        Long supplierId,
        Long storeLocationId,
        String invoiceNo,
        LocalDate invoiceDate,
        LocalDate receivedDate,
        String remarks,
        @NotEmpty(message = "At least one GRN item is required") List<@Valid PharmacyGrnRecordItemRequest> items,
        String invoiceFileName,
        String invoiceFileType,
        Long invoiceFileSize,
        String invoiceFileData
    ) {}

    public record PharmacyGrnItemResponse(
        Long id,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        Long poItemId,
        String batchNo,
        LocalDate expiryDate,
        Integer receivedQty,
        Integer freeQty,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        BigDecimal gstPercent,
        BigDecimal lineTotal
    ) {}

    public record PharmacyGrnResponse(
        Long id,
        String grnNo,
        Long purchaseOrderId,
        String poNo,
        Long supplierId,
        String supplierName,
        Long storeLocationId,
        String storeName,
        String invoiceNo,
        LocalDate invoiceDate,
        LocalDate receivedDate,
        BigDecimal totalAmount,
        BigDecimal gstAmount,
        String remarks,
        String createdBy,
        String invoiceFileName,
        String invoiceFileType,
        Long invoiceFileSize,
        boolean hasInvoiceFile,
        List<PharmacyGrnItemResponse> items
    ) {}

    public record PharmacyGrnInvoiceFileResponse(
        Long id,
        String grnNo,
        String invoiceFileName,
        String invoiceFileType,
        Long invoiceFileSize,
        String invoiceFileData
    ) {}

    // ---- Bin Card / Movements ----

    public record PharmacyStoreMovementResponse(
        Long id,
        Long storeLocationId,
        String storeName,
        String counterpartyStoreName,
        Long medicineId,
        String itemCode,
        String medicineName,
        String unitName,
        String batchNo,
        String movementType,
        Integer qtyChange,
        Integer balanceAfter,
        String referenceCode,
        String remarks,
        LocalDateTime movedAt,
        String movedBy
    ) {}
}
