package com.hospital.management.service;

import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.ConsultationResponse;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.PatientRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    public PatientService(
        PatientRepository repository,
        OpConsultationRepository consultationRepository,
        OpDepartmentRepository opDepartmentRepository
    ) {
        this.repository = repository;
        this.consultationRepository = consultationRepository;
        this.opDepartmentRepository = opDepartmentRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void backfillInitialConsultations() {
        for (Patient patient : repository.findByDataSourceIsNull()) {
            patient.setDataSource("ACTUAL");
            repository.save(patient);
        }
        for (Patient patient : repository.findAll()) {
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
        for (OpConsultation c : consultationRepository.findMissingMetadata()) {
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
    }

    @Transactional
    public synchronized PatientResponse register(PatientRequest r) {
        OpDepartment opDepartment = resolveActiveOpDepartment(r.specialization(), r.age());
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
        p.setGender(r.gender());
        p.setDateOfBirth(r.dateOfBirth());
        p.setPatientType(r.patientType().trim());
        p.setSpecialization(opDepartment.getName());
        p.setDoctor(r.doctor().trim());
        p.setUnitName(r.unitName().trim());
        p.setFeeType(trimToNull(r.feeType()));
        p.setCaseType(trimToNull(r.caseType()));
        p.setFatherName(trimToNull(r.fatherName()));
        p.setMotherName(trimToNull(r.motherName()));
        p.setMobileNumber(trimToNull(r.mobileNumber()));
        p.setReligion(trimToNull(r.religion()));
        p.setAddress(r.address().trim());
        p.setArea(trimToNull(r.area()));
        p.setCity(trimToNull(r.city()));
        p.setState(trimToNull(r.state()));
        p.setCountry(trimToNull(r.country()));
        p.setRemarks(trimToNull(r.remarks()));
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
        initialConsultation.setCaseType(savedPatient.getCaseType());
        initialConsultation.setRegistrationType("NEW");
        initialConsultation.setDataSource("ACTUAL");
        initialConsultation.setCreatedAt(savedPatient.getCreatedAt());
        OpConsultation savedConsultation = consultationRepository.save(initialConsultation);

        return PatientResponse.from(savedPatient, List.of(ConsultationResponse.from(savedConsultation)));
    }

    @Transactional
    public synchronized OldRegistrationResponse addConsultation(Long patientId, ConsultationRequest r) {
        Patient patient = repository.findById(patientId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
        OpDepartment opDepartment = resolveActiveOpDepartment(r.specialization(), patient.getAge());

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
        consultation.setFeeType(trimToNull(r.feeType()));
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

    @Transactional(readOnly = true)
    public List<PatientResponse> all() {
        return toPatientResponses(repository.findAllByOrderByCreatedAtDescIdDesc());
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> search(String q) {
        return toPatientResponses(repository.search(q == null ? "" : q.trim()));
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

    public synchronized String generateNextPmrn(LocalDate date) {
        String prefix = "PMRN-" + date.format(DATE);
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

    public synchronized String generateNextOpid(LocalDate date) {
        String prefix = "OP-" + date.format(DATE);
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

    private OpDepartment resolveActiveOpDepartment(String specialization, Integer age) {
        String name = specialization == null ? "" : specialization.trim();
        OpDepartment dept = opDepartmentRepository.findByNameIgnoreCase(name)
            .filter(OpDepartment::isActive)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OP specialization '" + name + "' is not available in OP_department"
            ));
        if (dept.getMinAge() != null && age != null && age < dept.getMinAge()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                dept.getName() + " accepts patients aged " + dept.getMinAge()
                    + " years or older (patient age is " + age + ")"
            );
        }
        if (dept.getMaxAge() != null && age != null && age > dept.getMaxAge()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                dept.getName() + " accepts patients up to " + dept.getMaxAge()
                    + " years of age only (patient age is " + age + ")"
            );
        }
        return dept;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
