package com.hospital.management.service;

import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.LabCriticalNotifyRequest;
import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabRejectSampleRequest;
import com.hospital.management.dto.LabResultEntryRequest;
import com.hospital.management.dto.LabVerifyTestRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabReportParameterMapping;
import com.hospital.management.entity.LabReportTemplate;
import com.hospital.management.entity.LabResultValue;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.LabTestReportMapping;
import com.hospital.management.entity.LabTestSampleMapping;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabReportTemplateRepository;
import com.hospital.management.repository.LabResultValueRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class LabOrderService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final LabOrderRepository orderRepository;
    private final LabOrderTestRepository orderTestRepository;
    private final LabResultValueRepository resultValueRepository;
    private final PatientRepository patientRepository;
    private final OpConsultationRepository consultationRepository;
    private final IpAdmissionRepository admissionRepository;
    private final LabTestRepository testRepository;
    private final LabTestSampleMappingRepository sampleMappingRepository;
    private final LabTestParameterRepository parameterRepository;
    private final LabReferenceRangeRepository rangeRepository;
    private final LabTestReportMappingRepository reportMappingRepository;
    private final LabReportParameterMappingRepository reportParamMappingRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final IpBillingService ipBillingService;
    private LabReportTemplateRepository templateRepository;

    public LabOrderService(
        LabOrderRepository orderRepository,
        LabOrderTestRepository orderTestRepository,
        LabResultValueRepository resultValueRepository,
        PatientRepository patientRepository,
        OpConsultationRepository consultationRepository,
        IpAdmissionRepository admissionRepository,
        LabTestRepository testRepository,
        LabTestSampleMappingRepository sampleMappingRepository,
        LabTestParameterRepository parameterRepository,
        LabReferenceRangeRepository rangeRepository,
        LabTestReportMappingRepository reportMappingRepository,
        LabReportParameterMappingRepository reportParamMappingRepository,
        ServiceMasterRepository serviceMasterRepository,
        IpBillingService ipBillingService
    ) {
        this.orderRepository = orderRepository;
        this.orderTestRepository = orderTestRepository;
        this.resultValueRepository = resultValueRepository;
        this.patientRepository = patientRepository;
        this.consultationRepository = consultationRepository;
        this.admissionRepository = admissionRepository;
        this.testRepository = testRepository;
        this.sampleMappingRepository = sampleMappingRepository;
        this.parameterRepository = parameterRepository;
        this.rangeRepository = rangeRepository;
        this.reportMappingRepository = reportMappingRepository;
        this.reportParamMappingRepository = reportParamMappingRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.ipBillingService = ipBillingService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setTemplateRepository(LabReportTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<LabOrderResponse> listByEncounter(
        String encounterType,
        String search,
        String status,
        String priority,
        String billingStatus,
        int page,
        int size
    ) {
        String normEncounter = normalizeEncounter(encounterType);
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Order.desc("orderDateTime"), Sort.Order.desc("id"))
        );
        Page<LabOrder> result = orderRepository.searchByEncounter(
            normEncounter,
            trimToNull(search),
            trimToNull(status),
            trimToNull(priority),
            trimToNull(billingStatus),
            pageable
        );
        return LabPageResponse.from(result, this::toOrderResponse);
    }

    @Transactional(readOnly = true)
    public LabOrderResponse getOrder(Long id) {
        LabOrder order = orderRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab order not found: " + id));
        return toOrderResponse(order);
    }

    @Transactional
    public LabOrderResponse createOrder(LabOrderCreateRequest request) {
        String encounter = normalizeEncounter(request.encounterType());
        Patient patient;
        OpConsultation consultation = null;
        IpAdmission admission = null;
        String doctor = trimToNull(request.orderingDoctor());

        if ("IP".equals(encounter)) {
            if (request.ipAdmissionId() != null) {
                admission = admissionRepository.findById(request.ipAdmissionId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found"));
            } else if (request.ipid() != null && !request.ipid().isBlank()) {
                admission = admissionRepository.findByIpidWithPatient(request.ipid().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IPID not found"));
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IP admission is required for IP lab order");
            }
            patient = admission.getPatient();
            if (doctor == null) doctor = admission.getDoctor();
        } else {
            if (request.opid() != null && !request.opid().isBlank()) {
                consultation = consultationRepository.findByOpid(request.opid().trim()).orElse(null);
            }
            if (request.patientId() != null) {
                patient = patientRepository.findById(request.patientId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));
            } else if (consultation != null) {
                patient = consultation.getPatient();
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient or OPID is required for OP lab order");
            }
            if (doctor == null && consultation != null) {
                doctor = consultation.getDoctor();
            }
        }

        LocalDateTime now = LocalDateTime.now();
        LabOrder order = new LabOrder();
        order.setLabOrderNo(nextOrderNo(encounter, now.toLocalDate()));
        order.setEncounterType(encounter);
        order.setPatient(patient);
        order.setPmrn(patient.getPmrn());
        order.setConsultation(consultation);
        order.setOpid(consultation != null ? consultation.getOpid() : trimToNull(request.opid()));
        order.setIpAdmission(admission);
        order.setIpid(admission != null ? admission.getIpid() : null);
        order.setWardName(admission != null ? admission.getWardName() : null);
        order.setBedNumber(admission != null ? admission.getBedNumber() : null);
        order.setOrderingDoctor(doctor);
        order.setOrderDateTime(now);
        order.setPriority(
            request.priority() != null && "STAT".equalsIgnoreCase(request.priority()) ? "STAT" : "ROUTINE"
        );
        boolean chargeIp = "IP".equals(encounter) && Boolean.TRUE.equals(request.postChargeToIp());
        order.setBillingStatus(
            chargeIp ? "BILLED" : (trimToNull(request.billingStatus()) != null ? request.billingStatus().trim().toUpperCase() : "UNBILLED")
        );
        order.setBillRefNo(trimToNull(request.billRefNo()));
        order.setStatus("ORDERED");
        order.setNotes(trimToNull(request.notes()));

        LabOrder savedOrder = orderRepository.save(order);

        int ageDays = toAgeDays(patient.getAge(), patient.getAgeUnit());
        String patientGender = patient.getGender();

        for (Long testId : request.testIds()) {
            LabTest test = testRepository.findDetailedById(testId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId));

            LabOrderTest ot = buildOrderTestSnapshot(savedOrder, test);
            ot.setChargedToIp(chargeIp);
            LabOrderTest savedOt = orderTestRepository.save(ot);
            savedOt.setSampleBarcode("SMP-" + String.format("%06d", savedOt.getId()));
            orderTestRepository.save(savedOt);

            List<LabResultValue> resultRows = buildResultValueRows(savedOt, test, ageDays, patientGender);
            if (!resultRows.isEmpty()) {
                resultValueRepository.saveAll(resultRows);
            }

            if (chargeIp && admission != null) {
                ServiceMaster svc = serviceMasterRepository.findByLabTestId(test.getId()).orElse(null);
                BigDecimal rate = svc != null
                    ? resolveIpRate(svc, admission.getWardName(), admission.getBedType())
                    : (test.getTestPrice() != null ? test.getTestPrice() : BigDecimal.ZERO);
                ipBillingService.postCharge(new IpChargeRequest(
                    admission.getId(),
                    svc != null ? svc.getId() : null,
                    test.getTestName() + " (" + savedOrder.getLabOrderNo() + ")",
                    svc != null ? svc.getCode() : test.getTestCode(),
                    "Laboratory",
                    1,
                    rate,
                    BigDecimal.ZERO,
                    "LAB",
                    test.getId(),
                    order.getPriority()
                ));
            }
        }

        return toOrderResponse(orderRepository.findDetailedById(savedOrder.getId()).orElse(savedOrder));
    }

    /**
     * Creates a bulk-free lab order that bypasses sample collection and populates
     * verified normal-range results so reports are immediately printable.
     */
    @Transactional
    public LabOrderResponse createAutoVerifiedFreeOrder(
        String encounterType,
        Patient patient,
        OpConsultation consultation,
        IpAdmission admission,
        String orderingDoctor,
        String billRefNo,
        String enteredBy,
        String verifiedBy,
        List<Long> testIds
    ) {
        return createAutoVerifiedFreeOrder(
            encounterType, patient, consultation, admission, orderingDoctor,
            billRefNo, enteredBy, verifiedBy, testIds, null
        );
    }

    public record AutoParamOverride(
        Long parameterId,
        String parameterName,
        String resultValue,
        String abnormalFlag,
        String remarks
    ) {}

    public record AutoOrderTestOverride(
        Long testId,
        List<AutoParamOverride> paramOverrides,
        String descriptiveFindings,
        String descriptiveImpression,
        String cultureOrganism,
        String cultureColonyCount,
        String pathologistNote
    ) {}

    @Transactional
    public LabOrderResponse createAutoVerifiedFreeOrder(
        String encounterType,
        Patient patient,
        OpConsultation consultation,
        IpAdmission admission,
        String orderingDoctor,
        String billRefNo,
        String enteredBy,
        String verifiedBy,
        List<Long> testIds,
        LocalDateTime entryDateTime
    ) {
        return createAutoVerifiedFreeOrderWithOverrides(
            encounterType, patient, consultation, admission, orderingDoctor,
            billRefNo, enteredBy, verifiedBy, testIds, null, entryDateTime
        );
    }

    @Transactional
    public LabOrderResponse createAutoVerifiedFreeOrderWithOverrides(
        String encounterType,
        Patient patient,
        OpConsultation consultation,
        IpAdmission admission,
        String orderingDoctor,
        String billRefNo,
        String enteredBy,
        String verifiedBy,
        List<Long> testIds,
        Map<Long, AutoOrderTestOverride> overridesByTestId,
        LocalDateTime entryDateTime
    ) {
        String encounter = normalizeEncounter(encounterType);
        LocalDateTime now = entryDateTime != null ? entryDateTime : LocalDateTime.now();
        LabOrder order = new LabOrder();
        order.setLabOrderNo(nextOrderNo(encounter, now.toLocalDate()));
        order.setEncounterType(encounter);
        order.setPatient(patient);
        order.setPmrn(patient.getPmrn());
        order.setConsultation(consultation);
        order.setOpid(consultation != null ? consultation.getOpid() : patient.getOpid());
        order.setIpAdmission(admission);
        order.setIpid(admission != null ? admission.getIpid() : null);
        order.setWardName(admission != null ? admission.getWardName() : null);
        order.setBedNumber(admission != null ? admission.getBedNumber() : null);
        order.setOrderingDoctor(orderingDoctor);
        order.setOrderDateTime(now);
        order.setCreatedAt(now);
        order.setPriority("ROUTINE");
        order.setBillingStatus("FREE");
        order.setBillRefNo(trimToNull(billRefNo));
        order.setStatus("VERIFIED");
        order.setNotes("Bulk Free Auto-Processed");

        LabOrder savedOrder = orderRepository.save(order);
        int ageDays = toAgeDays(patient.getAge(), patient.getAgeUnit());
        String patientGender = patient.getGender();
        String effEnteredBy = trimToNull(enteredBy) != null ? enteredBy.trim() : "Auto-Analyzer (Bulk Free)";
        String effVerifiedBy = trimToNull(verifiedBy) != null ? verifiedBy.trim() : "Consultant Pathologist";

        List<LabOrderResponse.LabOrderTestDto> testDtos = new ArrayList<>();
        for (Long testId : testIds) {
            LabTest test = testRepository.findDetailedById(testId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId));

            AutoOrderTestOverride ov = overridesByTestId != null ? overridesByTestId.get(testId) : null;

            LabOrderTest ot = buildOrderTestSnapshot(savedOrder, test);
            ot.setChargedToIp(false);
            ot.setCollectedAt(now);
            ot.setEnteredAt(now);
            ot.setEnteredBy(effEnteredBy);
            ot.setVerifiedAt(now);
            ot.setVerifiedBy(effVerifiedBy);
            ot.setCreatedAt(now);
            ot.setStatus("VERIFIED");

            if ("CULTURE".equalsIgnoreCase(ot.getTestTypeSnapshot()) || "CULTURE".equalsIgnoreCase(ot.getTemplateTypeSnapshot())) {
                ot.setCultureOrganism(
                    ov != null && trimToNull(ov.cultureOrganism()) != null
                        ? ov.cultureOrganism().trim()
                        : "No pathogenic organism isolated"
                );
                ot.setCultureColonyCount(
                    ov != null && trimToNull(ov.cultureColonyCount()) != null
                        ? ov.cultureColonyCount().trim()
                        : "No significant growth after 48 hours of aerobic incubation"
                );
                ot.setPathologistNote(
                    ov != null && trimToNull(ov.pathologistNote()) != null
                        ? ov.pathologistNote().trim()
                        : "Sterile culture. Correlate clinically."
                );
            } else if ("DESCRIPTIVE".equalsIgnoreCase(ot.getTestTypeSnapshot()) || "DESCRIPTIVE".equalsIgnoreCase(ot.getTemplateTypeSnapshot())) {
                ot.setDescriptiveFindings(
                    ov != null && trimToNull(ov.descriptiveFindings()) != null
                        ? ov.descriptiveFindings().trim()
                        : "Routine examination performed. Architecture and morphology are within normal physiological limits."
                );
                ot.setDescriptiveImpression(
                    ov != null && trimToNull(ov.descriptiveImpression()) != null
                        ? ov.descriptiveImpression().trim()
                        : "Normal study - no significant abnormality detected."
                );
                ot.setPathologistNote(
                    ov != null && trimToNull(ov.pathologistNote()) != null
                        ? ov.pathologistNote().trim()
                        : "Auto-processed normal report."
                );
            } else {
                ot.setPathologistNote(
                    ov != null && trimToNull(ov.pathologistNote()) != null
                        ? ov.pathologistNote().trim()
                        : "Verified report."
                );
            }

            LabOrderTest savedOt = orderTestRepository.save(ot);
            savedOt.setSampleBarcode("AUTO-" + String.format("%06d", savedOt.getId()));
            savedOt = orderTestRepository.save(savedOt);

            Map<Long, AutoParamOverride> byParamId = new HashMap<>();
            Map<String, AutoParamOverride> byParamName = new HashMap<>();
            if (ov != null && ov.paramOverrides() != null) {
                for (AutoParamOverride p : ov.paramOverrides()) {
                    if (p == null || trimToNull(p.resultValue()) == null) continue;
                    if (p.parameterId() != null) byParamId.put(p.parameterId(), p);
                    if (trimToNull(p.parameterName()) != null) byParamName.put(p.parameterName().trim().toLowerCase(), p);
                }
            }

            List<LabResultValue> resultRows = buildResultValueRows(savedOt, test, ageDays, patientGender);
            for (LabResultValue rv : resultRows) {
                AutoParamOverride matched = rv.getParameterId() != null ? byParamId.get(rv.getParameterId()) : null;
                if (matched == null && rv.getParameterNameSnapshot() != null) {
                    matched = byParamName.get(rv.getParameterNameSnapshot().trim().toLowerCase());
                }
                if (matched != null && trimToNull(matched.resultValue()) != null) {
                    String rawVal = matched.resultValue().trim();
                    rv.setResultValue(rawVal);
                    rv.setRemarks(trimToNull(matched.remarks()));
                    String customFlag = trimToNull(matched.abnormalFlag());
                    if (customFlag != null && !"AUTO".equalsIgnoreCase(customFlag)) {
                        rv.setAbnormalFlag(customFlag.toUpperCase());
                    } else {
                        rv.setAbnormalFlag(computeFlag(rv, rawVal));
                    }
                } else {
                    rv.setResultValue(generateNormalResultValue(rv));
                    rv.setAbnormalFlag("NORMAL");
                }
            }
            List<LabResultValue> savedRows = resultRows.isEmpty() ? List.of() : resultValueRepository.saveAll(resultRows);
            testDtos.add(LabOrderResponse.LabOrderTestDto.from(savedOt, savedRows));
        }

        return LabOrderResponse.from(savedOrder, testDtos);
    }

    private String generateNormalResultValue(LabResultValue rv) {
        String type = rv.getDataTypeSnapshot() != null ? rv.getDataTypeSnapshot().trim().toUpperCase() : "NUMERIC";
        if ("DROPDOWN".equals(type) || "BOOLEAN".equals(type)) {
            return pickNormalOptionValue(rv.getAllowedOptionsSnapshot(), rv.getReferenceRangeSnapshot());
        }
        if ("TEXT".equals(type)) {
            String ref = trimToNull(rv.getReferenceRangeSnapshot());
            if (ref != null && ref.length() <= 40 && !ref.contains("-")) {
                return ref;
            }
            return "Normal";
        }
        BigDecimal low = rv.getNormalLowSnapshot();
        BigDecimal high = rv.getNormalHighSnapshot();
        if (low != null && high != null) {
            return randomNumericWithin(low, high);
        }
        if (low == null && high != null) {
            BigDecimal safeLow = high.multiply(new BigDecimal("0.20"));
            BigDecimal safeHigh = high.multiply(new BigDecimal("0.75"));
            return randomNumericWithin(safeLow, safeHigh);
        }
        if (low != null) {
            BigDecimal safeHigh = low.multiply(new BigDecimal("1.25"));
            return randomNumericWithin(low, safeHigh);
        }
        String ref = trimToNull(rv.getReferenceRangeSnapshot());
        return ref != null && ref.length() <= 30 ? ref : "Normal";
    }

    private String randomNumericWithin(BigDecimal low, BigDecimal high) {
        if (high.compareTo(low) <= 0) {
            return low.stripTrailingZeros().toPlainString();
        }
        double span = high.doubleValue() - low.doubleValue();
        double min = low.doubleValue() + span * 0.18;
        double max = high.doubleValue() - span * 0.18;
        double picked = min < max ? ThreadLocalRandom.current().nextDouble(min, max) : (low.doubleValue() + high.doubleValue()) / 2.0;
        int scale = span >= 100 ? 0 : (span >= 5 ? 1 : 2);
        BigDecimal val = BigDecimal.valueOf(picked).setScale(scale, RoundingMode.HALF_UP);
        if (val.compareTo(low) < 0) val = low;
        if (val.compareTo(high) > 0) val = high;
        return val.stripTrailingZeros().toPlainString();
    }

    private String pickNormalOptionValue(String allowedOptions, String referenceRange) {
        if (allowedOptions != null && !allowedOptions.isBlank()) {
            String[] opts = allowedOptions.split(",");
            List<String> preferred = List.of("negative", "non-reactive", "normal", "clear", "absent", "nil", "no growth", "false");
            for (String keyword : preferred) {
                for (String opt : opts) {
                    if (opt.trim().toLowerCase().contains(keyword)) {
                        return opt.trim();
                    }
                }
            }
            if (referenceRange != null && !referenceRange.isBlank()) {
                for (String opt : opts) {
                    if (referenceRange.toLowerCase().contains(opt.trim().toLowerCase())) {
                        return opt.trim();
                    }
                }
            }
            return opts[0].trim();
        }
        if (referenceRange != null && !referenceRange.isBlank()) {
            return referenceRange.trim();
        }
        return "Negative";
    }

    @Transactional
    public LabOrderResponse collectSample(Long orderTestId) {
        LabOrderTest ot = orderTestRepository.findDetailedById(orderTestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordered test not found"));
        if ("VERIFIED".equals(ot.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verified test cannot revert to sample collection");
        }
        ot.setCollectedAt(LocalDateTime.now());
        ot.setSampleRejected(false);
        if (ot.getSampleBarcode() == null || ot.getSampleBarcode().isBlank()) {
            ot.setSampleBarcode("SMP-" + String.format("%06d", ot.getId()));
        }
        if ("PENDING".equals(ot.getStatus())) {
            ot.setStatus("COLLECTED");
        }
        orderTestRepository.save(ot);

        LabOrder order = ot.getLabOrder();
        recomputeOrderStatus(order);
        return toOrderResponse(order);
    }

    @Transactional
    public LabOrderResponse rejectSample(Long orderTestId, LabRejectSampleRequest request) {
        LabOrderTest ot = orderTestRepository.findDetailedById(orderTestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordered test not found"));
        if ("VERIFIED".equals(ot.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verified test sample cannot be rejected");
        }
        String reason = trimToNull(request.reason());
        if (reason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection reason is required");
        }
        int nextRedraw = (ot.getRedrawCount() != null ? ot.getRedrawCount() : 0) + 1;
        String authName = com.hospital.management.security.SecurityUtils.currentDisplayNameOrUsername();
        ot.setSampleRejected(true);
        ot.setSampleRejectionReason(reason);
        ot.setSampleRejectedAt(LocalDateTime.now());
        ot.setSampleRejectedBy(
            trimToNull(request.rejectedBy()) != null
                ? request.rejectedBy().trim()
                : (authName != null ? authName : "Lab Technician")
        );
        ot.setRedrawCount(nextRedraw);
        ot.setCollectedAt(null);
        ot.setEnteredAt(null);
        ot.setEnteredBy(null);
        ot.setStatus("PENDING");
        ot.setSampleBarcode("SMP-" + String.format("%06d", ot.getId()) + "-R" + nextRedraw);
        orderTestRepository.save(ot);

        LabOrder order = ot.getLabOrder();
        recomputeOrderStatus(order);
        return toOrderResponse(order);
    }

    @Transactional
    public LabOrderResponse recordCriticalNotification(Long orderTestId, LabCriticalNotifyRequest request) {
        LabOrderTest ot = orderTestRepository.findDetailedById(orderTestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordered test not found"));
        String notifiedTo = trimToNull(request.notifiedTo());
        if (notifiedTo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Notified clinician / recipient is required");
        }
        String authName = com.hospital.management.security.SecurityUtils.currentDisplayNameOrUsername();
        ot.setCriticalNotifiedTo(notifiedTo);
        ot.setCriticalNotifiedAt(LocalDateTime.now());
        ot.setCriticalNotifiedBy(
            trimToNull(request.notifiedBy()) != null
                ? request.notifiedBy().trim()
                : (authName != null ? authName : "Lab Staff")
        );
        ot.setCriticalNotificationNote(trimToNull(request.note()));
        orderTestRepository.save(ot);

        return toOrderResponse(ot.getLabOrder());
    }

    @Transactional
    public LabOrderResponse enterResults(Long orderTestId, LabResultEntryRequest request) {
        LabOrderTest ot = orderTestRepository.findDetailedById(orderTestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordered test not found"));
        if ("VERIFIED".equals(ot.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verified results are locked and cannot be edited");
        }

        if (request.values() != null && !request.values().isEmpty()) {
            List<LabResultValue> existingValues = resultValueRepository.findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(ot.getId());
            Map<Long, LabResultValue> byId = new HashMap<>();
            for (LabResultValue v : existingValues) {
                byId.put(v.getId(), v);
            }
            for (LabResultEntryRequest.ResultValueItem item : request.values()) {
                LabResultValue val = byId.get(item.id());
                if (val == null) continue;
                String rawVal = trimToNull(item.resultValue());
                val.setResultValue(rawVal);
                val.setRemarks(trimToNull(item.remarks()));
                if ("NUMERIC".equalsIgnoreCase(val.getDataTypeSnapshot())
                    || item.abnormalFlag() == null
                    || item.abnormalFlag().isBlank()) {
                    val.setAbnormalFlag(computeFlag(val, rawVal));
                } else {
                    val.setAbnormalFlag(item.abnormalFlag().trim().toUpperCase());
                }
                resultValueRepository.save(val);
            }
        }

        if (ot.getCollectedAt() == null) {
            ot.setCollectedAt(LocalDateTime.now());
        }
        ot.setDescriptiveFindings(trimToNull(request.descriptiveFindings()));
        ot.setDescriptiveImpression(trimToNull(request.descriptiveImpression()));
        ot.setCultureOrganism(trimToNull(request.cultureOrganism()));
        ot.setCultureColonyCount(trimToNull(request.cultureColonyCount()));
        ot.setSensitivityJson(trimToNull(request.sensitivityJson()));
        ot.setPathologistNote(trimToNull(request.pathologistNote()));
        ot.setEnteredAt(LocalDateTime.now());
        String authName = com.hospital.management.security.SecurityUtils.currentDisplayNameOrUsername();
        ot.setEnteredBy(
            trimToNull(request.enteredBy()) != null
                ? request.enteredBy().trim()
                : (authName != null ? authName : "Lab Technician")
        );
        ot.setStatus("ENTERED");
        orderTestRepository.save(ot);

        LabOrder order = ot.getLabOrder();
        recomputeOrderStatus(order);
        return toOrderResponse(order);
    }

    @Transactional
    public LabOrderResponse verifyTest(Long orderTestId, LabVerifyTestRequest request) {
        LabOrderTest ot = orderTestRepository.findDetailedById(orderTestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ordered test not found"));
        if ("PENDING".equals(ot.getStatus()) || "COLLECTED".equals(ot.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter investigation results before verification");
        }
        ot.setStatus("VERIFIED");
        ot.setVerifiedAt(LocalDateTime.now());
        String authName = com.hospital.management.security.SecurityUtils.currentDisplayNameOrUsername();
        ot.setVerifiedBy(
            trimToNull(request.verifiedBy()) != null
                ? request.verifiedBy().trim()
                : (authName != null ? authName : "Consultant Pathologist")
        );
        if (request.pathologistNote() != null && !request.pathologistNote().isBlank()) {
            ot.setPathologistNote(request.pathologistNote().trim());
        }
        orderTestRepository.save(ot);

        LabOrder order = ot.getLabOrder();
        recomputeOrderStatus(order);
        return toOrderResponse(order);
    }

    private void recomputeOrderStatus(LabOrder order) {
        List<LabOrderTest> tests = orderTestRepository.findByLabOrderIdOrdered(order.getId());
        if (tests.isEmpty()) return;
        boolean allVerified = tests.stream().allMatch(t -> "VERIFIED".equals(t.getStatus()));
        boolean anyEnteredOrVerified = tests.stream().anyMatch(
            t -> "ENTERED".equals(t.getStatus()) || "VERIFIED".equals(t.getStatus())
        );
        boolean anyCollected = tests.stream().anyMatch(t -> !"PENDING".equals(t.getStatus()));

        if (allVerified) {
            order.setStatus("VERIFIED");
        } else if (anyEnteredOrVerified) {
            order.setStatus("IN_PROGRESS");
        } else if (anyCollected) {
            order.setStatus("SAMPLE_COLLECTED");
        } else {
            order.setStatus("ORDERED");
        }
        orderRepository.save(order);
    }

    private LabOrderTest buildOrderTestSnapshot(LabOrder order, LabTest test) {
        LabOrderTest ot = new LabOrderTest();
        ot.setLabOrder(order);
        ot.setLabTest(test);
        ot.setTestCodeSnapshot(test.getTestCode());
        ot.setTestNameSnapshot(test.getTestName());
        ot.setDepartmentNameSnapshot(test.getDepartment().getName());
        ot.setTestTypeSnapshot(test.getTestType());

        LabSampleType sample = test.getDefaultSampleType();
        if (sample == null) {
            sample = sampleMappingRepository.findByTestIdDetailed(test.getId()).stream()
                .filter(LabTestSampleMapping::isActive)
                .map(LabTestSampleMapping::getSampleType)
                .findFirst()
                .orElse(null);
        }
        if (sample != null) {
            ot.setSampleCodeSnapshot(sample.getSampleCode());
            ot.setSampleNameSnapshot(sample.getSampleName());
        }

        LabTestReportMapping reportMapping = reportMappingRepository.findByTestIdDetailed(test.getId()).stream()
            .filter(LabTestReportMapping::isActive)
            .findFirst()
            .orElse(null);
        if (reportMapping != null) {
            LabReportTemplate tpl = reportMapping.getTemplate();
            ot.setTemplateCodeSnapshot(tpl.getTemplateCode());
            ot.setTemplateTypeSnapshot(tpl.getTemplateType());
            ot.setTemplateNameSnapshot(tpl.getTemplateName());
            ot.setSignatoryTitleSnapshot(tpl.getSignatoryTitle());
            ot.setHeaderNoteSnapshot(tpl.getHeaderNote());
            ot.setFooterDisclaimerSnapshot(tpl.getFooterDisclaimer());
            ot.setTechnicianSignatureSnapshot(tpl.getTechnicianSignature());
            ot.setAdministratorSignatureSnapshot(tpl.getAdministratorSignature());
            ot.setPathologistSignatureSnapshot(tpl.getPathologistSignature());
        } else {
            ot.setTemplateCodeSnapshot("RPT-GENERIC");
            ot.setTemplateTypeSnapshot(
                "CULTURE".equals(test.getTestType())
                    ? "CULTURE"
                    : ("DESCRIPTIVE".equals(test.getTestType()) ? "DESCRIPTIVE" : "PARAMETER")
            );
            ot.setTemplateNameSnapshot(test.getTestName() + " Report");
            ot.setSignatoryTitleSnapshot("Consultant Pathologist");
        }
        ot.setStatus("PENDING");
        return ot;
    }

    private List<LabResultValue> buildResultValueRows(
        LabOrderTest orderTest,
        LabTest test,
        int ageDays,
        String patientGender
    ) {
        List<LabTestParameter> orderedParams = new ArrayList<>();
        Map<Long, String> customLabels = new HashMap<>();

        LabTestReportMapping mapping = reportMappingRepository.findByTestIdDetailed(test.getId()).stream()
            .filter(LabTestReportMapping::isActive)
            .findFirst()
            .orElse(null);

        if (mapping != null) {
            List<LabReportParameterMapping> rpmList = reportParamMappingRepository
                .findByTestReportMappingIdOrdered(mapping.getId());
            for (LabReportParameterMapping rpm : rpmList) {
                if (rpm.isVisible() && rpm.getParameter().isActive()) {
                    orderedParams.add(rpm.getParameter());
                    if (rpm.getCustomLabel() != null && !rpm.getCustomLabel().isBlank()) {
                        customLabels.put(rpm.getParameter().getId(), rpm.getCustomLabel());
                    }
                }
            }
        }
        if (orderedParams.isEmpty()) {
            orderedParams.addAll(parameterRepository.findByTestIdOrdered(test.getId(), false));
        }

        List<LabResultValue> values = new ArrayList<>();
        int idx = 1;
        for (LabTestParameter p : orderedParams) {
            LabResultValue rv = new LabResultValue();
            rv.setLabOrderTest(orderTest);
            rv.setParameterId(p.getId());
            rv.setParameterCodeSnapshot(p.getParameterCode());
            rv.setParameterNameSnapshot(customLabels.getOrDefault(p.getId(), p.getParameterName()));
            rv.setGroupHeaderSnapshot(p.getGroupHeader());
            rv.setUnitSnapshot(p.getUnit());
            rv.setDataTypeSnapshot(p.getDataType());
            rv.setAllowedOptionsSnapshot(p.getAllowedOptions());
            rv.setDisplayOrder(idx++);
            rv.setAbnormalFlag("NORMAL");

            LabReferenceRange matchedRange = resolveRange(p.getId(), ageDays, patientGender);
            if (matchedRange != null) {
                rv.setNormalLowSnapshot(matchedRange.getNormalLow());
                rv.setNormalHighSnapshot(matchedRange.getNormalHigh());
                rv.setCriticalLowSnapshot(matchedRange.getCriticalLow());
                rv.setCriticalHighSnapshot(matchedRange.getCriticalHigh());
                if (matchedRange.getDisplayRange() != null && !matchedRange.getDisplayRange().isBlank()) {
                    rv.setReferenceRangeSnapshot(matchedRange.getDisplayRange());
                } else if (matchedRange.getNormalLow() != null && matchedRange.getNormalHigh() != null) {
                    rv.setReferenceRangeSnapshot(
                        matchedRange.getNormalLow().stripTrailingZeros().toPlainString()
                            + " - "
                            + matchedRange.getNormalHigh().stripTrailingZeros().toPlainString()
                            + (p.getUnit() != null ? " " + p.getUnit() : "")
                    );
                }
            }
            values.add(rv);
        }
        return values;
    }

    private LabReferenceRange resolveRange(Long parameterId, int ageDays, String patientGender) {
        String normGender = patientGender != null ? patientGender.trim().toUpperCase() : "ALL";
        LocalDate today = LocalDate.now();
        return rangeRepository.findByParameterIdOrdered(parameterId, false).stream()
            .filter(r -> r.getEffectiveFrom() == null || !today.isBefore(r.getEffectiveFrom()))
            .filter(r -> r.getEffectiveTo() == null || !today.isAfter(r.getEffectiveTo()))
            .filter(r -> r.getMinAgeDays() == null || ageDays >= r.getMinAgeDays())
            .filter(r -> r.getMaxAgeDays() == null || ageDays <= r.getMaxAgeDays())
            .filter(r -> "ALL".equalsIgnoreCase(r.getGender()) || normGender.equalsIgnoreCase(r.getGender()))
            .sorted(Comparator
                .comparing((LabReferenceRange r) -> normGender.equalsIgnoreCase(r.getGender()) ? 0 : 1)
                .thenComparing(r -> r.isApproved() ? 0 : 1))
            .findFirst()
            .orElse(null);
    }

    private String computeFlag(LabResultValue rv, String rawVal) {
        if (rawVal == null || !"NUMERIC".equalsIgnoreCase(rv.getDataTypeSnapshot())) {
            return "NORMAL";
        }
        try {
            BigDecimal num = new BigDecimal(rawVal.replace(",", "").trim());
            if (rv.getCriticalLowSnapshot() != null && num.compareTo(rv.getCriticalLowSnapshot()) < 0) {
                return "CRITICAL_LOW";
            }
            if (rv.getCriticalHighSnapshot() != null && num.compareTo(rv.getCriticalHighSnapshot()) > 0) {
                return "CRITICAL_HIGH";
            }
            BigDecimal low = rv.getNormalLowSnapshot();
            BigDecimal high = rv.getNormalHighSnapshot();
            if (low == null && high == null) {
                BigDecimal[] parsed = parseNumericBoundsFromReference(rv.getReferenceRangeSnapshot());
                low = parsed[0];
                high = parsed[1];
            }
            if (low != null && num.compareTo(low) < 0) {
                return "LOW";
            }
            if (high != null && num.compareTo(high) > 0) {
                return "HIGH";
            }
            return "NORMAL";
        } catch (NumberFormatException ignored) {
            return "NORMAL";
        }
    }

    private BigDecimal[] parseNumericBoundsFromReference(String referenceRange) {
        if (referenceRange == null || referenceRange.isBlank()) {
            return new BigDecimal[]{null, null};
        }
        String text = referenceRange.trim();
        java.util.regex.Matcher rangeMatcher = java.util.regex.Pattern
            .compile("(-?\\d+(?:\\.\\d+)?)\\s*(?:-|to|–|—)\\s*(-?\\d+(?:\\.\\d+)?)", java.util.regex.Pattern.CASE_INSENSITIVE)
            .matcher(text);
        if (rangeMatcher.find()) {
            return new BigDecimal[]{
                new BigDecimal(rangeMatcher.group(1)),
                new BigDecimal(rangeMatcher.group(2))
            };
        }
        java.util.regex.Matcher upperMatcher = java.util.regex.Pattern
            .compile("^(?:<=|<)\\s*(-?\\d+(?:\\.\\d+)?)")
            .matcher(text);
        if (upperMatcher.find()) {
            return new BigDecimal[]{null, new BigDecimal(upperMatcher.group(1))};
        }
        java.util.regex.Matcher lowerMatcher = java.util.regex.Pattern
            .compile("^(?:>=|>)\\s*(-?\\d+(?:\\.\\d+)?)")
            .matcher(text);
        if (lowerMatcher.find()) {
            return new BigDecimal[]{new BigDecimal(lowerMatcher.group(1)), null};
        }
        return new BigDecimal[]{null, null};
    }

    private LabOrderResponse toOrderResponse(LabOrder order) {
        Map<String, LabReportTemplate> tplCache = new HashMap<>();
        List<LabOrderResponse.LabOrderTestDto> testDtos = orderTestRepository
            .findByLabOrderIdOrdered(order.getId())
            .stream()
            .map(ot -> {
                LabReportTemplate fallbackTpl = resolveTemplateForOrderTest(ot, tplCache);
                return LabOrderResponse.LabOrderTestDto.from(
                    ot,
                    resultValueRepository.findByLabOrderTestIdOrderByDisplayOrderAscIdAsc(ot.getId()),
                    fallbackTpl
                );
            })
            .toList();
        return LabOrderResponse.from(order, testDtos);
    }

    private LabReportTemplate resolveTemplateForOrderTest(
        LabOrderTest ot,
        Map<String, LabReportTemplate> tplCache
    ) {
        boolean needsFallback = ot.getTechnicianSignatureSnapshot() == null
            || ot.getAdministratorSignatureSnapshot() == null
            || ot.getPathologistSignatureSnapshot() == null;
        if (!needsFallback || templateRepository == null || ot.getTemplateCodeSnapshot() == null) {
            return null;
        }
        String codeKey = ot.getTemplateCodeSnapshot().trim().toUpperCase();
        if (tplCache.containsKey(codeKey)) {
            return tplCache.get(codeKey);
        }
        LabReportTemplate found = templateRepository.findByTemplateCodeIgnoreCase(codeKey).orElse(null);
        tplCache.put(codeKey, found);
        return found;
    }

    private BigDecimal resolveIpRate(ServiceMaster svc, String wardName, String bedType) {
        String txt = ((wardName != null ? wardName : "") + " " + (bedType != null ? bedType : "")).toUpperCase();
        if (txt.contains("ICU") || txt.contains("NICU")) return svc.getIpIcuRate();
        if (txt.contains("SEMI") || txt.contains("SPECIAL") || txt.contains("PRIVATE")) return svc.getIpSpecialRate();
        return svc.getIpGeneralRate();
    }

    private int toAgeDays(Integer age, String ageUnit) {
        if (age == null) return 30 * 365;
        String unit = ageUnit != null ? ageUnit.trim().toUpperCase() : "Y";
        return switch (unit) {
            case "D" -> age;
            case "M" -> age * 30;
            default -> age * 365;
        };
    }

    private String normalizeEncounter(String encounterType) {
        String upper = encounterType == null ? "" : encounterType.trim().toUpperCase();
        if (!"OP".equals(upper) && !"IP".equals(upper)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Encounter type must be OP or IP");
        }
        return upper;
    }

    private String nextOrderNo(String encounter, LocalDate date) {
        String prefix = ("IP".equals(encounter) ? "IPL-" : "OPL-") + date.format(DATE_FMT);
        int nextSeq = orderRepository.findMaxOrderNoByPrefix(prefix)
            .map(max -> {
                try {
                    return Integer.parseInt(max.substring(prefix.length())) + 1;
                } catch (NumberFormatException ignored) {
                    return 1;
                }
            })
            .orElse(1);
        String candidate = prefix + String.format("%04d", nextSeq);
        while (orderRepository.existsByLabOrderNo(candidate)) {
            nextSeq++;
            candidate = prefix + String.format("%04d", nextSeq);
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
