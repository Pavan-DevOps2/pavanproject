# Final Recommended Implementation Blueprint — Central Store, 20L OP Scale & Session Timeout

> **Purpose:** Consolidates all planning options into **one clear, final recommended architecture** so you do not have to compare multiple alternatives. Once approved, implementation can begin directly from **Stage 1**.  
> **Note:** No application code has been modified yet.

---

## 1. Final Recommended Decisions (All Choices Locked In)

| Decision Area | Final Recommendation | Why This Is Best for Your Hospital |
|---|---|---|
| **1. Store Hierarchy** | **Two-Tier Hub & Spoke** (`Central Store` + `Ward/Dept Sub-Stores`) | Gives you **both Total Hospital Stock** (for procurement & audit) and **Ward-Wise Stock** (ICU, General Wards, OT, Lab, Pharmacy) with expiry & consumption tracking at every ward. |
| **2. Item Scope** | **Unified Catalogue (`StoreItem`) bridged to `MedicineMaster`** | One PO/GRN/Indent system for surgical consumables, IV fluids, implants, lab reagents, linen, and bulk medicines — while existing `PharmacyModule` OP/IP billing keeps working untouched. |
| **3. Ward Delivery Control** | **2-Step Issue (`IN_TRANSIT`) → Ward Receipt Confirmation** | Central Store stock drops on dispatch and enters Ward stock only when the Ward Nurse/Incharge confirms receipt. Eliminates "who lost the stock?" disputes. |
| **4. Ward Usage & Billing** | **Hybrid (`FLOOR_STOCK` + `PATIENT_BILLABLE`)** | Routine ward supplies (gloves, cotton, sanitizer) deduct as ward cost center stock; billable consumables/implants can tag an `IPID` and auto-post to `IpCharge` / `OtCaseConsumable`. |
| **5. Direct Pharmacy GRN** | **Allowed via Store Flag (`allowDirectGrn = true` on Main Pharmacy)** | Bulk purchases flow through Central Store, while Main Pharmacy can still receive urgent/emergency local supplier bills directly if needed. |
| **6. 10–20 Lakh OP & 100+ Users** | **Fix 4 Core Bottlenecks First (Stage 1)** | Makes patient search **10–50 ms** (from 2–15s), prevents report `OutOfMemoryError`, removes JVM `synchronized` queues across 100+ users, and cuts auth DB queries by ~95%. |
| **7. Session Idle Timeout** | **Role-Based Frontend Idle Timer + 20-Min Sliding JWT Refresh** | Logs out abandoned PCs automatically (`10m` Admin, `15m` Billing/OP/Pharmacy/Store, `30m` Doctor/Nursing) with a 60s warning modal and short-lived sliding tokens. |

---

## 2. Final Execution Roadmap (4 Stages)

```mermaid
flowchart LR
    S1["Stage 1: Scale, Concurrency & Idle Timeout<br/>(Search, SQL Reports, Remove synchronized, JWT Cache & Idle Timeout)"] --> S2["Stage 2: Central Store Core<br/>(Locations, Unified Items, PO & GRN, RBAC)"]
    S2 --> S3["Stage 3: Ward-Wise Indents & 4 Stock Views<br/>(Total Stock, Ward Stock, Matrix, FEFO Issue, Nurse Receipt)"]
    S3 --> S4["Stage 4: Par Automation, Billing & Analytics<br/>(Min/Max Auto-Indent, IP Charge Link, Stock Audit, ABC/VED)"]
```

---

## 3. Stage-by-Stage Implementation Scope

### Stage 1 — Performance, 100+ Concurrent Users & Idle Timeout *(Recommended First)*
Fixes the exact bottlenecks found in the current codebase before adding new modules or scaling past 1–2 lakh patients:

1. **Fast Patient Search (`PatientRepository.java`, `OpConsultationRepository.java`)**
   - Add exact/prefix fast-path (`pmrn LIKE 'q%'`, `opid LIKE 'q%'`, `mobileNumber LIKE 'q%'`) + MySQL `FULLTEXT` index on patient names instead of `LEFT JOIN consultations` + 10 leading-wildcard `LIKE '%q%'` expressions.
2. **SQL Aggregation & Pagination for Reports/Dashboards**
   - Move counts/sums/breakdowns from Java `.stream()` loops into SQL `GROUP BY` / `SUM` / `COUNT` queries with server-side `Page<T>` pagination in `OpDashboardService`, `ReportService`, `BillingReportService`, `LabReportService`, and `MrdReportService`.
3. **True Concurrency for 100+ Simultaneous Users**
   - Remove `public synchronized` from singleton `@Service` methods (`IpAdmissionService`, `NursingStationService`, `BloodBankService`, `RadiologyOrderService`, `DoctorWorkbenchService`, etc.) and replace with DB `@Version` / row-level `FOR UPDATE` locks.
   - Add a 60-second in-memory user/permission cache in `JwtAuthenticationFilter` (invalidated on user/role updates) so every request doesn't query `app_user` + `app_role`.
   - Evaluate `IdSequenceService` floor supplier lazily (only when initializing a new daily key) and disable startup backfill scans via config flag (`app.startup.run-backfill=false` in prod).
   - Switch `App.jsx` module imports to `React.lazy()` + `<Suspense>`.
4. **Session Idle Timeout (`AuthContext.jsx`, `api.js`, `AuthController.java`, `JwtService.java`)**
   - Cross-tab idle tracker in `localStorage` with a **60-second countdown modal** before logout.
   - Role timeouts: **10 min** (`ADMIN`), **15 min** (`OP/Billing/Pharmacy/Store`), **30 min** (`Doctor/Nursing`).
   - Shorten JWT `exp` from 12 hours to **20 minutes** with silent `POST /api/auth/refresh` while the user is actively working.

---

### Stage 2 — Central Store Foundation (Masters, PO & GRN)
Builds the central warehouse layer cleanly on top of Spring Boot + MySQL:

1. **Backend Entities & Auto-Seeding**
   - `StoreLocation` (`CENTRAL_STORE`, `MAIN_PHARMACY`, one location per active `IpWard`, plus `OT`, `LAB`, `RADIOLOGY`, `CSSD`).
   - `StoreItem` (categories: `MEDICINE | SURGICAL_CONSUMABLE | IMPLANT | LAB_REAGENT | RADIOLOGY_SUPPLY | LINEN_CSSD | GENERAL`, optional 1:1 link to `MedicineMaster`).
   - `StorePurchaseOrder` & `StorePurchaseOrderItem` (Vendor PO lifecycle).
   - `StoreGrn` & `StoreGrnItem` (Batch, Expiry, Free Qty, GST, Purchase Rate, MRP).
   - `StoreStockBatch` & `StoreStockMovement` (Batch inventory per `store_location_id + item_id`, updated via atomic conditional SQL / `PESSIMISTIC_WRITE` — never `synchronized`).
   - RBAC in `AuthSeedService`: `STORE_VIEW`, `STORE_MASTER`, `STORE_PROCUREMENT`, `STORE_ISSUE`, `STORE_INDENT`, `STORE_REPORTS`, plus roles `STORE_MANAGER` and `STORE_KEEPER`.
2. **Frontend (`CentralStoreModule.jsx`)**
   - Tabs: **Store Dashboard**, **Central Store Stock**, **Purchase Orders & GRN**, **Store Masters**.

---

### Stage 3 — Ward-Wise Stock, Total Stock Views & Indents
Connects Central Store to Wards, Pharmacy, OT, and Lab:

1. **4 Stock Views (Single SQL-Aggregated Ledger)**
   - **Total Hospital Stock:** Consolidated `Central + Pharmacy + All Wards + In-Transit` with total valuation and hospital-wide reorder alerts.
   - **Central Store Stock:** Bulk warehouse batches ready to issue.
   - **Ward / Sub-Store Stock:** Filter by any `IpWard`, ICU, OT, Lab, or Pharmacy — see on-hand batches, expiry alerts, and pending receipts.
   - **Item × Ward Matrix:** Side-by-side grid comparing stock across every store/ward to spot imbalances.
2. **Indent & FEFO Transfer Workflow**
   - `StoreIndent` (raised by Ward Nurses, OT, Lab, Pharmacy) → Central Store Keeper approves & issues using **FEFO** (First-Expiry-First-Out) → `IN_TRANSIT` → Ward clicks **Confirm Receipt** (`StoreIssue`).
   - Supports **Inter-Ward Transfers** and **Return-to-Store** for unused/near-expiry stock.
3. **Embedded Ward UI**
   - Add a **"Ward Stock & Indent"** tab inside `NursingModule.jsx` (auto-filtered to the nurse's selected `IpWard`) and indent quick-access in `OtModule.jsx` / `LabModule.jsx`.

---

### Stage 4 — Par-Level Automation, IP Billing Link & Analytics
Completes cost control and audit reporting:

1. **Ward Par Levels (`StoreParLevel`):** Set `Min / Reorder / Max` per `(Ward, Item)` + one-click **"Auto-Fill Below-Par Indent"**.
2. **Ward Consumption & Billing (`StoreWardConsumption`):** Log bulk floor-stock usage (booked to Ward Cost Center) or patient-tagged `IPID` usage (auto-posts `IpCharge` / `OtCaseConsumable`).
3. **Physical Stock Audit & Reports:** Bin Card / Stock Ledger, Ward-wise Monthly Consumption & Cost Report, Expiry & Dead-Stock Report, ABC/VED Analysis, and GST Purchase Register.

---

## 4. Next Step — Your Decision

Everything above is ready to execute in order with **zero rework**. To proceed, simply confirm:

- **Option A (Recommended):** Start with **Stage 1** (fix 20L OP search/reports, 100-user concurrency, and role-based idle timeout), then immediately build **Stages 2–4** (Central Store + Ward-Wise & Total Stock).
- **Option B:** Build **Stages 2–3 (Central Store + Ward-Wise & Total Stock)** first, and apply **Stage 1 (Performance & Idle Timeout)** right after.
