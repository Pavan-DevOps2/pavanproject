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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class MrdFileService {

    private final MrdFileRecordRepository fileRepository;
    private final MrdRackLocationRepository rackRepository;
    private final MrdDeficiencyTemplateRepository templateRepository;
    private final MrdFileDeficiencyRepository deficiencyRepository;
    private final MrdFileMovementRepository movementRepository;
    private final MrdEncounterDiagnosisRepository diagnosisRepository;
    private final MrdIcdCodeRepository icdCodeRepository;
    private final IpAdmissionRepository ipAdmissionRepository;
    private final IpDischargeSummaryRepository dischargeSummaryRepository;
    private final OpConsultationRepository opConsultationRepository;
    private final OpClinicalConsultationRepository opClinicalRepository;
    private final IdSequenceService idSequenceService;

    public MrdFileService(
        MrdFileRecordRepository fileRepository,
        MrdRackLocationRepository rackRepository,
        MrdDeficiencyTemplateRepository templateRepository,
        MrdFileDeficiencyRepository deficiencyRepository,
        MrdFileMovementRepository movementRepository,
        MrdEncounterDiagnosisRepository diagnosisRepository,
        MrdIcdCodeRepository icdCodeRepository,
        IpAdmissionRepository ipAdmissionRepository,
        IpDischargeSummaryRepository dischargeSummaryRepository,
        OpConsultationRepository opConsultationRepository,
        OpClinicalConsultationRepository opClinicalRepository,
        IdSequenceService idSequenceService
    ) {
        this.fileRepository = fileRepository;
        this.rackRepository = rackRepository;
        this.templateRepository = templateRepository;
        this.deficiencyRepository = deficiencyRepository;
        this.movementRepository = movementRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.icdCodeRepository = icdCodeRepository;
        this.ipAdmissionRepository = ipAdmissionRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.opConsultationRepository = opConsultationRepository;
        this.opClinicalRepository = opClinicalRepository;
        this.idSequenceService = idSequenceService;
    }

    @Transactional(readOnly = true)
    public List<PendingReceiptIpResponse> listPendingReceiptIp(String q, String patientSource) {
        String needle = q == null ? "" : q.trim().toLowerCase();
        String source = "ACTUAL".equalsIgnoreCase(patientSource) ? "ACTUAL" : "ALL";
        List<IpAdmission> discharged = ipAdmissionRepository.findDischargedInRange(null, null);
        if (discharged.isEmpty()) return List.of();

        Set<Long> alreadyReceivedAdmIds = new HashSet<>();
        for (MrdFileRecord f : fileRepository.findAll()) {
            if (f.getIpAdmission() != null) {
                alreadyReceivedAdmIds.add(f.getIpAdmission().getId());
            }
        }

        Map<String, IpDischargeSummary> summaryByIpid = new HashMap<>();
        for (IpDischargeSummary s : dischargeSummaryRepository.search("", "ALL")) {
            summaryByIpid.put(s.getIpid().toUpperCase(), s);
        }

        List<PendingReceiptIpResponse> rows = new ArrayList<>();
        for (IpAdmission a : discharged) {
            if (alreadyReceivedAdmIds.contains(a.getId())) continue;
            String admSource = a.getDataSource() != null ? a.getDataSource() : "ACTUAL";
            if ("ACTUAL".equals(source) && !"ACTUAL".equalsIgnoreCase(admSource)) continue;

            String patName = formatPatientName(a.getPatient());
            if (!needle.isEmpty()) {
                boolean match = containsIgnoreCase(a.getIpid(), needle)
                    || containsIgnoreCase(a.getPmrn(), needle)
                    || containsIgnoreCase(patName, needle)
                    || containsIgnoreCase(a.getDoctor(), needle)
                    || containsIgnoreCase(a.getSpecialization(), needle);
                if (!match) continue;
            }
            IpDischargeSummary ds = summaryByIpid.get(a.getIpid().toUpperCase());
            rows.add(new PendingReceiptIpResponse(
                a.getId(),
                a.getIpid(),
                a.getPmrn(),
                patName,
                a.getSpecialization(),
                a.getDoctor(),
                a.getWardName(),
                a.getBedNumber(),
                a.getAdmitDateTime(),
                a.getDischargeDateTime(),
                Boolean.TRUE.equals(a.getMlc()),
                a.getMlcNumber(),
                ds != null ? ds.getDischargeType() : null,
                ds != null ? ds.getConditionOnDischarge() : null,
                ds != null ? ds.getFinalDiagnosis() : a.getProvisionalDiagnosis(),
                admSource
            ));
            if (rows.size() >= 100) break;
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<FileRecordResponse> listFiles(
        String q,
        String status,
        String encounterType,
        String movementStatus,
        boolean mlcOnly,
        String patientSource,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<MrdFileRecord> result = fileRepository.search(
            q == null ? "" : q.trim(),
            trimToNull(status),
            trimToNull(encounterType),
            trimToNull(movementStatus),
            mlcOnly,
            "ACTUAL".equalsIgnoreCase(patientSource) ? "ACTUAL" : "ALL",
            pageable
        );
        return LabPageResponse.from(result, FileRecordResponse::from);
    }

    @Transactional(readOnly = true)
    public FileDetailResponse getFileDetail(Long fileId) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        List<DeficiencyResponse> defs = deficiencyRepository.findByMrdFileIdOrderByStatusAscIdDesc(fileId)
            .stream().map(DeficiencyResponse::from).toList();
        List<FileMovementResponse> movs = movementRepository.findByMrdFileIdOrderByIssuedAtDescIdDesc(fileId)
            .stream().map(FileMovementResponse::from).toList();
        List<EncounterDiagnosisResponse> diags = diagnosisRepository.findByMrdFileIdOrderByDiagnosisTypeAscIdAsc(fileId)
            .stream().map(EncounterDiagnosisResponse::from).toList();

        IpDischargeSummary ds = f.getIpid() != null
            ? dischargeSummaryRepository.findByIpidWithAdmission(f.getIpid()).orElse(null)
            : null;
        OpClinicalConsultation opClin = f.getOpid() != null
            ? opClinicalRepository.findDetailedByOpid(f.getOpid()).orElse(null)
            : null;

        return new FileDetailResponse(
            FileRecordResponse.from(f),
            defs,
            movs,
            diags,
            ds != null ? ds.getAdmissionDiagnosis() : null,
            ds != null ? ds.getFinalDiagnosis() : null,
            ds != null ? ds.getProceduresPerformed() : null,
            ds != null ? ds.getDischargeType() : null,
            ds != null ? ds.getConditionOnDischarge() : null,
            opClin != null ? opClin.getProvisionalDiagnosis() : null,
            opClin != null ? opClin.getIcdCode() : null
        );
    }

    @Transactional
    public FileRecordResponse receiveFile(ReceiveFileRequest req) {
        String encType = req.encounterType() != null ? req.encounterType().trim().toUpperCase() : "IP";
        MrdFileRecord f = new MrdFileRecord();
        f.setEncounterType(encType);

        if ("IP".equals(encType)) {
            if (req.ipAdmissionId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ipAdmissionId is required for IP file receipt.");
            }
            if (fileRepository.existsByIpAdmissionId(req.ipAdmissionId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "MRD file already exists for this IP admission.");
            }
            IpAdmission adm = ipAdmissionRepository.findById(req.ipAdmissionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found."));
            Patient p = adm.getPatient();
            f.setPatient(p);
            f.setIpAdmission(adm);
            f.setPmrn(adm.getPmrn());
            f.setIpid(adm.getIpid());
            f.setOpid(adm.getOpid());
            f.setPatientName(formatPatientName(p));
            f.setDepartment(adm.getSpecialization());
            f.setDoctorName(adm.getDoctor());
            f.setAdmitOrVisitDate(adm.getAdmitDateTime() != null ? adm.getAdmitDateTime().toLocalDate() : LocalDate.now());
            f.setDischargeDate(adm.getDischargeDateTime() != null ? adm.getDischargeDateTime().toLocalDate() : LocalDate.now());
            f.setMlcFlag(Boolean.TRUE.equals(adm.getMlc()) || Boolean.TRUE.equals(p.getMlc()));
            f.setMlcNumber(adm.getMlcNumber() != null ? adm.getMlcNumber() : p.getMlcNumber());
            f.setDataSource(adm.getDataSource() != null ? adm.getDataSource() : "ACTUAL");
        } else {
            String opid = trimToNull(req.opid());
            if (opid == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "opid is required for OP file registration.");
            }
            OpConsultation oc = opConsultationRepository.findByOpidWithPatient(opid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP consultation not found: " + opid));
            if (fileRepository.existsByOpConsultationId(oc.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "MRD file already exists for OPID " + oc.getOpid());
            }
            Patient p = oc.getPatient();
            f.setPatient(p);
            f.setOpConsultation(oc);
            f.setPmrn(p.getPmrn());
            f.setOpid(oc.getOpid());
            f.setPatientName(formatPatientName(p));
            f.setDepartment(oc.getSpecialization());
            f.setDoctorName(oc.getDoctor());
            f.setAdmitOrVisitDate(oc.getRegistrationDate() != null ? oc.getRegistrationDate() : LocalDate.now());
            f.setDischargeDate(f.getAdmitOrVisitDate());
            f.setMlcFlag(Boolean.TRUE.equals(p.getMlc()));
            f.setMlcNumber(p.getMlcNumber());
            f.setDataSource(oc.getDataSource() != null ? oc.getDataSource() : "ACTUAL");
        }

        if (req.rackLocationId() != null) {
            MrdRackLocation rack = rackRepository.findById(req.rackLocationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selected rack location not found."));
            f.setRackLocation(rack);
        }
        f.setShelfCode(trimToNull(req.shelfCode()));
        f.setBoxNumber(trimToNull(req.boxNumber()));

        int retYears = req.retentionYears() != null
            ? req.retentionYears()
            : (f.isMlcFlag() ? 25 : 7);
        f.setRetentionYears(retYears);
        LocalDate baseDate = f.getDischargeDate() != null ? f.getDischargeDate() : LocalDate.now();
        f.setRetentionUntil(baseDate.plusYears(retYears));
        f.setLegalHold(Boolean.TRUE.equals(req.legalHold()) || f.isMlcFlag());

        f.setMrdFileNumber(nextCode("MRD_FILE", "MRD"));
        f.setReceivedAt(LocalDateTime.now());
        f.setReceivedBy(SecurityUtils.currentUsernameOrSystem());
        f.setCurrentMovementStatus("IN_MRD");
        f.setStatus("READY_FOR_CODING");
        f.setRemarks(trimToNull(req.remarks()));

        MrdFileRecord saved = fileRepository.save(f);
        if (Boolean.TRUE.equals(req.runChecklist())) {
            seedStandardDeficienciesInternal(saved);
        }
        return FileRecordResponse.from(saved);
    }

    @Transactional
    public FileRecordResponse updateFileLocation(Long fileId, UpdateFileLocationRequest req) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        if (req.rackLocationId() != null) {
            MrdRackLocation rack = rackRepository.findById(req.rackLocationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rack location not found."));
            f.setRackLocation(rack);
        }
        if (req.shelfCode() != null) f.setShelfCode(trimToNull(req.shelfCode()));
        if (req.boxNumber() != null) f.setBoxNumber(trimToNull(req.boxNumber()));
        if (req.legalHold() != null) f.setLegalHold(req.legalHold());
        if (req.retentionYears() != null) {
            f.setRetentionYears(req.retentionYears());
            LocalDate baseDate = f.getDischargeDate() != null ? f.getDischargeDate() : LocalDate.now();
            f.setRetentionUntil(baseDate.plusYears(req.retentionYears()));
        }
        if (req.remarks() != null) f.setRemarks(trimToNull(req.remarks()));
        return FileRecordResponse.from(fileRepository.save(f));
    }

    @Transactional
    public FileRecordResponse archiveFile(Long fileId) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        if (f.getOpenDeficiencyCount() > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot archive a file while open deficiencies remain.");
        }
        if ("CHECKED_OUT".equalsIgnoreCase(f.getCurrentMovementStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot archive a file that is currently checked out.");
        }
        f.setStatus("ARCHIVED");
        f.setArchivedAt(LocalDateTime.now());
        f.setArchivedBy(SecurityUtils.currentUsernameOrSystem());
        return FileRecordResponse.from(fileRepository.save(f));
    }

    // ---- Deficiencies ----

    @Transactional
    public List<DeficiencyResponse> seedStandardDeficiencies(Long fileId) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        seedStandardDeficienciesInternal(f);
        return deficiencyRepository.findByMrdFileIdOrderByStatusAscIdDesc(fileId)
            .stream().map(DeficiencyResponse::from).toList();
    }

    private void seedStandardDeficienciesInternal(MrdFileRecord f) {
        List<MrdFileDeficiency> existing = deficiencyRepository.findByMrdFileIdOrderByStatusAscIdDesc(f.getId());
        Set<Long> existingTplIds = new HashSet<>();
        for (MrdFileDeficiency d : existing) {
            if (d.getTemplate() != null) existingTplIds.add(d.getTemplate().getId());
        }
        List<MrdDeficiencyTemplate> templates = templateRepository.findByActiveTrueOrderByDisplayOrderAscItemNameAsc();
        for (MrdDeficiencyTemplate tpl : templates) {
            if (!tpl.isMandatory() || existingTplIds.contains(tpl.getId())) continue;
            MrdFileDeficiency d = new MrdFileDeficiency();
            d.setMrdFile(f);
            d.setTemplate(tpl);
            d.setItemName(tpl.getItemName());
            d.setCategory(tpl.getCategory());
            d.setStatus("OPEN");
            d.setAssignedTo(f.getDoctorName());
            d.setDueDate(LocalDate.now().plusDays(tpl.getDefaultDueDays() != null ? tpl.getDefaultDueDays() : 3));
            deficiencyRepository.save(d);
        }
        syncFileDeficiencyState(f);
    }

    @Transactional
    public DeficiencyResponse addDeficiency(Long fileId, DeficiencyRequest req) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        MrdDeficiencyTemplate tpl = req.templateId() != null
            ? templateRepository.findById(req.templateId()).orElse(null)
            : null;
        MrdFileDeficiency d = new MrdFileDeficiency();
        d.setMrdFile(f);
        d.setTemplate(tpl);
        d.setItemName(req.itemName().trim());
        d.setCategory(req.category().trim().toUpperCase());
        d.setStatus("OPEN");
        d.setAssignedTo(trimToNull(req.assignedTo()) != null ? trimToNull(req.assignedTo()) : f.getDoctorName());
        d.setDueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(3));
        d.setNotes(trimToNull(req.notes()));
        MrdFileDeficiency saved = deficiencyRepository.save(d);
        syncFileDeficiencyState(f);
        return DeficiencyResponse.from(saved);
    }

    @Transactional
    public DeficiencyResponse resolveDeficiency(Long deficiencyId, ResolveDeficiencyRequest req) {
        MrdFileDeficiency d = deficiencyRepository.findById(deficiencyId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deficiency item not found."));
        String nextStatus = req.status().trim().toUpperCase();
        if (!List.of("OPEN", "RESOLVED", "WAIVED").contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid deficiency status: " + nextStatus);
        }
        d.setStatus(nextStatus);
        if ("OPEN".equals(nextStatus)) {
            d.setResolvedAt(null);
            d.setResolvedBy(null);
        } else {
            d.setResolvedAt(LocalDateTime.now());
            d.setResolvedBy(SecurityUtils.currentUsernameOrSystem());
        }
        if (req.notes() != null) d.setNotes(trimToNull(req.notes()));
        MrdFileDeficiency saved = deficiencyRepository.save(d);
        syncFileDeficiencyState(d.getMrdFile());
        return DeficiencyResponse.from(saved);
    }

    private void syncFileDeficiencyState(MrdFileRecord f) {
        int openCount = (int) deficiencyRepository.countByMrdFileIdAndStatus(f.getId(), "OPEN");
        f.setOpenDeficiencyCount(openCount);
        if (openCount > 0) {
            if (!"CODED".equalsIgnoreCase(f.getStatus()) && !"ARCHIVED".equalsIgnoreCase(f.getStatus())) {
                f.setStatus("DEFICIENT");
            }
        } else if ("DEFICIENT".equalsIgnoreCase(f.getStatus()) || "RECEIVED".equalsIgnoreCase(f.getStatus())) {
            long diagCount = diagnosisRepository.countByMrdFileId(f.getId());
            f.setStatus(diagCount > 0 ? "CODED" : "READY_FOR_CODING");
        }
        fileRepository.save(f);
    }

    // ---- File Movements ----

    @Transactional(readOnly = true)
    public List<FileMovementResponse> listMovements(String status) {
        return movementRepository.findAllWithFile(trimToNull(status))
            .stream().map(FileMovementResponse::from).toList();
    }

    @Transactional
    public FileMovementResponse checkoutFile(Long fileId, FileCheckoutRequest req) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        if ("CHECKED_OUT".equalsIgnoreCase(f.getCurrentMovementStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "File is already checked out. Record return first.");
        }
        MrdFileMovement m = new MrdFileMovement();
        m.setMovementCode(nextCode("MRD_MOV", "MOV"));
        m.setMrdFile(f);
        m.setStatus("CHECKED_OUT");
        m.setBorrowedBy(req.borrowedBy().trim());
        m.setBorrowerDepartment(trimToNull(req.borrowerDepartment()));
        m.setPurpose(req.purpose().trim().toUpperCase());
        m.setIssuedAt(LocalDateTime.now());
        m.setDueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(3));
        m.setIssuedBy(SecurityUtils.currentUsernameOrSystem());
        m.setRemarks(trimToNull(req.remarks()));
        MrdFileMovement saved = movementRepository.save(m);

        f.setCurrentMovementStatus("CHECKED_OUT");
        fileRepository.save(f);
        return FileMovementResponse.from(saved);
    }

    @Transactional
    public FileMovementResponse returnFile(Long fileId, FileReturnRequest req) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        MrdFileMovement active = movementRepository.findFirstByMrdFileIdAndStatusOrderByIssuedAtDesc(fileId, "CHECKED_OUT")
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No active checked-out movement found for this file."));
        active.setStatus("RETURNED");
        active.setReturnedAt(LocalDateTime.now());
        active.setReceivedBackBy(SecurityUtils.currentUsernameOrSystem());
        if (req != null && trimToNull(req.remarks()) != null) {
            String prev = active.getRemarks() != null ? active.getRemarks() + " | Return: " : "Return: ";
            active.setRemarks(prev + req.remarks().trim());
        }
        MrdFileMovement saved = movementRepository.save(active);

        f.setCurrentMovementStatus("IN_MRD");
        fileRepository.save(f);
        return FileMovementResponse.from(saved);
    }

    // ---- ICD-10 Coding ----

    @Transactional
    public EncounterDiagnosisResponse addDiagnosis(Long fileId, EncounterDiagnosisRequest req) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        MrdIcdCode ref = req.icdCodeId() != null
            ? icdCodeRepository.findById(req.icdCodeId()).orElse(null)
            : icdCodeRepository.findByIcdCodeIgnoreCase(req.icdCode().trim()).orElse(null);

        MrdEncounterDiagnosis diag = new MrdEncounterDiagnosis();
        diag.setMrdFile(f);
        diag.setIcdCodeRef(ref);
        diag.setIcdCode(req.icdCode().trim().toUpperCase());
        diag.setIcdTitle(req.icdTitle().trim());
        diag.setDiagnosisType(req.diagnosisType().trim().toUpperCase());
        diag.setCodedBy(SecurityUtils.currentUsernameOrSystem());
        diag.setCodedAt(LocalDateTime.now());
        diag.setNotes(trimToNull(req.notes()));
        MrdEncounterDiagnosis saved = diagnosisRepository.save(diag);

        if (f.getCodedAt() == null) {
            f.setCodedAt(LocalDateTime.now());
            f.setCodedBy(SecurityUtils.currentUsernameOrSystem());
        }
        if (f.getOpenDeficiencyCount() == 0 && !"ARCHIVED".equalsIgnoreCase(f.getStatus())) {
            f.setStatus("CODED");
        }
        fileRepository.save(f);
        return EncounterDiagnosisResponse.from(saved);
    }

    @Transactional
    public EncounterDiagnosisResponse verifyDiagnosis(Long diagnosisId) {
        MrdEncounterDiagnosis diag = diagnosisRepository.findById(diagnosisId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coded diagnosis entry not found."));
        diag.setVerified(true);
        diag.setVerifiedBy(SecurityUtils.currentUsernameOrSystem());
        diag.setVerifiedAt(LocalDateTime.now());
        return EncounterDiagnosisResponse.from(diagnosisRepository.save(diag));
    }

    @Transactional
    public void deleteDiagnosis(Long diagnosisId) {
        MrdEncounterDiagnosis diag = diagnosisRepository.findById(diagnosisId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Coded diagnosis entry not found."));
        MrdFileRecord f = diag.getMrdFile();
        diagnosisRepository.delete(diag);
        if (f != null && diagnosisRepository.countByMrdFileId(f.getId()) == 0 && "CODED".equalsIgnoreCase(f.getStatus())) {
            f.setStatus(f.getOpenDeficiencyCount() > 0 ? "DEFICIENT" : "READY_FOR_CODING");
            f.setCodedAt(null);
            f.setCodedBy(null);
            fileRepository.save(f);
        }
    }

    @Transactional
    public FileRecordResponse markCoded(Long fileId) {
        MrdFileRecord f = fileRepository.findByIdWithDetails(fileId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MRD file record not found."));
        if (diagnosisRepository.countByMrdFileId(fileId) == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assign at least one ICD-10 diagnosis/procedure code first.");
        }
        f.setCodedAt(LocalDateTime.now());
        f.setCodedBy(SecurityUtils.currentUsernameOrSystem());
        if (!"ARCHIVED".equalsIgnoreCase(f.getStatus())) {
            f.setStatus("CODED");
        }
        return FileRecordResponse.from(fileRepository.save(f));
    }

    // ---- Helpers ----

    private String nextCode(String seqKey, String prefix) {
        int year = LocalDate.now().getYear();
        long next = idSequenceService.nextSequence(seqKey + "_" + year, () -> 0L);
        return String.format("%s-%d-%05d", prefix, year, next);
    }

    private String formatPatientName(Patient p) {
        if (p == null) return "-";
        return List.of(
            p.getTitle() != null ? p.getTitle().trim() : "",
            p.getFirstName() != null ? p.getFirstName().trim() : "",
            p.getMiddleName() != null ? p.getMiddleName().trim() : "",
            p.getLastName() != null ? p.getLastName().trim() : ""
        ).stream().filter(s -> !s.isEmpty()).reduce((a, b) -> a + " " + b).orElse(p.getPmrn());
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
