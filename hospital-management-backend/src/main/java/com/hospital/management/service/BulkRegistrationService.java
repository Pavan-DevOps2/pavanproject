package com.hospital.management.service;

import com.hospital.management.dto.BulkGenerationRequest;
import com.hospital.management.dto.BulkGenerationResponse;
import com.hospital.management.dto.BulkPoolSummaryResponse;
import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.dto.ReportItemResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.BulkPatientPool;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.BulkPatientPoolRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class BulkRegistrationService {
    private static final int POOL_SIZE = 100;

    private static final String DEFAULT_PATIENT_TYPE = "General";
    private static final String DEFAULT_FEE_TYPE = "Free";
    private static final List<String> UNITS = List.of("Unit 1", "Unit 2", "Unit 3");
    private static final List<String> OLD_CASE_TYPES = List.of("Follow-up", "Review");

    private record GenerationSlot(OpDepartment department, boolean isNew, String gender) {}

    private static final String[] MALE_FIRST_NAMES = {
        "Aarav", "Vivaan", "Aditya", "Karthik", "Rohan", "Siddharth", "Vikram", "Nikhil", "Arjun", "Pranav",
        "Sai", "Harsha", "Mahesh", "Srinivas", "Rajesh", "Varun", "Teja", "Kalyan", "Deepak", "Naveen"
    };
    private static final String[] FEMALE_FIRST_NAMES = {
        "Ananya", "Priya", "Sneha", "Kavya", "Divya", "Lakshmi", "Meghana", "Pooja", "Swathi", "Nandini",
        "Keerthi", "Shreya", "Ramya", "Sravani", "Bhavana", "Harika", "Aishwarya", "Neha", "Pavani", "Sujatha"
    };
    private static final String[] MIDDLE_NAMES = {
        "Kumar", "Rao", "Devi", "Prasad", "Reddy", "Babu", "Sri", "Chandra", "Mohan", ""
    };
    private static final String[] LAST_NAMES = {
        "Sharma", "Reddy", "Rao", "Nair", "Patel", "Verma", "Goud", "Naidu", "Gupta", "Iyer",
        "Choudhary", "Babu", "Varma", "Kulkarni", "Joshi", "Menon", "Das", "Singh", "Bhat", "Murthy"
    };
    private static final String[] FATHER_NAMES = {
        "Venkatesh", "Narasimha", "Subba Rao", "Rama Krishna", "Satyanarayana", "Mohan", "Surya", "Prakash", "Raghava", "Bhaskar"
    };
    private static final String[] MOTHER_NAMES = {
        "Padma", "Vijaya", "Saroja", "Radha", "Annapurna", "Kalyani", "Sridevi", "Madhavi", "Shanti", "Usha"
    };
    private static final String[] RELIGIONS = { "Hindu", "Muslim", "Christian", "Other" };
    private static final String[] AREAS = {
        "Madhapur", "Gachibowli", "Kukatpally", "Banjara Hills", "Jubilee Hills",
        "Ameerpet", "Secunderabad", "Dilsukhnagar", "Begumpet", "Miyapur"
    };
    private static final String[] CITIES = { "Hyderabad", "Warangal", "Karimnagar", "Nizamabad", "Khammam" };
    private static final String[] STREETS = {
        "Main Road", "Temple Street", "Station Road", "Lake View Colony", "Green Park Avenue",
        "MG Road", "Housing Board Colony", "Nehru Nagar", "Gandhi Chowk", "Banjara Lane"
    };

    private final BulkPatientPoolRepository poolRepository;
    private final PatientRepository patientRepository;
    private final OpConsultationRepository consultationRepository;
    private final OpDepartmentRepository opDepartmentRepository;
    private final PatientService patientService;

    public BulkRegistrationService(
        BulkPatientPoolRepository poolRepository,
        PatientRepository patientRepository,
        OpConsultationRepository consultationRepository,
        OpDepartmentRepository opDepartmentRepository,
        PatientService patientService
    ) {
        this.poolRepository = poolRepository;
        this.patientRepository = patientRepository;
        this.consultationRepository = consultationRepository;
        this.opDepartmentRepository = opDepartmentRepository;
        this.patientService = patientService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedPoolIfEmpty() {
        List<BulkPatientPool> existing = poolRepository.findAll();
        if (!existing.isEmpty()) {
            ensureUniquePoolNames(existing);
            return;
        }
        Random rng = new Random(20261201L);
        Set<String> usedNames = new HashSet<>();
        List<BulkPatientPool> batch = new ArrayList<>(POOL_SIZE);
        for (int i = 0; i < POOL_SIZE; i++) {
            boolean female = (i % 2 == 1);
            int age = 4 + rng.nextInt(76);
            String title;
            if (age < 12) {
                title = female ? "Baby" : "Master";
            } else {
                title = female ? (age > 26 ? "Mrs" : "Ms") : "Mr";
            }
            String[] picked = pickUniqueNamePair(female, usedNames, rng);
            String firstName = picked[0];
            String lastName = picked[1];
            String middleName = MIDDLE_NAMES[rng.nextInt(MIDDLE_NAMES.length)];
            String gender = female ? "Female" : "Male";
            LocalDate dob = LocalDate.now().minusYears(age).minusDays(rng.nextInt(360));
            String mobile = String.format("9%09d", 848000000L + i * 137 + rng.nextInt(90));
            String area = AREAS[rng.nextInt(AREAS.length)];
            String city = CITIES[rng.nextInt(CITIES.length)];
            String street = STREETS[rng.nextInt(STREETS.length)];

            BulkPatientPool p = new BulkPatientPool();
            p.setTitle(title);
            p.setFirstName(firstName);
            p.setMiddleName(middleName.isEmpty() ? null : middleName);
            p.setLastName(lastName);
            p.setAge(age);
            p.setGender(gender);
            p.setDateOfBirth(dob);
            p.setFatherName(FATHER_NAMES[rng.nextInt(FATHER_NAMES.length)] + " " + lastName);
            p.setMotherName(MOTHER_NAMES[rng.nextInt(MOTHER_NAMES.length)] + " " + lastName);
            p.setMobileNumber(mobile);
            p.setReligion(RELIGIONS[rng.nextInt(RELIGIONS.length)]);
            p.setAddress("H.No " + (10 + i) + "-" + (1 + rng.nextInt(99)) + ", " + street + ", " + area);
            p.setArea(area);
            p.setCity(city);
            p.setState("Telangana");
            p.setCountry("India");
            p.setRemarks("Pool record #" + (i + 1));
            batch.add(p);
        }
        poolRepository.saveAll(batch);
    }

    private void ensureUniquePoolNames(List<BulkPatientPool> existing) {
        Set<String> seen = new HashSet<>();
        List<BulkPatientPool> duplicates = new ArrayList<>();
        for (BulkPatientPool p : existing) {
            String key = normalizeName(p.getFirstName(), p.getLastName());
            if (!seen.add(key)) {
                duplicates.add(p);
            }
        }
        if (duplicates.isEmpty()) {
            return;
        }
        Random rng = new Random(20261202L);
        for (BulkPatientPool dup : duplicates) {
            boolean female = "Female".equalsIgnoreCase(dup.getGender());
            String[] picked = pickUniqueNamePair(female, seen, rng);
            dup.setFirstName(picked[0]);
            dup.setLastName(picked[1]);
        }
        poolRepository.saveAll(duplicates);
    }

    private String[] pickUniqueNamePair(boolean female, Set<String> usedNames, Random rng) {
        String[] firstPool = female ? FEMALE_FIRST_NAMES : MALE_FIRST_NAMES;
        for (int attempt = 0; attempt < 500; attempt++) {
            String first = firstPool[rng.nextInt(firstPool.length)];
            String last = LAST_NAMES[rng.nextInt(LAST_NAMES.length)];
            if (usedNames.add(normalizeName(first, last))) {
                return new String[]{first, last};
            }
        }
        for (String first : firstPool) {
            for (String last : LAST_NAMES) {
                if (usedNames.add(normalizeName(first, last))) {
                    return new String[]{first, last};
                }
            }
        }
        String fallbackLast = LAST_NAMES[rng.nextInt(LAST_NAMES.length)] + (usedNames.size() + 1);
        String fallbackFirst = firstPool[0];
        usedNames.add(normalizeName(fallbackFirst, fallbackLast));
        return new String[]{fallbackFirst, fallbackLast};
    }

    private String normalizeName(String firstName, String lastName) {
        String f = firstName == null ? "" : firstName.trim().toLowerCase();
        String l = lastName == null ? "" : lastName.trim().toLowerCase();
        return f + "|" + l;
    }

    @Transactional(readOnly = true)
    public BulkPoolSummaryResponse getPoolSummary() {
        return getPoolSummary(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public BulkPoolSummaryResponse getPoolSummary(LocalDate targetDate) {
        List<BulkPatientPool> pool = poolRepository.findAll();
        LocalDate effectiveDate = targetDate != null ? targetDate : LocalDate.now();
        long systemCount = patientRepository.countByDataSourceAndRegistrationDate("SYSTEM", effectiveDate);
        long actualCount = patientRepository.countByDataSourceAndRegistrationDate("ACTUAL", effectiveDate);
        return new BulkPoolSummaryResponse(pool.size(), systemCount, actualCount, pool);
    }

    @Transactional
    public synchronized BulkGenerationResponse generateBulkPatients(BulkGenerationRequest request) {
        int requestedTotal = request.items().stream()
            .mapToInt(BulkGenerationRequest.SpecializationCount::totalCount)
            .sum();
        if (requestedTotal <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter at least 1 Male or Female patient count to generate"
            );
        }

        seedPoolIfEmpty();
        List<BulkPatientPool> pool = new ArrayList<>(poolRepository.findAll());
        Random rng = ThreadLocalRandom.current();
        Collections.shuffle(pool, rng);

        List<Patient> availableOldPatients = new ArrayList<>(
            patientRepository.findByDataSourceOrderByCreatedAtDescIdDesc("SYSTEM", PageRequest.of(0, 300))
        );
        Set<String> takenPatientNames = new HashSet<>();
        for (Patient existing : availableOldPatients) {
            takenPatientNames.add(normalizeName(existing.getFirstName(), existing.getLastName()));
        }
        for (Patient recent : patientRepository.findRecentForBulk(PageRequest.of(0, 300))) {
            takenPatientNames.add(normalizeName(recent.getFirstName(), recent.getLastName()));
        }
        Collections.shuffle(availableOldPatients, rng);

        Set<String> usedNamesInBatch = new HashSet<>();
        Set<Long> usedPatientIdsInBatch = new HashSet<>();

        List<GenerationSlot> slots = new ArrayList<>(requestedTotal);
        for (BulkGenerationRequest.SpecializationCount item : request.items()) {
            if (item.totalCount() <= 0) {
                continue;
            }
            String specName = item.specialization().trim();
            OpDepartment dept = opDepartmentRepository.findByNameIgnoreCase(specName)
                .filter(OpDepartment::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "OP specialization '" + specName + "' is not available in OP_department"
                ));
            for (int i = 0; i < item.newMaleCount(); i++) {
                slots.add(new GenerationSlot(dept, true, "Male"));
            }
            for (int i = 0; i < item.newFemaleCount(); i++) {
                slots.add(new GenerationSlot(dept, true, "Female"));
            }
            for (int i = 0; i < item.oldMaleCount(); i++) {
                slots.add(new GenerationSlot(dept, false, "Male"));
            }
            for (int i = 0; i < item.oldFemaleCount(); i++) {
                slots.add(new GenerationSlot(dept, false, "Female"));
            }
        }
        Collections.shuffle(slots, rng);

        LocalDateTime targetDateTime = request.registrationDateTime() != null
            ? request.registrationDateTime()
            : LocalDateTime.now();
        if (request.registrationDateTime() != null
            && request.registrationDateTime().isAfter(LocalDateTime.now().plusMinutes(1))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Registration Date & Time cannot be in the future"
            );
        }
        LocalDate targetDate = targetDateTime.toLocalDate();
        List<ReportItemResponse> generatedRecords = new ArrayList<>(requestedTotal);
        int totalNew = 0;
        int totalOld = 0;
        int totalMale = 0;
        int totalFemale = 0;

        for (GenerationSlot slot : slots) {
            OpDepartment dept = slot.department();
            String specialization = dept.getName();
            String gender = slot.gender();
            Integer minAge = dept.getMinAge();
            Integer maxAge = dept.getMaxAge();
            String doctor = pickDoctor(dept, rng);
            String patientType = DEFAULT_PATIENT_TYPE;
            String unitName = UNITS.get(rng.nextInt(UNITS.size()));
            String feeType = DEFAULT_FEE_TYPE;

            if (slot.isNew()) {
                BulkPatientPool template = nextUnusedPoolTemplate(
                    pool, takenPatientNames, usedNamesInBatch, minAge, maxAge, gender, rng
                );
                String pmrn = patientService.generateNextPmrn(targetDate);
                String opid = patientService.generateNextOpid(targetDate);

                Patient patient = buildPatientFromPool(
                    template, pmrn, opid, targetDateTime, patientType, specialization, doctor, unitName, feeType, "New"
                );
                Patient savedPatient = patientRepository.save(patient);

                String nameKey = normalizeName(savedPatient.getFirstName(), savedPatient.getLastName());
                usedNamesInBatch.add(nameKey);
                takenPatientNames.add(nameKey);

                OpConsultation consultation = buildConsultation(
                    savedPatient, opid, targetDateTime, patientType, specialization, doctor, unitName, feeType, "New", "NEW"
                );
                OpConsultation savedConsultation = consultationRepository.save(consultation);
                generatedRecords.add(ReportItemResponse.from(savedConsultation));
                totalNew++;
            } else {
                String opid = patientService.generateNextOpid(targetDate);
                String caseType = OLD_CASE_TYPES.get(rng.nextInt(OLD_CASE_TYPES.size()));

                Patient targetPatient = findUnusedOldPatient(
                    availableOldPatients, usedPatientIdsInBatch, usedNamesInBatch, minAge, maxAge, gender
                );

                if (targetPatient == null) {
                    BulkPatientPool template = nextUnusedPoolTemplate(
                        pool, takenPatientNames, usedNamesInBatch, minAge, maxAge, gender, rng
                    );
                    String pmrn = patientService.generateNextPmrn(targetDate);
                    Patient basePatient = buildPatientFromPool(
                        template, pmrn, opid, targetDateTime, patientType, specialization, doctor, unitName, feeType, caseType
                    );
                    targetPatient = patientRepository.save(basePatient);
                }

                String nameKey = normalizeName(targetPatient.getFirstName(), targetPatient.getLastName());
                usedPatientIdsInBatch.add(targetPatient.getId());
                usedNamesInBatch.add(nameKey);
                takenPatientNames.add(nameKey);

                OpConsultation consultation = buildConsultation(
                    targetPatient, opid, targetDateTime, patientType, specialization, doctor, unitName, feeType, caseType, "OLD"
                );
                OpConsultation savedConsultation = consultationRepository.save(consultation);
                generatedRecords.add(ReportItemResponse.from(savedConsultation));
                totalOld++;
            }

            if ("Male".equalsIgnoreCase(gender)) {
                totalMale++;
            } else {
                totalFemale++;
            }
        }

        return new BulkGenerationResponse(
            totalNew + totalOld,
            totalNew,
            totalOld,
            totalMale,
            totalFemale,
            "SYSTEM",
            generatedRecords
        );
    }

    private Patient findUnusedOldPatient(
        List<Patient> availableOldPatients,
        Set<Long> usedPatientIdsInBatch,
        Set<String> usedNamesInBatch,
        Integer minAge,
        Integer maxAge,
        String gender
    ) {
        if (minAge != null || maxAge != null) {
            for (Patient candidate : availableOldPatients) {
                String candidateKey = normalizeName(candidate.getFirstName(), candidate.getLastName());
                if (!usedPatientIdsInBatch.contains(candidate.getId())
                    && !usedNamesInBatch.contains(candidateKey)
                    && gender.equalsIgnoreCase(candidate.getGender())
                    && matchesAgeBounds(candidate.getAge(), minAge, maxAge)) {
                    return candidate;
                }
            }
            return null;
        }
        Patient fallback = null;
        for (Patient candidate : availableOldPatients) {
            String candidateKey = normalizeName(candidate.getFirstName(), candidate.getLastName());
            if (!usedPatientIdsInBatch.contains(candidate.getId())
                && !usedNamesInBatch.contains(candidateKey)
                && gender.equalsIgnoreCase(candidate.getGender())) {
                if (candidate.getAge() == null || candidate.getAge() > 14) {
                    return candidate;
                }
                if (fallback == null) {
                    fallback = candidate;
                }
            }
        }
        return fallback;
    }

    private BulkPatientPool nextUnusedPoolTemplate(
        List<BulkPatientPool> pool,
        Set<String> takenPatientNames,
        Set<String> usedNamesInBatch,
        Integer minAge,
        Integer maxAge,
        String gender,
        Random rng
    ) {
        boolean ageRestricted = minAge != null || maxAge != null;
        if (ageRestricted) {
            for (BulkPatientPool candidate : pool) {
                String key = normalizeName(candidate.getFirstName(), candidate.getLastName());
                if (!takenPatientNames.contains(key) && !usedNamesInBatch.contains(key)
                    && gender.equalsIgnoreCase(candidate.getGender())
                    && matchesAgeBounds(candidate.getAge(), minAge, maxAge)) {
                    return candidate;
                }
            }
            for (BulkPatientPool candidate : pool) {
                String key = normalizeName(candidate.getFirstName(), candidate.getLastName());
                if (!takenPatientNames.contains(key) && !usedNamesInBatch.contains(key)
                    && gender.equalsIgnoreCase(candidate.getGender())) {
                    return copyWithAgeBounds(candidate, candidate.getFirstName(), candidate.getLastName(), gender, minAge, maxAge, rng);
                }
            }
        } else {
            for (BulkPatientPool candidate : pool) {
                String key = normalizeName(candidate.getFirstName(), candidate.getLastName());
                if (!takenPatientNames.contains(key) && !usedNamesInBatch.contains(key)
                    && gender.equalsIgnoreCase(candidate.getGender())
                    && (candidate.getAge() == null || candidate.getAge() > 14)) {
                    return candidate;
                }
            }
            for (BulkPatientPool candidate : pool) {
                String key = normalizeName(candidate.getFirstName(), candidate.getLastName());
                if (!takenPatientNames.contains(key) && !usedNamesInBatch.contains(key)
                    && gender.equalsIgnoreCase(candidate.getGender())) {
                    return candidate;
                }
            }
        }

        BulkPatientPool base = pool.stream()
            .filter(p -> gender.equalsIgnoreCase(p.getGender()))
            .findFirst()
            .orElse(pool.get(rng.nextInt(pool.size())));
        boolean female = "Female".equalsIgnoreCase(gender);
        Set<String> combined = new HashSet<>(takenPatientNames);
        combined.addAll(usedNamesInBatch);
        String[] picked = pickUniqueNamePair(female, combined, rng);

        if (ageRestricted) {
            return copyWithAgeBounds(base, picked[0], picked[1], gender, minAge, maxAge, rng);
        }

        BulkPatientPool clone = copyPoolTemplate(base, picked[0], picked[1]);
        clone.setGender(female ? "Female" : "Male");
        if (clone.getAge() != null && clone.getAge() < 12) {
            clone.setTitle(female ? "Baby" : "Master");
        } else {
            clone.setTitle(female ? (clone.getAge() != null && clone.getAge() > 26 ? "Mrs" : "Ms") : "Mr");
        }
        return clone;
    }

    private boolean matchesAgeBounds(Integer age, Integer minAge, Integer maxAge) {
        if (age == null) return false;
        if (minAge != null && age < minAge) return false;
        if (maxAge != null && age > maxAge) return false;
        return true;
    }

    private BulkPatientPool copyWithAgeBounds(
        BulkPatientPool base,
        String firstName,
        String lastName,
        String gender,
        Integer minAge,
        Integer maxAge,
        Random rng
    ) {
        BulkPatientPool clone = copyPoolTemplate(base, firstName, lastName);
        int lower = minAge != null ? minAge : 1;
        int upper = maxAge != null ? maxAge : Math.max(lower, 75);
        int boundedAge = lower + rng.nextInt(Math.max(1, upper - lower + 1));
        boolean female = "Female".equalsIgnoreCase(gender);
        clone.setGender(female ? "Female" : "Male");
        clone.setAge(boundedAge);
        clone.setDateOfBirth(LocalDate.now().minusYears(boundedAge).minusDays(rng.nextInt(360)));
        if (boundedAge < 12) {
            clone.setTitle(female ? "Baby" : "Master");
        } else {
            clone.setTitle(female ? (boundedAge > 26 ? "Mrs" : "Ms") : "Mr");
        }
        return clone;
    }

    private BulkPatientPool copyPoolTemplate(BulkPatientPool base, String firstName, String lastName) {
        BulkPatientPool clone = new BulkPatientPool();
        clone.setTitle(base.getTitle());
        clone.setFirstName(firstName);
        clone.setMiddleName(base.getMiddleName());
        clone.setLastName(lastName);
        clone.setAge(base.getAge());
        clone.setGender(base.getGender());
        clone.setDateOfBirth(base.getDateOfBirth());
        clone.setFatherName(base.getFatherName());
        clone.setMotherName(base.getMotherName());
        clone.setMobileNumber(base.getMobileNumber());
        clone.setReligion(base.getReligion());
        clone.setAddress(base.getAddress());
        clone.setArea(base.getArea());
        clone.setCity(base.getCity());
        clone.setState(base.getState());
        clone.setCountry(base.getCountry());
        clone.setRemarks(base.getRemarks());
        return clone;
    }

    private Patient buildPatientFromPool(
        BulkPatientPool template,
        String pmrn,
        String opid,
        LocalDateTime dateTime,
        String patientType,
        String specialization,
        String doctor,
        String unitName,
        String feeType,
        String caseType
    ) {
        Patient p = new Patient();
        p.setPmrn(pmrn);
        p.setOpid(opid);
        p.setRegistrationDate(dateTime.toLocalDate());
        p.setCreatedAt(dateTime);
        p.setTitle(template.getTitle());
        p.setFirstName(template.getFirstName());
        p.setMiddleName(template.getMiddleName());
        p.setLastName(template.getLastName());
        p.setAge(template.getAge());
        p.setGender(template.getGender());
        p.setDateOfBirth(template.getDateOfBirth());
        p.setPatientType(patientType);
        p.setSpecialization(specialization);
        p.setDoctor(doctor);
        p.setUnitName(unitName);
        p.setFeeType(feeType);
        p.setConsultationFee(BigDecimal.ZERO);
        p.setCharity(BigDecimal.ZERO);
        p.setNetAmount(BigDecimal.ZERO);
        p.setCaseType(caseType);
        p.setFatherName(template.getFatherName());
        p.setMotherName(template.getMotherName());
        p.setMobileNumber(template.getMobileNumber());
        p.setReligion(template.getReligion());
        p.setAddress(template.getAddress());
        p.setArea(template.getArea());
        p.setCity(template.getCity());
        p.setState(template.getState());
        p.setCountry(template.getCountry());

        Address addr = new Address();
        addr.setPmrn(pmrn);
        addr.setAddressLine(template.getAddress());
        addr.setLocality(template.getArea());
        addr.setVillage(template.getArea());
        addr.setMandal(template.getArea());
        addr.setDistrict(template.getCity());
        addr.setState(template.getState());
        addr.setCountry(template.getCountry());
        addr.setPin("500001");
        addr.setMobileNumber(template.getMobileNumber());
        p.setAddressRecord(addr);

        p.setRemarks(template.getRemarks());
        p.setDataSource("SYSTEM");
        return p;
    }

    private OpConsultation buildConsultation(
        Patient patient,
        String opid,
        LocalDateTime dateTime,
        String patientType,
        String specialization,
        String doctor,
        String unitName,
        String feeType,
        String caseType,
        String registrationType
    ) {
        OpConsultation c = new OpConsultation();
        c.setPatient(patient);
        c.setOpid(opid);
        c.setRegistrationDate(dateTime.toLocalDate());
        c.setCreatedAt(dateTime);
        c.setPatientType(patientType);
        c.setSpecialization(specialization);
        c.setDoctor(doctor);
        c.setUnitName(unitName);
        c.setFeeType(feeType);
        c.setConsultationFee(BigDecimal.ZERO);
        c.setCharity(BigDecimal.ZERO);
        c.setNetAmount(BigDecimal.ZERO);
        c.setCaseType(caseType);
        c.setRegistrationType(registrationType);
        c.setDataSource("SYSTEM");
        return c;
    }

    private String pickDoctor(OpDepartment dept, Random rng) {
        List<String> doctors = OpDepartmentResponse.parseDoctors(dept.getDoctors());
        if (doctors.isEmpty()) {
            return "Dr. On Duty";
        }
        return doctors.get(rng.nextInt(doctors.size()));
    }
}
