package com.hospital.management.service;

import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppPermissionRepository;
import com.hospital.management.repository.AppRoleRepository;
import com.hospital.management.repository.AppUserRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AuthSeedService {

    private final AppPermissionRepository permissionRepository;
    private final AppRoleRepository roleRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public AuthSeedService(
        AppPermissionRepository permissionRepository,
        AppRoleRepository roleRepository,
        AppUserRepository userRepository,
        PasswordEncoder passwordEncoder,
        Environment environment
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    @Transactional
    public void seedAuthDefaults() {
        Map<String, AppPermission> perms = seedPermissions();
        Map<String, AppRole> roles = seedRoles(perms);
        if (
            environment.acceptsProfiles(Profiles.of("local-demo"))
                && environment.getProperty("app.auth.seed-demo-users", Boolean.class, false)
        ) {
            seedUsers(roles);
        }
    }

    private Map<String, AppPermission> seedPermissions() {
        record PermSeed(String code, String module, String name, String desc) {}
        List<PermSeed> seeds = List.of(
            new PermSeed("OP_VIEW", "OP", "OP Patient Search & View", "Search OP patients and view visit history"),
            new PermSeed("OP_REG", "OP", "OP Registration & Search", "New/Old OP registration and patient search"),
            new PermSeed("OP_REPORTS", "REPORTS", "OP Registration Reports", "View and export OP registration reports"),
            new PermSeed("IP_VIEW", "IP", "IP Admission & Bed View", "View IP admissions and bed availability"),
            new PermSeed("IP_ADMIT", "IP", "IP Admission & Bed Management", "Admit inpatients, transfer beds, discharge, view beds"),
            new PermSeed("IP_DISCHARGE_SUMMARY", "IP", "IP Discharge Summary & Clearance", "Create, clear, finalize, and print IP clinical discharge summaries"),
            new PermSeed("IP_ROUNDS", "IP", "IP Daily Rounds & Progress Notes", "Record and view inpatient daily doctor round notes"),
            new PermSeed("IP_DIET_SERVICES", "IP", "IP Diet & Ward Services", "Manage inpatient diet orders, meal sheets, and clinical service requisitions"),
            new PermSeed("IP_REPORTS", "REPORTS", "IP Admission Reports", "View and export IP admission/ward reports"),
            new PermSeed("DOCTOR_WORKBENCH", "DOCTOR", "Doctor Workbench", "Access Doctor Dashboard, unified IP Patient Chart, and clinical orders"),
            new PermSeed("OP_CONSULTATION", "DOCTOR", "OP Clinical Consultation (EMR)", "Document OP clinical consultation notes, vitals, diagnosis, and prescriptions"),
            new PermSeed("DOCTOR_ORDERS", "DOCTOR", "Doctor CPOE Orders", "Prescribe IP medications, diet orders, lab tests, radiology scans, and ward services"),
            new PermSeed("NURSING_VIEW", "NURSING", "Nursing Station View", "View Nurse Dashboard, admitted ward census, vitals, MAR, and handovers"),
            new PermSeed("NURSING_CARE", "NURSING", "Nursing Care Plans, Tasks & Vitals", "Manage care plans, nursing tasks, vitals/I&O charts, and shift handovers"),
            new PermSeed("NURSING_MAR", "NURSING", "Medication Administration (MAR)", "Manage medication orders and record scheduled/PRN doses"),
            new PermSeed("NURSING_REPORTS", "NURSING", "Nursing Shift Handover Reports", "View and export nursing handover and ward activity reports"),
            new PermSeed("BULK_OPERATIONS", "BULK", "Bulk OP/IP & Free Investigations", "Run bulk registration and bulk free investigations"),
            new PermSeed("BILLING_OP", "BILLING", "OP Billing & Receipts", "Create OP bills and collect OP payments"),
            new PermSeed("BILLING_IP", "BILLING", "IP Charges, Advances & Final Bill", "Post IP charges, bed rent, advances, finalize discharge bills"),
            new PermSeed("BILLING_CANCEL", "BILLING", "Cancel Bills & IP Charges", "Cancel OP bills and void IP charges"),
            new PermSeed("BILLING_TARIFF", "BILLING", "Service & Tariff Master", "Manage hospital service catalogue and tariff rates"),
            new PermSeed("BILLING_REPORTS", "REPORTS", "OP & IP Billing Reports", "View and export OP/IP billing analytics reports"),
            new PermSeed("LAB_WORKBENCH", "LAB", "Lab Sample Collection & Result Entry", "Collect specimens and enter lab investigation results"),
            new PermSeed("LAB_VERIFY", "LAB", "Verify & Release Lab Reports", "Pathologist authorization and release of lab reports"),
            new PermSeed("LAB_MASTERS", "LAB", "Central Lab Masters", "Configure lab departments, samples, tests, parameters, templates"),
            new PermSeed("LAB_REPORTS", "REPORTS", "OP & IP Laboratory Reports", "View lab register, department/test analytics, print verified reports"),
            new PermSeed("PHARMACY_MASTER", "PHARMACY", "Pharmacy Medicine & Supplier Masters", "Create and manage medicine catalogue, HSN/GST rates, and suppliers"),
            new PermSeed("PHARMACY_STOCK", "PHARMACY", "Pharmacy Stock & GRN Inventory", "Receive GRN batches, monitor expiry/low stock, and perform stock adjustments"),
            new PermSeed("PHARMACY_DISPENSE", "PHARMACY", "Pharmacy OP/Walk-In Billing & IP Issues", "Create OP/Walk-in pharmacy bills, issue IP MAR medications to IP billing, process returns, and mark discharge clearance"),
            new PermSeed("PHARMACY_REPORTS", "REPORTS", "Pharmacy Sales, GST & Expiry Reports", "View pharmacy sales, GST slab summary, expiry, and low-stock reports"),
            new PermSeed("BB_VIEW", "BLOODBANK", "Blood Centre Dashboard & Inventory", "View blood stock KPIs, component matrix, and bag inventory"),
            new PermSeed("BB_DONOR_COLLECTION", "BLOODBANK", "Donor Registration & Blood Collection", "Register donors, record deferral screening, and collect blood units"),
            new PermSeed("BB_LAB_COMPONENT", "BLOODBANK", "Blood Lab Testing & Components", "Record TTI screening results, separate components, and manage quarantine/discard"),
            new PermSeed("BB_CROSSMATCH_ISSUE", "BLOODBANK", "Blood Requests, Crossmatch & Issue", "Raise patient blood requests, accept samples, perform crossmatch, issue bags, and process returns"),
            new PermSeed("BB_TRANSFUSION_NURSE", "BLOODBANK", "Bedside Transfusion Monitoring", "Record baseline/during/end transfusion vitals and adverse reactions"),
            new PermSeed("BB_REPORTS", "REPORTS", "Blood Centre Reports & Registers", "View and export blood stock, TTI, crossmatch/issue, reaction, and discard reports"),
            new PermSeed("RAD_VIEW", "RADIOLOGY", "Radiology Dashboard & View", "View radiology dashboard KPIs, modality matrix, and imaging orders"),
            new PermSeed("RAD_WORKBENCH", "RADIOLOGY", "Radiology Scheduling & Scan Acquisition", "Create radiology orders, schedule scans, record contrast/safety checks, and complete acquisition"),
            new PermSeed("RAD_VERIFY", "RADIOLOGY", "Radiology Reporting & Verification", "Draft, authorize, and verify final radiology reports and critical finding alerts"),
            new PermSeed("RAD_MASTERS", "RADIOLOGY", "Radiology Masters Setup", "Configure radiology modalities, imaging studies/tariffs, and report templates"),
            new PermSeed("RAD_REPORTS", "REPORTS", "Radiology Analytics & Registers", "View and export OP/IP radiology registers, modality analytics, and verified reports"),
            new PermSeed("MRD_VIEW", "MRD", "MRD Dashboard & File View", "View MRD dashboard, case file index, rack locations, and digital dossiers"),
            new PermSeed("MRD_FILES", "MRD", "MRD File Receipt, Deficiency & Movement", "Receive discharged charts, audit NABH deficiencies, assign racks, and log file check-out/return"),
            new PermSeed("MRD_CODING", "MRD", "MRD ICD-10 Clinical Coding", "Assign and verify ICD-10 diagnoses and procedure codes"),
            new PermSeed("MRD_STATUTORY", "MRD", "MRD Statutory Registers & ROI", "Manage MLC register, Birth & Death/MCCD registers, and record release certificates"),
            new PermSeed("MRD_MASTERS", "MRD", "MRD Masters Setup", "Manage storage racks, deficiency checklist templates, and ICD-10 master"),
            new PermSeed("MRD_REPORTS", "REPORTS", "MRD Statutory & NABH Analytics", "View and export ALOS, BOR, morbidity, mortality, and deficiency TAT reports"),
            new PermSeed("OT_VIEW", "OT", "OT Dashboard & Live Board", "View Operation Theater live board, schedules, and surgery statuses"),
            new PermSeed("OT_SCHEDULE", "OT", "OT Surgery Requisition & Scheduling", "Create surgery requisitions, book/reschedule/cancel OT slots, and post OT billing"),
            new PermSeed("OT_PREOP_PAC", "OT", "OT Pre-Anesthetic Checkup & Clearances", "Record PAC fitness assessments, consents, and pre-op ward clearances"),
            new PermSeed("OT_INTRAOP_NURSE", "OT", "OT Intra-Op Nursing & WHO Checklist", "Manage WHO Surgical Safety Checklist, counts, OT room status, and consumables/implants"),
            new PermSeed("OT_SURGEON_NOTES", "OT", "OT Surgeon Operative Notes", "Document and sign operative notes and post-op instructions"),
            new PermSeed("OT_ANESTHESIA", "OT", "OT Anesthesia & PACU Recovery", "Record intra-op anesthesia flowsheet, vitals timeline, and PACU Aldrete discharge"),
            new PermSeed("OT_MASTERS", "OT", "OT Masters Setup", "Configure OT rooms, surgery/package tariffs, and equipment/CSSD trays"),
            new PermSeed("OT_REPORTS", "REPORTS", "OT Registers & NABH Analytics", "View and export OT surgery registers, implant logs, and NABH KPIs"),
            new PermSeed("STORE_VIEW", "STORE", "Central Store Dashboard & Stock View", "View Central Store dashboard, Total Hospital Stock, and Ward-wise balances"),
            new PermSeed("STORE_MASTER", "STORE", "Central Store Masters & Par Levels", "Manage store locations, unified item catalogue, and ward par levels"),
            new PermSeed("STORE_PROCUREMENT", "STORE", "Central Store PO & GRN Procurement", "Create vendor purchase orders and receive GRN stock into Central Store"),
            new PermSeed("STORE_ISSUE", "STORE", "Central Store Indent Approval & Issue", "Approve ward indents, dispatch FEFO batches, adjust stock, and accept returns"),
            new PermSeed("STORE_INDENT", "STORE", "Ward/Dept Store Indent & Receipt", "Raise ward/dept replenishment indents, confirm delivery receipt, and log consumption"),
            new PermSeed("STORE_REPORTS", "REPORTS", "Central Store Reports & Valuation", "View and export stock ledger, expiry, ward consumption cost, and ABC analytics"),
            new PermSeed("REPORT_PATIENT_SOURCE", "REPORTS", "Patient List Source", "Filter Actual vs System patient source across all reports"),
            new PermSeed("ADMIN_MASTER", "ADMIN", "Hospital Setup Masters", "Manage OP specializations, IP wards/beds, address masters"),
            new PermSeed("ADMIN_USERS", "ADMIN", "User & Role Security Management", "Create staff users, manage roles/permissions, view login audits")
        );

        Map<String, AppPermission> map = new HashMap<>();
        for (PermSeed seed : seeds) {
            AppPermission p = permissionRepository.findByCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    AppPermission np = new AppPermission();
                    np.setCode(seed.code());
                    np.setModule(seed.module());
                    np.setName(seed.name());
                    np.setDescription(seed.desc());
                    np.setActive(true);
                    return permissionRepository.save(np);
                });
            map.put(seed.code(), p);
        }
        return map;
    }

    private Map<String, AppRole> seedRoles(Map<String, AppPermission> perms) {
        record RoleSeed(String code, String name, String desc, Set<String> permCodes) {}
        List<RoleSeed> seeds = List.of(
            new RoleSeed(
                "ADMIN",
                "Hospital Administrator",
                "Full system access across all clinical, billing, lab, reporting, and security modules",
                perms.keySet()
            ),
            new RoleSeed(
                "OP_DESK",
                "OP Front Desk Executive",
                "OP registrations, patient search, OP billing counter, and OP reports",
                Set.of("OP_REG", "OP_REPORTS", "BILLING_OP")
            ),
            new RoleSeed(
                "IP_DESK",
                "IP Admission Desk",
                "IP admissions, bed transfers, bed status, discharge summary, diet/services, IP billing ledger, and IP reports",
                Set.of("OP_REG", "IP_ADMIT", "IP_DISCHARGE_SUMMARY", "IP_DIET_SERVICES", "IP_REPORTS", "BILLING_IP")
            ),
            new RoleSeed(
                "BILLING_CLERK",
                "Billing & Cashier Executive",
                "OP & IP billing counters, service tariffs, and billing reports",
                Set.of("OP_REG", "IP_ADMIT", "BILLING_OP", "BILLING_IP", "BILLING_TARIFF", "BILLING_REPORTS")
            ),
            new RoleSeed(
                "LAB_TECH",
                "Laboratory Technician",
                "Sample collection, test processing, result entry, and lab reports",
                Set.of("LAB_WORKBENCH", "LAB_REPORTS")
            ),
            new RoleSeed(
                "PATHOLOGIST",
                "Consultant Pathologist",
                "Full central lab access including result verification, master setup, and blood centre verification",
                Set.of("LAB_WORKBENCH", "LAB_VERIFY", "LAB_MASTERS", "LAB_REPORTS", "BB_VIEW", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_REPORTS")
            ),
            new RoleSeed(
                "DOCTOR",
                "Consultant Doctor",
                "Doctor Workbench, OP clinical consultations, IP daily rounds, CPOE orders, discharge summaries, lab/radiology reports, and blood requests",
                Set.of(
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS",
                    "OP_VIEW", "OP_REPORTS", "IP_VIEW", "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES",
                    "NURSING_VIEW", "IP_REPORTS", "LAB_REPORTS", "BILLING_REPORTS",
                    "BB_VIEW", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "BB_REPORTS",
                    "RAD_VIEW", "RAD_REPORTS"
                )
            ),
            new RoleSeed(
                "NURSE",
                "Staff Nurse",
                "Nursing Station dashboard, care plans & tasks, MAR, vitals monitoring, blood transfusion monitoring, diet sheets, and shift handovers",
                Set.of("NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS", "IP_VIEW", "IP_DIET_SERVICES", "OP_VIEW", "BB_VIEW", "BB_TRANSFUSION_NURSE", "BB_CROSSMATCH_ISSUE")
            ),
            new RoleSeed(
                "PHARMACIST",
                "Pharmacist",
                "Central Pharmacy masters, GRN stock inventory, OP/Walk-in dispensing, IP MAR issues, returns, and reports",
                Set.of("PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS", "OP_VIEW", "IP_VIEW")
            ),
            new RoleSeed(
                "BLOOD_BANK_TECH",
                "Blood Centre Officer & Technician",
                "Full Blood Centre operations: donors, collection, TTI lab screening, components, inventory, crossmatch, issue, returns, and reports",
                Set.of("BB_VIEW", "BB_DONOR_COLLECTION", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "BB_REPORTS", "OP_VIEW", "IP_VIEW")
            ),
            new RoleSeed(
                "RADIOLOGY_TECH",
                "Radiology Technician",
                "Radiology dashboard, scan scheduling, contrast/safety checks, scan acquisition, and imaging reports",
                Set.of("RAD_VIEW", "RAD_WORKBENCH", "RAD_REPORTS", "OP_VIEW", "IP_VIEW")
            ),
            new RoleSeed(
                "RADIOLOGIST",
                "Consultant Radiologist",
                "Full radiology access including reporting, verification, critical alerts, masters, and analytics",
                Set.of("RAD_VIEW", "RAD_WORKBENCH", "RAD_VERIFY", "RAD_MASTERS", "RAD_REPORTS", "OP_VIEW", "IP_VIEW")
            ),
            new RoleSeed(
                "MRD_OFFICER",
                "Medical Records Officer",
                "Full Medical Records Department access: file receipt, rack archival, deficiency audit, file movement, ICD-10 coding, MLC/Birth/Death registers, ROI certificates, and NABH reports",
                Set.of("MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_MASTERS", "MRD_REPORTS", "OP_VIEW", "IP_VIEW")
            ),
            new RoleSeed(
                "OT_NURSE",
                "OT & PACU Nurse",
                "Operation Theater scheduling, pre-op clearance, WHO Surgical Safety Checklist, sponge/instrument counts, consumables, and PACU recovery",
                Set.of("OT_VIEW", "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_REPORTS", "OP_VIEW", "IP_VIEW", "NURSING_VIEW", "PHARMACY_DISPENSE")
            ),
            new RoleSeed(
                "ANESTHETIST",
                "Consultant Anesthetist",
                "Pre-anesthetic checkup (PAC), WHO Safety Checklist, intra-op anesthesia records, and PACU recovery clearance",
                Set.of("OT_VIEW", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_ANESTHESIA", "OT_REPORTS", "OP_VIEW", "IP_VIEW", "DOCTOR_WORKBENCH")
            ),
            new RoleSeed(
                "STORE_MANAGER",
                "Central Store Manager",
                "Full Central Store control: masters, PO/GRN procurement, indent approval, FEFO issues, ward par levels, and valuation reports",
                Set.of("STORE_VIEW", "STORE_MASTER", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT", "STORE_REPORTS", "PHARMACY_MASTER", "IP_VIEW")
            ),
            new RoleSeed(
                "STORE_KEEPER",
                "Central Store Keeper",
                "Day-to-day GRN receipt, FEFO indent dispatch, inter-store transfers, and stock adjustments",
                Set.of("STORE_VIEW", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT", "STORE_REPORTS", "IP_VIEW")
            )
        );

        Map<String, AppRole> map = new HashMap<>();
        for (RoleSeed seed : seeds) {
            AppRole role = roleRepository.findByCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    AppRole r = new AppRole();
                    r.setCode(seed.code());
                    r.setName(seed.name());
                    r.setDescription(seed.desc());
                    r.setActive(true);
                    Set<AppPermission> assigned = new HashSet<>();
                    for (String pc : seed.permCodes()) {
                        AppPermission perm = perms.get(pc);
                        if (perm != null) assigned.add(perm);
                    }
                    r.setPermissions(assigned);
                    return roleRepository.save(r);
                });
            map.put(seed.code(), role);
        }

        syncRolePermissions(map.get("ADMIN"), perms, List.of(
            "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS",
            "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES",
            "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS",
            "PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS",
            "BB_VIEW", "BB_DONOR_COLLECTION", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "BB_REPORTS",
            "RAD_VIEW", "RAD_WORKBENCH", "RAD_VERIFY", "RAD_MASTERS", "RAD_REPORTS",
            "MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_MASTERS", "MRD_REPORTS",
            "OT_VIEW", "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_SURGEON_NOTES", "OT_ANESTHESIA", "OT_MASTERS", "OT_REPORTS",
            "STORE_VIEW", "STORE_MASTER", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT", "STORE_REPORTS"
        ));
        syncRolePermissions(map.get("PATHOLOGIST"), perms, List.of("BB_VIEW", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_REPORTS"));
        syncRolePermissions(map.get("DOCTOR"), perms, List.of(
            "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS",
            "BB_VIEW", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "BB_REPORTS", "RAD_VIEW", "RAD_REPORTS",
            "MRD_VIEW", "MRD_REPORTS",
            "OT_VIEW", "OT_SCHEDULE", "OT_SURGEON_NOTES", "OT_REPORTS"
        ));
        syncRolePermissions(map.get("NURSE"), perms, List.of("BB_VIEW", "BB_TRANSFUSION_NURSE", "BB_CROSSMATCH_ISSUE", "RAD_VIEW", "OT_VIEW", "OT_PREOP_PAC", "STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("PHARMACIST"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("LAB_TECH"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("OT_NURSE"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("RADIOLOGY_TECH"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("RADIOLOGIST"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("MRD_OFFICER"), perms, List.of("STORE_INDENT", "STORE_VIEW"));
        syncRolePermissions(map.get("IP_DESK"), perms, List.of("OT_VIEW", "OT_SCHEDULE"));
        syncRolePermissions(map.get("BILLING_CLERK"), perms, List.of("OT_VIEW"));
        return map;
    }

    private void syncRolePermissions(AppRole role, Map<String, AppPermission> perms, List<String> syncCodes) {
        if (role == null) return;
        boolean changed = false;
        for (String code : syncCodes) {
            AppPermission perm = perms.get(code);
            if (perm != null && role.getPermissions().stream().noneMatch(p -> code.equalsIgnoreCase(p.getCode()))) {
                role.getPermissions().add(perm);
                changed = true;
            }
        }
        if (changed) {
            roleRepository.save(role);
        }
    }

    private void seedUsers(Map<String, AppRole> roles) {
        record UserSeed(
            String empCode, String username, String password, String fullName,
            String designation, String department, String roleCode
        ) {}
        List<UserSeed> seeds = List.of(
            new UserSeed("EMP-001", "admin", "Admin@123", "Hospital Administrator", "Chief Administrator", "Administration", "ADMIN"),
            new UserSeed("EMP-002", "opdesk", "OpDesk@123", "Kavya OP Desk", "Front Desk Executive", "Outpatient", "OP_DESK"),
            new UserSeed("EMP-003", "ipdesk", "IpDesk@123", "Suresh IP Coordinator", "IP Admission Officer", "Inpatient", "IP_DESK"),
            new UserSeed("EMP-004", "billing", "Billing@123", "Ramesh Billing", "Billing Executive", "Billing", "BILLING_CLERK"),
            new UserSeed("EMP-005", "labtech", "LabTech@123", "Anitha Lab Tech", "Senior Lab Technician", "Central Laboratory", "LAB_TECH"),
            new UserSeed("EMP-006", "pathologist", "Patho@123", "Dr. Meera Pathologist", "Consultant Pathologist", "Central Laboratory", "PATHOLOGIST"),
            new UserSeed("EMP-007", "doctor", "Doctor@123", "Dr. Arjun Consultant", "Consultant Physician", "General Medicine", "DOCTOR"),
            new UserSeed("EMP-008", "nurse", "Nurse@123", "Priya Staff Nurse", "Senior Nursing Officer", "Nursing Station", "NURSE"),
            new UserSeed("EMP-009", "pharmacist", "Pharmacist@123", "Kavya Pharmacist", "Chief Pharmacist", "Central Pharmacy", "PHARMACIST"),
            new UserSeed("EMP-010", "bloodbank", "Blood@123", "Karthik Blood Centre Officer", "Blood Centre Officer", "Blood Centre", "BLOOD_BANK_TECH"),
            new UserSeed("EMP-011", "mrd", "Mrd@123", "Ananya MRD Officer", "Medical Records Officer", "Medical Records (MRD)", "MRD_OFFICER"),
            new UserSeed("EMP-012", "otnurse", "OtNurse@123", "Lakshmi OT Nurse", "Senior OT Scrub Nurse", "Operation Theater", "OT_NURSE"),
            new UserSeed("EMP-013", "anesthetist", "Anesth@123", "Dr. Vikram Anesthetist", "Consultant Anesthetist", "Anesthesiology", "ANESTHETIST"),
            new UserSeed("EMP-014", "storemgr", "StoreMgr@123", "Prakash Store Manager", "Central Store Manager", "Central Stores", "STORE_MANAGER"),
            new UserSeed("EMP-015", "storekeeper", "StoreKeep@123", "Naveen Store Keeper", "Central Store Keeper", "Central Stores", "STORE_KEEPER")
        );

        for (UserSeed seed : seeds) {
            if (userRepository.existsByUsernameIgnoreCase(seed.username())) continue;
            AppRole role = roles.get(seed.roleCode());
            if (role == null) continue;
            String empCode = resolveAvailableEmployeeCode(seed.empCode());
            AppUser u = new AppUser();
            u.setEmployeeCode(empCode);
            u.setUsername(seed.username());
            u.setPasswordHash(passwordEncoder.encode(seed.password()));
            u.setFullName(seed.fullName());
            u.setDesignation(seed.designation());
            u.setDepartment(seed.department());
            u.setRole(role);
            u.setActive(true);
            u.setLocked(false);
            u.setMustChangePassword(true);
            userRepository.save(u);
        }
    }

    private String resolveAvailableEmployeeCode(String preferredCode) {
        if (preferredCode != null && !userRepository.existsByEmployeeCodeIgnoreCase(preferredCode)) {
            return preferredCode;
        }
        int seq = 8;
        String candidate = String.format("EMP-%03d", seq);
        while (userRepository.existsByEmployeeCodeIgnoreCase(candidate)) {
            seq++;
            candidate = String.format("EMP-%03d", seq);
        }
        return candidate;
    }
}
