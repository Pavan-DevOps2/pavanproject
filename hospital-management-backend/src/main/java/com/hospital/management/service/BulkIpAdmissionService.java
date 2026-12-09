package com.hospital.management.service;

import com.hospital.management.dto.BulkIpGenerationRequest;
import com.hospital.management.dto.BulkIpGenerationResponse;
import com.hospital.management.dto.BulkIpSummaryResponse;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.WardBedRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class BulkIpAdmissionService {
    private static final Map<String, List<String>> DOCTORS_BY_DEPARTMENT = Map.of(
        "General Medicine", List.of("Dr. Ramesh Kumar", "Dr. Anitha Rao"),
        "Cardiology", List.of("Dr. Suresh Reddy", "Dr. Meera Shah"),
        "Orthopedics", List.of("Dr. Kiran Kumar", "Dr. Divya"),
        "Pediatrics", List.of("Dr. Lakshmi", "Dr. Arun")
    );

    private record AdmissionSlot(String department, String gender, Long modelCaseSheetId) {}

    private final OpConsultationRepository consultationRepository;
    private final IpAdmissionRepository admissionRepository;
    private final IpDepartmentRepository departmentRepository;
    private final IpWardRepository wardRepository;
    private final WardBedRepository wardBedRepository;
    private final IpAdmissionService ipAdmissionService;
    private OpDepartmentRepository opDepartmentRepository;
    private ModelCaseSheetExecutionService modelCaseSheetExecutionService;
    private ClinicalModelCaseSheetRepository modelCaseSheetRepository;

    public BulkIpAdmissionService(
        OpConsultationRepository consultationRepository,
        IpAdmissionRepository admissionRepository,
        IpDepartmentRepository departmentRepository,
        IpWardRepository wardRepository,
        WardBedRepository wardBedRepository,
        IpAdmissionService ipAdmissionService
    ) {
        this.consultationRepository = consultationRepository;
        this.admissionRepository = admissionRepository;
        this.departmentRepository = departmentRepository;
        this.wardRepository = wardRepository;
        this.wardBedRepository = wardBedRepository;
        this.ipAdmissionService = ipAdmissionService;
    }

    @Autowired(required = false)
    public void setOpDepartmentRepository(OpDepartmentRepository opDepartmentRepository) {
        this.opDepartmentRepository = opDepartmentRepository;
    }

    @Autowired(required = false)
    public void setModelCaseSheetExecutionService(ModelCaseSheetExecutionService modelCaseSheetExecutionService) {
        this.modelCaseSheetExecutionService = modelCaseSheetExecutionService;
    }

    @Autowired(required = false)
    public void setModelCaseSheetRepository(ClinicalModelCaseSheetRepository modelCaseSheetRepository) {
        this.modelCaseSheetRepository = modelCaseSheetRepository;
    }

    @Transactional(readOnly = true)
    public BulkIpSummaryResponse getSummary() {
        return getSummary(true, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public BulkIpSummaryResponse getSummary(boolean todayOnly) {
        return getSummary(todayOnly, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public BulkIpSummaryResponse getSummary(boolean todayOnly, LocalDate targetDate) {
        List<OpConsultation> eligible = getEligibleBulkOpConsultations(todayOnly, targetDate);
        long totalMale = eligible.stream().filter(c -> isGender(c.getPatient(), "Male")).count();
        long totalFemale = eligible.stream().filter(c -> isGender(c.getPatient(), "Female")).count();

        Map<String, String> wardToDept = buildWardToDepartmentMap();
        List<String> activeSpecNames = collectActiveDepartmentOrSpecializationNames();
        Set<String> activeDeptNames = activeSpecNames.stream()
            .map(String::toLowerCase)
            .collect(java.util.stream.Collectors.toSet());

        List<WardBed> availableBeds = wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc().stream()
            .filter(b -> "AVAILABLE".equalsIgnoreCase(b.getStatus()))
            .filter(b -> activeDeptNames.contains(wardToDept.getOrDefault(b.getWardName(), "").toLowerCase()))
            .toList();

        List<BulkIpSummaryResponse.DepartmentAvailability> deptList = activeSpecNames.stream()
            .map(deptName -> {
                long opMale = eligible.stream()
                    .filter(c -> deptName.equalsIgnoreCase(c.getSpecialization()) && isGender(c.getPatient(), "Male"))
                    .count();
                long opFemale = eligible.stream()
                    .filter(c -> deptName.equalsIgnoreCase(c.getSpecialization()) && isGender(c.getPatient(), "Female"))
                    .count();

                List<WardBed> deptBeds = availableBeds.stream()
                    .filter(b -> deptName.equalsIgnoreCase(wardToDept.getOrDefault(b.getWardName(), "")))
                    .toList();

                long maleBeds = deptBeds.stream()
                    .filter(b -> isWardCompatibleWithGender(b.getWardName(), "Male"))
                    .count();
                long femaleBeds = deptBeds.stream()
                    .filter(b -> isWardCompatibleWithGender(b.getWardName(), "Female"))
                    .count();

                return new BulkIpSummaryResponse.DepartmentAvailability(
                    deptName, opMale, opFemale, maleBeds, femaleBeds, deptBeds.size()
                );
            })
            .toList();

        return new BulkIpSummaryResponse(totalMale, totalFemale, availableBeds.size(), deptList);
    }

    private List<String> collectActiveDepartmentOrSpecializationNames() {
        if (opDepartmentRepository != null) {
            return opDepartmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(OpDepartment::getName)
                .toList();
        }
        return departmentRepository.findAllByOrderByNameAsc().stream()
            .filter(IpDepartment::isActive)
            .map(IpDepartment::getName)
            .toList();
    }

    @Transactional
    public synchronized BulkIpGenerationResponse generate(BulkIpGenerationRequest request) {
        return generate(request, true);
    }

    @Transactional
    public synchronized BulkIpGenerationResponse generate(BulkIpGenerationRequest request, boolean todayOnly) {
        int requestedTotal = request.items().stream()
            .mapToInt(item -> item.maleCount() + item.femaleCount())
            .sum();
        if (requestedTotal <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter at least 1 Male or Female count for any department"
            );
        }

        LocalDateTime targetDateTime = request.admitDateTime() != null
            ? request.admitDateTime()
            : LocalDateTime.now();
        if (request.admitDateTime() != null
            && request.admitDateTime().isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Admission Date & Time cannot be in the future"
            );
        }
        LocalDate targetDate = targetDateTime.toLocalDate();

        List<OpConsultation> eligible = new ArrayList<>(getEligibleBulkOpConsultations(todayOnly, targetDate));
        Random rng = ThreadLocalRandom.current();
        Collections.shuffle(eligible, rng);

        Map<String, String> wardToDept = buildWardToDepartmentMap();
        List<WardBed> availableBeds = new ArrayList<>(
            wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc().stream()
                .filter(b -> "AVAILABLE".equalsIgnoreCase(b.getStatus()))
                .toList()
        );
        Collections.shuffle(availableBeds, rng);

        List<AdmissionSlot> slots = new ArrayList<>(requestedTotal);
        for (BulkIpGenerationRequest.DepartmentGenderCount item : request.items()) {
            String dept = item.department().trim();
            if (item.maleCount() + item.femaleCount() > 0) {
                if (opDepartmentRepository != null) {
                    opDepartmentRepository.findByNameIgnoreCase(dept).ifPresent(d -> {
                        if (!d.isActive()) {
                            throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Specialization '" + d.getName() + "' is disabled"
                            );
                        }
                    });
                } else {
                    departmentRepository.findByNameIgnoreCase(dept).ifPresent(d -> {
                        if (!d.isActive()) {
                            throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Department '" + d.getName() + "' is disabled"
                            );
                        }
                    });
                }
            }
            for (int i = 0; i < item.maleCount(); i++) {
                slots.add(new AdmissionSlot(dept, "Male", item.modelCaseSheetId()));
            }
            for (int i = 0; i < item.femaleCount(); i++) {
                slots.add(new AdmissionSlot(dept, "Female", item.modelCaseSheetId()));
            }
        }
        Collections.shuffle(slots, rng);

        Set<Long> usedPatientIds = new HashSet<>();
        Set<Long> usedBedIds = new HashSet<>();
        List<IpAdmissionResponse> admittedList = new ArrayList<>(requestedTotal);
        int totalMale = 0;
        int totalFemale = 0;

        for (AdmissionSlot slot : slots) {
            String dept = slot.department();
            String gender = slot.gender();
            boolean pediatric = "Pediatrics".equalsIgnoreCase(dept);

            OpConsultation chosenOp = pickEligibleBulkOp(eligible, usedPatientIds, dept, gender, pediatric);
            if (chosenOp == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Not enough eligible Bulk OP " + gender + " patients available for department '" + dept + "'"
                        + (pediatric ? " (age up to 14 years)" : "")
                        + ". Register more Bulk OP patients first."
                );
            }

            WardBed chosenBed = pickAvailableBed(availableBeds, wardToDept, usedBedIds, dept, gender);
            if (chosenBed == null) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Not enough available beds in department '" + dept + "' for " + gender
                        + " admission. Please add wards and bed numbers in IP Management first."
                );
            }

            Patient patient = chosenOp.getPatient();
            String ipid = ipAdmissionService.generateNextIpid(targetDate);
            String doctor = dept.equalsIgnoreCase(chosenOp.getSpecialization()) && chosenOp.getDoctor() != null
                ? chosenOp.getDoctor()
                : pickDoctor(dept, rng);

            IpAdmission admission = new IpAdmission();
            admission.setIpid(ipid);
            admission.setPatient(patient);
            admission.setOpid(chosenOp.getOpid());
            admission.setPmrn(patient.getPmrn());
            admission.setAdmitDateTime(targetDateTime);
            admission.setCreatedAt(targetDateTime);
            admission.setStatus("ADMITTED");
            admission.setDataSource("SYSTEM");
            admission.setUnitName(chosenOp.getUnitName() != null ? chosenOp.getUnitName() : "Unit 1");
            admission.setSpecialization(dept);
            admission.setSubDepartment(dept);
            admission.setDoctor(doctor);
            admission.setPatientType(chosenOp.getPatientType() != null ? chosenOp.getPatientType() : "General");
            admission.setAdmissionType(
                pediatric && patient.getAge() != null && patient.getAge() == 0 ? "NEWBORN" : "NORMAL"
            );
            admission.setFeeType(chosenOp.getFeeType() != null ? chosenOp.getFeeType().toUpperCase() : "CASH");
            admission.setBedType(chosenBed.getBedType());
            admission.setWardName(chosenBed.getWardName());
            admission.setBedNumber(chosenBed.getBedNumber());

            admission.setFatherName(patient.getFatherName());
            admission.setNationality("Indian");
            admission.setMobileNumber(patient.getMobileNumber());
            admission.setAddress(patient.getAddress());
            admission.setArea(patient.getArea());
            admission.setCity(patient.getCity());
            admission.setState(patient.getState());
            admission.setCountry(patient.getCountry());
            admission.setRemarks("Bulk IP Admission from OP " + chosenOp.getOpid());

            IpAdmission saved = admissionRepository.save(admission);
            chosenBed.setStatus("OCCUPIED");
            chosenBed.setCurrentIpid(saved.getIpid());
            wardBedRepository.save(chosenBed);

            if (modelCaseSheetExecutionService != null) {
                if (slot.modelCaseSheetId() != null && modelCaseSheetRepository != null) {
                    ClinicalModelCaseSheet explicitSheet = modelCaseSheetRepository.findById(slot.modelCaseSheetId())
                        .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Model case sheet not found: " + slot.modelCaseSheetId()
                        ));
                    modelCaseSheetExecutionService.applyOnAdmission(saved, explicitSheet);
                } else {
                    modelCaseSheetExecutionService
                        .findMatchingCaseSheet(dept, gender, patient.getAge())
                        .ifPresent(sheet -> modelCaseSheetExecutionService.applyOnAdmission(saved, sheet));
                }
            }

            usedPatientIds.add(patient.getId());
            usedBedIds.add(chosenBed.getId());
            admittedList.add(IpAdmissionResponse.from(saved));

            if ("Male".equalsIgnoreCase(gender)) {
                totalMale++;
            } else {
                totalFemale++;
            }
        }

        return new BulkIpGenerationResponse(
            admittedList.size(),
            totalMale,
            totalFemale,
            "SYSTEM",
            admittedList
        );
    }

    private List<OpConsultation> getEligibleBulkOpConsultations(boolean todayOnly, LocalDate targetDate) {
        Set<Long> activeAdmittedPatientIds = new HashSet<>();
        for (IpAdmission active : admissionRepository.findByStatus("ADMITTED")) {
            activeAdmittedPatientIds.add(active.getPatient().getId());
        }

        LocalDate filterDate = targetDate != null ? targetDate : LocalDate.now();
        Map<Long, OpConsultation> latestByPatient = new LinkedHashMap<>();
        for (OpConsultation c : consultationRepository.findByDataSourceWithPatient("SYSTEM")) {
            if (todayOnly && !filterDate.equals(c.getRegistrationDate())) {
                continue;
            }
            Long patientId = c.getPatient().getId();
            if (!activeAdmittedPatientIds.contains(patientId)) {
                latestByPatient.putIfAbsent(patientId, c);
            }
        }
        return new ArrayList<>(latestByPatient.values());
    }

    private OpConsultation pickEligibleBulkOp(
        List<OpConsultation> eligible,
        Set<Long> usedPatientIds,
        String dept,
        String gender,
        boolean pediatric
    ) {
        OpConsultation fallback = null;
        for (OpConsultation c : eligible) {
            Patient p = c.getPatient();
            if (usedPatientIds.contains(p.getId()) || !isGender(p, gender)) {
                continue;
            }
            if (pediatric && (p.getAge() == null || p.getAge() > 14)) {
                continue;
            }
            if (dept.equalsIgnoreCase(c.getSpecialization())) {
                return c;
            }
            if (fallback == null) {
                fallback = c;
            }
        }
        return fallback;
    }

    private WardBed pickAvailableBed(
        List<WardBed> availableBeds,
        Map<String, String> wardToDept,
        Set<Long> usedBedIds,
        String dept,
        String gender
    ) {
        WardBed neutralMatch = null;
        WardBed anyDeptMatch = null;

        for (WardBed b : availableBeds) {
            if (usedBedIds.contains(b.getId())) {
                continue;
            }
            String bedDept = wardToDept.getOrDefault(b.getWardName(), "");
            if (!dept.equalsIgnoreCase(bedDept)) {
                continue;
            }
            String upperWard = b.getWardName().toUpperCase();
            boolean hasFemaleTag = upperWard.contains("FEMALE");
            boolean hasMaleTag = !hasFemaleTag && upperWard.contains("MALE");

            if (("Male".equalsIgnoreCase(gender) && hasMaleTag)
                || ("Female".equalsIgnoreCase(gender) && hasFemaleTag)) {
                return b;
            }
            if (!hasMaleTag && !hasFemaleTag && neutralMatch == null) {
                neutralMatch = b;
            }
            if (anyDeptMatch == null) {
                anyDeptMatch = b;
            }
        }
        return neutralMatch != null ? neutralMatch : anyDeptMatch;
    }

    private Map<String, String> buildWardToDepartmentMap() {
        Map<String, String> map = new HashMap<>();
        for (IpWard w : wardRepository.findAllByOrderByWardNameAsc()) {
            if (w.isActive()) {
                map.put(w.getWardName(), w.getDepartmentName());
            }
        }
        return map;
    }

    private boolean isWardCompatibleWithGender(String wardName, String gender) {
        String upper = wardName.toUpperCase();
        boolean hasFemaleTag = upper.contains("FEMALE");
        boolean hasMaleTag = !hasFemaleTag && upper.contains("MALE");
        if ("Male".equalsIgnoreCase(gender)) {
            return !hasFemaleTag;
        }
        return !hasMaleTag;
    }

    private boolean isGender(Patient p, String expected) {
        return p.getGender() != null && p.getGender().trim().equalsIgnoreCase(expected);
    }

    private String pickDoctor(String dept, Random rng) {
        List<String> docs = DOCTORS_BY_DEPARTMENT.get(dept);
        if (docs == null || docs.isEmpty()) {
            return "Dr. On Duty";
        }
        return docs.get(rng.nextInt(docs.size()));
    }
}
