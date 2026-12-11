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

public class CentralStoreDtos {

    // ---- Store Suppliers ----

    public record StoreSupplierRequest(
        @NotBlank(message = "Supplier code is required") String supplierCode,
        @NotBlank(message = "Supplier name is required") String name,
        String contactPerson,
        String phone,
        String email,
        String gstin,
        String address,
        String paymentTerms
    ) {}

    public record StoreSupplierResponse(
        Long id,
        String supplierCode,
        String name,
        String contactPerson,
        String phone,
        String email,
        String gstin,
        String address,
        String paymentTerms,
        boolean active
    ) {}

    // ---- Store Locations ----

    public record StoreLocationRequest(
        @NotBlank(message = "Store code is required") String storeCode,
        @NotBlank(message = "Store name is required") String storeName,
        @NotBlank(message = "Store type is required") String storeType,
        Long wardId,
        String departmentName,
        String costCenterCode,
        Boolean allowDirectGrn,
        Boolean allowIndent
    ) {}

    public record StoreLocationResponse(
        Long id,
        String storeCode,
        String storeName,
        String storeType,
        Long wardId,
        String wardName,
        String departmentName,
        String costCenterCode,
        boolean allowDirectGrn,
        boolean allowIndent,
        boolean active
    ) {}

    // ---- Store Items ----

    public record StoreItemRequest(
        @NotBlank(message = "Item code is required") String itemCode,
        @NotBlank(message = "Item name is required") String name,
        String genericOrSpec,
        @NotBlank(message = "Item group is required") String itemGroup,
        String category,
        Long medicineId,
        String manufacturer,
        String hsnCode,
        BigDecimal gstPercent,
        String uom,
        Integer packSize,
        Boolean trackBatch,
        Boolean trackExpiry,
        Boolean isBillable,
        Integer centralReorderLevel,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate
    ) {}

    public record StoreItemResponse(
        Long id,
        String itemCode,
        String name,
        String genericOrSpec,
        String itemGroup,
        String category,
        Long medicineId,
        String manufacturer,
        String hsnCode,
        BigDecimal gstPercent,
        String uom,
        Integer packSize,
        boolean trackBatch,
        boolean trackExpiry,
        boolean isBillable,
        Integer centralReorderLevel,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        boolean active
    ) {}

    public record CustomStoreItemRequest(
        String itemCode,
        @NotBlank(message = "Custom item name is required") String name,
        String genericOrSpec,
        String itemGroup,
        String category,
        String uom,
        Integer centralReorderLevel,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        BigDecimal gstPercent
    ) {}

    public record ConvertCustomIndentItemRequest(
        Long mapToItemId,
        String newItemCode,
        String itemGroup,
        String uom,
        BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal gstPercent
    ) {}

    // ---- Purchase Orders ----

    public record PurchaseOrderItemRequest(
        @NotNull(message = "Item is required") Long itemId,
        @NotNull @Min(1) Integer orderedQty,
        @NotNull @DecimalMin("0.0") BigDecimal unitRate,
        BigDecimal gstPercent
    ) {}

    public record PurchaseOrderRequest(
        @NotNull(message = "Supplier is required") Long supplierId,
        Long storeLocationId,
        LocalDate poDate,
        LocalDate expectedDate,
        String status,
        String remarks,
        @NotEmpty(message = "At least one PO item is required") List<@Valid PurchaseOrderItemRequest> items
    ) {}

    public record PurchaseOrderItemResponse(
        Long id,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
        Integer orderedQty,
        Integer receivedQty,
        BigDecimal unitRate,
        BigDecimal gstPercent,
        BigDecimal lineTotal
    ) {}

    public record PurchaseOrderResponse(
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
        List<PurchaseOrderItemResponse> items
    ) {}

    // ---- GRN ----

    public record StoreGrnItemRequest(
        @NotNull(message = "Item is required") Long itemId,
        Long poItemId,
        @NotBlank(message = "Batch number is required") String batchNo,
        LocalDate expiryDate,
        @NotNull @Min(1) Integer receivedQty,
        Integer freeQty,
        @NotNull @DecimalMin("0.0") BigDecimal purchaseRate,
        BigDecimal mrp,
        BigDecimal saleRate,
        BigDecimal gstPercent
    ) {}

    public record StoreGrnRequest(
        Long purchaseOrderId,
        Long supplierId,
        Long storeLocationId,
        String invoiceNo,
        LocalDate invoiceDate,
        LocalDate receivedDate,
        String remarks,
        @NotEmpty(message = "At least one GRN item is required") List<@Valid StoreGrnItemRequest> items,
        String invoiceFileName,
        String invoiceFileType,
        Long invoiceFileSize,
        String invoiceFileData
    ) {
        public StoreGrnRequest(
            Long purchaseOrderId,
            Long supplierId,
            Long storeLocationId,
            String invoiceNo,
            LocalDate invoiceDate,
            LocalDate receivedDate,
            String remarks,
            List<StoreGrnItemRequest> items
        ) {
            this(purchaseOrderId, supplierId, storeLocationId, invoiceNo, invoiceDate, receivedDate, remarks, items, null, null, null, null);
        }
    }

    public record StoreGrnItemResponse(
        Long id,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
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

    public record StoreGrnResponse(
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
        List<StoreGrnItemResponse> items
    ) {}

    public record StoreGrnInvoiceFileResponse(
        Long grnId,
        String grnNo,
        String invoiceNo,
        String invoiceFileName,
        String invoiceFileType,
        Long invoiceFileSize,
        String invoiceFileData
    ) {}

    // ---- Stock Views & Batches ----

    public record StoreBatchResponse(
        Long id,
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long itemId,
        String itemCode,
        String itemName,
        String itemGroup,
        String uom,
        String supplierName,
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

    public record TotalHospitalStockRow(
        Long itemId,
        String itemCode,
        String itemName,
        String itemGroup,
        String category,
        String uom,
        Integer centralReorderLevel,
        long centralQty,
        long pharmacyQty,
        long wardAndDeptQty,
        long totalOnHandQty,
        long inTransitQty,
        BigDecimal totalPurchaseValue,
        BigDecimal totalMrpValue,
        LocalDate nearestExpiry,
        String stockStatus
    ) {}

    public record StoreWiseStockRow(
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long itemId,
        String itemCode,
        String itemName,
        String itemGroup,
        String uom,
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

    public record ItemMatrixRow(
        Long itemId,
        String itemCode,
        String itemName,
        String itemGroup,
        String uom,
        Map<String, Long> storeQuantities,
        long totalQty,
        long inTransitQty
    ) {}

    public record ItemMatrixResponse(
        List<StoreLocationResponse> stores,
        LabPageResponse<ItemMatrixRow> page
    ) {}

    public record StockAdjustmentRequest(
        @NotNull Long batchId,
        @NotBlank String movementType, // ADJUSTMENT_IN | ADJUSTMENT_OUT | DAMAGE | EXPIRED_WRITEOFF
        @NotNull @Min(1) Integer qty,
        String remarks
    ) {}

    public record StoreMovementResponse(
        Long id,
        Long storeLocationId,
        String storeName,
        Long itemId,
        String itemCode,
        String itemName,
        String batchNo,
        String counterpartyStoreName,
        String movementType,
        Integer qtyChange,
        Integer balanceAfter,
        String referenceCode,
        String ipid,
        String remarks,
        LocalDateTime movedAt,
        String movedBy
    ) {}

    // ---- Par Levels ----

    public record ParLevelRequest(
        @NotNull Long storeLocationId,
        @NotNull Long itemId,
        @NotNull @Min(0) Integer minQty,
        @NotNull @Min(1) Integer reorderQty,
        @NotNull @Min(1) Integer maxQty
    ) {}

    public record ParLevelResponse(
        Long id,
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
        Integer minQty,
        Integer reorderQty,
        Integer maxQty,
        long currentQty,
        long suggestedIndentQty,
        String parStatus
    ) {}

    // ---- Indents & Issues ----

    public record IndentItemRequest(
        Long itemId,
        String customItemName,
        String customUom,
        String customSpec,
        @NotNull @Min(1) Integer requestedQty,
        String remarks
    ) {
        public IndentItemRequest(Long itemId, Integer requestedQty, String remarks) {
            this(itemId, null, null, null, requestedQty, remarks);
        }
    }

    public record StoreIndentRequest(
        @NotNull Long requestingStoreId,
        Long supplyingStoreId,
        String priority,
        String indentType,
        String ipid,
        String remarks,
        @NotEmpty List<@Valid IndentItemRequest> items
    ) {}

    public record IndentItemResponse(
        Long id,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
        boolean customItem,
        String customSpec,
        Integer requestedQty,
        Integer approvedQty,
        Integer issuedQty,
        Integer receivedQty,
        long supplyingStoreAvailableQty,
        String remarks
    ) {}

    public record StoreIndentResponse(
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
        List<IndentItemResponse> items
    ) {}

    public record IndentDecisionRequest(
        @NotBlank String action, // APPROVE | REJECT | CANCEL
        String remarks,
        List<IndentApproveLine> approvedLines
    ) {}

    public record IndentApproveLine(
        @NotNull Long indentItemId,
        @NotNull @Min(0) Integer approvedQty
    ) {}

    public record IssueLineRequest(
        Long indentItemId,
        @NotNull Long itemId,
        Long batchId,
        @NotNull @Min(1) Integer qty,
        String remarks
    ) {}

    public record StoreIssueRequest(
        Long indentId,
        Long fromStoreId,
        @NotNull Long toStoreId,
        String issueType, // INDENT_ISSUE | DIRECT_TRANSFER | RETURN_TO_CENTRAL
        String remarks,
        @NotEmpty List<@Valid IssueLineRequest> items
    ) {}

    public record IssueReceiveLineRequest(
        @NotNull Long issueItemId,
        @NotNull @Min(0) Integer receivedQty,
        String remarks
    ) {}

    public record StoreIssueReceiveRequest(
        String remarks,
        List<@Valid IssueReceiveLineRequest> lines
    ) {}

    public record StoreIssueItemResponse(
        Long id,
        Long indentItemId,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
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

    public record StoreIssueResponse(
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
        List<StoreIssueItemResponse> items
    ) {}

    // ---- Ward Consumption ----

    public record WardConsumptionRequest(
        @NotNull Long storeLocationId,
        @NotNull Long itemId,
        Long batchId,
        @NotNull @Min(1) Integer qty,
        String consumptionMode, // FLOOR_STOCK | PATIENT_BILLABLE
        String ipid,
        String sourceModule,
        boolean postToIpBilling,
        String remarks
    ) {}

    public record WardConsumptionResponse(
        Long id,
        String consumptionNo,
        Long storeLocationId,
        String storeName,
        Long itemId,
        String itemCode,
        String itemName,
        String uom,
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

    // ---- Dashboard & Reports ----

    public record StoreDashboardResponse(
        long totalActiveItems,
        long totalActiveStores,
        long totalUnitsOnHand,
        BigDecimal totalHospitalStockValue,
        BigDecimal centralStoreStockValue,
        BigDecimal subStoresStockValue,
        long pendingIndentsCount,
        long inTransitIssuesCount,
        long nearExpiryBatchCount,
        long expiredBatchCount,
        long belowParCount,
        long centralLowStockCount,
        List<StoreValueRow> storeValueBreakdown
    ) {}

    public record StoreValueRow(
        Long storeLocationId,
        String storeCode,
        String storeName,
        String storeType,
        long itemCount,
        long totalQty,
        BigDecimal stockValue
    ) {}

    public record WardConsumptionSummaryRow(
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

    public record AbcItemRow(
        Long itemId,
        String itemCode,
        String itemName,
        String itemGroup,
        String uom,
        long totalQty,
        BigDecimal totalCost,
        double valueSharePct,
        double cumulativePct,
        String abcClass
    ) {}
}
