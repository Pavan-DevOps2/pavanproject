package com.hospital.management.service;

import com.hospital.management.dto.BloodBankDtos.*;
import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.entity.BbBloodCollection;
import com.hospital.management.entity.BbBloodIssue;
import com.hospital.management.entity.BbBloodRequest;
import com.hospital.management.entity.BbBloodReturn;
import com.hospital.management.entity.BbComponentUnit;
import com.hospital.management.entity.BbCrossmatch;
import com.hospital.management.entity.BbDonor;
import com.hospital.management.entity.BbLabScreening;
import com.hospital.management.entity.BbTransfusionMonitor;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.BbBloodCollectionRepository;
import com.hospital.management.repository.BbBloodIssueRepository;
import com.hospital.management.repository.BbBloodRequestRepository;
import com.hospital.management.repository.BbBloodReturnRepository;
import com.hospital.management.repository.BbComponentUnitRepository;
import com.hospital.management.repository.BbCrossmatchRepository;
import com.hospital.management.repository.BbDonorRepository;
import com.hospital.management.repository.BbLabScreeningRepository;
import com.hospital.management.repository.BbTransfusionMonitorRepository;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

@Service
public class BloodBankService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final List<String> BLOOD_GROUPS = List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Other");
    private static final List<String> COMPONENTS = List.of(
        "WHOLE_BLOOD",
        "PRBC",
        "WASHED_RBC",
        "FFP",
        "PRP",
        "PLATELET_RDP",
        "PLATELET_SDP",
        "SINGLE_DONOR_PLASMA",
        "CRYOPRECIPITATE",
        "CRYO_POOR_PLASMA",
        "OTHERS"
    );

    private final BbDonorRepository donorRepository;
    private final BbBloodCollectionRepository collectionRepository;
    private final BbLabScreeningRepository labScreeningRepository;
    private final BbComponentUnitRepository componentUnitRepository;
    private final BbBloodRequestRepository bloodRequestRepository;
    private final BbCrossmatchRepository crossmatchRepository;
    private final BbBloodIssueRepository bloodIssueRepository;
    private final BbTransfusionMonitorRepository transfusionRepository;
    private final BbBloodReturnRepository returnRepository;
    private final PatientRepository patientRepository;
    private final IpAdmissionRepository admissionRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final ObjectProvider<IpBillingService> billingServiceProvider;

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    public BloodBankService(
        BbDonorRepository donorRepository,
        BbBloodCollectionRepository collectionRepository,
        BbLabScreeningRepository labScreeningRepository,
        BbComponentUnitRepository componentUnitRepository,
        BbBloodRequestRepository bloodRequestRepository,
        BbCrossmatchRepository crossmatchRepository,
        BbBloodIssueRepository bloodIssueRepository,
        BbTransfusionMonitorRepository transfusionRepository,
        BbBloodReturnRepository returnRepository,
        PatientRepository patientRepository,
        IpAdmissionRepository admissionRepository,
        ServiceMasterRepository serviceMasterRepository,
        ObjectProvider<IpBillingService> billingServiceProvider
    ) {
        this.donorRepository = donorRepository;
        this.collectionRepository = collectionRepository;
        this.labScreeningRepository = labScreeningRepository;
        this.componentUnitRepository = componentUnitRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.crossmatchRepository = crossmatchRepository;
        this.bloodIssueRepository = bloodIssueRepository;
        this.transfusionRepository = transfusionRepository;
        this.returnRepository = returnRepository;
        this.patientRepository = patientRepository;
        this.admissionRepository = admissionRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.billingServiceProvider = billingServiceProvider;
    }

    // ---- Dashboard ----

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        List<BbComponentUnit> units = componentUnitRepository.search(null, null, "ALL", "ALL");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();

        long totalUnits = units.stream().filter(u -> !Set.of("ISSUED", "TRANSFUSED", "DISCARDED", "EXPIRED").contains(u.getStockStatus())).count();
        long availableUnits = units.stream().filter(u -> "AVAILABLE".equalsIgnoreCase(u.getStockStatus())).count();
        long quarantineUnits = units.stream().filter(u -> "QUARANTINE".equalsIgnoreCase(u.getStockStatus())).count();
        long discardUnits = units.stream().filter(u -> "DISCARDED".equalsIgnoreCase(u.getStockStatus())).count();
        long nearExpiry = units.stream()
            .filter(u -> "AVAILABLE".equalsIgnoreCase(u.getStockStatus()) || "RESERVED".equalsIgnoreCase(u.getStockStatus()))
            .filter(u -> u.getExpiryDateTime() != null && !u.getExpiryDateTime().isBefore(now) && u.getExpiryDateTime().isBefore(now.plusDays(5)))
            .count();

        long todaysCollection = collectionRepository.countByCollectionDateTimeBetween(todayStart, todayEnd);
        long todaysIssue = bloodIssueRepository.countByIssueDateTimeBetween(todayStart, todayEnd);
        long pendingRequests = bloodRequestRepository.search(null, "ALL").stream()
            .filter(r -> !Set.of("ISSUED", "CANCELLED").contains(r.getStatus()))
            .count();

        List<StockMatrixRow> matrix = BLOOD_GROUPS.stream()
            .map(bg -> {
                Map<String, Long> byComp = new LinkedHashMap<>();
                long rowTotal = 0;
                for (String comp : COMPONENTS) {
                    long cnt = units.stream()
                        .filter(u -> "AVAILABLE".equalsIgnoreCase(u.getStockStatus()))
                        .filter(u -> matchesBloodGroup(bg, u.getBloodGroup()) && comp.equalsIgnoreCase(u.getComponentType()))
                        .count();
                    byComp.put(comp, cnt);
                    rowTotal += cnt;
                }
                return new StockMatrixRow(bg, rowTotal, byComp);
            })
            .toList();

        return new DashboardResponse(
            totalUnits, availableUnits, todaysCollection, todaysIssue,
            pendingRequests, nearExpiry, discardUnits, quarantineUnits, matrix
        );
    }

    // ---- 1. Donor Registration & Screening ----

    @Transactional(readOnly = true)
    public List<DonorResponse> listDonors(String query, String bloodGroup, String deferralStatus) {
        return donorRepository.search(trimToNull(query), trimToNull(bloodGroup), trimOrDefault(deferralStatus, "ALL"))
            .stream().map(DonorResponse::from).toList();
    }

    @Transactional
    public DonorResponse registerDonor(DonorRequest r) {
        BbDonor d = new BbDonor();
        d.setDonorCode(nextCode("DON-", donorRepository.findMaxCodeByPrefix("DON-" + LocalDate.now().format(DATE)), donorRepository::existsByDonorCode));
        applyDonorFields(d, r);
        return DonorResponse.from(donorRepository.save(d));
    }

    @Transactional
    public DonorResponse updateDonor(Long id, DonorRequest r) {
        BbDonor d = donorRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor not found"));
        applyDonorFields(d, r);
        return DonorResponse.from(donorRepository.save(d));
    }

    private void applyDonorFields(BbDonor d, DonorRequest r) {
        d.setFullName(r.fullName().trim());
        d.setDob(r.dob());
        Integer resolvedAge = r.age();
        if (resolvedAge == null && r.dob() != null) {
            resolvedAge = Period.between(r.dob(), LocalDate.now()).getYears();
        }
        d.setAge(resolvedAge);
        d.setGender(r.gender().trim());
        d.setMobileNumber(r.mobileNumber().trim());
        d.setAddress(trimToNull(r.address()));
        d.setBloodGroup(r.bloodGroup().trim().toUpperCase());
        String idProofType = trimToNull(r.idProofType());
        String idProofNumber = trimToNull(r.idProofNumber());
        if (idProofType == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID proof type is required");
        }
        if (idProofNumber == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID proof number is required");
        }
        if ("Aadhaar".equalsIgnoreCase(idProofType) && !idProofNumber.matches("^\\d{12}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aadhaar number must be exactly 12 digits");
        }
        d.setIdProofType(idProofType);
        d.setIdProofNumber(idProofNumber);
        d.setDonorType(trimOrDefault(r.donorType(), "VOLUNTARY").toUpperCase());
        d.setPreviousDonation(Boolean.TRUE.equals(r.previousDonation()));
        d.setLastDonationDate(r.lastDonationDate());
        d.setWeightKg(r.weightKg());
        d.setHemoglobinGdl(r.hemoglobinGdl());
        d.setBpSystolic(r.bpSystolic());
        d.setBpDiastolic(r.bpDiastolic());
        d.setPulseBpm(r.pulseBpm());
        d.setDeferralStatus(trimOrDefault(r.deferralStatus(), "ELIGIBLE").toUpperCase());
        d.setDeferralReason(trimToNull(r.deferralReason()));
        d.setDeferralUntilDate(r.deferralUntilDate());
    }

    // ---- 2. Blood Collection ----

    @Transactional(readOnly = true)
    public List<CollectionResponse> listCollections(String query, String labStatus) {
        return collectionRepository.search(trimToNull(query), trimOrDefault(labStatus, "ALL"))
            .stream().map(CollectionResponse::from).toList();
    }

    @Transactional
    public CollectionResponse recordCollection(CollectionRequest r) {
        BbDonor donor = donorRepository.findById(r.donorId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donor not found"));
        if ("PERMANENT_DEFERRED".equalsIgnoreCase(donor.getDeferralStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donor is permanently deferred");
        }
        if ("TEMPORARY_DEFERRED".equalsIgnoreCase(donor.getDeferralStatus())
            && (donor.getDeferralUntilDate() == null || !donor.getDeferralUntilDate().isBefore(LocalDate.now()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donor is temporarily deferred until " + donor.getDeferralUntilDate());
        }
        String bagNo = r.collectionBagNumber().trim().toUpperCase();
        if (collectionRepository.existsByCollectionBagNumberIgnoreCase(bagNo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Collection bag number already exists: " + bagNo);
        }

        LocalDateTime colTime = r.collectionDateTime() != null ? r.collectionDateTime() : LocalDateTime.now();
        BbBloodCollection c = new BbBloodCollection();
        c.setDonationCode(nextCode("COL-", collectionRepository.findMaxCodeByPrefix("COL-" + colTime.toLocalDate().format(DATE)), collectionRepository::existsByDonationCode));
        c.setDonor(donor);
        c.setBloodGroup(donor.getBloodGroup());
        c.setDonationType(trimOrDefault(r.donationType(), "WHOLE_BLOOD").toUpperCase());
        c.setCollectionDateTime(colTime);
        c.setCollectionBagNumber(bagNo);
        c.setBagType(trimOrDefault(r.bagType(), "TRIPLE").toUpperCase());
        c.setCollectionVolumeMl(r.collectionVolumeMl() != null ? r.collectionVolumeMl() : 350);
        c.setPhlebotomist(trimOrDefault(r.phlebotomist(), SecurityUtils.currentUsernameOrSystem()));
        c.setCollectionSite(trimToNull(r.collectionSite()));
        c.setAdverseReaction(trimOrDefault(r.adverseReaction(), "None"));
        c.setCollectionStatus(trimOrDefault(r.collectionStatus(), "COMPLETED").toUpperCase());
        c.setLabStatus("PENDING");

        BbBloodCollection saved = collectionRepository.save(c);
        if ("COMPLETED".equalsIgnoreCase(saved.getCollectionStatus())) {
            donor.setPreviousDonation(true);
            donor.setLastDonationDate(colTime.toLocalDate());
            donorRepository.save(donor);
        }
        return CollectionResponse.from(saved);
    }

    // ---- 3. Laboratory Testing (TTI + Grouping) ----

    @Transactional(readOnly = true)
    public List<LabScreeningResponse> listLabScreenings(String status) {
        return labScreeningRepository.search(trimOrDefault(status, "ALL"))
            .stream().map(LabScreeningResponse::from).toList();
    }

    @Transactional
    public LabScreeningResponse recordLabScreening(LabScreeningRequest r) {
        BbBloodCollection col = collectionRepository.findDetailedById(r.collectionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation collection not found"));

        boolean anyReactive = isReactive(r.hivStatus())
            || isReactive(r.hbsagStatus())
            || isReactive(r.hcvStatus())
            || isReactive(r.syphilisStatus())
            || isReactive(r.malariaStatus());

        String requestedStatus = trimOrDefault(r.finalStatus(), anyReactive ? "REACTIVE" : "SUITABLE").toUpperCase();
        if (anyReactive && "SUITABLE".equals(requestedStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Cannot mark unit SUITABLE when one or more TTI markers are REACTIVE"
            );
        }

        BbLabScreening s = labScreeningRepository.findByCollectionId(col.getId()).orElseGet(BbLabScreening::new);
        s.setCollection(col);
        s.setSampleBarcode(r.sampleBarcode().trim().toUpperCase());
        s.setAboGroup(r.aboGroup().trim().toUpperCase());
        s.setRhTyping(r.rhTyping().trim());
        s.setHivStatus(trimOrDefault(r.hivStatus(), "NON_REACTIVE").toUpperCase());
        s.setHbsagStatus(trimOrDefault(r.hbsagStatus(), "NON_REACTIVE").toUpperCase());
        s.setHcvStatus(trimOrDefault(r.hcvStatus(), "NON_REACTIVE").toUpperCase());
        s.setSyphilisStatus(trimOrDefault(r.syphilisStatus(), "NEGATIVE").toUpperCase());
        s.setMalariaStatus(trimOrDefault(r.malariaStatus(), "NOT_FOUND").toUpperCase());
        s.setTestMethod(trimToNull(r.testMethod()));
        s.setKitLotNumber(trimToNull(r.kitLotNumber()));
        s.setTechnician(trimOrDefault(r.technician(), SecurityUtils.currentUsernameOrSystem()));
        s.setVerifiedBy(trimToNull(r.verifiedBy()));
        s.setTestedAt(LocalDateTime.now());
        s.setFinalStatus(anyReactive ? "REACTIVE" : requestedStatus);

        BbLabScreening saved = labScreeningRepository.save(s);

        // Update confirmed blood group & lab status on collection + linked units
        String confirmedGroup = formatBloodGroup(s.getAboGroup(), s.getRhTyping());
        col.setLabStatus(saved.getFinalStatus());
        if (confirmedGroup != null) {
            col.setBloodGroup(confirmedGroup);
        }
        collectionRepository.save(col);

        List<BbComponentUnit> units = componentUnitRepository.findByCollectionId(col.getId());
        for (BbComponentUnit u : units) {
            if (confirmedGroup != null) u.setBloodGroup(confirmedGroup);
            if ("SUITABLE".equals(saved.getFinalStatus()) && "QUARANTINE".equals(u.getStockStatus())) {
                u.setStockStatus("AVAILABLE");
            } else if ("REACTIVE".equals(saved.getFinalStatus())) {
                u.setStockStatus("DISCARDED");
                u.setDiscardReason("TTI Reactive in Lab Screening");
            }
            componentUnitRepository.save(u);
        }

        return LabScreeningResponse.from(saved);
    }

    // ---- 4 & 5. Component Preparation & Blood Inventory ----

    @Transactional(readOnly = true)
    public List<ComponentUnitResponse> listInventory(String query, String bloodGroup, String componentType, String stockStatus) {
        return componentUnitRepository.search(
            trimToNull(query), trimToNull(bloodGroup), trimOrDefault(componentType, "ALL"), trimOrDefault(stockStatus, "ALL")
        ).stream().map(ComponentUnitResponse::from).toList();
    }

    @Transactional
    public ComponentUnitResponse prepareComponent(ComponentPrepRequest r) {
        BbBloodCollection col = collectionRepository.findDetailedById(r.collectionId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Donation collection not found"));
        if ("REACTIVE".equalsIgnoreCase(col.getLabStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot prepare components from a REACTIVE donation");
        }

        String compType = r.componentType().trim().toUpperCase();
        String bagNo = trimToNull(r.componentBagNumber());
        if (bagNo == null) {
            bagNo = nextCode("CMP-", componentUnitRepository.findMaxBagCodeByPrefix("CMP-" + LocalDate.now().format(DATE)), componentUnitRepository::existsByComponentBagNumberIgnoreCase);
        } else {
            bagNo = bagNo.toUpperCase();
            if (componentUnitRepository.existsByComponentBagNumberIgnoreCase(bagNo)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Component bag number already exists: " + bagNo);
            }
        }

        LocalDateTime prepDt = r.preparationDateTime() != null ? r.preparationDateTime() : LocalDateTime.now();
        LocalDateTime expiryDt = r.expiryDateTime() != null ? r.expiryDateTime() : calculateExpiry(col.getCollectionDateTime(), compType);

        BbComponentUnit u = new BbComponentUnit();
        u.setComponentBagNumber(bagNo);
        u.setCollection(col);
        u.setParentBagNumber(col.getCollectionBagNumber());
        u.setBloodGroup(col.getBloodGroup());
        u.setComponentType(compType);
        u.setVolumeMl(r.volumeMl() != null ? r.volumeMl() : defaultVolumeForComponent(compType));
        u.setCollectionDateTime(col.getCollectionDateTime());
        u.setPreparationDateTime(prepDt);
        u.setExpiryDateTime(expiryDt);
        u.setStorageCentre(trimOrDefault(r.storageCentre(), "Main Hospital Blood Centre"));
        u.setStorageEquipment(trimOrDefault(r.storageEquipment(), defaultEquipmentForComponent(compType)));
        u.setShelfPosition(trimToNull(r.shelfPosition()));
        u.setPreparedBy(trimOrDefault(r.preparedBy(), SecurityUtils.currentUsernameOrSystem()));
        u.setVerifiedBy(trimToNull(r.verifiedBy()));
        u.setStockStatus("SUITABLE".equalsIgnoreCase(col.getLabStatus()) ? "AVAILABLE" : "QUARANTINE");

        return ComponentUnitResponse.from(componentUnitRepository.save(u));
    }

    @Transactional
    public ComponentUnitResponse updateUnitStatus(Long id, String nextStatus, String discardReason) {
        BbComponentUnit u = componentUnitRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood component unit not found"));
        String st = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!Set.of("AVAILABLE", "QUARANTINE", "EXPIRED", "DISCARDED").contains(st)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported manual inventory status: " + nextStatus);
        }
        if ("ISSUED".equalsIgnoreCase(u.getStockStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Issued unit must go through Blood Return workflow");
        }
        u.setStockStatus(st);
        if (discardReason != null) {
            u.setDiscardReason(trimToNull(discardReason));
        }
        if ("AVAILABLE".equals(st)) {
            u.setReservedRequestCode(null);
        }
        return ComponentUnitResponse.from(componentUnitRepository.save(u));
    }

    // ---- 6. Patient Blood Request & Sample Acceptance ----

    @Transactional(readOnly = true)
    public List<BloodRequestResponse> listRequests(String query, String status) {
        return bloodRequestRepository.search(trimToNull(query), trimOrDefault(status, "ALL"))
            .stream().map(BloodRequestResponse::from).toList();
    }

    @Transactional
    public BloodRequestResponse createBloodRequest(BloodRequestCreate r) {
        String inferredScope = trimToNull(r.ipid()) != null
            ? "IP"
            : (trimToNull(r.pmrn()) != null ? "OP" : "EXTERNAL");
        String scope = trimOrDefault(r.patientScope(), inferredScope).toUpperCase();
        IpAdmission adm = null;
        Patient patient = null;

        if (trimToNull(r.ipid()) != null) {
            adm = admissionRepository.findByIpidWithPatient(r.ipid().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + r.ipid()));
            patient = adm.getPatient();
            scope = "IP";
        } else if (trimToNull(r.pmrn()) != null) {
            patient = patientRepository.findByPmrn(r.pmrn().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found for UHID: " + r.pmrn()));
        }

        String pName = trimToNull(r.patientName());
        if (pName == null && patient != null) {
            pName = (patient.getFirstName() + " " + (patient.getLastName() != null ? patient.getLastName() : "")).trim();
        }
        if (pName == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient selection or name is required");
        }

        BbBloodRequest req = new BbBloodRequest();
        req.setRequestCode(nextCode("BBR-", bloodRequestRepository.findMaxCodeByPrefix("BBR-" + LocalDate.now().format(DATE)), bloodRequestRepository::existsByRequestCode));
        req.setRequestDateTime(LocalDateTime.now());
        req.setPatientScope(scope);
        req.setPatient(patient);
        req.setIpAdmission(adm);
        req.setPmrn(patient != null ? patient.getPmrn() : trimToNull(r.pmrn()));
        req.setOpid(adm != null ? adm.getOpid() : (patient != null ? patient.getOpid() : trimToNull(r.opid())));
        req.setIpid(adm != null ? adm.getIpid() : trimToNull(r.ipid()));
        req.setPatientName(pName);
        req.setAge(r.age() != null ? r.age() : (patient != null ? patient.getAge() : null));
        req.setGender(trimOrDefault(r.gender(), patient != null ? patient.getGender() : null));
        req.setWardOrDepartment(trimOrDefault(r.wardOrDepartment(), adm != null ? adm.getWardName() + " (" + adm.getSpecialization() + ")" : "OPD"));
        req.setBedNumber(trimOrDefault(r.bedNumber(), adm != null ? adm.getBedNumber() : null));
        req.setConsultantDoctor(trimOrDefault(r.consultantDoctor(), adm != null ? adm.getDoctor() : null));
        req.setDiagnosis(trimToNull(r.diagnosis()));
        req.setPatientBloodGroup(r.patientBloodGroup().trim().toUpperCase());
        req.setComponentRequired(r.componentRequired().trim().toUpperCase());
        req.setUnitsRequested(r.unitsRequested());
        req.setUnitsIssued(0);
        req.setRequiredDateTime(r.requiredDateTime());
        req.setPriority(trimOrDefault(r.priority(), "ROUTINE").toUpperCase());
        req.setIndication(trimToNull(r.indication()));
        req.setSpecialRequirements(trimToNull(r.specialRequirements()));
        req.setRequestedBy(SecurityUtils.currentUsernameOrSystem());
        req.setSampleDecision("PENDING");
        req.setStatus("REQUESTED");

        return BloodRequestResponse.from(bloodRequestRepository.save(req));
    }

    @Transactional
    public BloodRequestResponse recordSampleDecision(Long requestId, SampleDecisionRequest r) {
        BbBloodRequest req = bloodRequestRepository.findDetailedById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request not found"));

        String decision = r.sampleDecision().trim().toUpperCase();
        if (!Set.of("ACCEPTED", "REJECTED", "HOLD").contains(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sampleDecision: " + r.sampleDecision());
        }

        req.setSampleId(trimOrDefault(r.sampleId(), "SMP-" + req.getRequestCode()));
        req.setSampleCollectionDate(r.sampleCollectionDate());
        req.setSampleReceivedDate(LocalDateTime.now());
        req.setSampleReceivedBy(SecurityUtils.currentUsernameOrSystem());
        req.setSampleType(trimOrDefault(r.sampleType(), "EDTA").toUpperCase());
        req.setLabelVerified(Boolean.TRUE.equals(r.labelVerified()));
        req.setPatientIdVerified(Boolean.TRUE.equals(r.patientIdVerified()));
        req.setSampleCondition(trimOrDefault(r.sampleCondition(), "ACCEPTABLE").toUpperCase());
        req.setSampleVolumeMl(r.sampleVolumeMl());
        req.setCollectionStaff(trimToNull(r.collectionStaff()));
        req.setSampleDecision(decision);

        if ("ACCEPTED".equals(decision)) {
            req.setStatus("SAMPLE_RECEIVED");
        } else if ("REJECTED".equals(decision)) {
            req.setStatus("CANCELLED");
        }
        return BloodRequestResponse.from(bloodRequestRepository.save(req));
    }

    // ---- 7. Crossmatch ----

    @Transactional(readOnly = true)
    public List<CrossmatchResponse> listCrossmatches(Long requestId, String status) {
        return crossmatchRepository.search(requestId, trimOrDefault(status, "ALL"))
            .stream().map(CrossmatchResponse::from).toList();
    }

    @Transactional
    public CrossmatchResponse performCrossmatch(CrossmatchCreateRequest r) {
        BbBloodRequest req = bloodRequestRepository.findDetailedById(r.requestId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood request not found"));
        if (!"ACCEPTED".equalsIgnoreCase(req.getSampleDecision()) && !"STAT_EMERGENCY".equalsIgnoreCase(req.getPriority()) && !"EMERGENCY".equalsIgnoreCase(req.getPriority())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Accept patient blood sample before crossmatching (unless Emergency)");
        }

        BbComponentUnit unit = componentUnitRepository.findById(r.componentUnitId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood unit not found"));
        if (!"AVAILABLE".equalsIgnoreCase(unit.getStockStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Blood unit " + unit.getComponentBagNumber() + " is not AVAILABLE (current: " + unit.getStockStatus() + ")");
        }
        if (unit.getExpiryDateTime() != null && unit.getExpiryDateTime().isBefore(LocalDateTime.now())) {
            unit.setStockStatus("EXPIRED");
            componentUnitRepository.save(unit);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blood unit " + unit.getComponentBagNumber() + " has expired");
        }

        String result = r.crossmatchResult().trim().toUpperCase();
        if (!Set.of("COMPATIBLE", "INCOMPATIBLE").contains(result)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid crossmatchResult: " + r.crossmatchResult());
        }

        LocalDateTime now = LocalDateTime.now();
        int validHours = r.validityHours() != null && r.validityHours() > 0 ? r.validityHours() : 72;

        BbCrossmatch xm = new BbCrossmatch();
        xm.setCrossmatchCode(nextCode("XM-", crossmatchRepository.findMaxCodeByPrefix("XM-" + LocalDate.now().format(DATE)), crossmatchRepository::existsByCrossmatchCode));
        xm.setBloodRequest(req);
        xm.setComponentUnit(unit);
        xm.setPatientBloodGroup(req.getPatientBloodGroup());
        xm.setDonorBloodGroup(unit.getBloodGroup());
        xm.setComponentRequired(req.getComponentRequired());
        xm.setCompatibilityMethod(trimOrDefault(r.compatibilityMethod(), "GEL_CARD").toUpperCase());
        xm.setCrossmatchResult(result);
        xm.setPerformedBy(SecurityUtils.currentUsernameOrSystem());
        xm.setVerifiedBy(trimToNull(r.verifiedBy()));
        xm.setResultDateTime(now);
        xm.setValidUntil(now.plusHours(validHours));

        if ("COMPATIBLE".equals(result)) {
            xm.setStatus("RESERVED");
            unit.setStockStatus("RESERVED");
            unit.setReservedRequestCode(req.getRequestCode());
            componentUnitRepository.save(unit);
            if ("REQUESTED".equals(req.getStatus()) || "SAMPLE_RECEIVED".equals(req.getStatus())) {
                req.setStatus("CROSS_MATCHED");
                bloodRequestRepository.save(req);
            }
        } else {
            xm.setStatus("RELEASED");
        }

        return CrossmatchResponse.from(crossmatchRepository.save(xm));
    }

    // ---- 8. Blood Issue + IP Billing Integration ----

    @Transactional(readOnly = true)
    public List<BloodIssueResponse> listIssues(String query, String status) {
        return bloodIssueRepository.search(trimToNull(query), trimOrDefault(status, "ALL"))
            .stream().map(BloodIssueResponse::from).toList();
    }

    @Transactional
    public BloodIssueResponse issueBloodUnit(BloodIssueCreateRequest r) {
        BbCrossmatch xm = crossmatchRepository.findDetailedById(r.crossmatchId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crossmatch record not found"));
        if (!"COMPATIBLE".equalsIgnoreCase(xm.getCrossmatchResult()) || !"RESERVED".equalsIgnoreCase(xm.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only COMPATIBLE and RESERVED crossmatches can be issued");
        }

        BbBloodRequest req = xm.getBloodRequest();
        BbComponentUnit unit = xm.getComponentUnit();

        BbBloodIssue issue = new BbBloodIssue();
        issue.setIssueCode(nextCode("BBI-", bloodIssueRepository.findMaxCodeByPrefix("BBI-" + LocalDate.now().format(DATE)), bloodIssueRepository::existsByIssueCode));
        issue.setBloodRequest(req);
        issue.setComponentUnit(unit);
        issue.setCrossmatch(xm);
        issue.setIssueDateTime(LocalDateTime.now());
        issue.setIssuedBy(SecurityUtils.currentUsernameOrSystem());
        issue.setReceivedBy(trimToNull(r.receivedBy()));
        issue.setIssueStatus("ISSUED");

        boolean shouldBillIp = Boolean.TRUE.equals(r.postToBilling())
            && "IP".equalsIgnoreCase(req.getPatientScope())
            && req.getIpAdmission() != null
            && r.billingServiceId() != null;
        issue.setPostToBilling(shouldBillIp);
        issue.setBillingServiceId(r.billingServiceId());

        if (shouldBillIp) {
            IpBillingService billing = billingServiceProvider != null ? billingServiceProvider.getIfAvailable() : null;
            ServiceMaster svc = serviceMasterRepository.findDetailedById(r.billingServiceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selected Blood Centre tariff service not found"));
            IpAdmission adm = req.getIpAdmission();
            BigDecimal unitRate = resolveIpTierRate(svc, adm.getWardName(), adm.getBedType());
            if (billing != null) {
                IpBillingLedgerResponse ledger = billing.postCharge(new IpChargeRequest(
                    adm.getId(),
                    svc.getId(),
                    svc.getName() + " (" + unit.getComponentType() + " · " + unit.getComponentBagNumber() + ")",
                    svc.getCode(),
                    svc.getCategory() != null ? svc.getCategory().getName() : "Blood Centre",
                    1,
                    unitRate,
                    BigDecimal.ZERO,
                    "BLOOD_BANK",
                    null,
                    req.getPriority()
                ));
                if (ledger != null && ledger.charges() != null && !ledger.charges().isEmpty()) {
                    issue.setBilledChargeId(ledger.charges().get(0).id());
                }
            }
        }

        BbBloodIssue saved = bloodIssueRepository.save(issue);
        unit.setStockStatus("ISSUED");
        componentUnitRepository.save(unit);
        xm.setStatus("ISSUED");
        crossmatchRepository.save(xm);

        req.setUnitsIssued((req.getUnitsIssued() != null ? req.getUnitsIssued() : 0) + 1);
        req.setStatus(req.getUnitsIssued() >= req.getUnitsRequested() ? "ISSUED" : "PARTIALLY_ISSUED");
        bloodRequestRepository.save(req);

        return BloodIssueResponse.from(saved);
    }

    // ---- 9. Transfusion Monitoring ----

    @Transactional(readOnly = true)
    public List<TransfusionMonitorResponse> listTransfusions(String query) {
        return transfusionRepository.search(trimToNull(query)).stream()
            .map(TransfusionMonitorResponse::from).toList();
    }

    @Transactional
    public TransfusionMonitorResponse recordTransfusion(TransfusionMonitorRequest r) {
        BbBloodIssue issue = bloodIssueRepository.findDetailedById(r.issueId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood issue not found"));

        String status = trimOrDefault(r.status(), "IN_PROGRESS").toUpperCase();
        if (!Set.of("IN_PROGRESS", "COMPLETED", "ABORTED_REACTION").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported transfusion status: " + r.status());
        }

        BbTransfusionMonitor t = new BbTransfusionMonitor();
        t.setTransfusionCode(nextCode("TRN-", transfusionRepository.findMaxCodeByPrefix("TRN-" + LocalDate.now().format(DATE)), transfusionRepository::existsByTransfusionCode));
        t.setBloodIssue(issue);
        t.setTransfusionStartTime(r.transfusionStartTime() != null ? r.transfusionStartTime() : LocalDateTime.now());
        t.setTransfusionEndTime(r.transfusionEndTime());
        t.setNurseName(trimOrDefault(r.nurseName(), SecurityUtils.currentUsernameOrSystem()));
        t.setDoctorName(trimOrDefault(r.doctorName(), issue.getBloodRequest().getConsultantDoctor()));

        t.setBaselineTempC(r.baselineTempC());
        t.setBaselinePulse(r.baselinePulse());
        t.setBaselineBp(trimToNull(r.baselineBp()));
        t.setBaselineRespRate(r.baselineRespRate());
        t.setBaselineSpo2(r.baselineSpo2());

        t.setDuringTempC(r.duringTempC());
        t.setDuringPulse(r.duringPulse());
        t.setDuringBp(trimToNull(r.duringBp()));
        t.setDuringRespRate(r.duringRespRate());
        t.setDuringSpo2(r.duringSpo2());

        t.setEndTempC(r.endTempC());
        t.setEndPulse(r.endPulse());
        t.setEndBp(trimToNull(r.endBp()));
        t.setEndRespRate(r.endRespRate());
        t.setEndSpo2(r.endSpo2());

        t.setReactionOccurred(Boolean.TRUE.equals(r.reactionOccurred()) || "ABORTED_REACTION".equals(status));
        t.setReactionSeverity(trimOrDefault(r.reactionSeverity(), t.isReactionOccurred() ? "MILD" : "NONE").toUpperCase());
        t.setReactionNotes(trimToNull(r.reactionNotes()));
        t.setStatus(status);

        BbTransfusionMonitor saved = transfusionRepository.save(t);
        BbComponentUnit unit = issue.getComponentUnit();
        if ("COMPLETED".equals(status)) {
            unit.setStockStatus("TRANSFUSED");
            componentUnitRepository.save(unit);
        } else if ("ABORTED_REACTION".equals(status)) {
            unit.setStockStatus("QUARANTINE");
            unit.setDiscardReason("Transfusion reaction investigation: " + trimOrDefault(r.reactionNotes(), "Adverse reaction"));
            componentUnitRepository.save(unit);
        }

        return TransfusionMonitorResponse.from(saved);
    }

    // ---- 10. Blood Return / Unused Unit Return ----

    @Transactional(readOnly = true)
    public List<BloodReturnResponse> listReturns(String query) {
        return returnRepository.search(trimToNull(query)).stream()
            .map(BloodReturnResponse::from).toList();
    }

    @Transactional
    public BloodReturnResponse recordBloodReturn(BloodReturnRequest r) {
        BbBloodIssue issue = bloodIssueRepository.findDetailedById(r.issueId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blood issue not found"));
        if (!"ISSUED".equalsIgnoreCase(issue.getIssueStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only ISSUED blood units can be returned");
        }

        String decision = r.assessmentDecision().trim().toUpperCase();
        if (!Set.of("RE_ENTRY_AVAILABLE", "QUARANTINE", "DISCARD").contains(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid assessmentDecision: " + r.assessmentDecision());
        }

        BbBloodReturn ret = new BbBloodReturn();
        ret.setReturnCode(nextCode("RET-", returnRepository.findMaxCodeByPrefix("RET-" + LocalDate.now().format(DATE)), returnRepository::existsByReturnCode));
        ret.setBloodIssue(issue);
        ret.setReturnDateTime(LocalDateTime.now());
        ret.setReturnedBy(trimToNull(r.returnedBy()));
        ret.setReceivedBy(SecurityUtils.currentUsernameOrSystem());
        ret.setReasonForReturn(trimOrDefault(r.reasonForReturn(), "UNUSED").toUpperCase());
        ret.setBagSealCondition(trimOrDefault(r.bagSealCondition(), "INTACT").toUpperCase());
        ret.setStorageTempEvidence(trimToNull(r.storageTempEvidence()));
        ret.setTransportConditions(trimToNull(r.transportConditions()));
        ret.setReturnRemarks(trimToNull(r.returnRemarks()));
        ret.setAssessmentDecision(decision);

        if (Boolean.TRUE.equals(r.cancelPostedIpCharge())
            && issue.getBilledChargeId() != null
            && !issue.isChargeCancelled()) {
            IpBillingService billing = billingServiceProvider != null ? billingServiceProvider.getIfAvailable() : null;
            if (billing != null) {
                billing.cancelCharge(issue.getBilledChargeId());
                issue.setChargeCancelled(true);
                ret.setChargeCancelled(true);
            }
        }

        issue.setIssueStatus("RETURNED");
        bloodIssueRepository.save(issue);

        BbComponentUnit unit = issue.getComponentUnit();
        unit.setReservedRequestCode(null);
        if ("RE_ENTRY_AVAILABLE".equals(decision)) {
            unit.setStockStatus("AVAILABLE");
        } else if ("QUARANTINE".equals(decision)) {
            unit.setStockStatus("QUARANTINE");
        } else {
            unit.setStockStatus("DISCARDED");
            unit.setDiscardReason("Returned unused & discarded: " + trimOrDefault(r.returnRemarks(), r.reasonForReturn()));
        }
        componentUnitRepository.save(unit);

        BbBloodRequest req = issue.getBloodRequest();
        int nextIssued = Math.max(0, (req.getUnitsIssued() != null ? req.getUnitsIssued() : 1) - 1);
        req.setUnitsIssued(nextIssued);
        if (nextIssued == 0) {
            req.setStatus("CROSS_MATCHED");
        } else if (nextIssued < req.getUnitsRequested()) {
            req.setStatus("PARTIALLY_ISSUED");
        }
        bloodRequestRepository.save(req);

        return BloodReturnResponse.from(returnRepository.save(ret));
    }

    // ---- Helpers ----

    private BigDecimal resolveIpTierRate(ServiceMaster svc, String wardName, String bedType) {
        String txt = ((wardName != null ? wardName : "") + " " + (bedType != null ? bedType : "")).toUpperCase();
        if (txt.contains("ICU") || txt.contains("NICU")) {
            return svc.getIpIcuRate() != null ? svc.getIpIcuRate() : svc.getIpGeneralRate();
        }
        if (txt.contains("SEMI") || txt.contains("SPECIAL") || txt.contains("PRIVATE")) {
            return svc.getIpSpecialRate() != null ? svc.getIpSpecialRate() : svc.getIpGeneralRate();
        }
        return svc.getIpGeneralRate() != null ? svc.getIpGeneralRate() : BigDecimal.ZERO;
    }

    private LocalDateTime calculateExpiry(LocalDateTime base, String componentType) {
        LocalDateTime start = base != null ? base : LocalDateTime.now();
        return switch (componentType) {
            case "PRBC" -> start.plusDays(42);
            case "WASHED_RBC" -> start.plusDays(1);
            case "WHOLE_BLOOD" -> start.plusDays(35);
            case "PLATELET_RDP", "PLATELET_SDP", "PRP" -> start.plusDays(5);
            case "FFP", "SINGLE_DONOR_PLASMA", "CRYOPRECIPITATE", "CRYO_POOR_PLASMA" -> start.plusDays(365);
            default -> start.plusDays(35);
        };
    }

    private int defaultVolumeForComponent(String comp) {
        return switch (comp) {
            case "PRBC" -> 280;
            case "WASHED_RBC" -> 200;
            case "FFP", "CRYO_POOR_PLASMA" -> 200;
            case "PRP" -> 220;
            case "PLATELET_RDP" -> 60;
            case "PLATELET_SDP", "SINGLE_DONOR_PLASMA" -> 250;
            case "CRYOPRECIPITATE" -> 25;
            default -> 350;
        };
    }

    private String defaultEquipmentForComponent(String comp) {
        return switch (comp) {
            case "PLATELET_RDP", "PLATELET_SDP", "PRP" -> "Platelet Agitator (22°C)";
            case "FFP", "SINGLE_DONOR_PLASMA", "CRYOPRECIPITATE", "CRYO_POOR_PLASMA" -> "Deep Freezer (-20°C)";
            default -> "Blood Centre Refrigerator (2-6°C)";
        };
    }

    private boolean matchesBloodGroup(String targetGroup, String actualGroup) {
        if (actualGroup == null) return false;
        if ("Other".equalsIgnoreCase(targetGroup)) {
            return "Other".equalsIgnoreCase(actualGroup) || "Others".equalsIgnoreCase(actualGroup);
        }
        return targetGroup.equalsIgnoreCase(actualGroup);
    }

    private boolean isReactive(String val) {
        String clean = trimOrDefault(val, "").toUpperCase();
        return "REACTIVE".equals(clean) || "POSITIVE".equals(clean) || "FOUND".equals(clean);
    }

    private String formatBloodGroup(String abo, String rh) {
        String cleanAbo = trimToNull(abo);
        if (cleanAbo == null) return null;
        if ("OTHER".equalsIgnoreCase(cleanAbo)) return "Other";
        String sign = "NEGATIVE".equalsIgnoreCase(trimOrDefault(rh, "")) || "-".equals(trimOrDefault(rh, "")) ? "-" : "+";
        return cleanAbo.toUpperCase() + sign;
    }

    private String nextCode(String basePrefix, Optional<String> maxCode, Predicate<String> existsCheck) {
        String fullPrefix = basePrefix + LocalDate.now().format(DATE);
        if (sequenceService != null) {
            return sequenceService.nextDailyCode(fullPrefix, () -> maxCode, existsCheck, 4);
        }
        long serial = 1L;
        if (maxCode.isPresent() && maxCode.get().startsWith(fullPrefix)) {
            try {
                serial = Long.parseLong(maxCode.get().substring(fullPrefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                serial = 1L;
            }
        }
        String candidate = fullPrefix + String.format("%04d", serial);
        while (existsCheck.test(candidate)) {
            serial++;
            candidate = fullPrefix + String.format("%04d", serial);
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String trimOrDefault(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }
}
