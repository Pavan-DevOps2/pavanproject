package com.hospital.management.service;

import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.OpClinicalDtos.*;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.OpClinicalConsultation;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpPrescriptionItem;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.OpClinicalConsultationRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class DoctorOpService {

    private static final Set<String> VALID_STATUSES = Set.of("WAITING", "IN_CONSULT", "COMPLETED");

    private final OpConsultationRepository opConsultationRepository;
    private final OpClinicalConsultationRepository clinicalRepository;
    private LabOrderRepository labOrderRepository;
    private LabOrderService labOrderService;
    private RadiologyOrderRepository radiologyOrderRepository;
    private RadiologyOrderService radiologyOrderService;

    public DoctorOpService(
        OpConsultationRepository opConsultationRepository,
        OpClinicalConsultationRepository clinicalRepository
    ) {
        this.opConsultationRepository = opConsultationRepository;
        this.clinicalRepository = clinicalRepository;
    }

    @Autowired(required = false) public void setLabOrderRepository(LabOrderRepository r) { this.labOrderRepository = r; }
    @Autowired(required = false) public void setLabOrderService(LabOrderService s) { this.labOrderService = s; }
    @Autowired(required = false) public void setRadiologyOrderRepository(RadiologyOrderRepository r) { this.radiologyOrderRepository = r; }
    @Autowired(required = false) public void setRadiologyOrderService(RadiologyOrderService s) { this.radiologyOrderService = s; }

    @Transactional(readOnly = true)
    public List<OpQueueItemResponse> listQueue(LocalDate date, String doctor, String specialization, String status) {
        LocalDate target = date != null ? date : LocalDate.now();
        String doc = trimToNull(doctor);
        String spec = trimToNull(specialization);
        String stFilter = trimToNull(status);
        return opConsultationRepository.findDoctorOpQueueRows(target, doc, spec, stFilter);
    }

    @Transactional(readOnly = true)
    public List<OpQueueItemResponse> listAdmissionAdvised() {
        return clinicalRepository.findAdmissionAdvised().stream()
            .map(oc -> {
                OpConsultation c = oc.getOpConsultation();
                Patient p = c != null ? c.getPatient() : null;
                return new OpQueueItemResponse(
                    c != null ? c.getId() : null,
                    oc.getOpid(),
                    p != null ? p.getId() : null,
                    p != null ? p.getPmrn() : null,
                    formatPatientName(p),
                    p != null ? p.getAge() : null,
                    p != null ? p.getAgeUnit() : null,
                    p != null ? p.getGender() : null,
                    p != null ? p.getMobileNumber() : null,
                    c != null ? c.getDoctor() : null,
                    c != null ? c.getSpecialization() : null,
                    c != null ? c.getUnitName() : null,
                    c != null ? c.getRegistrationDate() : null,
                    c != null ? c.getCreatedAt() : null,
                    oc.getConsultationStatus(),
                    oc.getProvisionalDiagnosis(),
                    true,
                    oc.getAdmissionAdviceNotes()
                );
            })
            .toList();
    }

    @Transactional(readOnly = true)
    public ConsultationResponse getConsultation(String opid) {
        OpConsultation consult = opConsultationRepository.findByOpidWithPatient(opid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP consultation not found: " + opid));
        OpClinicalConsultation clinical = clinicalRepository.findDetailedByOpid(consult.getOpid()).orElse(null);
        return toResponse(consult, clinical);
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> getPatientConsultHistory(String opid) {
        OpConsultation current = opConsultationRepository.findByOpidWithPatient(opid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP consultation not found: " + opid));
        Patient patient = current.getPatient();
        if (patient == null) {
            return List.of();
        }
        List<OpConsultation> allVisits = opConsultationRepository.findByPatientIdOrderByCreatedAtDescIdDesc(patient.getId());
        Map<String, OpClinicalConsultation> clinicalByOpid = new HashMap<>();
        for (OpClinicalConsultation oc : clinicalRepository.findWithPrescriptionsByPatientOrOpid(null, patient.getPmrn(), patient.getId())) {
            if (oc.getOpid() != null) {
                clinicalByOpid.putIfAbsent(oc.getOpid().toUpperCase(), oc);
            }
        }
        List<OpConsultation> pastVisits = allVisits.stream()
            .filter(v -> v.getOpid() != null && !v.getOpid().equalsIgnoreCase(current.getOpid()))
            .limit(25)
            .toList();
        if (pastVisits.isEmpty()) {
            return List.of();
        }
        List<String> pastOpids = pastVisits.stream()
            .map(v -> v.getOpid().toUpperCase(Locale.ROOT))
            .toList();
        Map<String, List<LabOrderResponse>> labsByOpid = new HashMap<>();
        if (labOrderRepository != null && labOrderService != null) {
            for (LabOrder lo : labOrderRepository.findByOpidInWithDetails(pastOpids)) {
                if (lo.getOpid() != null) {
                    labsByOpid.computeIfAbsent(lo.getOpid().toUpperCase(Locale.ROOT), k -> new ArrayList<>())
                        .add(labOrderService.getOrder(lo.getId()));
                }
            }
        }
        Map<String, List<RadiologyDtos.OrderResponse>> radsByOpid = new HashMap<>();
        if (radiologyOrderRepository != null && radiologyOrderService != null) {
            for (RadiologyOrder ro : radiologyOrderRepository.findByOpidInWithDetails(pastOpids)) {
                if (ro.getOpid() != null) {
                    radsByOpid.computeIfAbsent(ro.getOpid().toUpperCase(Locale.ROOT), k -> new ArrayList<>())
                        .add(radiologyOrderService.getOrder(ro.getId()));
                }
            }
        }
        return pastVisits.stream()
            .map(v -> {
                String key = v.getOpid().toUpperCase(Locale.ROOT);
                return toResponse(
                    v,
                    clinicalByOpid.get(key),
                    labsByOpid.getOrDefault(key, List.of()),
                    radsByOpid.getOrDefault(key, List.of())
                );
            })
            .toList();
    }

    @Transactional
    public ConsultationResponse saveConsultation(String opid, ConsultationSaveRequest req) {
        OpConsultation consult = opConsultationRepository.findByOpidWithPatient(opid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP consultation not found: " + opid));

        OpClinicalConsultation clinical = clinicalRepository.findDetailedByOpid(consult.getOpid())
            .orElseGet(() -> {
                OpClinicalConsultation oc = new OpClinicalConsultation();
                oc.setOpConsultation(consult);
                oc.setOpid(consult.getOpid());
                oc.setConsultationStatus("IN_CONSULT");
                return oc;
            });

        if (req != null) {
            if ("COMPLETED".equalsIgnoreCase(clinical.getConsultationStatus())) {
                String reason = trimToNull(req.editReason());
                if (reason == null) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Consultation is already COMPLETED. Reason for Edit is required to modify this record."
                    );
                }
                clinical.setLastEditReason(reason);
                clinical.setLastEditedAt(LocalDateTime.now());
                clinical.setLastEditedBy(SecurityUtils.currentUsernameOrSystem());
            }

            clinical.setChiefComplaints(trimToNull(req.chiefComplaints()));
            clinical.setHistoryOfPresentIllness(trimToNull(req.historyOfPresentIllness()));
            clinical.setPastHistory(trimToNull(req.pastHistory()));
            clinical.setAllergies(trimToNull(req.allergies()));
            clinical.setBpSystolic(req.bpSystolic());
            clinical.setBpDiastolic(req.bpDiastolic());
            clinical.setPulseBpm(req.pulseBpm());
            clinical.setTempF(req.tempF());
            clinical.setSpo2Pct(req.spo2Pct());
            clinical.setWeightKg(req.weightKg());
            clinical.setHeightCm(req.heightCm());
            clinical.setExaminationFindings(trimToNull(req.examinationFindings()));
            clinical.setProvisionalDiagnosis(trimToNull(req.provisionalDiagnosis()));
            clinical.setIcdCode(trimToNull(req.icdCode()));
            clinical.setClinicalAdvice(trimToNull(req.clinicalAdvice()));
            clinical.setFollowUpDate(req.followUpDate());
            clinical.setAdmissionAdvised(Boolean.TRUE.equals(req.admissionAdvised()));
            clinical.setAdmissionAdviceNotes(trimToNull(req.admissionAdviceNotes()));

            if (trimToNull(req.consultationStatus()) != null) {
                String st = req.consultationStatus().trim().toUpperCase();
                if (!VALID_STATUSES.contains(st)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid consultationStatus: " + st);
                }
                clinical.setConsultationStatus(st);
            } else if ("WAITING".equalsIgnoreCase(clinical.getConsultationStatus())) {
                clinical.setConsultationStatus("IN_CONSULT");
            }

            if (req.prescriptions() != null) {
                clinical.getPrescriptions().clear();
                for (PrescriptionItemDto item : req.prescriptions()) {
                    if (item == null || trimToNull(item.drugName()) == null) continue;
                    OpPrescriptionItem rx = new OpPrescriptionItem();
                    rx.setClinicalConsultation(clinical);
                    rx.setMedicineId(item.medicineId());
                    rx.setDrugName(item.drugName().trim());
                    rx.setDose(trimToNull(item.dose()));
                    rx.setRoute(trimOrDefault(item.route(), "ORAL").toUpperCase());
                    rx.setFrequency(trimOrDefault(item.frequency(), "BD").toUpperCase());
                    rx.setDurationDays(item.durationDays());
                    rx.setQuantity(item.quantity());
                    rx.setInstructions(trimToNull(item.instructions()));
                    clinical.getPrescriptions().add(rx);
                }
            }
        }

        OpClinicalConsultation saved = clinicalRepository.save(clinical);
        return toResponse(consult, saved);
    }

    @Transactional
    public ConsultationResponse completeConsultation(String opid) {
        OpConsultation consult = opConsultationRepository.findByOpidWithPatient(opid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP consultation not found: " + opid));
        OpClinicalConsultation clinical = clinicalRepository.findDetailedByOpid(consult.getOpid())
            .orElseGet(() -> {
                OpClinicalConsultation oc = new OpClinicalConsultation();
                oc.setOpConsultation(consult);
                oc.setOpid(consult.getOpid());
                return oc;
            });
        clinical.setConsultationStatus("COMPLETED");
        clinical.setCompletedAt(LocalDateTime.now());
        clinical.setCompletedBy(SecurityUtils.currentUsernameOrSystem());
        return toResponse(consult, clinicalRepository.save(clinical));
    }

    private ConsultationResponse toResponse(OpConsultation c, OpClinicalConsultation oc) {
        List<LabOrderResponse> labs = (labOrderRepository != null && labOrderService != null)
            ? labOrderRepository.findByOpidWithDetails(c.getOpid()).stream()
                .map(LabOrder::getId)
                .map(labOrderService::getOrder)
                .toList()
            : List.of();

        List<RadiologyDtos.OrderResponse> rads = (radiologyOrderRepository != null && radiologyOrderService != null)
            ? radiologyOrderRepository.findByOpidWithDetails(c.getOpid()).stream()
                .map(RadiologyOrder::getId)
                .map(radiologyOrderService::getOrder)
                .toList()
            : List.of();

        return toResponse(c, oc, labs, rads);
    }

    private ConsultationResponse toResponse(
        OpConsultation c,
        OpClinicalConsultation oc,
        List<LabOrderResponse> labs,
        List<RadiologyDtos.OrderResponse> rads
    ) {
        Patient p = c.getPatient();
        List<PrescriptionItemDto> rx = oc == null
            ? List.of()
            : oc.getPrescriptions().stream()
                .map(i -> new PrescriptionItemDto(
                    i.getId(), i.getMedicineId(), i.getDrugName(), i.getDose(),
                    i.getRoute(), i.getFrequency(), i.getDurationDays(), i.getQuantity(), i.getInstructions()
                ))
                .toList();

        return new ConsultationResponse(
            oc != null ? oc.getId() : null,
            c.getOpid(),
            p != null ? p.getId() : null,
            p != null ? p.getPmrn() : null,
            formatPatientName(p),
            p != null ? p.getAge() : null,
            p != null ? p.getAgeUnit() : null,
            p != null ? p.getGender() : null,
            p != null ? p.getMobileNumber() : null,
            c.getDoctor(),
            c.getSpecialization(),
            c.getUnitName(),
            c.getRegistrationDate(),
            oc != null ? oc.getChiefComplaints() : null,
            oc != null ? oc.getHistoryOfPresentIllness() : null,
            oc != null ? oc.getPastHistory() : null,
            oc != null ? oc.getAllergies() : null,
            oc != null ? oc.getBpSystolic() : null,
            oc != null ? oc.getBpDiastolic() : null,
            oc != null ? oc.getPulseBpm() : null,
            oc != null ? oc.getTempF() : null,
            oc != null ? oc.getSpo2Pct() : null,
            oc != null ? oc.getWeightKg() : null,
            oc != null ? oc.getHeightCm() : null,
            oc != null ? oc.getExaminationFindings() : null,
            oc != null ? oc.getProvisionalDiagnosis() : null,
            oc != null ? oc.getIcdCode() : null,
            oc != null ? oc.getClinicalAdvice() : null,
            oc != null ? oc.getFollowUpDate() : null,
            oc != null && oc.isAdmissionAdvised(),
            oc != null ? oc.getAdmissionAdviceNotes() : null,
            oc != null ? oc.getConsultationStatus() : "WAITING",
            oc != null ? oc.getCompletedAt() : null,
            oc != null ? oc.getCompletedBy() : null,
            oc != null ? oc.getLastEditReason() : null,
            oc != null ? oc.getLastEditedAt() : null,
            oc != null ? oc.getLastEditedBy() : null,
            rx,
            labs,
            rads,
            p != null ? p.getTitle() : null,
            formatFullPatientName(p),
            p != null ? p.getFatherName() : null,
            trimToNull(c.getPatientType()) != null ? c.getPatientType() : (p != null ? p.getPatientType() : null),
            formatPatientAddress(p),
            p != null ? p.getAadharNumber() : null,
            c.getCreatedAt() != null ? c.getCreatedAt() : (p != null ? p.getCreatedAt() : null)
        );
    }

    private String formatPatientName(Patient p) {
        if (p == null) return "";
        return (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim();
    }

    private String formatFullPatientName(Patient p) {
        if (p == null) return "";
        List<String> parts = new ArrayList<>();
        if (trimToNull(p.getTitle()) != null) parts.add(p.getTitle().trim());
        if (trimToNull(p.getFirstName()) != null) parts.add(p.getFirstName().trim());
        if (trimToNull(p.getMiddleName()) != null) parts.add(p.getMiddleName().trim());
        if (trimToNull(p.getLastName()) != null) parts.add(p.getLastName().trim());
        return String.join(" ", parts);
    }

    private String formatPatientAddress(Patient p) {
        if (p == null) return null;
        Address addr = p.getAddressRecord();
        List<String> structured = List.of(
            addr != null && trimToNull(addr.getLocality()) != null ? addr.getLocality().trim() : (trimToNull(p.getArea()) != null ? p.getArea().trim() : ""),
            addr != null && trimToNull(addr.getVillage()) != null ? addr.getVillage().trim() : "",
            addr != null && trimToNull(addr.getMandal()) != null ? addr.getMandal().trim() : "",
            addr != null && trimToNull(addr.getDistrict()) != null ? addr.getDistrict().trim() : (trimToNull(p.getCity()) != null ? p.getCity().trim() : ""),
            addr != null && trimToNull(addr.getState()) != null ? addr.getState().trim() : (trimToNull(p.getState()) != null ? p.getState().trim() : ""),
            addr != null && trimToNull(addr.getPin()) != null ? addr.getPin().trim() : ""
        );
        boolean hasStructured = structured.stream().anyMatch(s -> !s.isBlank());
        List<String> raw = new ArrayList<>();
        String line = addr != null && trimToNull(addr.getAddressLine()) != null
            ? addr.getAddressLine().trim()
            : trimToNull(p.getAddress());
        if (line != null && !("Saved Address".equals(line) && hasStructured)) {
            for (String seg : line.split(",")) {
                raw.add(seg);
            }
        }
        raw.addAll(structured);
        Set<String> seen = new LinkedHashSet<>();
        List<String> unique = new ArrayList<>();
        for (String seg : raw) {
            String t = trimToNull(seg);
            if (t == null) continue;
            if (seen.add(t.toLowerCase(Locale.ROOT))) {
                unique.add(t);
            }
        }
        return unique.isEmpty() ? null : String.join(", ", unique);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private String trimOrDefault(String value, String fallback) {
        String t = trimToNull(value);
        return t != null ? t : fallback;
    }
}
