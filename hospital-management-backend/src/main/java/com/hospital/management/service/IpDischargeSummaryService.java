package com.hospital.management.service;

import com.hospital.management.dto.IpDischargeSummaryRequest;
import com.hospital.management.dto.IpDischargeSummaryResponse;
import com.hospital.management.dto.IpDischargeWorklistItemResponse;
import com.hospital.management.dto.IpDischargeWorklistPageResponse;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpDischargeSummary;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpDischargeSummaryRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class IpDischargeSummaryService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int DEFAULT_WORKLIST_SIZE = 20;
    private static final int MAX_WORKLIST_SIZE = 50;
    private static final Set<String> VALID_WORKLIST_ADMISSION_STATUSES = Set.of(
        "ADMITTED", "DISCHARGED", "ALL"
    );
    private static final Set<String> VALID_WORKLIST_SUMMARY_STATUSES = Set.of(
        "ALL", "NOT_STARTED", "DRAFT", "READY_FOR_DISCHARGE", "FINALIZED"
    );
    private static final Set<String> VALID_CONDITIONS = Set.of(
        "IMPROVED", "STABLE", "RECOVERED", "REFERRED", "DAMA", "LAMA", "EXPIRED"
    );
    private static final Set<String> VALID_DISCHARGE_TYPES = Set.of(
        "NORMAL", "DAMA", "LAMA", "TRANSFER_OUT", "EXPIRED"
    );

    private final IpDischargeSummaryRepository summaryRepository;
    private final IpAdmissionRepository admissionRepository;
    private final IpChargeRepository chargeRepository;
    private final IpFinalBillRepository finalBillRepository;
    private final IpAdmissionService ipAdmissionService;

    public IpDischargeSummaryService(
        IpDischargeSummaryRepository summaryRepository,
        IpAdmissionRepository admissionRepository,
        IpChargeRepository chargeRepository,
        IpFinalBillRepository finalBillRepository,
        IpAdmissionService ipAdmissionService
    ) {
        this.summaryRepository = summaryRepository;
        this.admissionRepository = admissionRepository;
        this.chargeRepository = chargeRepository;
        this.finalBillRepository = finalBillRepository;
        this.ipAdmissionService = ipAdmissionService;
    }

    @Transactional(readOnly = true)
    public List<IpDischargeSummaryResponse> search(String query, String status) {
        return summaryRepository.search(query, status).stream()
            .map(s -> toResponse(s.getIpAdmission(), s))
            .toList();
    }

    @Transactional(readOnly = true)
    public IpDischargeWorklistPageResponse searchWorklist(
        String query,
        String admissionStatus,
        String summaryStatus,
        LocalDate fromDate,
        LocalDate toDate,
        int page,
        int size
    ) {
        String normalizedAdmissionStatus = trimOrDefault(admissionStatus, "ADMITTED").toUpperCase();
        if (!VALID_WORKLIST_ADMISSION_STATUSES.contains(normalizedAdmissionStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid admissionStatus: " + admissionStatus
            );
        }

        String normalizedSummaryStatus = trimOrDefault(summaryStatus, "ALL").toUpperCase();
        if (!VALID_WORKLIST_SUMMARY_STATUSES.contains(normalizedSummaryStatus)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Invalid summaryStatus: " + summaryStatus
            );
        }

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "fromDate cannot be after toDate"
            );
        }

        int safePage = Math.max(0, page);
        int safeSize = size <= 0 ? DEFAULT_WORKLIST_SIZE : Math.min(size, MAX_WORKLIST_SIZE);

        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateExclusive = toDate != null ? toDate.plusDays(1).atStartOfDay() : null;
        String trimmedQuery = trimToNull(query);
        String queryPattern = trimmedQuery != null ? "%" + trimmedQuery.toLowerCase() + "%" : null;

        Page<IpDischargeWorklistItemResponse> result = summaryRepository.searchWorklist(
            queryPattern,
            normalizedAdmissionStatus,
            normalizedSummaryStatus,
            fromDateTime,
            toDateExclusive,
            PageRequest.of(safePage, safeSize)
        );

        return new IpDischargeWorklistPageResponse(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public IpDischargeSummaryResponse getByIpid(String ipid) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + ipid
            ));
        IpDischargeSummary existing = summaryRepository.findByIpidWithAdmission(admission.getIpid()).orElse(null);
        return toResponse(admission, existing);
    }

    @Transactional
    public synchronized IpDischargeSummaryResponse saveDraft(IpDischargeSummaryRequest request) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(request.ipid().trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + request.ipid()
            ));

        if ("CANCELLED".equalsIgnoreCase(admission.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Cannot create discharge summary for a cancelled admission"
            );
        }

        IpDischargeSummary summary = summaryRepository.findByIpidWithAdmission(admission.getIpid())
            .orElseGet(() -> {
                IpDischargeSummary ds = new IpDischargeSummary();
                ds.setSummaryCode(generateNextSummaryCode(LocalDate.now()));
                ds.setIpAdmission(admission);
                ds.setIpid(admission.getIpid());
                ds.setPmrn(admission.getPmrn());
                ds.setStatus("DRAFT");
                return ds;
            });

        if ("FINALIZED".equalsIgnoreCase(summary.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Discharge summary is already FINALIZED and locked"
            );
        }

        String actor = SecurityUtils.currentUsernameOrSystem();
        applyFields(summary, request, actor);

        if (summary.isNursingCleared() && summary.isBillingCleared() && summary.isPharmacyCleared()) {
            summary.setStatus("READY_FOR_DISCHARGE");
        } else {
            summary.setStatus("DRAFT");
        }

        IpDischargeSummary saved = summaryRepository.save(summary);
        return toResponse(admission, saved);
    }

    @Transactional
    public synchronized IpDischargeSummaryResponse finalizeSummary(
        String ipid,
        boolean dischargeNow,
        String bedNextStatus
    ) {
        IpAdmission admission = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "IP admission not found for IPID: " + ipid
            ));

        IpDischargeSummary summary = summaryRepository.findByIpidWithAdmission(admission.getIpid())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Save a draft Discharge Summary before finalizing"
            ));

        if ("FINALIZED".equalsIgnoreCase(summary.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Discharge summary is already FINALIZED"
            );
        }

        java.util.List<String> missingClearances = new java.util.ArrayList<>();
        if (!summary.isNursingCleared()) missingClearances.add("Nursing Cleared");
        if (!summary.isBillingCleared()) missingClearances.add("Billing Cleared");
        if (!summary.isPharmacyCleared()) missingClearances.add("Pharmacy Cleared");
        if (!missingClearances.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                String.join(", ", missingClearances) + " must be checked before finalizing discharge summary"
            );
        }

        if (trimToNull(summary.getFinalDiagnosis()) == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Final diagnosis is required before finalizing discharge summary"
            );
        }

        String actor = SecurityUtils.currentUsernameOrSystem();
        summary.setStatus("FINALIZED");
        summary.setFinalizedAt(LocalDateTime.now());
        summary.setFinalizedBy(actor);
        IpDischargeSummary saved = summaryRepository.save(summary);

        if (dischargeNow && "ADMITTED".equalsIgnoreCase(admission.getStatus())) {
            String resolvedBedStatus = trimToNull(bedNextStatus) != null ? bedNextStatus : "CLEANING";
            ipAdmissionService.discharge(admission.getIpid(), resolvedBedStatus);
            admission = admissionRepository.findByIpidWithPatient(admission.getIpid()).orElse(admission);
        }

        return toResponse(admission, saved);
    }

    private void applyFields(IpDischargeSummary s, IpDischargeSummaryRequest r, String actor) {
        s.setAdmissionDiagnosis(trimToNull(r.admissionDiagnosis()));
        s.setFinalDiagnosis(trimToNull(r.finalDiagnosis()));
        s.setHospitalCourse(trimToNull(r.hospitalCourse()));
        s.setProceduresPerformed(trimToNull(r.proceduresPerformed()));

        String condition = trimOrDefault(r.conditionOnDischarge(), "STABLE").toUpperCase();
        if (!VALID_CONDITIONS.contains(condition)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid conditionOnDischarge: " + r.conditionOnDischarge());
        }
        s.setConditionOnDischarge(condition);

        String dType = trimOrDefault(r.dischargeType(), "NORMAL").toUpperCase();
        if (!VALID_DISCHARGE_TYPES.contains(dType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid dischargeType: " + r.dischargeType());
        }
        s.setDischargeType(dType);

        s.setDischargeMedications(trimToNull(r.dischargeMedications()));
        s.setDietAndActivityAdvice(trimToNull(r.dietAndActivityAdvice()));
        s.setFollowUpDate(r.followUpDate());
        s.setFollowUpInstructions(trimToNull(r.followUpInstructions()));

        if (r.nursingCleared() != null) {
            boolean nextNursing = r.nursingCleared();
            if (nextNursing && !s.isNursingCleared()) {
                s.setNursingClearedBy(actor);
                s.setNursingClearedAt(LocalDateTime.now());
            } else if (!nextNursing) {
                s.setNursingClearedBy(null);
                s.setNursingClearedAt(null);
            }
            s.setNursingCleared(nextNursing);
        }

        if (r.billingCleared() != null) {
            boolean nextBilling = r.billingCleared();
            if (nextBilling && !s.isBillingCleared()) {
                s.setBillingClearedBy(actor);
                s.setBillingClearedAt(LocalDateTime.now());
            } else if (!nextBilling) {
                s.setBillingClearedBy(null);
                s.setBillingClearedAt(null);
            }
            s.setBillingCleared(nextBilling);
        }

        if (r.pharmacyCleared() != null) {
            s.setPharmacyCleared(r.pharmacyCleared());
        }

        s.setRemarks(trimToNull(r.remarks()));
    }

    private IpDischargeSummaryResponse toResponse(IpAdmission admission, IpDischargeSummary summary) {
        List<IpCharge> unbilled = chargeRepository.findActiveUnbilledByAdmissionId(admission.getId());
        List<IpFinalBill> finalBills = finalBillRepository.findByIpAdmissionIdOrderByIdDesc(admission.getId());
        IpFinalBill latestBill = finalBills.isEmpty() ? null : finalBills.get(0);
        String latestBillNo = latestBill != null ? latestBill.getBillNo() : null;
        BigDecimal latestDue = latestBill != null && latestBill.getDueAmount() != null
            ? latestBill.getDueAmount()
            : BigDecimal.ZERO;
        boolean billSettled = latestBill != null
            && unbilled.isEmpty()
            && latestDue.compareTo(BigDecimal.ZERO) <= 0;

        return IpDischargeSummaryResponse.from(
            admission,
            summary,
            unbilled.size(),
            latestBillNo,
            latestDue,
            billSettled
        );
    }

    private String generateNextSummaryCode(LocalDate date) {
        String prefix = "DS-" + date.format(DATE);
        long serial = extractSuffix(summaryRepository.findMaxSummaryCodeByPrefix(prefix), prefix) + 1;
        String candidate = prefix + String.format("%04d", serial);
        while (summaryRepository.existsBySummaryCode(candidate)) {
            serial++;
            candidate = prefix + String.format("%04d", serial);
        }
        return candidate;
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

    private String trimOrDefault(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed : fallback;
    }
}
