# Revised Pharmacy Store & Central Store (General Items) Architecture Plan

> **Status:** Draft Plan for Approval (No code changes implemented yet)  
> **Scope:** Split the unified store model into two independent, domain-segregated stores:
> 1. **Pharmacy Store** inside `PharmacyModule.jsx` (all medicine/drug store operations, serving Nursing Station, Operation Theater, Laboratory, and Radiology)
> 2. **Central Store (General Items Only)** inside `CentralStoreModule.jsx` (general/non-pharmacy items with custom item creation, serving Nursing Station, Operation Theater, Laboratory, Radiology, and MRD)

---

## 1. Gap Analysis: Current Codebase vs. New Requirement

| Area | Current Implementation | Target Requirement |
| :--- | :--- | :--- |
| **Pharmacy Module** (`PharmacyModule.jsx`) | Currently has tabs: `dashboard`, `dispense`, `ip`, `stock`, `masters`, `reports`, backed by single-pool `MedicineStockBatch` / `MedicineStockMovement` in `PharmacyInventoryService.java`. No sub-store locations, no item × location matrix, no par levels, and no department indent/issue workflow inside Pharmacy. | Full **Pharmacy Store** embedded inside `PharmacyModule.jsx` with the same store capabilities built for Central Store (Total Pharmacy Stock, Ward/Dept Pharmacy Stock, Stock Matrix, Par Levels, Indents, FEFO Dispatches `IN_TRANSIT` → `RECEIVED`, Adjustments, Consumption, Reports). |
| **Central Store** (`CentralStoreModule.jsx` & `CentralStoreService.java`) | Currently seeds `STR-PHARM` ("Main Pharmacy Store") in `CentralStoreSeedService.java`, syncs `MedicineMaster` via `syncMedicinesToStoreItems()`, and includes `itemGroup = MEDICINE` alongside general items. | **General / Non-Pharmacy Items ONLY.** Remove `STR-PHARM`, remove `syncMedicinesToStoreItems()`, exclude medicines from Central Store catalog/indents, and add **Custom Item Creation** (both in Store Masters and inline when ordering/indenting). |
| **Department Indent & Receive** | Only `NursingModule.jsx` currently has a `ward-store` tab (`NursingWardStoreTab.jsx`) wired to Central Store. `OtModule.jsx`, `LabModule.jsx`, `RadiologyModule.jsx`, and `MrdModule.jsx` have no store indent/receive tabs. | Dedicated **Raise Indent & Receive** workflows in all 5 consuming modules per store domain (see Matrix in Section 2). |

---

## 2. Target Two-Store Separation Matrix

| Consuming Module | Existing File | Existing Sub-Tabs | Pharmacy Store (Raise & Receive) | Central Store — General Items (Raise & Receive) | Target Sub-Store Location Codes |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **Nursing Station** | `NursingModule.jsx` | `dashboard`, `patient-chart`, `handover`, `ward-store` | Yes | Yes | Ward-linked locations (e.g., `PHARM-WARD-*` & `GEN-WARD-*`, resolved from Nurse's active ward) |
| **Operation Theater** | `OtModule.jsx` | `dashboard`, `booking`, `workbench`, `reports`, `masters` | Yes | Yes | `PHARM-OT` (OT Pharmacy Store) & `GEN-OT` (OT General Store) |
| **Laboratory** | `LabModule.jsx` | `dashboard`, `opLab`, `ipLab`, `opReport`, `ipReport`, `masters` | Yes | Yes | `PHARM-LAB` (Lab Pharmacy/Consumable Store) & `GEN-LAB` (Lab General Store) |
| **Radiology** | `RadiologyModule.jsx` | `dashboard`, `op`, `ip`, `reports`, `masters` | Yes | Yes | `PHARM-RAD` (Radiology Contrast/Med Store) & `GEN-RAD` (Radiology General Store) |
| **MRD** | `MrdModule.jsx` | `dashboard`, `files`, `movement`, `coding`, `statutory`, `reports`, `masters` | **No** | Yes | `GEN-MRD` (MRD General/Stationery Store) |

### Core Separation Rules
1. **Zero Stock Mixing:** Medicine batches and general item batches never appear in the same store catalog, indent picker, or stock ledger.
2. **Independent Approvals & RBAC:**
   - **Pharmacy Store** is governed by `PHARMACIST` / `PHARMACY_*` permissions (`PHARMACY_MASTER`, `PHARMACY_STOCK`, `PHARMACY_DISPENSE`, `PHARMACY_REPORTS`, plus Pharmacy Store indent/issue permissions).
   - **Central Store (General)** is governed by `STORE_MANAGER` / `STORE_KEEPER` / `STORE_*` permissions (`STORE_VIEW`, `STORE_MANAGE`, `STORE_PROCURE`, `STORE_INDENT`, `STORE_ISSUE`, `STORE_CONSUME`, `STORE_REPORTS`).
3. **End-to-End Handshake (`IN_TRANSIT` → `RECEIVED`):**
   - For **both** stores, issuing/dispatching stock creates an `IN_TRANSIT` issue record and deducts stock from the issuing main store; stock is credited to the requesting department's sub-store **only when** the receiving department clicks **Confirm Receipt** (supporting partial/damaged remarks).

---

## 3. Pharmacy Store Design (Inside `PharmacyModule.jsx`)

All pharmacy/medicine store operations move directly into `PharmacyModule.jsx` so pharmacists manage procurement/GRN, central pharmacy stock, sub-store stock, and department indents in one place.

### 3.1 Pharmacy Module Tab Structure
Keep existing operational tabs and expand `PharmacyModule.jsx` with the store workflow:
- `dashboard` — Pharmacy KPI overview (pending dept indents, low stock across Main & sub-stores, near-expiry alerts, today's OP/IP dispenses)
- `dispense` — Existing OP Pharmacy Dispense (`PHARMACY_DISPENSE`)
- `ip` — Existing IP Medicine Issue / MAR (`PHARMACY_DISPENSE`)
- `stock` — **Upgraded Pharmacy Store Stock & Matrix** (`PHARMACY_STOCK`):
  - **Total Hospital Pharmacy Stock:** Aggregated across Main Pharmacy Store + Nursing Wards + OT + Lab + Radiology
  - **Location / Sub-Store View:** Stock filtered by Main Pharmacy (`PHARM-MAIN`), Nursing Wards, OT Pharmacy (`PHARM-OT`), Lab (`PHARM-LAB`), Radiology (`PHARM-RAD`)
  - **Item × Location Matrix:** Row per medicine, columns for Main Pharmacy & each clinical sub-store, with par-level status badges
  - **Par Levels & Reorder Alerts** per sub-store
- `indents` — **New Pharmacy Indents & FEFO Dispatch** (`PHARMACY_STOCK` / `PHARMACY_DISPENSE`):
  - View incoming indent requests from **Nursing Station**, **OT**, **Laboratory**, and **Radiology**
  - Approve/reject quantities & dispatch using **FEFO** (First-Expiry-First-Out) batch allocation
  - Print Dispatch Voucher & track `IN_TRANSIT` vs `RECEIVED`
- `procurement` (or inside `stock`/dedicated tab) — Supplier PO & Pharmacy GRN entry feeding `PHARM-MAIN`
- `masters` — Existing `MedicineMaster`, suppliers, Pharmacy Sub-Store locations, Par Levels (`PHARMACY_MASTER`)
- `reports` — Existing reports + Sub-Store Valuation, ABC/VED, Batch Expiry, and Dept Consumption Reports (`PHARMACY_REPORTS`)

### 3.2 Continuity with OP Dispense & IP MAR
- `PharmacyInventoryService.java` currently dispenses from `MedicineStockBatch` for OP (`dispense`) and IP (`ip`).
- Under the revised model:
  - **Main Pharmacy (`PHARM-MAIN`)** acts as the source pool for both OP/IP Pharmacy Counter dispensing **and** bulk FEFO transfers to `Nursing`, `OT`, `Lab`, and `Radiology` sub-stores.
  - When a Nursing ward records bedside/ward-stock consumption (or emergency kit use), it deducts from that Ward's Pharmacy Sub-Store rather than Main Pharmacy.

---

## 4. Central Store Design (General Items Only + Custom Item Option)

### 4.1 General-Items-Only Scope
- Remove `STR-PHARM` from `CentralStoreSeedService.java`.
- Remove `syncMedicinesToStoreItems()` from `CentralStoreService.java` and `CentralStoreSeedService.java`.
- Restrict `CentralStore` `itemGroup` to non-pharmacy general categories, such as:
  - `STATIONERY_PRINTING` (OP/IP forms, MRD folders, registers, labels, thermal rolls)
  - `HOUSEKEEPING_SANITATION` (disinfectants, bags, mops, soaps, gloves-housekeeping)
  - `LINEN_CSSD` (bedsheets, gowns, drapes, sterilization wraps)
  - `GENERAL_CONSUMABLES` (syringes/cotton/gauze *if stocked as general ward non-drug supplies*, batteries, tapes, specimen containers)
  - `LAB_RAD_GENERAL` (glassware, printing films/paper, general consumables)
  - `CUSTOM_GENERAL` (ad-hoc custom general items created by users/store managers)
  - `EQUIPMENT_SPARES` / `IT_OFFICE` (toner, cables, minor hardware)
- Keep Central Store screens (`CentralStoreModule.jsx`):
  - `dashboard` — Total General Stock valuation, pending indents from Nursing/OT/Lab/Rad/MRD, open POs
  - `stock` — Total General Stock, Sub-Store Stock, **Item × Dept Matrix**, Stock Adjustments
  - `procurement` — General POs & GRNs (with **inline Quick Custom Item creation** during PO/GRN entry)
  - `indents` — Review indents from **Nursing, OT, Lab, Radiology, MRD** (including **Custom Item Indent Requests** — approve & link/create catalog item before dispatch)
  - `par-consumption` — Par levels per dept & general consumption logs
  - `masters-reports` — General Item Master (with Create Custom Item), Dept Store Locations, Suppliers, Valuation & Dept Usage Reports

### 4.2 Custom Item Creation Option (Two Entry Points)
Users requested a **custom option to create** in Central Store so departments and store managers are never blocked when ordering or indenting non-standard general items:

1. **Option 1 — Quick Custom Item in Central Store (Masters / PO / GRN / Issue):**
   - A **"+ Create Custom General Item"** button inside Item Master, PO Creation, and GRN Entry.
   - Fields: `itemName` (required), `itemGroup` (default `CUSTOM_GENERAL` or chosen general group), `uom` (e.g., `Nos`, `Box`, `Pack`, `Ream`, `Roll`, `Litre`), `itemCode` (auto-generated like `GEN-CUST-0001` if left blank), `hsnCode` (optional), `reorderLevel` (optional), `gstPercent` (optional), `remarks`.
   - Saves immediately to the General Store catalog and selects it right inside the active PO/GRN/Indent form.

2. **Option 2 — Custom / Free-Text Line Item When Raising an Indent (Department Side):**
   - Inside the **"Raise Central Store Indent"** screen (in Nursing, OT, Lab, Radiology, MRD), alongside searching existing General Store items, provide a **"+ Add Custom Item Request"** toggle/row:
     - Fields: `customItemName`, `customCategory` / `specification`, `customUom`, `requestedQty`, `justification/remarks`.
     - Saved on `StoreIndentItem` with `isCustomItem = true`, `storeItemId = null`, and `customItemName` / `customUom` / `customSpec`.
   - **Store Manager Fulfillment Flow:**
     - When `STORE_MANAGER` opens the indent in `CentralStoreIndentsScreen.jsx`, custom rows are clearly badged **`CUSTOM REQUEST`**.
     - The Store Manager gets a one-click action: **"Approve & Convert to Catalog Item"** (creates a real `StoreItem` with `GEN-CUST-XXXX` and links `storeItemId` to that indent line) OR **"Map to Existing Catalog Item"** (if a matching item already exists under a different name), then proceeds normally to Issue/PO.

---

## 5. Department Raise & Receive Workflows Across the 5 Modules

To avoid duplicating UI across 5 modules, build **one reusable parameterized component** (or a clean pair of sub-components), e.g. `StoreIndentReceivePanel.jsx`, accepting:
- `storeDomain`: `'PHARMACY'` | `'CENTRAL_GENERAL'`
- `defaultLocationCode`: fixed for the module (or ward-selectable for Nursing)
- `allowWardSwitch`: `true` for Nursing (lists Nurse's wards), `false` for OT / Lab / Radiology / MRD
- `allowCustomItem`: `false` for `PHARMACY` (medicines must stay controlled against `MedicineMaster`), `true` for `CENTRAL_GENERAL`

### 5.1 Module-by-Module Tab Integration

1. **Nursing Station (`NursingModule.jsx`)**
   - Upgrade `ward-store` (`NursingWardStoreTab.jsx`) into a two-sub-tab (or dual-store toggle) panel for the selected Ward:
     - **Pharmacy Store (Ward Medicines):** Raise Medicine Indent to Main Pharmacy, Receive `IN_TRANSIT` Medicine Dispatches, view Ward Medicine Stock & Batch Expiry, log Ward Medicine Consumption.
     - **Central Store (Ward General Items):** Raise General Indent (including Custom Item Request) to Central Store, Receive `IN_TRANSIT` General Dispatches, view Ward General Stock, log Ward General Consumption.

2. **Operation Theater (`OtModule.jsx`)**
   - Add a **`store` ("OT Store & Indents")** tab after `workbench` (permission: `OT_VIEW` / `OT_INTRAOP_NURSE` / `OT_MASTERS`):
     - Inside the tab, a clean segmented switcher:
       - **Pharmacy Store (`PHARM-OT`)** — Raise Medicine/Anesthesia/Surgical-Drug Indents to Pharmacy Store & Confirm Receipt.
       - **Central Store (`GEN-OT`)** — Raise General Supply/Linen/CSSD/Custom Indents to Central Store & Confirm Receipt.

3. **Laboratory (`LabModule.jsx`)**
   - Add a **`store` ("Lab Store & Indents")** tab after `ipReport` (permission: `LAB_WORKBENCH` / `LAB_MASTERS`):
     - Segmented switcher:
       - **Pharmacy Store (`PHARM-LAB`)** — Raise Pharmacy-supplied consumables/meds indents & Confirm Receipt.
       - **Central Store (`GEN-LAB`)** — Raise General Lab supplies/stationery/custom indents & Confirm Receipt.

4. **Radiology (`RadiologyModule.jsx`)**
   - Add a **`store` ("Radiology Store & Indents")** tab after `ip` (permission: `RAD_WORKBENCH` / `RAD_MASTERS`):
     - Segmented switcher:
       - **Pharmacy Store (`PHARM-RAD`)** — Raise Contrast Media / Pharmacy Item indents & Confirm Receipt.
       - **Central Store (`GEN-RAD`)** — Raise Films / Stationery / General / Custom item indents & Confirm Receipt.

5. **MRD (`MrdModule.jsx`)**
   - Add a **`store` ("Central Store Indents")** tab after `statutory` (permission: `MRD_FILES` / `MRD_MASTERS`):
     - **Central Store Only (`GEN-MRD`)** — Raise General Indents (case-sheet folders, labels, racks, printing stationery, **Custom Items**) to Central Store & Confirm Receipt. *(No Pharmacy Store option shown in MRD).*

### 5.2 Shared UX inside Every Raise & Receive Tab
Each department store panel gives the staff 4 focused sub-views:
1. **Department Current Stock:** Live balances in that department's sub-store (`ON_HAND`, below-par highlight, near-expiry highlight for Pharmacy).
2. **Raise Indent Request:** Pick items from the corresponding main store (plus **+ Custom Item Request** when `storeDomain === 'CENTRAL_GENERAL'`), set qty + priority (`ROUTINE` / `URGENT` / `EMERGENCY`), submit.
3. **Receive Dispatches (`IN_TRANSIT` Queue):** Prominent badge count of dispatches sent by Main Pharmacy / Central Store; enter accepted qty / damaged remarks and click **Confirm Receipt** to credit department stock.
4. **Consumption & History:** Log daily department usage + view past indents & receipts.

---

## 6. Recommended Backend Architecture & Migration Strategy

Right now, the codebase already has `StoreLocation`, `StoreItem`, `StoreStockBatch`, `StoreIndent`, `StoreIssue`, `StoreParLevel`, `StorePurchaseOrder`, `StoreGrn`, and `StoreWardConsumption` in `CentralStoreService.java`.

### Architectural Options Compared

| Option | How It Works | Pros | Cons / Risks | Recommendation |
| :--- | :--- | :--- | :--- | :--- |
| **Option 1: Domain-Segregated Unified Store Engine (`storeDomain = PHARMACY \| CENTRAL_GENERAL`)** | Add `storeDomain` enum (`PHARMACY`, `CENTRAL_GENERAL`) to `StoreLocation`, `StoreItem`, `StoreIndent`, `StoreIssue`, `StorePurchaseOrder`, `StoreGrn`, `StoreStockBatch`, `StoreParLevel`. Enforce `storeDomain` matching in services, expose `/api/pharmacy/store/**` (checking `PHARMACY_*` roles/permissions) and `/api/central-store/**` (checking `STORE_*` roles/permissions) backed by shared FIFO/FEFO ledger logic, and sync `PHARM-MAIN` with `MedicineStockBatch` for OP/IP dispensing. | Zero duplicated FEFO/GRN/Indent/In-Transit state-machine bugs; fast migration from existing `CentralStore*` tables; strict endpoint + service-level domain isolation. | Must be careful that `PHARM-MAIN` stays 100% consistent with `PharmacyInventoryService` (`MedicineStockBatch`) during OP/IP dispense & Pharmacy Store GRN/Issue. | Best if OP/IP dispense is migrated cleanly to read/deduct from `PHARM-MAIN` (or synced via transactional bridge). |
| **Option 2: Completely Separate Tables & Services (`PharmacyStore*` vs `CentralStore*`)** | Revert all medicine logic out of `CentralStore*` (`CentralStore` handles `CENTRAL_GENERAL` only, with `CustomItem` support). Add sub-store locations, indents, dispatches (`IN_TRANSIT` -> `RECEIVED`), and par levels directly on top of **`MedicineStockBatch` + `MedicineMaster`** inside `PharmacyStoreService` / `PharmacyController`. | **100% physical database & ledger separation**; zero risk of OP/IP Pharmacy Dispense (`PharmacyDispenseScreen`, `PharmacyIpIssueScreen`) drifting out of sync with Pharmacy Store batches; Pharmacy Store uses the exact existing `MedicineMaster` and `MedicineStockBatch` with `locationId` added! | Requires creating ~4 new Pharmacy Store entities (`PharmacyStoreLocation`, `PharmacyIndent`, `PharmacyIndentItem`, `PharmacyIssue`, `PharmacyIssueItem`, `PharmacyParLevel`) and upgrading `MedicineStockBatch` with `locationId`. | **RECOMMENDED** — Cleanest long-term separation, zero batch-sync duality between `MedicineStockBatch` and `StoreStockBatch`, and matches "maintain separately". |

### Recommended Choice: **Option 2 (Separate `PharmacyStore*` directly on `MedicineStockBatch` + Pure General `CentralStore*`)**
Why Option 2 is safer and cleaner for this codebase:
1. `PharmacyModule` already manages `MedicineMaster`, `MedicineStockBatch`, and `MedicineStockMovement` for OP/IP dispensing. Adding `locationId` (defaulting existing batches to `PHARM-MAIN`) + `PharmacyStoreLocation` / `PharmacyIndent` / `PharmacyIssue` / `PharmacyParLevel` means **there is only ONE source of truth for medicine stock** across OP Dispense, IP Issue, and Ward/OT/Lab/Rad Pharmacy Indents.
2. `CentralStore*` becomes **100% General Items Only** — we simply remove `STR-PHARM` and `syncMedicinesToStoreItems()`, purge seeded `MEDICINE` items, and add `customItemName` / `isCustomItem` / `Quick Custom Item` support.
3. On the frontend, both `/api/pharmacy/store/**` and `/api/central-store/**` follow the same JSON DTO shape (`locations`, `stock`, `indents`, `issues`, `par-levels`, `consumption`), so **one shared `DeptStoreIndentTab.jsx` component** works seamlessly in Nursing, OT, Lab, Radiology, and MRD!

---

## 7. RBAC & Security Updates Required (`AuthSeedService.java` & `SecurityConfig.java`)

- **Pharmacy Store Endpoints (`/api/pharmacy/store/**`):**
  - Read stock & par levels: `PHARMACY_STOCK`, `PHARMACY_DISPENSE`, `PHARMACY_REPORTS`, `NURSING_VIEW`, `OT_VIEW`, `LAB_WORKBENCH`, `RAD_WORKBENCH` (or scoped `PHARM_STORE_VIEW`)
  - Approve/Dispatch/Procurement/Masters: `PHARMACY_STOCK`, `PHARMACY_MASTER` (Pharmacist / Admin only)
  - Raise & Receive Pharmacy Indents (Dept side): `NURSING_CARE`, `NURSING_MAR`, `OT_INTRAOP_NURSE`, `OT_PREOP_PAC`, `LAB_WORKBENCH`, `RAD_WORKBENCH`, `PHARMACY_STOCK`
  - **MRD (`MRD_OFFICER`) is NOT granted Pharmacy Store indent permissions.**
- **Central Store Endpoints (`/api/central-store/**`):**
  - Manage/Approve/Issue/Procure/Create Catalog Items: `STORE_MANAGE`, `STORE_PROCURE`, `STORE_ISSUE` (`STORE_MANAGER`, `STORE_KEEPER`, `ADMIN`)
  - Raise & Receive General Indents (Dept side): `NURSING_CARE`, `OT_INTRAOP_NURSE`, `LAB_WORKBENCH`, `RAD_WORKBENCH`, `MRD_FILES`, `STORE_INDENT`
  - Note: Update `AuthSeedService.java` so `NURSE`, `OT_NURSE`, `LAB_TECH`, `RADIOLOGY_TECH`, and `MRD_OFFICER` roles automatically receive the appropriate raise/receive permissions on startup/sync.

---

## 8. Proposed Implementation Phases (After Your Approval)

| Phase | Scope | Deliverables |
| :--- | :--- | :--- |
| **Phase 1: Clean Central Store (General Only + Custom Items)** | Backend + `CentralStoreModule.jsx` | Remove `STR-PHARM` and medicine sync from `CentralStoreService`/`CentralStoreSeedService`; add `CUSTOM_GENERAL` + `isCustomItem` / `customItemName` / `customUom` / `customSpec` on `StoreIndentItem`; add Quick Custom Item API & UI in Item Master, PO, GRN, and Indents; add `GEN-OT`, `GEN-LAB`, `GEN-RAD`, `GEN-MRD` seeded locations. |
| **Phase 2: Pharmacy Store Backend** | `PharmacyStore*` entities, repos, service, controller | Add `PharmacyStoreLocation`, `PharmacyIndent`, `PharmacyIndentItem`, `PharmacyIssue`, `PharmacyIssueItem`, `PharmacyParLevel`, `PharmacyConsumption`; link `MedicineStockBatch` to `location` (existing batches migrate cleanly to `PHARM-MAIN`); seed `PHARM-MAIN`, `PHARM-WARD-*`, `PHARM-OT`, `PHARM-LAB`, `PHARM-RAD`; expose `/api/pharmacy/store/**` with FEFO dispatch + `IN_TRANSIT` -> `RECEIVED`. |
| **Phase 3: Pharmacy Store UI in `PharmacyModule.jsx`** | `PharmacyModule.jsx` + Store Sub-Screens | Upgrade `stock` tab and add `indents` & `par`/sub-store views inside `PharmacyModule.jsx` (Dashboard cards, Total & Ward/Dept Pharmacy Stock, Matrix, Par Levels, Dept Indents & FEFO Dispatch, Expiry/Sub-store Reports) without breaking OP `dispense` or IP `ip`. |
| **Phase 4: Department Raise & Receive Integration** | Shared `DeptStoreIndentTab.jsx` + 5 Module Files | Build reusable dual/single store indent & receive component; integrate **Pharmacy + Central** into `NursingModule.jsx`, `OtModule.jsx`, `LabModule.jsx`, `RadiologyModule.jsx`, and **Central Only** into `MrdModule.jsx`; update `AuthSeedService.java` permissions. |
| **Phase 5: Verification** | Backend & Frontend tests + E2E check | Add JUnit/MockMvc tests covering Pharmacy Store FEFO transfers, Central Store custom item creation/conversion, MRD isolation from Pharmacy Store, and run `mvn test` + `npm run build`. |

---

## 9. Confirmation Needed Before Coding

Please review and confirm:
1. **Option 2 Architecture:** Keeping `PharmacyStore` directly tied to `MedicineMaster` / `MedicineStockBatch` (so OP/IP dispense and ward/dept pharmacy stock share one medicine ledger) while stripping medicines completely out of `CentralStore`?
2. **Custom Item Behaviour:** Allowing departments to submit free-text Custom Item requests in Central Store indents (converted to catalog items by Store Manager) **AND** allowing Store Manager/Keeper to create Custom General Items directly during PO/GRN/Master entry?
3. **Lab & Radiology Pharmacy Store Scope:** Confirming both `LabModule.jsx` and `RadiologyModule.jsx` need Pharmacy Store access (e.g., contrast media, pharmacy-dispensed consumables/kits), while `MrdModule.jsx` gets Central Store only.
