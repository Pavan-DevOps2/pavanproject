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

    public AuthSeedService(
        AppPermissionRepository permissionRepository,
        AppRoleRepository roleRepository,
        AppUserRepository userRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    @Transactional
    public void seedAuthDefaults() {
        Map<String, AppPermission> perms = seedPermissions();
        Map<String, AppRole> roles = seedRoles(perms);
        seedUsers(roles);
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
                "Full central lab access including result verification and master setup",
                Set.of("LAB_WORKBENCH", "LAB_VERIFY", "LAB_MASTERS", "LAB_REPORTS")
            ),
            new RoleSeed(
                "DOCTOR",
                "Consultant Doctor",
                "View clinical registrations, admissions, daily rounds, discharge summaries, lab reports, and analytics",
                Set.of("OP_VIEW", "OP_REPORTS", "IP_VIEW", "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES", "NURSING_VIEW", "IP_REPORTS", "LAB_REPORTS", "BILLING_REPORTS")
            ),
            new RoleSeed(
                "NURSE",
                "Staff Nurse",
                "Nursing Station dashboard, care plans & tasks, MAR, vitals monitoring, diet sheets, and shift handovers",
                Set.of("NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS", "IP_VIEW", "IP_DIET_SERVICES", "OP_VIEW")
            ),
            new RoleSeed(
                "PHARMACIST",
                "Pharmacist",
                "Central Pharmacy masters, GRN stock inventory, OP/Walk-in dispensing, IP MAR issues, returns, and reports",
                Set.of("PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS", "OP_VIEW", "IP_VIEW")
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

        AppRole existingAdmin = map.get("ADMIN");
        if (existingAdmin != null) {
            List<String> syncCodes = List.of(
                "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES",
                "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS",
                "PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS"
            );
            boolean changed = false;
            for (String code : syncCodes) {
                AppPermission perm = perms.get(code);
                if (perm != null && existingAdmin.getPermissions().stream().noneMatch(p -> code.equalsIgnoreCase(p.getCode()))) {
                    existingAdmin.getPermissions().add(perm);
                    changed = true;
                }
            }
            if (changed) {
                roleRepository.save(existingAdmin);
            }
        }
        return map;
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
            new UserSeed("EMP-009", "pharmacist", "Pharmacist@123", "Kavya Pharmacist", "Chief Pharmacist", "Central Pharmacy", "PHARMACIST")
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
            u.setMustChangePassword(false);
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
