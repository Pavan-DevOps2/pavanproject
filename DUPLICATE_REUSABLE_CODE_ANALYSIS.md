# Duplicate and Reusable Code Analysis

## Scope and approach

Static review of the backend Java source tree and frontend `src` modules, with closer comparison of the most structurally similar workflows. The findings below describe confirmed or strong near-duplicate candidates; they are recommendations only. No application files, API contracts, or database structures were changed. No build or runtime tests were run.

The strongest concentration of overlap is between Central Store and Pharmacy Store. Similarity does not mean their business rules are interchangeable.

## Backend findings

### BE-01 — Store-location CRUD and ward synchronization

- **Affected files/classes:** [CentralStoreService.java](hospital-management-backend/src/main/java/com/hospital/management/service/CentralStoreService.java#L149), [PharmacyStoreService.java](hospital-management-backend/src/main/java/com/hospital/management/service/PharmacyStoreService.java#L483)
- **Methods:** `listLocations`, `createLocation`, `updateLocation`, `toggleLocationStatus`, and `syncWardLocations`.
- **Similarity:** Similar implementations, not exact duplicates. Both normalize and check location codes, validate store type, resolve optional wards, toggle active state, and create ward-linked locations. The ward-sync loops follow the same steps.
- **Reusable implementation:** A package-private location-validation/synchronization helper, with module-provided entity creation/mapping and explicit policy inputs for unique-code messages, store-type defaults, code prefix/slug limit, and central-store cost center.
- **How modules could use it:** Each service would retain its public methods and repositories, delegate only shared mechanics, then map/save its own `StoreLocation` or `PharmacyStoreLocation`.
- **Regression risks:** Central and pharmacy have different default `allowDirectGrn` types, central alone has cost centers, their deactivation protections differ, and ward codes/names have different prefixes and limits. A generalized helper that hides these policies could create invalid locations or change API-visible error text.

### BE-02 — Exact stock-status and in-memory pagination helpers

- **Affected files/classes:** [CentralStoreService.java](hospital-management-backend/src/main/java/com/hospital/management/service/CentralStoreService.java#L1767), [PharmacyStoreService.java](hospital-management-backend/src/main/java/com/hospital/management/service/PharmacyStoreService.java#L1441)
- **Methods:** `resolveParStatus(long, StoreParLevel)` / `resolveParStatus(long, PharmacyParLevel)` and `paginateList(List<T>, int, int)`.
- **Similarity:** `resolveParStatus` is an exact business-rule duplicate: both map missing levels to `UNSET`, then compare on-hand quantity to min, reorder, and max thresholds and return the same four status labels. `paginateList` is also the same generic in-memory slicing operation, with only formatting differences.
- **Reusable implementation:** A shared pure helper for the status thresholds (`onHand`, `min`, `reorder`, `max`) and a small shared page-slicing utility returning the existing `LabPageResponse<T>` shape.
- **How modules could use it:** Each service passes its own par-level values to the status helper and delegates list slicing to the page utility; callers and response DTOs remain unchanged.
- **Regression risks:** Threshold inclusivity and status labels affect replenishment workflows. The page utility must preserve current zero-based page behavior, size cap of 100, empty-page metadata, and the existing `LabPageResponse` JSON structure.

### BE-03 — Parallel stock-batch repository queries

- **Affected files/classes:** [StoreStockBatchRepository.java](hospital-management-backend/src/main/java/com/hospital/management/repository/StoreStockBatchRepository.java#L28), [MedicineStockBatchRepository.java](hospital-management-backend/src/main/java/com/hospital/management/repository/MedicineStockBatchRepository.java#L103)
- **Methods:** Both define `findByIdForUpdate`; they also have corresponding FEFO selection, paged batch search, total-stock aggregation, store-wise aggregation, and expiring-batch queries (`findAvailableBatchesFefoForUpdate` / `findAvailableBatchesInStoreFefoForUpdate`, `searchBatches` / `searchStoreBatches`, and the aggregate methods).
- **Similarity:** `findByIdForUpdate` is effectively identical. The other query families are analogous, but differ in entity relationships, search filters, result ordering, stock-category rules, and legacy Main Pharmacy records with a null store location.
- **Reusable implementation:** Keep the module-specific repository methods and API-facing result projections. If query duplication is reduced later, use a shared internal Criteria/predicate helper only for genuinely common filters; retain explicit per-domain aggregate and FEFO query definitions.
- **How modules could use it:** Both repositories can share narrowly scoped filter construction where entity attributes map cleanly, while each keeps its own query methods and calls the helper with its module-specific predicates.
- **Regression risks:** FEFO order and pessimistic locking affect stock allocation; Pharmacy’s null-location compatibility and Central Store’s medicine exclusion/category grouping are business-significant. A broad shared query can silently change stock totals, search results, or concurrency behavior.

### BE-04 — Parallel inventory DTO families

- **Affected files/classes:** [CentralStoreDtos.java](hospital-management-backend/src/main/java/com/hospital/management/dto/CentralStoreDtos.java#L437), [PharmacyStoreDtos.java](hospital-management-backend/src/main/java/com/hospital/management/dto/PharmacyStoreDtos.java#L161)
- **Matching record groups:** `StoreIndentRequest`, `IndentDecisionRequest`, `IndentApproveLine`, `StoreIssueRequest`, receive-line/request records, and `StoreGrnItemRequest` correspond to `PharmacyIndentRequest`, `PharmacyIndentDecisionRequest`, `PharmacyIndentApproveLine`, `PharmacyIssueRequest`, receive-line/request records, and `PharmacyGrnRecordItemRequest`.
- **Similarity:** Similar data shapes and validation annotations, but not exact duplicates. Names and fields reflect distinct item/medicine domains; central indents also support custom items, while Pharmacy GRNs require expiry dates and central GRNs do not.
- **Reusable implementation:** Reuse common internal command/value types only behind the controllers/services, with adapters from the existing request DTOs. Keep all current request and response DTOs as the API boundary.
- **How modules could use it:** Controllers/services map their distinct request records into internal common operations for shared mechanics such as line iteration or quantity checks, then map results back to their existing response records.
- **Regression risks:** Reusing or replacing public DTO records can change JSON field names, validation messages, requiredness, generated API documentation, or serialization. In particular, do not make central expiry mandatory or remove Pharmacy’s expiry requirement.

## Frontend findings

### FE-01 — Central Store and Pharmacy procurement workflows

- **Affected components/files:** [CentralStoreProcurementScreen.jsx](hospital-management-frontend/src/CentralStoreProcurementScreen.jsx#L43), [PharmacyProcurementScreen.jsx](hospital-management-frontend/src/PharmacyProcurementScreen.jsx#L43)
- **Duplicated methods/state/UI:** `handleSelectPoForGrn`, `handleInvoiceFileSelect`, `handleClearInvoiceFile`, `handleSavePo`, `handleSaveGrn`; PO/GRN draft state and line factories; invoice upload panel; GRN/PO forms and line-item tables.
- **Similarity:** Large, near-parallel implementations. Both use the same invoice file size/type validation and similar submit/reset/error flows. They already reuse `DateInput`, `PaginationBar`, and `SuggestionSelectInput`.
- **Reusable implementation:** Extract shared invoice-file validation/selection logic into a small hook or utility, and consider shared PO/GRN field/table primitives with explicit per-module field configuration. Keep each screen’s workflow orchestration and API calls local.
- **How modules could use it:** Each screen supplies its own item identifier/label, item options, API functions, permissions, defaults, and domain-specific columns; shared primitives handle only common rendering and file-selection mechanics.
- **Regression risks:** Central and Pharmacy have different permission checks, tax defaults (12% versus 5%), item/medicine payload keys, expiry-date requirements, pricing columns, supplier information, invoice-date presentation, success messages, and PDF functions. Central also permits a GRN line without expiry; Pharmacy requires it. Do not normalize these differences as part of reuse.

### FE-02 — Quick-create item/medicine modal implementations

- **Affected components/files:** [QuickStoreItemModal.jsx](hospital-management-frontend/src/QuickStoreItemModal.jsx#L5), [QuickPharmacyMedicineModal.jsx](hospital-management-frontend/src/QuickPharmacyMedicineModal.jsx#L9)
- **Methods/components:** `QuickStoreItemModal`, `QuickPharmacyMedicineModal`; both implement `handleSubmit`, busy/error state, open-time form reset, a full-screen overlay, form grid, and cancel/submit actions.
- **Similarity:** Similar modal lifecycle and layout, with different field sets, API functions, validation/default values, and headers.
- **Reusable implementation:** Extract a small shared modal frame (overlay, form container, error region, and action row). Keep the two forms and submit handlers separate.
- **How modules could use it:** Each modal renders its module-specific fields and supplies its title, description, busy/error content, and actions to the shared frame.
- **Regression risks:** A generic shared form could accidentally mix item groups with medicine categories/schedules, alter defaults (including GST and sale rate), or alter the quick-create API payloads and selection callback behavior.

## Areas checked with no additional abstraction recommended

- **API services:** Frontend requests are already centralized through the Axios client and named endpoint wrappers in [api.js](hospital-management-frontend/src/api.js#L72). The Central Store and Pharmacy PO/GRN wrapper pairs (for example `createStorePurchaseOrder` / `createPharmacyStorePurchaseOrder`) are mechanically similar but target different routes and DTOs. No duplicate endpoint implementation was identified that warrants a shared API factory.
- **Exception handling:** Backend exception mapping is already centralized in [GlobalExceptionHandler.java](hospital-management-backend/src/main/java/com/hospital/management/controller/GlobalExceptionHandler.java). No duplicate global exception handler was identified.
- **Existing UI primitives:** `DateInput`, `PaginationBar`/`usePagination`, and `SuggestionSelectInput` are already shared by multiple screens. Continue using them rather than creating replacements.
- **Validation beyond the store pair:** Similar Bean Validation annotations recur across request DTOs, but the reviewed rules are generally field/domain-specific. Consolidation should be limited to a genuinely identical constraint and must preserve each DTO’s requiredness and messages.

## Suggested order if refactoring is later approved

1. Extract and characterize the exact shared `resolveParStatus` and pagination helpers.
2. Share invoice-file validation and the procurement modal/table presentation without merging workflow logic.
3. Consider internal DTO adapters and narrow location helpers only after tests capture the module-specific differences listed above.
4. Leave domain-specific stock queries explicit unless a narrowly scoped shared query helper can preserve locking, ordering, filters, and legacy data behavior.
