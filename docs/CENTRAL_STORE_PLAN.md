# Central Store & Ward-Wise Inventory — Planning Options & Implementation Blueprint

> **Scope:** Define the strategic options, stock visibility models (**Total Hospital Stock** vs. **Ward-Wise / Sub-Store Stock**), database & workflow architecture, and phased implementation plan for adding a **Central Store** module to the Hospital Management System.

---

## 1. Executive Summary & Current Codebase Audit

### 1.1 Current State in the Codebase
- **Pharmacy Inventory (`MedicineMaster.java`, `MedicineStockBatch.java`, `MedicineStockMovement.java`, `PharmacyInventoryService.java`)**
  - Currently tracks a **single global pool of batches** (`medicine_stock_batch`) with no `store` or `ward` location column.
  - Supports Supplier Masters, GRN receipt (`receiveGrn`), FEFO-style dispensing, and manual adjustments (`ADJUSTMENT_IN`, `ADJUSTMENT_OUT`, `DAMAGE`, `EXPIRED_WRITE_OFF`), but **only for Pharmacy medicines**.
- **Wards & Beds (`IpWard.java`, `WardBed.java`)**
  - `ip_wards` already models hospital wards (`wardName`, `departmentName`, `floor`, `active`), and `NursingModule.jsx` fetches ward lists from `/api/ip/beds/status`.
  - However, wards have **no sub-store inventory, no par levels (min/max), and no indent/receipt workflow** to request supplies from a Central Store.
- **OT, Lab, Radiology & Nursing Consumables**
  - `OtCaseConsumable.java` tracks per-surgery items (`itemType`: `MEDICINE | CONSUMABLE | IMPLANT | EQUIPMENT`) with optional links to `MedicineMaster` and `MedicineStockBatch`, but OT has no dedicated OT sub-store stock balance.
  - Lab (`LabDepartment`), Radiology (`RadiologyModality`), Nursing (`NursingModule`), and general hospital departments (CSSD, Housekeeping, Admin) have **no procurement, indent, or stock consumption tracking**.
- **RBAC (`AuthSeedService.java`)**
  - Permissions exist for `PHARMACY_MASTER`, `PHARMACY_STOCK`, `PHARMACY_DISPENSE`, `PHARMACY_REPORTS`, `NURSING_*`, `OT_*`, etc., with **no `STORE_*` permissions or Store Keeper/Manager role**.

### 1.2 Why a Central Store Is Needed
Without a Central Store layer, hospitals cannot:
1. Procure in bulk (PO + GRN) into one central warehouse and distribute controlled quantities to Pharmacy, Wards, ICU, OT, and Lab.
2. See **both** how much total stock the hospital owns **and** exactly where that stock is sitting (Central Store vs. Ward A vs. ICU vs. OT).
3. Control ward consumption, prevent over-stocking/hoarding, track near-expiry items sitting in wards, or compute department/ward-wise consumable cost.

---

## 2. Planning Options — What Models & Features Can We Choose?

Before writing code, decide on the right combination across **five key design dimensions**.

### 2.1 Option Group A: Store Hierarchy & Stock Ownership Model

| Option | How It Works | Pros | Cons | Best For |
|---|---|---|---|---|
| **A1. Two-Tier Hub & Spoke** *(Recommended)* | **Central Store** receives all vendor POs/GRNs. **Sub-Stores** (Pharmacy, each `IpWard`, ICU, OT, Lab, Radiology, CSSD) hold their own batch balances. Stock moves via **Indent → Issue → Receipt**. | Gives **both Total Stock and Ward-wise Stock**; tracks expiry & consumption at every ward; supports returns. | Nurses/dept staff must acknowledge received indents and log usage/counts. | Most 30–500 bed hospitals. |
| **A2. Central Store + Direct Expense (No Ward Stock)** | Only Central Store tracks on-hand stock. When items are issued to a ward, stock is deducted immediately as "consumed" by that ward. | Very fast for ward nurses (no ward stock balance to maintain). | Cannot view **remaining stock inside a ward**, ward-level expiry, or idle stock sitting in ICU/OT. | Very small clinics (<20 beds). |
| **A3. Three-Tier Enterprise** | Central Store → Bulk/Main Sub-Stores (Main Pharmacy, Surgical Store) → Nursing Stations / Crash Carts → Patient. | Maximum segregation for large multi-block hospitals. | Extra hops & approvals slow down daily operations. | Multi-building / medical college hospitals. |

> **Recommendation:** **Option A1 (Two-Tier Hub & Spoke)**. It cleanly supports both **Central Store** control and **Ward-Wise Stock** visibility without unnecessary bureaucracy.

---

### 2.2 Option Group B: Stock Visibility & Reporting Views ("Ward-Wise" vs. "Total Stock")

Under Option A1, all stock movements write to one unified batch-location ledger, enabling **four complementary views** from the same data:

1. **Total Hospital Stock View (Consolidated Rollup)**
   - Shows one row per item across the **entire hospital**:
     - `Central Store Qty` + `Pharmacy Qty` + `All Wards/Depts Qty` = **`Total Hospital Stock`**
     - Also shows `In-Transit Qty` (dispatched, awaiting ward receipt), `Total Valuation (Purchase Cost & MRP)`, and `Hospital-Wide Reorder Alert`.
   - *Use Case:* Purchase Manager checks total hospital availability before raising a new Vendor PO so they don't reorder items that are already overstocked in Pharmacy or OT.

2. **Central Store Only View (Warehouse View)**
   - Shows only stock physically inside the Central Store racks/bins available to fulfill ward indents, plus open POs and near-expiry batches.

3. **Ward-Wise / Sub-Store Stock View**
   - Filter by any Ward (`IpWard`: e.g., *General Ward - Male*, *ICU*, *NICU*, *Surgical Ward*) or Department (*OT Complex*, *Central Lab*, *Main Pharmacy*).
   - Displays for that ward:
     - Current On-Hand Qty (batch & expiry breakdown)
     - **Par Level** (`Min Qty` / `Max Qty`) & color-coded status (`OK`, `LOW - INDENT DUE`, `CRITICAL`, `OVERSTOCK`)
     - Pending Indents & In-Transit Shipments
     - Expiring in 30 / 60 / 90 days inside that ward
     - Consumption Cost (Today / MTD / YTD)

4. **Item × Ward Matrix View (Cross-Tab Grid)**
   - Rows = Items; Columns = `Central Store | Main Pharmacy | ICU | Ward A | Ward B | OT | Lab | Hospital Total`.
   - Allows Store Manager to spot imbalances immediately (e.g., *Ward A has 120 gloves while ICU has 5*) and trigger an **Inter-Ward Transfer**.

---

### 2.3 Option Group C: Item Scope (What Should Central Store Manage?)

| Option | Scope | Impact on Existing `PharmacyModule` |
|---|---|---|
| **C1. Unified Store Catalogue** *(Recommended)* | Manages **all hospital inventory categories**: `MEDICINE`, `SURGICAL_CONSUMABLE` (syringes, gloves, IV sets, gauze), `IMPLANT`, `LAB_REAGENT`, `RADIOLOGY_CONSUMABLE`, `CSSD_LINEN`, `GENERAL_STATIONERY`. | `MedicineMaster` items link cleanly (1:1 optional FK `medicine_id`) so Pharmacy continues OP/IP billing without disruption, while Central Store can bulk-receive & transfer to Pharmacy. |
| **C2. Non-Pharmacy Store Only** | Central Store manages only surgical consumables, lab reagents, linen, and general supplies; Medicines remain strictly inside `PharmacyModule`. | Zero change to Pharmacy, but forces duplicate Vendor/PO/GRN workflows for IV fluids, surgical disposables, and hospital-wide consumables. |

---

### 2.4 Option Group D: Ward Consumption & Patient Billing Mode

How does stock leave a Ward Sub-Store once issued from Central Store?

1. **D1. Floor Stock (Non-Billed / Package Consumption):**
   - Routine ward supplies (gloves, cotton, spirit, sanitizer, bedsheets, thermometer covers) are consumed at ward level (end-of-shift or quick consumption entry) and booked to **Ward Cost Center** — not billed separately to patients.
2. **D2. Patient-Specific Billable Consumption:**
   - High-value consumables, implants, special dressings, or emergency ward meds used for a patient (`IPID`) deduct from Ward/OT stock and **auto-post to `IpCharge` / `OtCaseConsumable`**.
3. **D3. Hybrid Mode** *(Recommended)*:
   - Configured per item via `isBillable` / `consumptionMode` (`FLOOR_STOCK` vs `PATIENT_BILLABLE`):
     - Routine supplies → bulk ward consumption
     - Billable items / OT implants / MAR emergency ward stock → tagged to `IPID` and optionally posted to IP Billing.

---

### 2.5 Option Group E: Replenishment & Indent Automation

| Mechanism | Description |
|---|---|
| **E1. Manual Indent (Pull)** | Ward Nurse / OT / Lab raises an indent → Store Keeper approves & issues (FEFO) → Nurse clicks **Confirm Receipt**. |
| **E2. Par-Level Auto-Suggest (Min/Max)** | Each Ward + Item has `Min Qty`, `Reorder Point`, and `Max Qty`. One-click **"Auto-Fill Below-Par Items"** pre-populates a draft indent up to `Max Qty`. |
| **E3. Direct Push / Emergency Kit** | Store Keeper pushes stock directly to a ward (e.g., Crash Cart refill) with mandatory ward acknowledgment. |
| **E4. Return to Store & Inter-Ward Transfer** | Wards return excess, unused, or near-expiry unopened batches back to Central Store (or transfer to another ward) with full batch traceability. |

---

## 3. Recommended End-to-End Architecture & Workflows

**Recommended Combination:** **A1 (Two-Tier Hub & Spoke) + B (All 4 Stock Views) + C1 (Unified Catalogue bridged to `MedicineMaster`) + D3 (Hybrid Floor + Patient Billing) + E1–E4 (Indent + Par Auto-Suggest + Returns)**.

### 3.1 Core Material Flow

```mermaid
flowchart LR
    V["Vendor / Supplier"] -->|"1. Purchase Order (PO)"| CS["Central Store (Main Warehouse)"]
    V -->|"2. GRN Receipt (Batch, Expiry, GST)"| CS
    CS -->|"3a. Issue against Indent (FEFO)"| TR["In-Transit"]
    TR -->|"4. Acknowledge Receipt"| PH["Main Pharmacy Store"]
    TR -->|"4. Acknowledge Receipt"| WD["Ward / ICU Sub-Stores (IpWard)"]
    TR -->|"4. Acknowledge Receipt"| OT["OT / Lab / Radiology Stores"]
    WD -->|"5a. Floor Consumption"| CC["Ward Cost Center"]
    WD -->|"5b. Patient Use (IPID)"| IPB["IP Billing / MAR"]
    OT -->|"5c. Case Consumable"| OTC["OT Case & Billing"]
    WD -->|"6. Unused / Near-Expiry Return"| CS
    PH -->|"OP / IP Dispensing"| PAT["Patient"]
```

### 3.2 Lifecycle Statuses
- **Purchase Order (`StorePurchaseOrder`):** `DRAFT` → `APPROVED` → `SENT_TO_VENDOR` → `PARTIAL_RECEIVED` → `RECEIVED` → `CANCELLED`
- **Indent (`StoreIndent`):** `DRAFT` → `SUBMITTED` → `APPROVED` → `PARTIAL_ISSUED` → `ISSUED` → `RECEIVED` (or `REJECTED` / `CANCELLED`)
- **Stock Issue / Transfer (`StoreIssue`):** `DISPATCHED` (`IN_TRANSIT`) → `RECEIVED` / `DISCREPANCY_REPORTED`

> **Important Control (`IN_TRANSIT`):** When Central Store issues 50 units to *ICU*, Central Store stock drops immediately by 50, and those 50 units sit in `IN_TRANSIT` until the ICU nurse clicks **Confirm Receipt** (prevents stock "disappearing" if physically delayed or short-delivered).

---

## 4. Proposed Database Design & Existing Codebase Integration

### 4.1 New Entities (`com.hospital.management.entity`)

1. **`StoreLocation`** (`store_locations`)
   - `id`, `storeCode` (unique, e.g., `STR-CENTRAL`, `STR-PHARM`, `STR-WARD-ICU`), `storeName`
   - `storeType`: `CENTRAL | PHARMACY | WARD | OT | LAB | RADIOLOGY | CSSD | GENERAL`
   - `ward` (`@ManyToOne IpWard`, nullable — auto-linked for hospital wards)
   - `departmentName`, `costCenterCode`, `allowDirectGrn` (true for Central Store), `allowDispenseToPatient`, `active`

2. **`StoreItemCategory`** & **`StoreItem`** (`store_items`)
   - `id`, `itemCode` (unique), `name`, `genericOrSpec`
   - `itemGroup`: `MEDICINE | SURGICAL_CONSUMABLE | IMPLANT | LAB_REAGENT | RADIOLOGY_SUPPLY | LINEN_CSSD | GENERAL`
   - `medicine` (`@ManyToOne MedicineMaster`, nullable — bridges Pharmacy catalogue cleanly)
   - `uom` (`NOS`, `BOX`, `STRIP`, `VIAL`, `KIT`, `LITRE`), `packSize`, `hsnCode`, `gstPercent`
   - `trackBatch` (`boolean`), `trackExpiry` (`boolean`), `isBillable` (`boolean`), `centralReorderLevel` (`Integer`), `active`

3. **`StoreStockBatch`** (`store_stock_batches`)
   - Composite inventory per **`(store_location_id, item_id, batch_no)`**
   - `id`, `storeLocation` (`StoreLocation`), `item` (`StoreItem`), `supplier` (`PharmacySupplier`), `grnRef`, `batchNo`, `expiryDate`
   - `receivedQty`, `availableQty`, `reservedQty`, `purchaseRate`, `mrp`, `saleRate`, `gstPercent`, `active`
   - *How Total Stock & Ward Stock are computed:*
     - **Ward Stock:** `SUM(availableQty) WHERE store_location_id = :wardStoreId GROUP BY item_id`
     - **Total Stock:** `SUM(availableQty) GROUP BY item_id` (+ `inTransitQty` from open `StoreIssue` records)

4. **`StoreStockMovement`** (`store_stock_movements`)
   - Immutable audit ledger (bin card):
   - `storeLocation`, `item`, `batch`, `movementType` (`OPENING_STOCK | GRN_IN | TRANSFER_OUT | TRANSFER_IN | FLOOR_CONSUME | PATIENT_ISSUE | RETURN_OUT | RETURN_IN | ADJUSTMENT_IN | ADJUSTMENT_OUT | EXPIRED_WRITEOFF`), `qtyChange`, `balanceAfter`, `counterpartyStore`, `referenceCode`, `ipid`, `remarks`, `movedAt`, `movedBy`

5. **`StoreParLevel`** (`store_par_levels`)
   - Unique on `(store_location_id, item_id)`
   - `minQty`, `reorderQty`, `maxQty`, `active`

6. **`StorePurchaseOrder` & `StorePurchaseOrderItem`** (`store_purchase_orders`, `store_purchase_order_items`)
   - Vendor PO header + line items (`orderedQty`, `receivedQty`, `unitRate`, `gstPercent`, `expectedDate`)

7. **`StoreGrn` & `StoreGrnItem`** (`store_grns`, `store_grn_items`)
   - Formal GRN header (`grnNo`, `purchaseOrderId` optional, `supplierId`, `storeLocationId`, `invoiceNo`, `invoiceDate`, `receivedDate`, `totalAmount`, `gstAmount`) + batch lines (`batchNo`, `expiryDate`, `qty`, `freeQty`, `purchaseRate`, `mrp`)

8. **`StoreIndent` & `StoreIndentItem`** (`store_indents`, `store_indent_items`)
   - `indentNo`, `requestingStore` (Ward/OT/Lab/Pharmacy), `supplyingStore` (Central Store), `priority` (`ROUTINE | URGENT | EMERGENCY`), `status`, `ipid` (optional for patient-specific indent)
   - Line items: `item`, `requestedQty`, `approvedQty`, `issuedQty`, `receivedQty`, `remarks`

9. **`StoreIssue` & `StoreIssueItem`** (`store_issues`, `store_issue_items`)
   - `issueNo`, `indent` (optional for direct push), `fromStore`, `toStore`, `status` (`DISPATCHED | RECEIVED | DISCREPANCY`), `dispatchedAt`, `dispatchedBy`, `receivedAt`, `receivedBy`
   - Line items track exact `sourceBatch`, `targetBatch`, `issuedQty`, `receivedQty`, `discrepancyQty`

10. **`StoreWardConsumption`** (`store_ward_consumptions`)
    - Logs floor-stock consumption or patient-tagged consumption from any Ward/OT/Lab store (`storeLocation`, `item`, `batch`, `qty`, `consumptionType`, `ipid`, `sourceModule`, `billedChargeId`, `consumedAt`, `consumedBy`).

### 4.2 Safe Co-Existence with Existing Pharmacy & Clinical Modules
- **Zero Breaking Changes to Existing Pharmacy Billing:**
  - Keep `/api/pharmacy/**` (`PharmacyDispenseScreen`, `PharmacyIpIssueScreen`) working uninterrupted during rollout.
  - Seed a default `MAIN_PHARMACY` `StoreLocation` and `CENTRAL_STORE` `StoreLocation`, plus one `StoreLocation` per active `IpWard`.
  - Provide a one-time sync/bridge so Pharmacy can receive stock either via Central Store Indent/Issue **or** direct Pharmacy GRN (configurable flag `allowDirectGrn` on `MAIN_PHARMACY`).
- **OT & Nursing Integration:**
  - `OtCaseConsumable` can optionally deduct directly from the `OT` `StoreLocation` batch stock when logging consumables/implants.
  - `NursingModule` gets a **"Ward Stock & Indent"** tab showing only the selected ward's stock, par-level alerts, pending receipts to confirm, and quick consumption logging.

---

## 5. Proposed UI Modules, Screens & RBAC

### 5.1 New Sidebar Module: `Central Store` (`CentralStoreModule.jsx`)

| Tab | Primary Users | Key Capabilities |
|---|---|---|
| **1. Store Dashboard** | Store Manager, Admin | Total Hospital Stock Value, Central vs. Sub-Store Value Split, Pending Ward Indents count, Low/Below-Par alerts, Expiring 30/60/90d, Today's GRNs & Issues. |
| **2. Stock Overview (Total & Ward-Wise)** | Store Keeper, Purchase, Admin, Ward Incharge | **4 View Modes:**<br>• **Total Hospital Stock** (Central + Pharmacy + All Wards rolled up)<br>• **Central Store Stock** (Main warehouse batches)<br>• **Ward / Dept Stock** (Select any `IpWard`, OT, Lab, Pharmacy)<br>• **Item × Ward Matrix** (Grid comparing all locations side by side) |
| **3. Purchase & GRN** | Store Keeper, Purchase Officer | Raise Vendor POs, Receive GRN (against PO or Direct), Free Qty, GST calculation, Batch & Expiry entry, Vendor Return / Debit Note. |
| **4. Indents & Transfers** | Store Keeper & Dept/Ward Staff | Incoming Indents queue (Approve / Partial Issue with FEFO auto-pick), Dispatch Slip print, Inter-Store Transfer, Ward Return-to-Store acceptance. |
| **5. Ward Par & Consumption** | Ward Incharge, Store Manager | Set Ward `Min / Reorder / Max` Par Levels, Auto-Indent suggestions, Log Floor Consumption, Physical Stock Audit / Reconciliation. |
| **6. Store Masters** | Store Admin | Store Locations (auto-sync with `IpWard`), Unified Item Catalogue (`StoreItem`), Categories/UOMs, Suppliers. |
| **7. Store Reports** | Admin, Accounts, Audit | Bin Card / Stock Ledger, Ward-Wise Consumption & Cost Report, Expiry & Non-Moving (Dead Stock) Report, ABC / VED Analysis, Monthly Purchase & GST Register. |

### 5.2 Embedded Touchpoints in Existing Modules
- **Nursing Station (`NursingModule.jsx`):** Add **"Ward Stock & Indent"** tab filtered to the nurse's selected ward (`wardName`) — view ward stock, confirm incoming deliveries, raise par-based indents, log bedside/floor consumption.
- **OT Module (`OtModule.jsx`) & Lab Module (`LabModule.jsx`):** Add **"Dept Store & Indent"** sub-tab/button to raise reagent/consumable indents and view dept stock.

### 5.3 RBAC Permissions (`AuthSeedService.java`)
- `STORE_VIEW` — View stock balances and dashboards
- `STORE_MASTER` — Manage store locations, item catalogue, par levels, suppliers
- `STORE_PROCUREMENT` — Create POs and receive GRNs
- `STORE_ISSUE` — Approve indents, dispatch FEFO batches, accept returns, adjust stock
- `STORE_INDENT` — Raise ward/dept indents, confirm delivery receipt, log ward consumption *(assigned to `NURSE`, `PHARMACIST`, `LAB_TECH`, `OT_STAFF`)*
- `STORE_REPORTS` — View and export valuation, consumption, and audit reports
- New Roles: **`STORE_MANAGER`**, **`STORE_KEEPER`**

---

## 6. Phased Implementation Plan

### Phase 1 — Core Central Store, Masters, PO & GRN
- **Backend:** Entities & repositories for `StoreLocation`, `StoreItem`, `StorePurchaseOrder`, `StoreGrn`, `StoreStockBatch`, `StoreStockMovement`; auto-seed `CENTRAL_STORE`, `MAIN_PHARMACY`, and existing `IpWard` locations; add `STORE_*` permissions in `AuthSeedService`.
- **Frontend:** Create `CentralStoreModule.jsx` with **Store Masters**, **Purchase & GRN**, and **Central Store Stock** view.
- **Outcome:** Central Store can onboard items, create POs, receive supplier GRNs with batch/expiry/GST, and view Central Store stock.

### Phase 2 — Ward-Wise Indents, FEFO Issues & Total vs. Ward Stock Views
- **Backend:** `StoreIndent`, `StoreIssue` with FEFO batch picking, `IN_TRANSIT` handling, receipt confirmation, and return-to-store; consolidated query endpoints for **Total Hospital Stock**, **Ward-Wise Stock**, and **Item × Ward Matrix**.
- **Frontend:** Build the **4-mode Stock Overview** (`Total`, `Central`, `Ward-Wise`, `Matrix`), **Indents & Transfers** screen, and **Ward Stock & Indent** tab inside `NursingModule.jsx`.
- **Outcome:** Wards/OT/Lab/Pharmacy request stock from Central Store, receive batches, and management sees both Ward-wise and Total Hospital Stock in real time.

### Phase 3 — Par Levels, Consumption, Physical Audit & Billing Links
- **Backend:** `StoreParLevel`, auto-suggest indent API, `StoreWardConsumption` (floor stock + patient-tagged `IpCharge` posting), physical stock verification / variance adjustment, and `OtCaseConsumable` deduction hook.
- **Frontend:** Par-level setup screen, one-click **"Generate Below-Par Indent"**, quick ward consumption screen, and stock audit reconciliation.
- **Outcome:** Automated replenishment, full consumption cost tracking per ward, and zero unbilled patient consumables.

### Phase 4 — Pharmacy Unification & Analytics Dashboard
- **Backend & Frontend:** Store Dashboard KPIs, ABC/VED classification, dead-stock & expiry loss analytics, ward cost-per-bed-day report, and optional migration/unification of `PharmacyInventoryService` GRN flow into Central Store → Pharmacy issue flow.

---

## 7. Key Decisions Needed Before Implementation

Please confirm your preferences on the following options so we can tailor Phase 1–3 directly to your hospital's workflow:

1. **Stock Ownership (Option A1 vs A2):** Do you want **full Ward-Wise Stock Balances** (Option A1: Central Store + each Ward/OT/Lab holds trackable stock with receipts & expiry) or **Direct Expense on Issue** (Option A2: only Central Store holds stock; ward issues are immediately expensed)?
2. **Medicine & Pharmacy Integration (Option C1 vs C2):** Should Central Store handle **all items including bulk medicines** (transferring to Main Pharmacy & Wards), or **non-pharmacy consumables/reagents/general items only**?
3. **Ward Charging Mode (Option D1/D2/D3):** When a ward consumes items from its sub-store, should it support **both** bulk floor consumption (ward cost center) and patient-specific IP billing (`IpCharge`), or only floor consumption?
4. **Receipt Confirmation:** Do you want a strict **2-step Issue → Nurse Receipt Confirmation** (`IN_TRANSIT`), or **1-step Immediate Transfer** into ward stock?
5. **Direct Pharmacy GRN:** Should Main Pharmacy still be allowed to receive emergency local GRNs directly, or must 100% of vendor GRNs enter only through Central Store?
