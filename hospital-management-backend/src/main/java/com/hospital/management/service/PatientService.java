package com.hospital.management.service;

import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.ConsultationResponse;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.dto.PatientUpdateRequest;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PatientService {
    private final PatientRepository repository;
    private final OpConsultationRepository consultationRepository;
    private final OpDepartmentRepository opDepartmentRepository;
    private final IdSequenceService sequenceService;
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    @Value("${app.startup.run-backfill:true}")
    private boolean runStartupBackfill = true;

    public PatientService(
        PatientRepository repository,
        OpConsultationRepository consultationRepository,
        OpDepartmentRepository opDepartmentRepository
    ) {
        this(repository, consultationRepository, opDepartmentRepository, null);
    }

    @Autowired
    public PatientService(
        PatientRepository repository,
        OpConsultationRepository consultationRepository,
        OpDepartmentRepository opDepartmentRepository,
        IdSequenceService sequenceService
    ) {
        this.repository = repository;
        this.consultationRepository = consultationRepository;
        this.opDepartmentRepository = opDepartmentRepository;
        this.sequenceService = sequenceService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfillInitialConsultations() {
        if (!runStartupBackfill) {
            return;
        }
        repository.backfillMissingDataSource();
        consultationRepository.backfillMissingDataSource();

        while (true) {
            List<Patient> batch = repository.findPatientsNeedingBackfill(PageRequest.of(0, 200));
            if (batch.isEmpty()) {
                break;
            }
            for (Patient patient : batch) {
                if (patient.getAddressRecord() == null) {
                    Address backfilledAddress = new Address();
                    backfilledAddress.setPmrn(patient.getPmrn());
                    backfilledAddress.setAddressLine(patient.getAddress());
                    backfilledAddress.setLocality(patient.getArea());
                    backfilledAddress.setDistrict(patient.getCity());
                    backfilledAddress.setState(patient.getState());
                    backfilledAddress.setCountry(patient.getCountry());
                    backfilledAddress.setMobileNumber(patient.getMobileNumber());
                    patient.setAddressRecord(backfilledAddress);
                    repository.save(patient);
                }
                if (patient.getOpid() != null && !consultationRepository.existsByOpid(patient.getOpid())) {
                    OpConsultation initial = new OpConsultation();
                    initial.setPatient(patient);
                    initial.setOpid(patient.getOpid());
                    initial.setRegistrationDate(
                        patient.getRegistrationDate() != null ? patient.getRegistrationDate() : LocalDate.now()
                    );
                    initial.setPatientType(patient.getPatientType());
                    initial.setSpecialization(patient.getSpecialization());
                    initial.setDoctor(patient.getDoctor());
                    initial.setUnitName(patient.getUnitName());
                    initial.setFeeType(patient.getFeeType());
                    initial.setCaseType(patient.getCaseType());
                    initial.setRegistrationType("NEW");
                    initial.setDataSource(patient.getDataSource() != null ? patient.getDataSource() : "ACTUAL");
                    initial.setCreatedAt(
                        patient.getCreatedAt() != null ? patient.getCreatedAt() : LocalDateTime.now()
                    );
                    consultationRepository.save(initial);
                }
            }
            if (batch.size() < 200) {
                break;
            }
        }

        while (true) {
            List<OpConsultation> missingMeta = consultationRepository.findMissingMetadata(PageRequest.of(0, 200));
            if (missingMeta.isEmpty()) {
                break;
            }
            for (OpConsultation c : missingMeta) {
                if (c.getRegistrationType() == null) {
                    String type = c.getOpid() != null && c.getOpid().equals(c.getPatient().getOpid()) ? "NEW" : "OLD";
                    c.setRegistrationType(type);
                }
                if (c.getDataSource() == null) {
                    String source = c.getPatient().getDataSource() != null ? c.getPatient().getDataSource() : "ACTUAL";
                    c.setDataSource(source);
                }
                consultationRepository.save(c);
            }
            if (missingMeta.size() < 200) {
                break;
            }
        }
    }

    private record FeeAmounts(BigDecimal consultationFee, BigDecimal charity, BigDecimal netAmount) {}

    @Transactional
    public PatientResponse register(PatientRequest r) {
        if (r.dateOfBirth() != null && r.dateOfBirth().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date of birth cannot be in the future");
        }
        String ageUnit = normalizeAgeUnit(r.ageUnit());
        validateAgeValue(r.age(), ageUnit);
        OpDepartment opDepartment = resolveActiveOpDepartment(r.specialization(), r.age(), ageUnit);
        FeeAmounts fees = computeFees(r.consultationFee(), r.charity());
        LocalDate today = LocalDate.now();
        String pmrn = generateNextPmrn(today);
        String opid = generateNextOpid(today);

        Patient p = new Patient();
        p.setPmrn(pmrn);
        p.setOpid(opid);
        p.setRegistrationDate(today);
        p.setTitle(r.title());
        p.setFirstName(r.firstName().trim());
        p.setMiddleName(trimToNull(r.middleName()));
        p.setLastName(r.lastName().trim());
        p.setAge(r.age());
        p.setAgeUnit(ageUnit);
        p.setGender(trimToNull(r.gender()));
        p.setDateOfBirth(r.dateOfBirth());
        p.setPatientType(r.patientType().trim());
        p.setSpecialization(opDepartment.getName());
        p.setDoctor(r.doctor().trim());
        p.setUnitName(r.unitName().trim());
        String feeType = trimToNull(r.feeType());
        p.setFeeType(feeType != null ? feeType : "Cash");
        p.setConsultationFee(fees.consultationFee());
        p.setCharity(fees.charity());
        p.setNetAmount(fees.netAmount());
        p.setCaseType(trimToNull(r.caseType()));
        String locality = trimToNull(r.locality()) != null ? trimToNull(r.locality()) : trimToNull(r.area());
        String village = trimToNull(r.village());
        String mandal = trimToNull(r.mandal());
        String district = trimToNull(r.district()) != null ? trimToNull(r.district()) : trimToNull(r.city());
        String city = trimToNull(r.city()) != null ? trimToNull(r.city()) : district;
        String state = trimToNull(r.state());
        String country = trimToNull(r.country());
        String pin = trimToNull(r.pin());
        String mobile = trimToNull(r.mobileNumber());
        String addressLine = r.address().trim();

        Address addressRecord = new Address();
        addressRecord.setPmrn(pmrn);
        addressRecord.setAddressLine(addressLine);
        addressRecord.setLocality(locality);
        addressRecord.setVillage(village);
        addressRecord.setMandal(mandal);
        addressRecord.setDistrict(district);
        addressRecord.setState(state);
        addressRecord.setCountry(country);
        addressRecord.setPin(pin);
        addressRecord.setMobileNumber(mobile);

        p.setFatherName(trimToNull(r.fatherName()));
        p.setMotherName(trimToNull(r.motherName()));
        p.setMobileNumber(mobile);
        p.setReligion(trimToNull(r.religion()));
        p.setAddress(addressLine);
        p.setArea(locality);
        p.setCity(city);
        p.setState(state);
        p.setCountry(country);
        p.setAddressRecord(addressRecord);
        p.setRemarks(trimToNull(r.remarks()));
        p.setAadharNumber(trimToNull(r.aadharNumber()));
        p.setAbhaId(trimToNull(r.abhaId()));
        p.setMaritalStatus(trimToNull(r.maritalStatus()));
        boolean isMlc = Boolean.TRUE.equals(r.mlc());
        p.setMlc(isMlc);
        p.setMlcNumber(isMlc ? trimToNull(r.mlcNumber()) : null);
        p.setDataSource("ACTUAL");
        Patient savedPatient = repository.save(p);

        OpConsultation initialConsultation = new OpConsultation();
        initialConsultation.setPatient(savedPatient);
        initialConsultation.setOpid(opid);
        initialConsultation.setRegistrationDate(today);
        initialConsultation.setPatientType(savedPatient.getPatientType());
        initialConsultation.setSpecialization(savedPatient.getSpecialization());
        initialConsultation.setDoctor(savedPatient.getDoctor());
        initialConsultation.setUnitName(savedPatient.getUnitName());
        initialConsultation.setFeeType(savedPatient.getFeeType());
        initialConsultation.setConsultationFee(savedPatient.getConsultationFee());
        initialConsultation.setCharity(savedPatient.getCharity());
        initialConsultation.setNetAmount(savedPatient.getNetAmount());
        initialConsultation.setCaseType(savedPatient.getCaseType());
        initialConsultation.setRegistrationType("NEW");
        initialConsultation.setDataSource("ACTUAL");
        initialConsultation.setCreatedAt(savedPatient.getCreatedAt());
        OpConsultation savedConsultation = consultationRepository.save(initialConsultation);

        return PatientResponse.from(savedPatient, List.of(ConsultationResponse.from(savedConsultation)));
    }

    @Transactional
    public OldRegistrationResponse addConsultation(Long patientId, ConsultationRequest r) {
        Patient patient = repository.findById(patientId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        OpDepartment opDepartment = resolveActiveOpDepartment(
            r.specialization(), patient.getAge(), normalizeAgeUnit(patient.getAgeUnit())
        );
        FeeAmounts fees = computeFees(r.consultationFee(), r.charity());

        LocalDate today = LocalDate.now();
        String newOpid = generateNextOpid(today);

        OpConsultation consultation = new OpConsultation();
        consultation.setPatient(patient);
        consultation.setOpid(newOpid);
        consultation.setRegistrationDate(today);
        consultation.setPatientType(r.patientType().trim());
        consultation.setSpecialization(opDepartment.getName());
        consultation.setDoctor(r.doctor().trim());
        consultation.setUnitName(r.unitName().trim());
        consultation.setFeeType(trimToNull(r.feeType()) != null ? r.feeType().trim() : "Cash");
        consultation.setConsultationFee(fees.consultationFee());
        consultation.setCharity(fees.charity());
        consultation.setNetAmount(fees.netAmount());
        consultation.setCaseType(trimToNull(r.caseType()));
        consultation.setRegistrationType("OLD");
        consultation.setDataSource("ACTUAL");

        OpConsultation saved = consultationRepository.save(consultation);
        List<ConsultationResponse> allConsultations = consultationRepository
            .findByPatientIdOrderByCreatedAtDescIdDesc(patient.getId())
            .stream()
            .map(ConsultationResponse::from)
            .toList();

        return new OldRegistrationResponse(
            ConsultationResponse.from(saved),
            PatientResponse.from(patient, allConsultations)
        );
    }

    @Transactional
    public PatientResponse updatePatient(Long id, PatientUpdateRequest r) {
        Patient p = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        if (r.dateOfBirth() != null && r.dateOfBirth().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date of birth cannot be in the future");
        }
        String ageUnit = normalizeAgeUnit(r.ageUnit());
        validateAgeValue(r.age(), ageUnit);

        p.setTitle(r.title());
        p.setFirstName(r.firstName().trim());
        p.setMiddleName(trimToNull(r.middleName()));
        p.setLastName(r.lastName().trim());
        p.setAge(r.age());
        p.setAgeUnit(ageUnit);
        p.setGender(trimToNull(r.gender()));
        p.setDateOfBirth(r.dateOfBirth());
        p.setPatientType(r.patientType().trim());
        p.setFatherName(trimToNull(r.fatherName()));
        p.setMotherName(trimToNull(r.motherName()));

        String locality = trimToNull(r.locality()) != null ? trimToNull(r.locality()) : trimToNull(r.area());
        String village = trimToNull(r.village());
        String mandal = trimToNull(r.mandal());
        String district = trimToNull(r.district()) != null ? trimToNull(r.district()) : trimToNull(r.city());
        String city = trimToNull(r.city()) != null ? trimToNull(r.city()) : district;
        String state = trimToNull(r.state());
        String country = trimToNull(r.country());
        String pin = trimToNull(r.pin());
        String mobile = trimToNull(r.mobileNumber());
        String addressLine = r.address().trim();

        Address addressRecord = p.getAddressRecord();
        if (addressRecord == null) {
            addressRecord = new Address();
            addressRecord.setPmrn(p.getPmrn());
        }
        addressRecord.setAddressLine(addressLine);
        addressRecord.setLocality(locality);
        addressRecord.setVillage(village);
        addressRecord.setMandal(mandal);
        addressRecord.setDistrict(district);
        addressRecord.setState(state);
        addressRecord.setCountry(country);
        addressRecord.setPin(pin);
        addressRecord.setMobileNumber(mobile);

        p.setMobileNumber(mobile);
        p.setReligion(trimToNull(r.religion()));
        p.setAddress(addressLine);
        p.setArea(locality);
        p.setCity(city);
        p.setState(state);
        p.setCountry(country);
        p.setAddressRecord(addressRecord);
        p.setRemarks(trimToNull(r.remarks()));
        p.setAadharNumber(trimToNull(r.aadharNumber()));
        p.setAbhaId(trimToNull(r.abhaId()));
        p.setMaritalStatus(trimToNull(r.maritalStatus()));
        boolean isMlc = Boolean.TRUE.equals(r.mlc());
        p.setMlc(isMlc);
        p.setMlcNumber(isMlc ? trimToNull(r.mlcNumber()) : null);

        Patient saved = repository.save(p);
        List<ConsultationResponse> consultations = consultationRepository
            .findByPatientIdOrderByCreatedAtDescIdDesc(saved.getId())
            .stream()
            .map(ConsultationResponse::from)
            .toList();
        return PatientResponse.from(saved, consultations);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> all() {
        return all(0, 100);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> all(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        return toPatientResponses(repository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(safePage, safeSize)).getContent());
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> search(String q) {
        return search(q, 50);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> search(String q, int limit) {
        String trimmed = q == null ? "" : q.trim();
        int safeLimit = Math.min(Math.max(1, limit), 100);
        PageRequest pageable = PageRequest.of(0, safeLimit);
        if (trimmed.isEmpty()) {
            return toPatientResponses(repository.findAllByOrderByCreatedAtDescIdDesc(pageable).getContent());
        }
        // Index-friendly prefix lookup avoids scanning 10-20L rows when query matches PMRN/OPID/mobile/name prefix
        List<Patient> fastMatches = repository.searchFastPrefix(trimmed, pageable);
        if (!fastMatches.isEmpty()) {
            return toPatientResponses(fastMatches);
        }
        if (!trimmed.contains(" ")) {
            List<Long> opidMatchedPatientIds = consultationRepository.findPatientIdsByOpidPrefix(trimmed, pageable);
            if (!opidMatchedPatientIds.isEmpty()) {
                return toPatientResponses(repository.findByIdInOrderByCreatedAtDescIdDesc(opidMatchedPatientIds));
            }
        }
        return toPatientResponses(repository.search(trimmed, pageable));
    }

    @Transactional(readOnly = true)
    public PatientResponse getById(Long id) {
        Patient patient = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        List<ConsultationResponse> consultations = consultationRepository
            .findByPatientIdOrderByCreatedAtDescIdDesc(patient.getId())
            .stream()
            .map(ConsultationResponse::from)
            .toList();
        return PatientResponse.from(patient, consultations);
    }

    private List<PatientResponse> toPatientResponses(List<Patient> patients) {
        if (patients.isEmpty()) {
            return List.of();
        }
        List<Long> ids = patients.stream().map(Patient::getId).toList();
        Map<Long, List<ConsultationResponse>> byPatient = consultationRepository
            .findByPatientIdInOrderByCreatedAtDescIdDesc(ids)
            .stream()
            .collect(Collectors.groupingBy(
                c -> c.getPatient().getId(),
                Collectors.mapping(ConsultationResponse::from, Collectors.toList())
            ));

        return patients.stream()
            .map(p -> PatientResponse.from(p, byPatient.getOrDefault(p.getId(), Collections.emptyList())))
            .toList();
    }

    public String generateNextPmrn(LocalDate date) {
        String prefix = date.format(DATE);
        if (sequenceService != null) {
            long serial = sequenceService.nextSequence("PMRN:" + prefix, () -> Math.max(
                repository.countByRegistrationDate(date),
                extractSuffix(repository.findMaxPmrnByPrefix(prefix), prefix)
            ));
            String candidate = prefix + String.format("%04d", serial);
            while (repository.existsByPmrn(candidate)) {
                serial = sequenceService.nextSequence("PMRN:" + prefix, () -> 0L);
                candidate = prefix + String.format("%04d", serial);
            }
            return candidate;
        }
        synchronized (this) {
            long serial = Math.max(
                repository.countByRegistrationDate(date),
                extractSuffix(repository.findMaxPmrnByPrefix(prefix), prefix)
            ) + 1;
            String candidate = prefix + String.format("%04d", serial);
            while (repository.existsByPmrn(candidate)) {
                serial++;
                candidate = prefix + String.format("%04d", serial);
            }
            return candidate;
        }
    }

    public String generateNextOpid(LocalDate date) {
        String prefix = date.format(DATE);
        if (sequenceService != null) {
            long serial = sequenceService.nextSequence("OPID:" + prefix, () -> {
                long maxFromConsultations = extractSuffix(consultationRepository.findMaxOpidByPrefix(prefix), prefix);
                long maxFromPatients = extractSuffix(repository.findMaxOpidByPrefix(prefix), prefix);
                return Math.max(maxFromConsultations, maxFromPatients);
            });
            String candidate = prefix + String.format("%04d", serial);
            while (consultationRepository.existsByOpid(candidate) || repository.existsByOpid(candidate)) {
                serial = sequenceService.nextSequence("OPID:" + prefix, () -> 0L);
                candidate = prefix + String.format("%04d", serial);
            }
            return candidate;
        }
        synchronized (this) {
            long maxFromConsultations = extractSuffix(consultationRepository.findMaxOpidByPrefix(prefix), prefix);
            long maxFromPatients = extractSuffix(repository.findMaxOpidByPrefix(prefix), prefix);
            long serial = Math.max(maxFromConsultations, maxFromPatients) + 1;
            String candidate = prefix + String.format("%04d", serial);
            while (consultationRepository.existsByOpid(candidate) || repository.existsByOpid(candidate)) {
                serial++;
                candidate = prefix + String.format("%04d", serial);
            }
            return candidate;
        }
    }

    private long extractSuffix(Optional<String> maxCode, String prefix) {
        if (maxCode.isEmpty()) {
            return 0L;
        }
        String code = maxCode.get();
        if (!code.startsWith(prefix)) {
            return 0L;
        }
        try {
            return Long.parseLong(code.substring(prefix.length()));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private OpDepartment resolveActiveOpDepartment(String specialization, Integer age, String ageUnit) {
        String name = specialization == null ? "" : specialization.trim();
        OpDepartment dept = opDepartmentRepository.findByNameIgnoreCase(name)
            .filter(OpDepartment::isActive)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OP specialization '" + name + "' is not available in OP_department"
            ));
        Double ageInYears = toEquivalentYears(age, ageUnit);
        if (dept.getMinAge() != null && ageInYears != null && ageInYears < dept.getMinAge()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                dept.getName() + " accepts patients aged " + dept.getMinAge()
                    + " years or older (patient age is " + age + " " + ageUnit + ")"
            );
        }
        if (dept.getMaxAge() != null && ageInYears != null && ageInYears > dept.getMaxAge()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                dept.getName() + " accepts patients up to " + dept.getMaxAge()
                    + " years of age only (patient age is " + age + " " + ageUnit + ")"
            );
        }
        return dept;
    }

    private String normalizeAgeUnit(String rawUnit) {
        if (rawUnit == null || rawUnit.isBlank()) return "Y";
        String upper = rawUnit.trim().toUpperCase();
        return switch (upper) {
            case "Y", "M", "D" -> upper;
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Age unit must be Y, M, or D"
            );
        };
    }

    private void validateAgeValue(Integer age, String ageUnit) {
        if (age == null) return;
        int max = switch (ageUnit) {
            case "M" -> 1500;
            case "D" -> 45000;
            default -> 125;
        };
        if (age < 0 || age > max) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Age for unit " + ageUnit + " must be between 0 and " + max
            );
        }
    }

    private Double toEquivalentYears(Integer age, String ageUnit) {
        if (age == null) return null;
        return switch (ageUnit) {
            case "M" -> age / 12.0;
            case "D" -> age / 365.0;
            default -> age.doubleValue();
        };
    }

    private FeeAmounts computeFees(BigDecimal rawFee, BigDecimal rawCharity) {
        BigDecimal fee = (rawFee != null ? rawFee : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal charity = (rawCharity != null ? rawCharity : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fee cannot be negative");
        }
        if (charity.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Discount cannot be negative");
        }
        if (charity.compareTo(fee) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Discount cannot exceed Fee");
        }
        return new FeeAmounts(fee, charity, fee.subtract(charity));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
