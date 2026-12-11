# HMS Scalability, Capacity & Concurrency Assessment (10–20 Lakh OP & 100+ Concurrent Users)

> **Purpose:** Pre-implementation technical audit answering whether the current Hospital Management System can support **adding Central Store (and 14+ total modules)**, **10–20 lakh (1M–2M) outpatient records**, and **100+ simultaneous logged-in users**, with a full comparison and prioritized change plan.  
> **Note:** This is an architecture assessment document only — **no code changes have been made**.

---

## 1. Executive Summary (Direct Answers)

| Question | Current Status | Verdict |
|---|---|---|
| **Can the app handle adding Central Store + existing modules?** | Modular Spring Boot 3.5 (Java 21) + React/Vite architecture already runs 13+ modules (`OP`, `IP`, `Doctor`, `Nursing`, `Billing`, `Lab`, `Pharmacy`, `Blood Bank`, `Radiology`, `OT`, `MRD`, `Bulk`, `Admin`). Adding `Central Store` adds ~8–10 tables and 1 frontend module. | **Yes (With Minor UI Optimization):** Backend handles the module count easily. Frontend `App.jsx` should switch to `React.lazy()` code-splitting so all 14+ modules are not downloaded together on login. |
| **Can it handle 10–20 Lakh (1M–2M) Outpatients fast?** | Single-patient inserts & PK lookups are fast (~15–50 ms), **but** `PatientRepository.search`, `OpDashboardService`, `ReportService`, `BillingReportService`, `LabReportService`, `MrdReportService`, and startup `ApplicationReadyEvent` backfills use full-table scans (`LIKE '%...%'`) or load entire datasets into JVM memory. | **Not As-Is (Bottlenecks Above ~1–2 Lakh Rows):** Search will degrade to **2–15+ seconds**, and yearly/all-time reports/dashboards will hit **OutOfMemoryError or timeouts**. Fixable without changing tech stack. |
| **Can we give 100+ user logins & have 100+ users active at the same time?** | `AppUser` / `AppRole` / `AppPermission` supports unlimited user accounts and stateless 12-hour JWT tokens (no idle timeout today). However, `JwtAuthenticationFilter` hits the DB on **every single request**, Hikari pool is `30`, and 10+ services use `public synchronized` locks that serialize concurrent users to 1 thread at a time. | **Logins: Yes (Unlimited). Concurrent 100+ Users: Partial Risk:** Needs removal of `synchronized` service locks, short-TTL caching in `JwtAuthenticationFilter`, fast indexed search queries, plus **role-based Session Idle Timeout** for unattended terminal security. |

---

## 2. Detailed Codebase Bottleneck Audit (Observed in Current Code)

### 2.1 Database & Query Bottlenecks at 10–20 Lakh Outpatients

1. **Patient Search (`PatientRepository.java`, `OpConsultationRepository.java`) — CRITICAL**
   - `PatientRepository.search(query, pageable)` executes:
     - `LEFT JOIN p.consultations c` + `SELECT DISTINCT p`
     - 10 expressions using `LOWER(...) LIKE LOWER(CONCAT('%', :q, '%'))` (leading `%` wildcard)
     - `ORDER BY p.createdAt DESC, p.id DESC`
   - `OpConsultationRepository.searchForIpLookup(...)` uses the same `LIKE '%...%'` pattern.
   - **Why it breaks at 10–20 lakh rows:** Leading wildcard `%query%` and `LOWER()` / `CONCAT()` prevent MySQL from using `uk_patient_pmrn`, `uk_patient_opid`, `idx_patient_mobile`, or `idx_patient_name`. Every keystroke in `AsyncPatientSearchInput.jsx` (220 ms debounce) triggers a multi-million-row scan + temporary table + filesort.
   - **Estimated Latency at 10–20 Lakh Patients:** **2 to 15+ seconds per search**, escalating to CPU 100% and timeouts when 20+ reception/billing/pharmacy counters search concurrently.

2. **In-Memory Aggregation in Dashboards & Reports — CRITICAL**
   - `OpDashboardService.getDashboard(...)` calls `consultationRepository.findForDashboard(...)`, loads **all matching `OpDashboardRow` objects into Java heap**, and loops over them in Java.
   - `ReportService.getRegistrationReport(...)` calls `consultationRepository.findForReport(...)` (with `JOIN FETCH c.patient p LEFT JOIN FETCH p.addressRecord addr`), loads **full JPA entity graphs**, and runs 10+ Java `.stream().filter().count()` passes.
   - `BillingReportService.getOpBillingReport(...)` (`opBillItemRepository.findForBillingReport`) and `LabReportService.getLabReport(...)` (`orderTestRepository.findForLabReport`) similarly load and filter rows in Java.
   - `MrdReportService.java` calls `.findAll()` on `mlcRepository`, `birthRepository`, `deathRepository`, `roiRepository`, and `ipAdmissionRepository` in memory.
   - **Estimated Latency at 10–20 Lakh Patients:**
     - **Today / 1-day filter (~1,500–3,000 rows):** ~200–600 ms (acceptable).
     - **1-month filter (~50,000–90,000 rows):** ~3–15 seconds + heavy JVM GC pauses.
     - **1-year / All-time filter (10–20 lakh rows):** **30–120+ seconds → `OutOfMemoryError` or browser crash** from multi-megabyte JSON responses.

3. **Eager Entity Loading on Patient (`Patient.java`)**
   - `@OneToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER) private Address addressRecord;` forces an extra `addresses` join/select on every `Patient` fetch, even in autocomplete dropdowns that only need `pmrn`, `opid`, `name`, `mobileNumber`.

4. **OP Registration ID Generation (`PatientService.java` + `IdSequenceService.java`)**
   - `IdSequenceService.nextSequence` uses a dedicated `REQUIRES_NEW` row lock (`findForUpdate`) — this is **good** for preventing duplicate `PMRN`/`OPID` across concurrent users.
   - **Small inefficiency:** `PatientService.generateNextPmrn` / `generateNextOpid` passes a `floorSupplier` that runs `countByRegistrationDate` and `findMaxPmrnByPrefix` **on every registration** (`IdSequenceService.java` line 34 evaluates `existingFloorSupplier.getAsLong()` unconditionally before opening `requiresNewTx`), adding 2 extra queries per registration instead of only initializing when `seq == null`.

5. **Startup Table Scans (`PatientService.java`, `application.properties`)**
   - `PatientService.backfillInitialConsultations()` (`@EventListener(ApplicationReadyEvent.class)`) runs `UPDATE patients SET data_source = 'ACTUAL' WHERE data_source IS NULL`, `UPDATE op_consultations ...`, and loops `findPatientsNeedingBackfill` (`NOT EXISTS ...`) on every server restart.
   - `spring.jpa.hibernate.ddl-auto=update` inspects/alters tables automatically at startup — risky on 20-lakh-row tables because an accidental `ALTER TABLE` can lock `patients` for minutes.

---

### 2.2 Concurrency & 100+ Simultaneous User Bottlenecks

1. **JVM-Wide `synchronized` Locks on Singleton Services — CRITICAL FOR 100+ USERS**
   - The following `@Service` classes declare `public synchronized` on core transactional methods:
     - `IpAdmissionService` (admit, transfer, discharge, cancel)
     - `NursingStationService` (care plans, medication orders, shift handovers, discharge clearance)
     - `BloodBankService` (all donor/collection/screening/crossmatch/issue/transfusion methods)
     - `RadiologyOrderService`, `DoctorWorkbenchService`, `OpDepartmentService`, `OpDoctorScheduleService`, `AddressService`
     - `ModelCaseSheetExecutionService`, `BulkAutoSchedulerService`, `DiagnosticAutoSchedulerService`, `BulkRegistrationService`, `BulkIpAdmissionService`
   - **Impact at 100+ concurrent users:** Every call to a `synchronized` service waits in a single-file queue across the entire hospital (e.g., Ward 1 nurse creating a MAR order blocks Ward 5 nurse; OP transfer blocks another ward's discharge).
   - **Background Job Collision:** `@Scheduled(fixedDelay = 60000L)` ticks in `BulkAutoSchedulerService`, `DiagnosticAutoSchedulerService`, and `ModelCaseSheetExecutionService` also acquire `synchronized` locks and DB connections inside the same web JVM.
   - **Multi-Server Blocker:** `synchronized` only locks within one JVM — it breaks if you run 2+ backend containers behind a load balancer.

2. **Database Query on Every Single Authenticated Request (`JwtAuthenticationFilter.java`)**
   - Every API call runs `userRepository.findById(parsed.userId())` (`AppUser` has `@ManyToOne(fetch = FetchType.EAGER) AppRole`, and `AppRole` has `@ManyToMany(fetch = FetchType.EAGER) Set<AppPermission>`).
   - Even though `JwtService` already embeds `role` and `permissions` in the signed JWT, the filter hits MySQL on **100% of API requests** to re-verify `active`/`locked` and reload all permissions.
   - At 100+ concurrent active users (~200–500 API calls/sec peak), this generates **200–500 extra auth queries/sec** against the 30-connection Hikari pool.

3. **HikariCP Connection Pool (`maximum-pool-size=30`)**
   - 30 connections is **enough for 100–200 concurrent users** *only if* queries complete in **10–50 ms** (30 connections × 20–50 queries/sec = 600–1,500 queries/sec).
   - However, if slow searches (5s) or heavy reports (30s) hold connections, 30 connections fill up immediately (`connection-timeout=20000` → cascading failures for all 100 users).

4. **User Logins & Shift-Change Login Bursts (`AuthService.java`)**
   - Creating 100, 300, or 1,000+ staff logins in `app_user` works with zero architectural limit.
   - Tokens last 12 hours (`app.jwt.expiration-ms=43200000`), and `BCryptPasswordEncoder` takes ~80–120 ms CPU per login — 100 simultaneous logins at shift change take ~2.5s total on a 4-vCPU server, which is fine.

5. **Frontend Bundle Size (`App.jsx`)**
   - `App.jsx` eagerly imports all 13+ modules (`AdminModule`, `BillingModule`, `BloodBankModule`, `BulkModule`, `DoctorModule`, `IpModule`, `LabModule`, `NursingModule`, `OtModule`, `PharmacyModule`, `RadiologyModule`, `MrdModule`, etc.) into one JS bundle.
   - Adding `CentralStoreModule` increases initial download/parse time on slower hospital ward PCs, though browser caching helps after first load.

---

## 3. Full Comparison: Current System vs. Recommended Target (10–20 Lakh OP + 100+ Users + Central Store)

| Area | Current Behavior | Impact at 10–20 Lakh OP & 100+ Users | Recommended Change | Expected Performance After Change |
|---|---|---|---|---|
| **Module Count (Adding Central Store)** | 13+ modules eagerly imported in `App.jsx`; ~110 JPA entities. | Larger initial JS bundle; backend handles module count easily. | Use `React.lazy()` + `<Suspense>` per module in `App.jsx`; keep Central Store tables cleanly indexed. | Fast initial login (<1s cached); adding Central Store has **zero runtime slowdown** on other modules. |
| **Patient Search (`PMRN`, `OPID`, `Mobile`, `Name`)** | `LEFT JOIN consultations` + 10 `LIKE '%q%'` + `LOWER()` + `DISTINCT`. | **2–15+ sec** per search; full table scan; high MySQL CPU under 100 users. | 1) Fast-path exact/prefix lookup for digits/PMRN/OPID (`mobileNumber LIKE 'q%'`, `pmrn LIKE 'q%'`).<br>2) Drop `LEFT JOIN consultations` from default search (search `op_consultations.opid` only when input matches OPID pattern).<br>3) Add MySQL `FULLTEXT` index on `(first_name, middle_name, last_name)` or generated `search_text` column. | **10–50 ms** even at 20 lakh+ patients. |
| **OP Dashboard & Reports** | Loads all matching rows into Java `List<...>` and counts/groups with Java streams. | **30–120+ sec / OOM** on multi-month or all-time queries; crashes browser on large lists. | 1) Push `COUNT`, `SUM`, `GROUP BY` to SQL queries.<br>2) Enforce max date window (e.g., 31/90 days for detail rows) + server-side `Page<T>` pagination.<br>3) Add composite indexes on `(registration_date, doctor)` and billing/lab dates. | **50–400 ms** for dashboards & paginated reports. |
| **MRD & Master Reports** | `MrdReportService` calls `findAll()` on entire tables. | Slows linearly as IP/MLC/MRD grows over years. | Replace `findAll().stream().filter()` with SQL `COUNT` / `GROUP BY` / date-bounded queries. | **<100 ms** constant time. |
| **Patient Registration (`PMRN`/`OPID`)** | `IdSequenceService` row lock (`REQUIRES_NEW`) + runs `countByRegistrationDate` & `findMaxPmrnByPrefix` on every call. | Works safely (~20–50 ms), minor extra read queries per registration. | Evaluate `existingFloorSupplier` **only when `seq == null`** (first registration of the day). | **10–25 ms** per registration; handles 200+ regs/sec. |
| **Service Concurrency (`synchronized`)** | 10+ services use `public synchronized` on singleton bean methods. | Serializes all 100+ concurrent users to 1 request at a time per module. | Remove `synchronized` from `@Service` methods; rely on DB `@Version` optimistic locking (like `Patient.version`), atomic SQL updates (`UPDATE ... WHERE available_qty >= :qty`), or row-level `PESSIMISTIC_WRITE` on the specific patient/bed/batch ID. | True parallel execution for **100–500+ concurrent users**. |
| **JWT Auth Per Request** | `JwtAuthenticationFilter` runs DB query (`AppUser` + EAGER `AppRole` + EAGER `Permissions`) on every API call. | 200–500 extra DB queries/sec at 100+ active users. | Add short-TTL in-memory cache (e.g., Caffeine `userId → Principal`, 60s TTL, invalidated on user/role update) or trust signed JWT claims with lightweight `tokenVersion` check. | **~0 DB queries** for request auth (~95% reduction in auth DB load). |
| **DB Pool & MySQL Tuning** | Hikari `maximum-pool-size=30`; MySQL default Docker settings; `ddl-auto=update`. | Pool exhausts if any slow query exists; `ddl-auto=update` risky on 20L rows. | Tune Hikari (`maximum-pool-size=50` on dedicated DB), configure MySQL `innodb_buffer_pool_size` (50–70% of RAM, e.g., 4–8 GB for 20L+ rows), replace `ddl-auto=update` with Flyway migrations in production. | Stable <30 ms p95 DB response under 100+ users. |
| **Startup Backfills** | `PatientService.backfillInitialConsultations()` scans `patients` & `op_consultations` on every boot. | Delays restart by **10–60+ sec** on 20 lakh rows. | Move one-time backfill behind a config flag (`app.startup.run-backfill=false` in prod) or one-off migration script. | Backend boots in **3–5 seconds**. |
| **Background Schedulers** | `@Scheduled` runs every 60s in same JVM & DB pool (`BulkAuto`, `DiagnosticAuto`, `ModelCaseSheet`). | Can compete with daytime 100+ user traffic if heavy batches run. | Keep bulk/auto-schedulers off in pure production or run in a separate worker profile / off-peak window. | Zero interference with daytime clinical traffic. |
| **Central Store Design (New)** | Planned `StoreStockBatch` + `StoreStockMovement`. | High-concurrency ward indents & FEFO stock deductions under 100+ users. | **Never** use `synchronized` on `CentralStoreService`; use atomic conditional SQL (`UPDATE store_stock_batches SET available_qty = available_qty - :qty WHERE id = :id AND available_qty >= :qty`) or `SELECT ... FOR UPDATE` on specific batch rows, plus paginated queries for Ward-wise & Total stock. | Safe concurrent ward issues & stock updates with zero overselling. |

---

## 4. Recommended Server & Database Sizing for 100+ Concurrent Users & 20 Lakh OP

| Component | Minimum Production Spec (100–150 Concurrent Users, 10–20L OP) | Notes |
|---|---|---|
| **Application Server (Spring Boot + Nginx/Frontend)** | **4–8 vCPU, 8–16 GB RAM** (JVM `-Xms2g -Xmx4g`, G1GC) | Nginx serves built React static files (`vite build`) directly with gzip/brotli + cache headers (do **not** run `vite dev` in production). |
| **Database Server (MySQL 8.4)** | **4–8 vCPU, 16 GB RAM, NVMe SSD** (`innodb_buffer_pool_size = 8G`) | At 20 lakh `patients` + ~40–60 lakh `op_consultations` + billing/lab/store tables, total DB size is roughly **8–20 GB**. Keeping indexes + hot working set inside InnoDB Buffer Pool is key for millisecond queries. |
| **Backup & Read Reporting (Optional)** | Daily automated `mysqldump` / binary log backup; optional Read Replica if running heavy custom BI exports | Prevents heavy end-of-month financial audits from impacting reception/OP counters. |

---

## 5. Prioritized Change Roadmap (Before or Alongside Central Store)

### Priority 0 — Must Fix Before 10–20 Lakh OP or 100+ Concurrent Users
1. **Fix `PatientRepository.search` & `OpConsultationRepository.searchForIpLookup`:** Eliminate leading-wildcard `LIKE '%...%'` + `LEFT JOIN` scan; use prefix search (`q%`) + exact PMRN/OPID/mobile fast-path + MySQL `FULLTEXT` index on patient names.
2. **Convert `OpDashboardService`, `ReportService`, `BillingReportService`, `LabReportService`, `MrdReportService` to SQL Aggregation + Pagination:** No more loading full tables into Java heap for counts/sums.
3. **Remove `public synchronized` from `@Service` classes:** Replace with DB optimistic locking (`@Version`) or fine-grained row locks (`FOR UPDATE` on specific `WardBed` / `StoreStockBatch` / `BbComponentUnit`).
4. **Add short-TTL User/Permission Cache in `JwtAuthenticationFilter`:** Stop querying `app_user` + `app_role` + `app_role_permission` on every HTTP call.

### Priority 1 — Production Hardening
5. **Fix `IdSequenceService` lazy floor supplier:** Only query `countByRegistrationDate` / `findMaxPmrnByPrefix` when initializing a missing sequence key.
6. **Gate `PatientService.backfillInitialConsultations()` behind a property flag** (`false` in prod) and switch `ddl-auto=update` → **Flyway** SQL migrations.
7. **Frontend `React.lazy()` code-splitting in `App.jsx`** + serve static `dist/` via Nginx with caching.
8. **MySQL & Hikari tuning:** Set `innodb_buffer_pool_size`, Hikari `maximum-pool-size=50`, and Axios request timeouts in `api.js`.

### Priority 2 — Central Store Concurrency & Scale Readiness
9. **Design Central Store with scale built-in from Day 1:**
   - Paginated `Total Stock`, `Ward-Wise Stock`, and `Item × Ward Matrix` APIs (aggregated in SQL `GROUP BY item_id, store_location_id`, never in Java streams).
   - Batch deduction via row-level `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) or conditional atomic `UPDATE`, **not** `synchronized`.
   - Composite indexes on `(store_location_id, item_id, expiry_date)` and `(item_id, store_location_id)` in `store_stock_batches`.

### Priority 3 — Session Idle Timeout & Terminal Hygiene
10. **Add Role-Aware Session Idle Timeout + Warning Modal (`AuthContext.jsx`)** and shorten JWT lifetime from 12 hours to **15–30 minutes with active-user sliding refresh** (see Section 6 below).

---

## 6. Session Idle Timeout — Suggestions, Load Impact & Options

### 6.1 Current Authentication Behavior (`AuthContext.jsx`, `JwtService.java`, `SecurityConfig.java`)
- **Backend (`SecurityConfig.java`):** Uses `SessionCreationPolicy.STATELESS`. There are no server-side `HttpSession` objects in JVM memory.
- **Token Lifetime (`JwtService.java`, `application.properties`):** Issues a single JWT valid for **`43200000 ms` (12 hours)** regardless of whether the user is active or away from the desk.
- **Frontend (`AuthContext.jsx`, `api.js`):** Stores the JWT in `localStorage` (`hms_auth_token`). There is **no inactivity timer**, no idle warning modal, and no auto-logout when a terminal is left unattended.

### 6.2 What Idle Timeout DOES vs. DOES NOT Reduce (Important Clarification)

| Metric | Does Idle Timeout Reduce It? | Why |
|---|---|---|
| **Unattended Terminal Security / Wrong-Staff Audit Logs** | **Yes (Major Reduction)** | Prevents the next shift nurse/clerk from billing, dispensing, or editing patient charts under the previous user's `createdBy`/`updatedBy` identity. |
| **Stale Open Sessions & Background Tab Polling** | **Yes** | Forces inactive tabs back to `LoginScreen.jsx`, clearing React state from browser RAM and stopping any dashboard/auto-refresh calls from unattended PCs. |
| **True Active Server/DB Load During Peak OP Hours** | **No (Indirect Only)** | Because the backend is stateless JWT (`SessionCreationPolicy.STATELESS`), an idle browser tab that sends no HTTP requests already holds **0 Tomcat threads and 0 Hikari DB connections**. Peak OP latency still depends on fixing `PatientRepository.search`, SQL report aggregation, `synchronized` locks, and `JwtAuthenticationFilter` caching. |

### 6.3 Implementation Options Compared

| Option | How It Works | Pros | Cons | Recommendation |
|---|---|---|---|---|
| **Option 1: Frontend Idle Timer + Cross-Tab Sync** | `AuthContext.jsx` tracks user activity (`keydown`, `mousedown`, `mousemove` throttled, `scroll`, + Axios requests in `api.js`) via `localStorage` (`hms_last_activity_at`). Shows a **60-second countdown modal** (*"Session expiring due to inactivity — Stay Logged In / Logout"*) before clearing the token. | **Zero backend/DB overhead**; works across multiple open tabs for the same user; stops unattended UI usage immediately. | If someone copies the raw JWT string out of `localStorage` before logout, the JWT remains valid at the API until its 12-hour `exp`. | **Best First Step** (Immediate security & tab hygiene with 0 DB load). |
| **Option 2: Short-Lived Sliding JWT (`15–30 min`) + Silent Refresh** *(Recommended)* | Reduce `app.jwt.expiration-ms` from 12 hours to **15–30 minutes**. While the user is active in the UI, `AuthContext.jsx` silently calls `POST /api/auth/refresh` before expiry. If idle past timeout, UI stops refreshing and logs out. | **Even a copied/stolen JWT expires in 15–30 min** if idle; very low DB load (1 refresh call every 15–20 min per active user). | Needs a `/api/auth/refresh` endpoint (or refresh token) and careful handling during long unsaved clinical notes. | **Recommended Production Target** (Combines security + low DB load). |
| **Option 3: Server-Side `lastActivityAt` Check on Every Request** | Track `sessionId` (`jti`) + `lastActivityAt` in Redis or a DB table and reject idle requests in `JwtAuthenticationFilter`. | Strictest server-side idle enforcement and instant admin "Kick/Force Logout" capability. | Writing `lastActivityAt` to MySQL on every request hurts 100+ concurrent user throughput (needs **Redis** or throttled updates once every 2–3 min). | Only needed if strict regulatory policy requires server-enforced idle revocation or single-device-per-user login. |

### 6.4 Recommended Idle Timeout Rules for Hospital Workflows

Different hospital counters have very different interaction patterns — a single aggressive 5-minute timeout would frustrate doctors and ward nurses mid-consultation:

1. **Recommended Role-Based Idle Timeouts**
   - **Billing, OP Registration, Pharmacy, Central Store (`15 minutes`):** High-turnover cash/stock counters where unattended terminals are highest risk.
   - **Admin / User Management (`10 minutes`):** Privileged configuration and RBAC screens.
   - **Doctor Workbench & Nursing Station (`30 minutes`):** Doctors examine patients and nurses perform bedside care between entries; 30 minutes avoids constant re-logins while still locking abandoned terminals.
2. **Safety Guardrails (Avoid Lost Clinical Work)**
   - **60-Second Warning Modal:** Always warn with an audible/visual countdown before logging out so a doctor/biller sitting nearby can click *"Continue Session"* (or press any key).
   - **Cross-Tab Activity Sync:** Moving the mouse in Tab 1 (e.g., OP Billing) should keep Tab 2 (e.g., Patient Search) alive via `localStorage` storage events.
   - **Draft Preservation (Optional):** On idle auto-logout, optionally save non-sensitive form drafts or warn clearly before clearing, and never trigger an auto-logout *while* an API save/print request is actively in flight.
   - **Admin Force-Logout / `tokenVersion`:** Adding a `tokenVersion` integer on `AppUser` (checked via the 60s cached principal in `JwtAuthenticationFilter`) lets admins immediately invalidate all active sessions if a staff member leaves or forgets to lock a shared kiosk.
