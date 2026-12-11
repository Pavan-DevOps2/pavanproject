package com.hospital.management.service;

import com.hospital.management.dto.BedStatusResponse;
import com.hospital.management.dto.IpAdmissionRequest;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpTransferRequest;
import com.hospital.management.dto.IpTransferResponse;
import com.hospital.management.dto.OpLookupResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpBedTransfer;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpBedTransferRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.WardBedRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class IpAdmissionService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final IpAdmissionRepository admissionRepository;
    private final WardBedRepository wardBedRepository;
    private final IpWardRepository wardRepository;
    private final IpBedTransferRepository transferRepository;
    private final OpConsultationRepository consultationRepository;
    private final PatientRepository patientRepository;
    private final IdSequenceService sequenceService;

    public IpAdmissionService(
        IpAdmissionRepository admissionRepository,
        WardBedRepository wardBedRepository,
        IpWardRepository wardRepository,
        IpBedTransferRepository transferRepository,
        OpConsultationRepository consultationRepository,
        PatientRepository patientRepository
    ) {
        this(
            admissionRepository,
            wardBedRepository,
            wardRepository,
            transferRepository,
            consultationRepository,
            patientRepository,
            null
        );
    }

    @Autowired
    public IpAdmissionService(
        IpAdmissionRepository admissionRepository,
        WardBedRepository wardBedRepository,
        IpWardRepository wardRepository,
        IpBedTransferRepository transferRepository,
        OpConsultationRepository consultationRepository,
        PatientRepository patientRepository,
        IdSequenceService sequenceService
    ) {
        this.admissionRepository = admissionRepository;
        this.wardBedRepository = wardBedRepository;
        this.wardRepository = wardRepository;
        this.transferRepository = transferRepository;
        this.consultationRepository = consultationRepository;
        this.patientRepository = patientRepository;
        this.sequenceService = sequenceService;
    }

    @Transactional(readOnly = true)
    public List<OpLookupResponse> lookupOp(String query) {
        String q = query == null ? "" : query.trim();
        PageRequest page = PageRequest.of(0, 50);
        if (!q.isEmpty()) {
            List<OpConsultation> fast = consultationRepository.searchForIpLookupFastPrefix(q, page);
            if (!fast.isEmpty()) {
                return fast.stream().map(OpLookupResponse::from).toList();
            }
        }
        return consultationRepository.searchForIpLookup(q, page).stream()
            .map(OpLookupResponse::from)
            .toList();
    }

    @Transactional
    public IpAdmissionResponse admit(IpAdmissionRequest r) {
        String requestedOpid = r.opid().trim();
        OpConsultation opVisit = consultationRepository.findByOpid(requestedOpid)
            .orElseGet(() -> consultationRepository.searchForIpLookup(requestedOpid, PageRequest.of(0, 20)).stream()
                .filter(c -> c.getOpid().equalsIgnoreCase(requestedOpid))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "OP consultation not found for OPID: " + r.opid()
                )));

        Patient patient = opVisit.getPatient();
        if (!patient.getPmrn().equalsIgnoreCase(r.pmrn().trim())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "UHID does not match the selected OPID"
            );
        }

        if (admissionRepository.existsByPatientIdAndStatus(patient.getId(), "ADMITTED")) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Patient " + patient.getPmrn() + " already has an active IP admission"
            );
        }

        if ("Pediatrics".equalsIgnoreCase(r.specialization().trim())
            && patient.getAge() != null && patient.getAge() > 14) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Pediatrics accepts patients up to 14 years of age only (patient age is " + patient.getAge() + ")"
            );
        }

        WardBed bed = wardBedRepository.findByWardNameAndBedNumber(r.wardName().trim(), r.bedNumber().trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Bed not found in ward " + r.wardName() + ": " + r.bedNumber()
            ));

        if (!"AVAILABLE".equalsIgnoreCase(bed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Selected bed " + bed.getBedNumber() + " is not available (" + bed.getStatus() + ")"
            );
        }

        LocalDateTime admitTime = r.admitDateTime() != null ? r.admitDateTime() : LocalDateTime.now();
        String ipid = generateNextIpid(admitTime.toLocalDate());

        IpAdmission admission = new IpAdmission();
        admission.setIpid(ipid);
        admission.setPatient(patient);
        admission.setOpid(opVisit.getOpid());
        admission.setPmrn(patient.getPmrn());
        admission.setAdmitDateTime(admitTime);
        admission.setStatus("ADMITTED");
        admission.setUnitName(trimOrFallback(r.unitName(), opVisit.getUnitName()));
        admission.setSpecialization(r.specialization().trim());
        admission.setSubDepartment(trimOrFallback(r.subDepartment(), r.specialization().trim()));
        admission.setDoctor(r.doctor().trim());
        admission.setPatientType(r.patientType().trim());
        admission.setAdmissionType(r.admissionType().trim());
        String resolvedFeeType = trimOrFallback(r.feeType(), opVisit.getFeeType());
        admission.setFeeType(resolvedFeeType != null ? resolvedFeeType : "CASH");
        admission.setBedType(bed.getBedType());
        admission.setWardName(bed.getWardName());
        admission.setBedNumber(bed.getBedNumber());

        admission.setHusbandName(trimToNull(r.husbandName()));
        admission.setFatherName(trimOrFallback(r.fatherName(), patient.getFatherName()));
        admission.setNextOfKin(trimToNull(r.nextOfKin()));
        admission.setNationality(trimOrFallback(r.nationality(), "Indian"));
        admission.setHeightCm(trimToNull(r.heightCm()));
        admission.setWeightKg(trimToNull(r.weightKg()));
        admission.setMaritalStatus(trimOrFallback(r.maritalStatus(), patient.getMaritalStatus()));
        admission.setAadharNumber(trimOrFallback(r.aadharNumber(), patient.getAadharNumber()));
        admission.setAbhaId(trimOrFallback(r.abhaId(), patient.getAbhaId()));
        boolean isMlc = r.mlc() != null
            ? Boolean.TRUE.equals(r.mlc())
            : ("MLC".equalsIgnoreCase(r.admissionType()) || Boolean.TRUE.equals(patient.getMlc()));
        admission.setMlc(isMlc);
        admission.setMlcNumber(isMlc ? trimOrFallback(r.mlcNumber(), patient.getMlcNumber()) : null);

        admission.setMobileNumber(trimOrFallback(r.mobileNumber(), patient.getMobileNumber()));
        admission.setEmergencyContact(trimToNull(r.emergencyContact()));
        admission.setAddress(trimOrFallback(r.address(), patient.getAddress()));
        admission.setArea(trimOrFallback(r.area(), patient.getArea()));
        admission.setCity(trimOrFallback(r.city(), patient.getCity()));
        admission.setState(trimOrFallback(r.state(), patient.getState()));
        admission.setCountry(trimOrFallback(r.country(), patient.getCountry()));
        admission.setRemarks(trimToNull(r.remarks()));

        IpAdmission saved = admissionRepository.save(admission);
        bed.setStatus("OCCUPIED");
        bed.setCurrentIpid(saved.getIpid());
        wardBedRepository.save(bed);

        return IpAdmissionResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<IpAdmissionResponse> searchAdmissions(String query, String status) {
        String q = query == null ? "" : query.trim();
        String s = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
            ? null
            : status.trim().toUpperCase();
        return admissionRepository.search(q, s).stream()
            .map(IpAdmissionResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public IpAdmissionResponse getByIpid(String ipid) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + ipid
            ));
        return IpAdmissionResponse.from(admission);
    }

    @Transactional
    public IpAdmissionResponse cancelAdmission(String ipid) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + ipid
            ));

        if (!"ADMITTED".equals(admission.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Only active ADMITTED records can be cancelled"
            );
        }

        admission.setStatus("CANCELLED");
        IpAdmission saved = admissionRepository.save(admission);
        releaseBed(admission.getWardName(), admission.getBedNumber(), "AVAILABLE");
        return IpAdmissionResponse.from(saved);
    }

    @Transactional
    public IpAdmissionResponse discharge(String ipid, boolean toBeAvailable) {
        return discharge(ipid, toBeAvailable ? "TO_BE_AVAILABLE" : "AVAILABLE");
    }

    @Transactional
    public IpAdmissionResponse discharge(String ipid, String nextBedStatus) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + ipid
            ));

        if (!"ADMITTED".equals(admission.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Only active ADMITTED patients can be discharged"
            );
        }

        String normalizedBedStatus = normalizeNonOccupiedBedStatus(nextBedStatus, "AVAILABLE");
        admission.setStatus("DISCHARGED");
        admission.setDischargeDateTime(LocalDateTime.now());
        IpAdmission saved = admissionRepository.save(admission);
        releaseBed(admission.getWardName(), admission.getBedNumber(), normalizedBedStatus);
        return IpAdmissionResponse.from(saved);
    }

    @Transactional
    public IpTransferResponse transfer(IpTransferRequest r) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(r.ipid().trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + r.ipid()
            ));

        if (!"ADMITTED".equals(admission.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Bed transfer is allowed only for ADMITTED patients"
            );
        }

        WardBed targetBed = wardBedRepository
            .findByWardNameAndBedNumber(r.toWardName().trim(), r.toBedNumber().trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Target bed not found: " + r.toWardName() + " / " + r.toBedNumber()
            ));

        if (!"AVAILABLE".equalsIgnoreCase(targetBed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Target bed " + targetBed.getBedNumber() + " is not available"
            );
        }

        if (admission.getWardName().equalsIgnoreCase(targetBed.getWardName())
            && admission.getBedNumber().equalsIgnoreCase(targetBed.getBedNumber())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Target bed must be different from current bed"
            );
        }

        String fromBedType = admission.getBedType();
        String fromWard = admission.getWardName();
        String fromBed = admission.getBedNumber();

        releaseBed(fromWard, fromBed, "AVAILABLE");
        targetBed.setStatus("OCCUPIED");
        targetBed.setCurrentIpid(admission.getIpid());
        wardBedRepository.save(targetBed);

        admission.setBedType(r.allottedBedType().trim());
        admission.setWardName(targetBed.getWardName());
        admission.setBedNumber(targetBed.getBedNumber());
        IpAdmission updatedAdmission = admissionRepository.save(admission);

        IpBedTransfer transfer = new IpBedTransfer();
        transfer.setAdmission(updatedAdmission);
        transfer.setIpid(updatedAdmission.getIpid());
        transfer.setPmrn(updatedAdmission.getPmrn());
        transfer.setFromBedType(fromBedType);
        transfer.setFromWardName(fromWard);
        transfer.setFromBedNumber(fromBed);
        transfer.setRequestedBedType(r.requestedBedType().trim());
        transfer.setAllottedBedType(r.allottedBedType().trim());
        transfer.setTariffToBill(r.tariffToBill().trim());
        transfer.setToWardName(targetBed.getWardName());
        transfer.setToBedNumber(targetBed.getBedNumber());

        IpBedTransfer savedTransfer = transferRepository.save(transfer);
        return IpTransferResponse.from(savedTransfer, IpAdmissionResponse.from(updatedAdmission));
    }

    @Transactional(readOnly = true)
    public List<IpTransferResponse> getTransfers(String ipid) {
        List<IpBedTransfer> list = (ipid == null || ipid.isBlank())
            ? transferRepository.findAllByOrderByTransferredAtDescIdDesc()
            : transferRepository.findByIpidOrderByTransferredAtDescIdDesc(ipid.trim());

        return list.stream()
            .map(t -> IpTransferResponse.from(t, null))
            .toList();
    }

    @Transactional(readOnly = true)
    public BedStatusResponse getBedStatus(String wardName, String status, String bedType) {
        List<WardBed> allBeds = wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc();
        Map<String, IpAdmission> activeByIpid = admissionRepository.search("", "ADMITTED").stream()
            .collect(Collectors.toMap(IpAdmission::getIpid, a -> a, (a, b) -> a));

        Map<String, List<WardBed>> byWard = new LinkedHashMap<>();
        Map<String, String> wardSpecByWardName = new LinkedHashMap<>();
        for (IpWard w : wardRepository.findAllByOrderByWardNameAsc()) {
            byWard.putIfAbsent(w.getWardName(), new ArrayList<>());
            wardSpecByWardName.putIfAbsent(w.getWardName(), w.getDepartmentName());
        }
        for (WardBed b : allBeds) {
            byWard.computeIfAbsent(b.getWardName(), k -> new ArrayList<>()).add(b);
        }

        List<BedStatusResponse.WardSummary> wards = byWard.entrySet().stream()
            .map(e -> {
                List<WardBed> wb = e.getValue();
                long avail = wb.stream().filter(b -> "AVAILABLE".equals(b.getStatus())).count();
                long occ = wb.stream().filter(b -> "OCCUPIED".equals(b.getStatus())).count();
                long toBe = wb.stream().filter(b -> "TO_BE_AVAILABLE".equals(b.getStatus())).count();
                long cleaning = wb.stream().filter(b -> "CLEANING".equals(b.getStatus())).count();
                long maint = wb.stream().filter(b -> "MAINTENANCE".equals(b.getStatus())).count();
                return new BedStatusResponse.WardSummary(
                    e.getKey(),
                    wardSpecByWardName.get(e.getKey()),
                    wb.size(),
                    avail,
                    occ,
                    toBe,
                    cleaning,
                    maint
                );
            })
            .toList();

        long totalBeds = allBeds.size();
        long availBeds = allBeds.stream().filter(b -> "AVAILABLE".equals(b.getStatus())).count();
        long occBeds = allBeds.stream().filter(b -> "OCCUPIED".equals(b.getStatus())).count();
        long toBeBeds = allBeds.stream().filter(b -> "TO_BE_AVAILABLE".equals(b.getStatus())).count();
        long cleaningBeds = allBeds.stream().filter(b -> "CLEANING".equals(b.getStatus())).count();
        long maintBeds = allBeds.stream().filter(b -> "MAINTENANCE".equals(b.getStatus())).count();

        String wardFilter = trimToNull(wardName);
        String statusFilter = trimToNull(status);
        String typeFilter = trimToNull(bedType);

        List<BedStatusResponse.BedItem> filteredBeds = allBeds.stream()
            .filter(b -> wardFilter == null || b.getWardName().equalsIgnoreCase(wardFilter))
            .filter(b -> statusFilter == null || "ALL".equalsIgnoreCase(statusFilter) || b.getStatus().equalsIgnoreCase(statusFilter))
            .filter(b -> typeFilter == null || "ALL".equalsIgnoreCase(typeFilter) || b.getBedType().equalsIgnoreCase(typeFilter))
            .map(b -> {
                IpAdmission occupant = b.getCurrentIpid() != null ? activeByIpid.get(b.getCurrentIpid()) : null;
                IpAdmissionResponse resp = occupant != null ? IpAdmissionResponse.from(occupant) : null;
                return new BedStatusResponse.BedItem(
                    b.getId(),
                    b.getWardName(),
                    b.getBedNumber(),
                    b.getBedType(),
                    b.getStatus(),
                    b.getCurrentIpid(),
                    resp != null ? resp.patientName() : null,
                    resp != null ? resp.pmrn() : null,
                    resp != null ? resp.admitDateTime() : null,
                    resp != null ? resp.doctor() : null,
                    resp != null ? resp.specialization() : null
                );
            })
            .toList();

        return new BedStatusResponse(totalBeds, availBeds, occBeds, toBeBeds, cleaningBeds, maintBeds, wards, filteredBeds);
    }

    @Transactional
    public BedStatusResponse.BedItem updateBedStatus(Long bedId, String nextStatus) {
        WardBed bed = wardBedRepository.findById(bedId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));
        if ("OCCUPIED".equals(bed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Occupied beds must be released via Transfer or Discharge"
            );
        }
        String normalized = normalizeNonOccupiedBedStatus(nextStatus, "AVAILABLE");
        bed.setStatus(normalized);
        bed.setCurrentIpid(null);
        WardBed saved = wardBedRepository.save(bed);
        return new BedStatusResponse.BedItem(
            saved.getId(), saved.getWardName(), saved.getBedNumber(), saved.getBedType(),
            saved.getStatus(), null, null, null, null, null, null
        );
    }

    private String normalizeNonOccupiedBedStatus(String nextStatus, String fallback) {
        String normalized = nextStatus == null || nextStatus.isBlank()
            ? fallback
            : nextStatus.trim().toUpperCase();
        if (!"AVAILABLE".equals(normalized)
            && !"TO_BE_AVAILABLE".equals(normalized)
            && !"CLEANING".equals(normalized)
            && !"MAINTENANCE".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported bed status: " + nextStatus);
        }
        return normalized;
    }

    private void releaseBed(String wardName, String bedNumber, String nextStatus) {
        wardBedRepository.findByWardNameAndBedNumber(wardName, bedNumber).ifPresent(bed -> {
            bed.setStatus(nextStatus);
            bed.setCurrentIpid(null);
            wardBedRepository.save(bed);
        });
    }

    public String generateNextIpid(LocalDate date) {
        String prefix = "IP-" + date.format(DATE);
        if (sequenceService != null) {
            long serial = sequenceService.nextSequence("IPID:" + prefix, () -> extractSuffix(admissionRepository.findMaxIpidByPrefix(prefix), prefix));
            String candidate = prefix + String.format("%03d", serial);
            while (admissionRepository.existsByIpid(candidate)) {
                serial = sequenceService.nextSequence("IPID:" + prefix, () -> 0L);
                candidate = prefix + String.format("%03d", serial);
            }
            return candidate;
        }
        synchronized (this) {
            long serial = extractSuffix(admissionRepository.findMaxIpidByPrefix(prefix), prefix) + 1;
            String candidate = prefix + String.format("%03d", serial);
            while (admissionRepository.existsByIpid(candidate)) {
                serial++;
                candidate = prefix + String.format("%03d", serial);
            }
            return candidate;
        }
    }

    private long extractSuffix(Optional<String> maxCode, String prefix) {
        if (maxCode.isEmpty()) return 0L;
        String code = maxCode.get();
        if (!code.startsWith(prefix)) return 0L;
        try {
            return Long.parseLong(code.substring(prefix.length()));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String trimOrFallback(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }
}
