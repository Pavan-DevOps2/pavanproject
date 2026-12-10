# Doctor Workbench & Nursing Station — Gap Analysis & Implementation Plan

> **Scope:** Separate doctor clinical workflows into a dedicated **`Doctor Workbench`** module, close the doctor-to-nurse communication loop (Daily Rounds, Diet Plan, Medications, Ward Services), and align both modules with standard hospital EHR/HMS patient-care practices.

---

## 1. Executive Summary & Current Architecture Audit

### 1.1 Current State in the Codebase
- **Sidebar & Module Layout (`hospital-management-frontend/src/App.jsx`)**
  - Clinical care is fragmented across `OP Registration`, `IP Registration` (`IpModule.jsx`), `Nursing Station` (`NursingModule.jsx`), `Laboratory`, `Pharmacy`, `Blood Centre`, and `Radiology`.
  - There is **no dedicated Doctor module** in the sidebar.
- **`IP Registration` (`IpModule.jsx`) Mixes ADT Desk & Doctor Clinical Work**
  - Currently houses Front-Desk ADT tabs (`Admissions`, `Transfers`, `Bed Status`, `IP Reports`) alongside Doctor Clinical tabs (`Daily Rounds`, `Diet & Services`, `Discharge Summary`, `Case Sheet Print`).
- **`Nursing Station` (`NursingModule.jsx`) Is Disconnected from Doctor Orders**
  - Tabs currently include only: `Nurse Dashboard`, `Vitals Monitoring`, `Care Plans & Tasks`, `Medication MAR`, `Patient Blood Request`, `Bedside Transfusion Monitoring`, and `Handover & Shift Reports`.
  - `IpDailyRoundsScreen.jsx` and `IpDietServicesScreen.jsx` are not mounted inside `NursingModule.jsx`.
  - `IpDailyRoundNote.planAndAdvice` and `IpDailyRoundNote.medications` (`IpDailyRoundNote.java`) are unlinked free-text fields: saving a round note does not create a `NursingCareTask`, `MedicationOrder`, `IpDietOrder`, or `IpServiceOrder`, and does not notify or require acknowledgement from ward nurses.
  - `NursingDashboardResponse.java` only exposes `activeDietType` and `npo` — it omits `allergiesAndRestrictions`, `instructions`, `caloriesTarget`, and all latest Doctor Round fields (`roundCode`, `roundDateTime`, `severityFlag`, `assessment`, `planAndAdvice`).
  - `NursingStationService.generateOrGetHandover(...)` auto-fills SBAR using vitals, diet type, task counts, and due meds, without including the latest Doctor Round `assessment` and `planAndAdvice`.
- **RBAC & Permission Mismatches (`AuthSeedService.java`, `SecurityConfig.java`, Controllers)**
  - `DOCTOR` role lacks `NURSING_MAR`, so `POST /api/nursing/medications/orders` (`NursingStationController.java`) rejects doctors — only nurses can create MAR orders.
  - `DOCTOR` role lacks `LAB_WORKBENCH` / `LAB_VERIFY` / `BILLING_OP` / `BILLING_IP`, so `POST /api/lab/orders` (`LabOrderController.java`) rejects doctors.
  - `NURSE` role lacks `LAB_*` read access on `LabOrderController.java` and is omitted from `@PreAuthorize` on `GET /api/ip/admissions/{ipid}/case-sheet-dossier` (`IpCaseSheetDossierController.java`).
  - `OpConsultation.java` stores only registration/billing data — there is **no OP clinical consultation / OPD EMR** for doctors.

---

## 2. Proposed Module Separation & Naming

### 2.1 New Module Name
**Recommended Sidebar Name:** **`Doctor Workbench`** (`DoctorModule.jsx`)  
*(Alternatives: `Clinical Workbench`, `Physician Station`)*

### 2.2 Clean Separation of Responsibilities

| Module | Ownership | Tabs / Screens |
|---|---|---|
| **Doctor Workbench** *(New)* | Consultants, Duty Doctors, Residents, Dietitians | 1. **Doctor Dashboard** *(My OP Queue, My IP Census, Critical Alerts, Pending Discharges)*<br>2. **OP Consultation** *(OPD EMR, Vitals, Diagnosis, Rx, Lab/Scan Orders, IP Referral)*<br>3. **IP Patient Chart & Rounds** *(Unified 360° IP Chart + Daily SOAP Rounds + Structured Orders)*<br>4. **Diet & Clinical Orders** *(Prescribe Diet/NPO, MAR Meds, Lab/Scan/Service/Blood Orders)*<br>5. **Discharge Summary** *(Smart Auto-Fill, Clinical Sign-off)*<br>6. **Case Sheet Dossier** *(Complete Chronological Print/PDF)* |
| **IP Registration** (`IpModule.jsx`) | IP Front Desk / Admission & Bed Coordinators | 1. **Admissions**<br>2. **Transfers**<br>3. **Bed Status**<br>4. **IP Reports**<br>*(Optional read-only/clearance access to `Discharge Summary` & `Case Sheet Print` for MRD/IP Desk)* |
| **Nursing Station** (`NursingModule.jsx`) | Ward Nurses / Nursing Supervisors | 1. **Nurse Dashboard** *(Ward Census + Unacknowledged Doctor Orders + Allergies/NPO)*<br>2. **Doctor Rounds & Orders** *(Read-only Rounds + Acknowledge + Convert to Task)*<br>3. **Diet & Ward Services** *(Diet Instructions, Allergies, Meal Sheet, Ward Procedures)*<br>4. **Vitals & 24h I/O Monitoring**<br>5. **Care Plans & Tasks**<br>6. **Medication MAR**<br>7. **Patient Blood Request**<br>8. **Bedside Transfusion Monitoring**<br>9. **Handover & Shift Reports (SBAR)**<br>10. **Nursing Discharge Clearance** |

---

## 3. Gap Analysis vs. Standard Hospital Applications

### 3.1 Nursing Station Patient-Care Gaps

| Capability | Industry Hospital Standard | Current Gap |
|---|---|---|
| **Closed-Loop Doctor Orders** | New round notes, diet changes, and medication orders flag on Nurse Board until nurse clicks **Acknowledge (Read & Noted)** with timestamp. | No acknowledgement fields or inbox; nurses do not see rounds inside `NursingModule`. |
| **Diet & Meal Care in Ward** | Feeding instructions, food allergies, NPO banner, Meal Sheet (`PREPARED`/`SERVED`/`HELD`), and **Meal Intake % consumed** (`100%`/`75%`/`50%`/`25%`/`REFUSED`). | Diet screen sits only in `IpModule`; `IpDietMealLog` lacks `intakePercent`; Nursing Dashboard omits `instructions` & `allergiesAndRestrictions`. |
| **Unified Bedside Kardex** | Single-click patient drawer showing Diagnosis, Allergies, NPO, Latest Round Advice, Diet, Active Meds, Tasks, Ward Services, Vitals, and Labs. | Nurses switch across 5+ tabs and re-filter by IPID each time. |
| **Ward Services / Procedures** | Bedside procedures (`IpServiceOrder`: Dressing, Nebulization, ECG, Catheter) worked from Nursing Station. | Screen is only inside `IpModule` (`IpDietServicesScreen.jsx`). |
| **Clinical Safety Flags** | Persistent banner for **Drug/Food Allergies**, **Fall Risk**, **Isolation Precautions**, **NPO**, **MLC**, and **Blood Group**. | No drug allergies, fall risk, or isolation fields on `Patient` / `IpAdmission`. |
| **Diagnostics Visibility** | Ward nurses view verified Lab Results, Critical Lab Alerts, and Radiology scan schedules/prep. | `LabOrderController` blocks `NURSE` role; no diagnostics panel in Nursing Station. |
| **Nursing Shift Notes & Lines/Tubes** | Dedicated **DAR Nursing Notes** (Data-Action-Response) and **Invasive Lines/Tubes/Drains Tracker** (IV cannula 72h dwell alert, Foley, RT tube, Drain). | Only short `notes` on Vitals or end-of-shift SBAR; no line/catheter tracking. |
| **24h Fluid Balance & Early Warning** | Auto-calculated **NEWS2/MEWS** score, **24-hr Cumulative Intake/Output Balance**, **Morse Fall Scale**, and **Braden Pressure Ulcer Score**. | `NursingVitalsRecord` stores single-entry `intakeMl`/`outputMl` and basic threshold flags only. |
| **Nursing Discharge Clearance** | Bedside pre-discharge checklist updating `IpDischargeSummary.nursingCleared`. | Entity already has `nursingCleared`, `nursingClearedBy`, `nursingClearedAt`, but no Nursing Station UI updates them. |

### 3.2 Doctor Workbench Clinical Gaps

| Capability | Industry Hospital Standard | Current Gap |
|---|---|---|
| **Doctor Dashboard** | Single landing worklist: Today's OP Queue, My Admitted IP Patients, Critical Vitals/Lab Alerts, Pending Discharge Summaries. | No doctor home screen. |
| **OP Consultation Workbench (OPD EMR)** | Chief complaints, HPI, OP vitals, allergies, exam findings, ICD/Provisional Diagnosis, **OP Rx** (printable + Pharmacy-linked), Lab/Scan orders, Follow-up, **Advise IP Admission**. | `OpConsultation` has registration & billing fields only; zero clinical data. |
| **Structured IP Order Entry (CPOE)** | Doctors directly prescribe **MAR Medications**, **Diet/NPO**, **Lab Orders**, **Radiology Orders**, **Blood Requests**, **Ward Services**, and **Nursing Tasks** from one chart. | Doctors blocked from `POST /api/nursing/medications/orders` and `POST /api/lab/orders`; rounds use free text only. |
| **Unified IP Patient Chart** | View past Rounds, Vitals & I/O trends, MAR administration history, Diet, Lab/Radiology reports, and Blood Bank status alongside round note entry. | Scattered across 5 separate modules. |
| **Allergies & Clinical Templates** | Drug/food allergy alerts during prescribing + **Order Sets / Clinical Templates** (e.g., Post-Op Day 1, Dengue Protocol, Sepsis Bundle). | No allergy checking or interactive doctor order sets. |
| **Cross-Specialty Referrals & Procedure Notes** | Doctor-to-doctor inpatient **Consultation / Referral Requests** and **OT / Procedure Notes**. | Not implemented. |
| **Smart Discharge Summary Auto-Fill** | Pre-populate hospital course from Daily Rounds, meds from active `MedicationOrder`, diet from `IpDietOrder`, procedures from `IpServiceOrder`. | Manual re-entry required in `IpDischargeSummaryScreen.jsx`. |

---

## 4. Phased Implementation Plan

### Phase 1 — Module Separation, RBAC Fix & Doctor–Nurse Closed-Loop Linking
**Goal:** Separate `Doctor Workbench` from `IP Registration`, fix prescribing/ordering permissions, and ensure nothing written by a doctor during rounds or diet ordering is missed by nurses.

#### 1.1 Backend Changes
1. **RBAC & Security (`AuthSeedService.java`, `SecurityConfig.java`, Controllers)**
   - Add permissions: `DOCTOR_WORKBENCH`, `OP_CONSULTATION`, `DOCTOR_ORDERS`.
   - Assign new permissions to `DOCTOR` and `ADMIN` roles.
   - Allow `DOCTOR_ORDERS` (and `DOCTOR` role) on:
     - `POST /api/nursing/medications/orders` and `PATCH /api/nursing/medications/orders/{id}/status` (`NursingStationController.java`)
     - `POST /api/lab/orders` (`LabOrderController.java`)
     - `POST /api/radiology/orders` (`RadiologyController.java`)
   - Allow `NURSING_VIEW` / `NURSING_CARE` on:
     - `GET /api/ip/admissions/{ipid}/case-sheet-dossier` (`IpCaseSheetDossierController.java`)
2. **Closed-Loop Round & Diet Acknowledgement**
   - **`IpDailyRoundNote.java` & `IpRoundResponse.java`**:
     - Add `nurseAcknowledged` (`boolean`), `acknowledgedByNurse` (`String`), `acknowledgedAt` (`LocalDateTime`), `acknowledgementNotes` (`String`).
   - **`IpDietOrder.java` & `IpDietOrderResponse.java`**:
     - Add `nurseAcknowledged` (`boolean`), `acknowledgedByNurse` (`String`), `acknowledgedAt` (`LocalDateTime`).
   - **`NursingCareTask.java` & `NursingTaskRequest.java` / `NursingTaskResponse.java`**:
     - Add optional `sourceRoundId` (`Long`) and `orderedByDoctor` (`String`) so tasks generated from doctor rounds retain traceability.
   - **New Endpoints (`NursingStationController.java` / `NursingStationService.java`)**:
     - `POST /api/nursing/rounds/{roundId}/acknowledge` — marks round acknowledged by current nurse and optionally creates a linked `NursingCareTask` in the same transaction.
     - `POST /api/nursing/diet-orders/{dietId}/acknowledge` — marks active diet/NPO order acknowledged by current nurse.
3. **Structured Quick-Orders from Daily Rounds (`IpClinicalService.java` / `IpRoundRequest.java`)**
   - Extend round creation (or add a composite endpoint `POST /api/doctor/ip/{ipid}/round-with-orders`) so a doctor saving a round can optionally attach:
     - Structured Medication Orders → creates `MedicationOrder` + today's MAR slots
     - Diet Update → creates `IpDietOrder`
     - Nursing Care Task(s) → creates `NursingCareTask` linked to `sourceRoundId`
     - Ward Service Order(s) → creates `IpServiceOrder`
4. **Enrich Nurse Dashboard & Shift Handover (`NursingDashboardResponse.java`, `NursingStationService.java`)**
   - Add top KPIs: `unacknowledgedRoundsCount`, `unacknowledgedDietsCount`, `pendingWardServicesCount`.
   - Add to `WardPatientBoardItem`: `latestRoundCode`, `latestRoundAt`, `latestRoundDoctor`, `latestRoundSeverity`, `latestRoundPlan`, `latestRoundAck`, `dietInstructions`, `dietAllergies`, `dietCaloriesTarget`, `dietAck`, `pendingWardServicesCount`.
   - Update `generateOrGetHandover(...)` to populate SBAR `background`/`assessment`/`recommendation` with the latest `IpDailyRoundNote` (`severityFlag`, `assessment`, `planAndAdvice`).

#### 1.2 Frontend Changes
1. **New `DoctorModule.jsx` + Sidebar Entry (`App.jsx`)**
   - Add `Doctor Workbench` to the sidebar gated by `DOCTOR_WORKBENCH`, `OP_CONSULTATION`, `IP_ROUNDS`, `IP_DISCHARGE_SUMMARY`.
   - Mount `Daily Rounds`, `Diet & Ward Orders`, `Discharge Summary`, and `Case Sheet Dossier` inside `DoctorModule.jsx`.
   - Trim `IpModule.jsx` to ADT & Bed Management (`Admissions`, `Transfers`, `Bed Status`, `IP Reports`, plus `Discharge Summary` / `Case Sheet Print` only for `IP_ADMIT` / `IP_DISCHARGE_SUMMARY` users without `DOCTOR_WORKBENCH` if needed).
2. **Nursing Station Integration (`NursingModule.jsx`, `NurseDashboardScreen.jsx`)**
   - Add **`Doctor Rounds & Orders`** tab (`NursingDoctorRoundsScreen.jsx`):
     - Filter by ward / patient / "Unacknowledged Only".
     - Display Doctor SOAP findings, severity badge, plan & advice, and medications.
     - Action buttons: **`Acknowledge (Read & Noted)`**, **`Create Nursing Task`**, **`Open MAR`**.
   - Add **`Diet & Ward Services`** tab inside `NursingModule.jsx`:
     - Show prominent NPO alert, Food Allergies, Feeding/Kitchen Instructions, Calories Target, and **`Acknowledge Diet Change`** button.
     - Mount Ward Meal Sheet (`PREPARED` / `SERVED` / `HELD`) and Ward Service Requisitions (`Start` / `Complete`).
   - Update `NurseDashboardScreen.jsx`:
     - Add clickable KPI card for **New Doctor Orders / Rounds & Diet Updates**.
     - Display Latest Round Summary + Diet Instructions/Allergies + `Rounds` & `Diet` quick-action buttons on each ward board row.

---

### Phase 2 — Doctor Dashboard, Unified IP Patient Chart & Nursing Patient Kardex
**Goal:** Give both Doctors and Nurses a single-screen 360° patient view without jumping across modules.

#### 2.1 Backend Changes
- **Doctor Dashboard Endpoint (`GET /api/doctor/dashboard`)**:
  - Returns today's OP consultations assigned to the doctor (or department), active admitted IP patients, unacknowledged critical vitals / critical lab alerts, and draft discharge summaries.
- **Nursing Diagnostics Read-Only Access**:
  - Allow `NURSING_VIEW`, `NURSING_CARE` to read IP Lab Orders/Results (`LabOrderController.java` + `SecurityConfig.java` `GET /api/lab/orders/**` filtered to `encounterType=IP`) and IP Radiology Orders/Reports (`RadiologyController.java` already permits `RAD_VIEW`, granted to `NURSE`).
  - Add `GET /api/nursing/patients/{ipid}/kardex` returning consolidated snapshot (Admission, Allergies/Safety Flags, Latest Rounds, Active Diet + Today's Meals, Active Meds + Today's MAR, Open Tasks, Pending Ward Services, Recent Vitals, Lab & Radiology Summaries).

#### 2.2 Frontend Changes
- **`DoctorDashboardScreen.jsx`**: OP Queue + My IP Patients + Critical Alerts + Quick open into IP Patient Chart.
- **`DoctorIpChartScreen.jsx`**: Unified patient chart combining `Rounds`, `Vitals & I/O`, `Medications (MAR)`, `Diet & Services`, `Lab & Radiology Orders/Results`, and `Blood Bank`.
- **`NursingPatientKardexDrawer.jsx`**: Slide-over / modal opened from any bed/patient on `NurseDashboardScreen.jsx` showing the full bedside Kardex + quick Acknowledge / Log Vitals / Give Med / Done Task actions.

---

### Phase 3 — OP Consultation Workbench (OPD EMR & Prescription)
**Goal:** Provide full clinical documentation for outpatient visits registered via OP Registration.

#### 3.1 Backend Changes
- **New Entities**:
  - `OpClinicalConsultation`: linked 1:1 to `OpConsultation` (`opid`), storing `chiefComplaints`, `historyOfPresentIllness`, `pastHistory`, `allergies`, `bpSystolic`, `bpDiastolic`, `pulseBpm`, `tempF`, `spo2Pct`, `weightKg`, `heightCm`, `examinationFindings`, `provisionalDiagnosis`, `icdCode`, `clinicalAdvice`, `followUpDate`, `admissionAdvised` (`boolean`), `admissionAdviceNotes`, `consultationStatus` (`WAITING`, `IN_CONSULT`, `COMPLETED`).
  - `OpPrescriptionItem`: linked to `OpClinicalConsultation`, storing `medicineId` (optional link to Pharmacy Medicine Master), `drugName`, `dose`, `route`, `frequency`, `durationDays`, `quantity`, `instructions`.
- **Endpoints (`DoctorOpController.java` under `/api/doctor/op`)**:
  - `GET /api/doctor/op/queue` (date, doctor, specialization, status)
  - `GET /api/doctor/op/{opid}/consultation`
  - `PUT /api/doctor/op/{opid}/consultation` (save SOAP, vitals, diagnosis, Rx items)
  - `POST /api/doctor/op/{opid}/complete`
  - Support creating OP Lab Orders & OP Radiology Orders directly from consultation.

#### 3.2 Frontend Changes
- **`DoctorOpConsultationScreen.jsx`** in `DoctorModule.jsx`:
  - Left/top queue of today's OP patients with status pills (`WAITING`, `IN_CONSULT`, `COMPLETED`).
  - Clinical form: Vitals & BMI calculator, Allergies, Chief Complaints, Exam, Diagnosis (ICD/text), Structured Rx table (with Medicine Master autocomplete), Lab/Radiology order picker, Follow-up date, Print OP Case/Rx PDF, and **"Refer for IP Admission"** flag (visible in `IpAdmissionScreen.jsx` admission queue).

---

### Phase 4 — Clinical Safety, Advanced Nursing Care & Smart Discharge
**Goal:** Close remaining patient-safety, ICU/ward nursing documentation, and discharge-readiness gaps.

#### 4.1 Clinical Safety Profile (Both Modules)
- Add `drugAllergies`, `foodAllergies`, `fallRiskLevel` (`LOW`/`MODERATE`/`HIGH`), `isolationPrecautions` (`NONE`/`CONTACT`/`DROPLET`/`AIRBORNE`), and `codeStatus` (`FULL`/`DNR`) to `IpAdmission` (and `drugAllergies` / `foodAllergies` to `Patient`).
- Render a persistent **Patient Safety Alert Banner** across `DoctorModule`, `NursingModule`, `MedicationMarScreen`, `IpDietServicesScreen`, and `NursingVitalsScreen`.

#### 4.2 Nursing Clinical Enhancements
1. **Meal Intake % Tracking**: Extend `IpDietMealLog.java` with `intakePercent` (`100`, `75`, `50`, `25`, `0`, `REFUSED`) and tolerance notes.
2. **24-Hour Cumulative Fluid Balance & Early Warning Score (NEWS2/MEWS)**:
   - Compute 24-hr rolling `totalIntakeMl`, `totalOutputMl`, and `netBalanceMl` in `NursingStationService`.
   - Auto-compute MEWS/NEWS2 score alongside `alertFlag` in `NursingVitalsRecord`.
3. **Nursing Progress Notes (DAR) & Lines/Tubes/Drains Tracker**:
   - New `NursingProgressNote` entity (`DAR` / `FALL_ASSESSMENT` / `WOUND` / `EDUCATION`) included in `IpCaseSheetDossierService`.
   - New `NursingLineTracker` entity (`IV_CANNULA`, `FOLEY_CATHETER`, `RT_TUBE`, `CENTRAL_LINE`, `SURGICAL_DRAIN`) with `insertedAt`, `site`, `gaugeOrSize`, `dueReplacementAt`, `removedAt`, raising overdue alerts on `NurseDashboardScreen`.
4. **Nursing Discharge Clearance UI**:
   - New endpoint `POST /api/nursing/discharge-clearance/{ipid}` updating `nursingCleared = true`, `nursingClearedBy`, `nursingClearedAt` on `IpDischargeSummary.java` after nurse completes bedside checklist (IV lines removed, final vitals recorded, discharge medications & diet explained).

#### 4.3 Doctor Clinical Enhancements
1. **Smart Discharge Summary Auto-Fill**:
   - Endpoint `GET /api/ip/discharge-summary/{ipid}/auto-draft` pulls `provisionalDiagnosis`, chronological `IpDailyRoundNote` summary into `hospitalCourse`, completed `IpServiceOrder`s into `proceduresPerformed`, active `MedicationOrder`s into `dischargeMedications`, and active `IpDietOrder` into `dietAndActivityAdvice`.
2. **Cross-Specialty Doctor Referrals & Procedure Notes**:
   - New `IpSpecialistReferral` entity (requesting doctor, target specialty/doctor, reason, urgency, consultant reply/notes, status) visible in `DoctorModule` and `IpCaseSheetDossier`.
3. **Doctor Order Sets / Templates**:
   - Interactive clinical templates (e.g., *Post-Op Day 1*, *Febrile / Dengue Management*) allowing 1-click population of Medication, Diet, Lab, and Nursing Task bundles.

---

## 5. Recommended Execution Order

| Milestone | Scope | Key Outcome |
|---|---|---|
| **Milestone 1 (Phase 1)** | `DoctorModule.jsx` separation, RBAC fixes, Doctor Round & Diet nurse acknowledgement, `NursingModule` Round + Diet/Services tabs, Nurse Dashboard & SBAR enrichment | Eliminates missed doctor orders & diet plans; cleanly separates Doctor vs IP Desk vs Nursing roles. |
| **Milestone 2 (Phase 2)** | `DoctorDashboardScreen`, `DoctorIpChartScreen`, `NursingPatientKardexDrawer`, Nursing read-only Lab/Radiology access | Unified 360° IP clinical view for both doctors and nurses. |
| **Milestone 3 (Phase 3)** | `OpClinicalConsultation`, `OpPrescriptionItem`, `DoctorOpConsultationScreen` | Complete OPD clinical EMR, Rx printing, OP Lab/Scan ordering, and IP admission referral. |
| **Milestone 4 (Phase 4)** | Patient Safety/Allergies Banner, 24h I/O + NEWS2, Nursing DAR Notes & Line Tracker, Nursing Discharge Clearance, Smart Discharge Auto-Fill, Specialist Referrals | Full NABH/hospital-grade inpatient safety & clinical documentation. |
