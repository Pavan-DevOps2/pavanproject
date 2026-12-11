package com.hospital.management.service;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MrdDtos.*;
import com.hospital.management.entity.*;
import com.hospital.management.repository.*;
import com.hospital.management.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class MrdStatutoryService {

    private final MrdMlcRegisterRepository mlcRepository;
    private final MrdBirthRecordRepository birthRepository;
    private final MrdDeathRecordRepository deathRepository;
    private final MrdReleaseRequestRepository roiRepository;
    private final MrdFileRecordRepository fileRepository;
    private final PatientRepository patientRepository;
    private final IpAdmissionRepository ipAdmissionRepository;
    private final OpConsultationRepository opConsultationRepository;
    private final IdSequenceService idSequenceService;

    public MrdStatutoryService(
        MrdMlcRegisterRepository mlcRepository,
        MrdBirthRecordRepository birthRepository,
        MrdDeathRecordRepository deathRepository,
        MrdReleaseRequestRepository roiRepository,
        MrdFileRecordRepository fileRepository,
        PatientRepository patientRepository,
        IpAdmissionRepository ipAdmissionRepository,
        OpConsultationRepository opConsultationRepository,
        IdSequenceService idSequenceService
    ) {
        this.mlcRepository = mlcRepository;
        this.birthRepository = birthRepository;
        this.deathRepository = deathRepository;
        this.roiRepository = roiRepository;
        this.fileRepository = fileRepository;
        this.patientRepository = patientRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
        this.opConsultationRepository = opConsultationRepository;
        this.idSequenceService = idSequenceService;
    }

    // ---- MLC Register ----

    @Transactional(readOnly = true)
    public LabPageResponse<MlcRegisterResponse> listMlc(String q, String status, String patientSource, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<MrdMlcRegister> result = mlcRepository.search(
            q == null ? "" : q.trim(),
            trimToNull(status),
            normalizeSource(patientSource),
            pageable
        );
        return LabPageResponse.from(result, MlcRegisterResponse::from);
    }

    @Transactional
    public MlcRegisterResponse createMlc(MlcRegisterRequest req) {
        Patient patient = resolvePatient(req.pmrn());
        IpAdmission adm = resolveAdmission(req.ipid());
        OpConsultation op = resolveOpConsultation(req.opid());

        MrdMlcRegister m = new MrdMlcRegister();
        m.setMlcRegisterNo(nextCode("MRD_MLC", "MLC"));
        m.setPatient(patient);
        m.setIpAdmission(adm);
        m.setOpConsultation(op);
        m.setMrdFile(adm != null ? fileRepository.findByIpAdmissionId(adm.getId()).orElse(null) : null);
        m.setPmrn(patient.getPmrn());
        m.setIpid(adm != null ? adm.getIpid() : trimToNull(req.ipid()));
        m.setOpid(op != null ? op.getOpid() : trimToNull(req.opid()));
        m.setPatientName(formatPatientName(patient));
        m.setDataSource(patient.getDataSource() != null ? patient.getDataSource() : "ACTUAL");
        applyMlc(m, req);
        return MlcRegisterResponse.from(mlcRepository.save(m));
    }

    @Transactional
    public MlcRegisterResponse updateMlc(Long id, MlcRegisterRequest req) {
        MrdMlcRegister m = mlcRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MLC register entry not found."));
        applyMlc(m, req);
        return MlcRegisterResponse.from(mlcRepository.save(m));
    }

    private void applyMlc(MrdMlcRegister m, MlcRegisterRequest req) {
        String mlcNo = trimToNull(req.mlcNumber());
        if (mlcNo == null && m.getIpAdmission() != null) mlcNo = m.getIpAdmission().getMlcNumber();
        if (mlcNo == null && m.getPatient() != null) mlcNo = m.getPatient().getMlcNumber();
        m.setMlcNumber(mlcNo);
        m.setCaseCategory(req.caseCategory().trim().toUpperCase());
        m.setIncidentDateTime(req.incidentDateTime());
        m.setIncidentPlace(trimToNull(req.incidentPlace()));
        m.setBroughtBy(trimToNull(req.broughtBy()));
        m.setBroughtByRelation(trimToNull(req.broughtByRelation()));
        m.setPoliceStation(trimToNull(req.policeStation()));
        m.setFirNumber(trimToNull(req.firNumber()));
        m.setConstableName(trimToNull(req.constableName()));
        m.setConstableBadge(trimToNull(req.constableBadge()));
        boolean intimated = Boolean.TRUE.equals(req.intimationSent());
        if (intimated && !m.isIntimationSent()) {
            m.setIntimationSentAt(LocalDateTime.now());
        }
        m.setIntimationSent(intimated);
        m.setIntimationAckBy(trimToNull(req.intimationAckBy()));
        m.setInjurySummary(trimToNull(req.injurySummary()));
        m.setOpinionGiven(trimToNull(req.opinionGiven()));
        m.setExaminingDoctor(trimToNull(req.examiningDoctor()));
        boolean woundCert = Boolean.TRUE.equals(req.woundCertificateIssued());
        if (woundCert && !m.isWoundCertificateIssued()) {
            m.setWoundCertificateIssuedAt(LocalDateTime.now());
        }
        m.setWoundCertificateIssued(woundCert);
        String explicitStatus = trimToNull(req.status());
        if (explicitStatus != null) {
            m.setStatus(explicitStatus.toUpperCase());
        } else if (woundCert) {
            m.setStatus("CERTIFIED");
        } else if (intimated) {
            m.setStatus("INTIMATED");
        } else {
            m.setStatus("OPEN");
        }
        m.setRemarks(trimToNull(req.remarks()));
    }

    // ---- Birth Register ----

    @Transactional(readOnly = true)
    public LabPageResponse<BirthRecordResponse> listBirths(String q, String patientSource, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<MrdBirthRecord> result = birthRepository.search(
            q == null ? "" : q.trim(),
            normalizeSource(patientSource),
            pageable
        );
        return LabPageResponse.from(result, BirthRecordResponse::from);
    }

    @Transactional
    public BirthRecordResponse createBirth(BirthRecordRequest req) {
        Patient mother = resolvePatient(req.motherPmrn());
        String gender = mother.getGender() != null ? mother.getGender().trim() : "";
        if (!"FEMALE".equalsIgnoreCase(gender)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Birth registration is only allowed when the mother's gender is Female."
            );
        }
        IpAdmission adm = resolveAdmission(req.motherIpid());
        MrdBirthRecord b = new MrdBirthRecord();
        b.setBirthRegNo(nextCode("MRD_BIRTH", "BIRTH"));
        b.setMotherPatient(mother);
        b.setIpAdmission(adm);
        b.setMotherPmrn(mother.getPmrn());
        b.setMotherIpid(adm != null ? adm.getIpid() : trimToNull(req.motherIpid()));
        b.setMotherName(formatPatientName(mother));
        b.setDataSource(mother.getDataSource() != null ? mother.getDataSource() : "ACTUAL");
        applyBirth(b, req);
        return BirthRecordResponse.from(birthRepository.save(b));
    }

    @Transactional
    public BirthRecordResponse updateBirth(Long id, BirthRecordRequest req) {
        MrdBirthRecord b = birthRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Birth record not found."));
        applyBirth(b, req);
        return BirthRecordResponse.from(birthRepository.save(b));
    }

    private void applyBirth(MrdBirthRecord b, BirthRecordRequest req) {
        b.setFatherName(trimToNull(req.fatherName()));
        b.setBabyName(trimToNull(req.babyName()));
        b.setBabyGender(req.babyGender().trim());
        b.setBirthDateTime(req.birthDateTime());
        b.setBirthWeightKg(req.birthWeightKg());
        b.setApgar1Min(req.apgar1Min());
        b.setApgar5Min(req.apgar5Min());
        b.setDeliveryType(req.deliveryType().trim().toUpperCase());
        b.setAttendingDoctor(trimToNull(req.attendingDoctor()));
        b.setPediatrician(trimToNull(req.pediatrician()));
        b.setLiveBirth(req.liveBirth() == null || req.liveBirth());
        b.setMunicipalRegNo(trimToNull(req.municipalRegNo()));
        boolean cert = Boolean.TRUE.equals(req.certificateIssued());
        if (cert && !b.isCertificateIssued()) {
            b.setCertificateIssuedAt(LocalDateTime.now());
        }
        b.setCertificateIssued(cert);
        b.setRemarks(trimToNull(req.remarks()));
    }

    // ---- Death & MCCD Register ----

    @Transactional(readOnly = true)
    public LabPageResponse<DeathRecordResponse> listDeaths(String q, String patientSource, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<MrdDeathRecord> result = deathRepository.search(
            q == null ? "" : q.trim(),
            normalizeSource(patientSource),
            pageable
        );
        return LabPageResponse.from(result, DeathRecordResponse::from);
    }

    @Transactional
    public DeathRecordResponse createDeath(DeathRecordRequest req) {
        Patient patient = resolvePatient(req.pmrn());
        IpAdmission adm = resolveAdmission(req.ipid());
        if (adm != null && deathRepository.existsByIpAdmissionId(adm.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Death/MCCD record already exists for IPID " + adm.getIpid());
        }
        MrdDeathRecord d = new MrdDeathRecord();
        d.setDeathRegNo(nextCode("MRD_DEATH", "DEATH"));
        d.setPatient(patient);
        d.setIpAdmission(adm);
        d.setMrdFile(adm != null ? fileRepository.findByIpAdmissionId(adm.getId()).orElse(null) : null);
        d.setPmrn(patient.getPmrn());
        d.setIpid(adm != null ? adm.getIpid() : trimToNull(req.ipid()));
        d.setPatientName(formatPatientName(patient));
        d.setAgeDisplay((patient.getAge() != null ? patient.getAge() : "") + (patient.getAgeUnit() != null ? patient.getAgeUnit() : "Y"));
        d.setGender(patient.getGender());
        d.setDataSource(patient.getDataSource() != null ? patient.getDataSource() : "ACTUAL");
        applyDeath(d, req);
        return DeathRecordResponse.from(deathRepository.save(d));
    }

    @Transactional
    public DeathRecordResponse updateDeath(Long id, DeathRecordRequest req) {
        MrdDeathRecord d = deathRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Death record not found."));
        applyDeath(d, req);
        return DeathRecordResponse.from(deathRepository.save(d));
    }

    private void applyDeath(MrdDeathRecord d, DeathRecordRequest req) {
        d.setDeathDateTime(req.deathDateTime());
        d.setPlaceOfDeath(req.placeOfDeath().trim().toUpperCase());
        String ward = trimToNull(req.wardName());
        if (ward == null && d.getIpAdmission() != null) ward = d.getIpAdmission().getWardName();
        d.setWardName(ward);
        d.setImmediateCause(req.immediateCause().trim());
        d.setAntecedentCause(trimToNull(req.antecedentCause()));
        d.setUnderlyingCause(trimToNull(req.underlyingCause()));
        d.setOtherSignificantConditions(trimToNull(req.otherSignificantConditions()));
        d.setIcdCauseCode(trimToNull(req.icdCauseCode()));
        d.setMannerOfDeath(req.mannerOfDeath().trim().toUpperCase());
        d.setMlcCase(Boolean.TRUE.equals(req.mlcCase()));
        d.setAutopsyRequired(Boolean.TRUE.equals(req.autopsyRequired()));
        d.setAutopsyDone(Boolean.TRUE.equals(req.autopsyDone()));
        d.setCertifyingDoctor(trimToNull(req.certifyingDoctor()));
        d.setBodyHandedOverTo(trimToNull(req.bodyHandedOverTo()));
        d.setBodyHandedOverRelation(trimToNull(req.bodyHandedOverRelation()));
        d.setBodyHandedOverAt(req.bodyHandedOverAt());
        boolean mccd = Boolean.TRUE.equals(req.mccdIssued());
        if (mccd && !d.isMccdIssued()) {
            d.setMccdIssuedAt(LocalDateTime.now());
        }
        d.setMccdIssued(mccd);
        d.setMunicipalRegNo(trimToNull(req.municipalRegNo()));
        d.setRemarks(trimToNull(req.remarks()));
    }

    // ---- Release of Information (ROI) & Certificates ----

    @Transactional(readOnly = true)
    public LabPageResponse<ReleaseRequestResponse> listReleaseRequests(String q, String status, String patientSource, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<MrdReleaseRequest> result = roiRepository.search(
            q == null ? "" : q.trim(),
            trimToNull(status),
            normalizeSource(patientSource),
            pageable
        );
        return LabPageResponse.from(result, ReleaseRequestResponse::from);
    }

    @Transactional
    public ReleaseRequestResponse createReleaseRequest(ReleaseRequestCreate req) {
        Patient patient = resolvePatient(req.pmrn());
        IpAdmission adm = resolveAdmission(req.ipid());
        MrdFileRecord mrdFile = adm != null ? fileRepository.findByIpAdmissionId(adm.getId()).orElse(null) : null;

        String cleanMobile = req.requesterContact() != null ? req.requesterContact().replaceAll("\\D", "") : "";
        if (!cleanMobile.matches("^[6-9][0-9]{9}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mobile Number must be 10 digits starting from 6.");
        }

        String idType = trimToNull(req.idProofType());
        if (idType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID Proof Type is required.");
        }
        String idNum = trimToNull(req.idProofNumber());
        if ("Aadhaar".equalsIgnoreCase(idType)) {
            String cleanAadhaar = idNum != null ? idNum.replaceAll("\\D", "") : "";
            if (cleanAadhaar.length() != 12) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid 12-digit Aadhaar number.");
            }
            idNum = cleanAadhaar;
        } else if (idNum == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID Proof Number is required.");
        }

        MrdReleaseRequest r = new MrdReleaseRequest();
        r.setRequestNo(nextCode("MRD_ROI", "ROI"));
        r.setPatient(patient);
        r.setMrdFile(mrdFile);
        r.setPmrn(patient.getPmrn());
        r.setIpid(adm != null ? adm.getIpid() : trimToNull(req.ipid()));
        r.setOpid(trimToNull(req.opid()));
        r.setPatientName(formatPatientName(patient));
        r.setRequestType(req.requestType().trim().toUpperCase());
        r.setRequesterName(req.requesterName().trim());
        r.setRequesterType(req.requesterType().trim().toUpperCase());
        r.setRequesterContact(cleanMobile);
        r.setIdProofType(idType);
        r.setIdProofNumber(idNum);
        r.setPurpose(trimToNull(req.purpose()));
        r.setConsentVerified(true);
        r.setFeeAmount(req.feeAmount() != null ? req.feeAmount() : BigDecimal.ZERO);
        r.setReceiptRef(trimToNull(req.receiptRef()));
        r.setStatus("REQUESTED");
        r.setRemarks(trimToNull(req.remarks()));
        r.setDataSource(patient.getDataSource() != null ? patient.getDataSource() : "ACTUAL");
        return ReleaseRequestResponse.from(roiRepository.save(r));
    }

    @Transactional
    public ReleaseRequestResponse updateReleaseRequestStatus(Long id, ReleaseRequestUpdate req) {
        MrdReleaseRequest r = roiRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Release request not found."));
        String target = req.status().trim().toUpperCase();
        if (req.feeAmount() != null) r.setFeeAmount(req.feeAmount());
        if (req.receiptRef() != null) r.setReceiptRef(trimToNull(req.receiptRef()));
        if (req.remarks() != null) r.setRemarks(trimToNull(req.remarks()));

        String actor = SecurityUtils.currentUsernameOrSystem();
        if ("APPROVED".equals(target) || "DISPATCHED".equals(target)) {
            if (r.getApprovedAt() == null) {
                r.setApprovedAt(LocalDateTime.now());
                r.setApprovedBy(actor);
            }
        }
        if ("DISPATCHED".equals(target)) {
            r.setDispatchedAt(LocalDateTime.now());
            r.setDispatchedBy(actor);
        }
        r.setStatus(target);
        return ReleaseRequestResponse.from(roiRepository.save(r));
    }

    // ---- Helpers ----

    private Patient resolvePatient(String pmrn) {
        return patientRepository.findByPmrn(pmrn.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found for UHID/PMRN: " + pmrn));
    }

    private IpAdmission resolveAdmission(String ipid) {
        String clean = trimToNull(ipid);
        if (clean == null) return null;
        return ipAdmissionRepository.findByIpidWithPatient(clean)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP Admission not found for IPID: " + clean));
    }

    private OpConsultation resolveOpConsultation(String opid) {
        String clean = trimToNull(opid);
        if (clean == null) return null;
        return opConsultationRepository.findByOpidWithPatient(clean).orElse(null);
    }

    private String nextCode(String seqKey, String prefix) {
        int year = LocalDate.now().getYear();
        long next = idSequenceService.nextSequence(seqKey + "_" + year, () -> 0L);
        return String.format("%s-%d-%05d", prefix, year, next);
    }

    private String formatPatientName(Patient p) {
        return List.of(
            p.getTitle() != null ? p.getTitle().trim() : "",
            p.getFirstName() != null ? p.getFirstName().trim() : "",
            p.getMiddleName() != null ? p.getMiddleName().trim() : "",
            p.getLastName() != null ? p.getLastName().trim() : ""
        ).stream().filter(s -> !s.isEmpty()).reduce((a, b) -> a + " " + b).orElse(p.getPmrn());
    }

    private String normalizeSource(String source) {
        return "ACTUAL".equalsIgnoreCase(source) ? "ACTUAL" : "ALL";
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
