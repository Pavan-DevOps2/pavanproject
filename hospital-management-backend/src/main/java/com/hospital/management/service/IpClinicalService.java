package com.hospital.management.service;

import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpDietMealLogResponse;
import com.hospital.management.dto.IpDietOrderRequest;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpRoundRequest;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.IpServiceOrderRequest;
import com.hospital.management.dto.IpServiceOrderResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietMealLog;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietMealLogRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

@Service
public class IpClinicalService {

    @Autowired(required = false)
    private IdSequenceService sequenceService;

    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> ROUND_TYPES = Set.of("MORNING", "EVENING", "NIGHT", "SPECIALIST", "EMERGENCY");
    private static final Set<String> SEVERITIES = Set.of("STABLE", "WATCH", "CRITICAL");
    private static final Set<String> DIET_TYPES = Set.of(
        "NORMAL", "SOFT", "LIQUID", "DIABETIC", "RENAL", "LOW_SALT", "HIGH_PROTEIN", "NPO", "RT_FEED"
    );
    private static final Set<String> MEAL_SLOTS = Set.of("BREAKFAST", "LUNCH", "EVENING_SNACK", "DINNER");
    private static final Set<String> MEAL_STATUSES = Set.of("ORDERED", "PREPARED", "SERVED", "HELD", "SKIPPED");
    private static final Set<String> SERVICE_STATUSES = Set.of("ORDERED", "IN_PROGRESS", "COMPLETED", "CANCELLED");

    private final IpAdmissionRepository admissionRepository;
    private final IpDailyRoundNoteRepository roundRepository;
    private final IpDietOrderRepository dietRepository;
    private final IpDietMealLogRepository mealRepository;
    private final IpServiceOrderRepository serviceOrderRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final ObjectProvider<IpBillingService> billingServiceProvider;
    private ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider;

    public IpClinicalService(
        IpAdmissionRepository admissionRepository,
        IpDailyRoundNoteRepository roundRepository,
        IpDietOrderRepository dietRepository,
        IpDietMealLogRepository mealRepository,
        IpServiceOrderRepository serviceOrderRepository,
        ServiceMasterRepository serviceMasterRepository,
        ObjectProvider<IpBillingService> billingServiceProvider
    ) {
        this.admissionRepository = admissionRepository;
        this.roundRepository = roundRepository;
        this.dietRepository = dietRepository;
        this.mealRepository = mealRepository;
        this.serviceOrderRepository = serviceOrderRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.billingServiceProvider = billingServiceProvider;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setRadiologyOrderServiceProvider(ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider) {
        this.radiologyOrderServiceProvider = radiologyOrderServiceProvider;
    }

    // ---- Daily Rounds & Progress Notes ----

    @Transactional(readOnly = true)
    public List<IpRoundResponse> listRounds(String ipid, String wardName) {
        return roundRepository.search(trimToNull(ipid), trimToNull(wardName)).stream()
            .map(IpRoundResponse::from)
            .toList();
    }

    @Transactional
    public IpRoundResponse createRound(IpRoundRequest r) {
        IpAdmission adm = requireActiveOrDischargedAdmission(r.ipid(), false);
        String roundType = trimOrDefault(r.roundType(), "MORNING").toUpperCase();
        if (!ROUND_TYPES.contains(roundType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported roundType: " + r.roundType());
        }
        String severity = trimOrDefault(r.severityFlag(), "STABLE").toUpperCase();
        if (!SEVERITIES.contains(severity)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported severityFlag: " + r.severityFlag());
        }

        IpDailyRoundNote note = new IpDailyRoundNote();
        note.setRoundCode(nextCode("RND-", roundRepository.findMaxRoundCodeByPrefix("RND-" + LocalDate.now().format(DATE)), roundRepository::existsByRoundCode));
        note.setIpAdmission(adm);
        note.setIpid(adm.getIpid());
        note.setPmrn(adm.getPmrn());
        note.setRoundDateTime(r.roundDateTime() != null ? r.roundDateTime() : LocalDateTime.now());
        note.setRoundType(roundType);
        note.setDoctorName(trimOrDefault(r.doctorName(), adm.getDoctor()));
        note.setSeverityFlag(severity);
        note.setSubjectiveFindings(trimToNull(r.subjectiveFindings()));
        note.setObjectiveFindings(trimToNull(r.objectiveFindings()));
        note.setAssessment(trimToNull(r.assessment()));
        note.setPlanAndAdvice(r.planAndAdvice().trim());
        note.setMedications(trimToNull(r.medications()));

        return IpRoundResponse.from(roundRepository.save(note));
    }

    // ---- Diet & Meals Management ----

    @Transactional(readOnly = true)
    public List<IpDietOrderResponse> listDietOrders(String ipid, String wardName, String status) {
        return dietRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL")).stream()
            .map(IpDietOrderResponse::from)
            .toList();
    }

    @Transactional
    public IpDietOrderResponse createDietOrder(IpDietOrderRequest r) {
        IpAdmission adm = requireActiveOrDischargedAdmission(r.ipid(), true);
        String dietType = r.dietType().trim().toUpperCase();
        if (!DIET_TYPES.contains(dietType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported dietType: " + r.dietType());
        }
        boolean isNpo = Boolean.TRUE.equals(r.npo()) || "NPO".equals(dietType);

        // Supersede previous active diet orders for the patient
        List<IpDietOrder> existingActive = dietRepository.findByIpAdmissionIdAndStatusIgnoreCase(adm.getId(), "ACTIVE");
        LocalDateTime now = LocalDateTime.now();
        for (IpDietOrder old : existingActive) {
            old.setStatus("STOPPED");
            old.setEndDateTime(now);
            dietRepository.save(old);
        }

        IpDietOrder order = new IpDietOrder();
        order.setDietCode(nextCode("DT-", dietRepository.findMaxDietCodeByPrefix("DT-" + LocalDate.now().format(DATE)), dietRepository::existsByDietCode));
        order.setIpAdmission(adm);
        order.setIpid(adm.getIpid());
        order.setPmrn(adm.getPmrn());
        order.setDietType(dietType);
        order.setNpo(isNpo);
        order.setAllergiesAndRestrictions(trimToNull(r.allergiesAndRestrictions()));
        order.setCaloriesTarget(r.caloriesTarget());
        order.setOrderedBy(trimOrDefault(r.orderedBy(), adm.getDoctor()));
        order.setStartDateTime(r.startDateTime() != null ? r.startDateTime() : now);
        order.setStatus("ACTIVE");
        order.setInstructions(trimToNull(r.instructions()));

        return IpDietOrderResponse.from(dietRepository.save(order));
    }

    @Transactional
    public IpDietOrderResponse updateDietOrderStatus(Long orderId, String nextStatus) {
        IpDietOrder order = dietRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Diet order not found"));
        String normalized = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!Set.of("ACTIVE", "HELD", "STOPPED").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported diet status: " + nextStatus);
        }
        order.setStatus(normalized);
        if ("STOPPED".equals(normalized) && order.getEndDateTime() == null) {
            order.setEndDateTime(LocalDateTime.now());
        }
        return IpDietOrderResponse.from(dietRepository.save(order));
    }

    @Transactional
    public List<IpDietMealLogResponse> generateOrListWardMeals(LocalDate mealDate, String mealSlot, String wardName) {
        LocalDate date = mealDate != null ? mealDate : LocalDate.now();
        String slot = trimOrDefault(mealSlot, "LUNCH").toUpperCase();
        if (!MEAL_SLOTS.contains(slot)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid mealSlot: " + mealSlot);
        }

        List<IpDietOrder> activeOrders = dietRepository.search(null, trimToNull(wardName), "ACTIVE");
        for (IpDietOrder order : activeOrders) {
            if (order.getIpAdmission() == null || !"ADMITTED".equalsIgnoreCase(order.getIpAdmission().getStatus())) {
                continue;
            }
            if (mealRepository.findByDietOrderIdAndMealDateAndMealSlotIgnoreCase(order.getId(), date, slot).isEmpty()) {
                IpDietMealLog log = new IpDietMealLog();
                log.setDietOrder(order);
                log.setIpid(order.getIpid());
                log.setMealDate(date);
                log.setMealSlot(slot);
                log.setDeliveryStatus(order.isNpo() ? "HELD" : "ORDERED");
                if (order.isNpo()) {
                    log.setNotes("NPO ordered - do not feed");
                }
                mealRepository.save(log);
            }
        }

        return mealRepository.findByMealDateAndWard(date, trimToNull(wardName)).stream()
            .filter(m -> m.getMealSlot().equalsIgnoreCase(slot))
            .map(IpDietMealLogResponse::from)
            .toList();
    }

    @Transactional
    public IpDietMealLogResponse updateMealStatus(Long mealId, String nextStatus, String notes) {
        return updateMealStatus(mealId, nextStatus, notes, null, null);
    }

    @Transactional
    public IpDietMealLogResponse updateMealStatus(
        Long mealId,
        String nextStatus,
        String notes,
        String intakePercent,
        String toleranceNotes
    ) {
        IpDietMealLog log = mealRepository.findById(mealId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meal log not found"));
        String normalized = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!MEAL_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported meal status: " + nextStatus);
        }
        if ("SERVED".equals(normalized) && log.getDietOrder().isNpo()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Cannot mark meal SERVED when patient has NPO (Nil By Mouth) order"
            );
        }
        log.setDeliveryStatus(normalized);
        if ("SERVED".equals(normalized)) {
            log.setServedAt(LocalDateTime.now());
            log.setServedBy(SecurityUtils.currentUsernameOrSystem());
        }
        if (notes != null) {
            log.setNotes(trimToNull(notes));
        }
        if (intakePercent != null) {
            String intake = trimToNull(intakePercent);
            if (intake != null && !Set.of("100", "75", "50", "25", "0", "REFUSED").contains(intake.toUpperCase())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid intakePercent: " + intakePercent);
            }
            log.setIntakePercent(intake != null ? intake.toUpperCase() : null);
        }
        if (toleranceNotes != null) {
            log.setToleranceNotes(trimToNull(toleranceNotes));
        }
        return IpDietMealLogResponse.from(mealRepository.save(log));
    }

    // ---- Ward Services Management ----

    @Transactional(readOnly = true)
    public List<IpServiceOrderResponse> listServiceOrders(String ipid, String wardName, String status) {
        return serviceOrderRepository.search(trimToNull(ipid), trimToNull(wardName), trimOrDefault(status, "ALL"))
            .stream()
            .map(IpServiceOrderResponse::from)
            .toList();
    }

    @Transactional
    public IpServiceOrderResponse createServiceOrder(IpServiceOrderRequest r) {
        IpAdmission adm = requireActiveOrDischargedAdmission(r.ipid(), true);
        ServiceMaster master = null;
        if (r.serviceId() != null) {
            master = serviceMasterRepository.findDetailedById(r.serviceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        }

        String srvName = trimToNull(r.serviceName());
        if (srvName == null && master != null) {
            srvName = master.getName();
        }
        if (srvName == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service selection or name is required");
        }

        BigDecimal rate = r.estimatedRate() != null
            ? r.estimatedRate()
            : resolveWardRate(master, adm.getBedType());

        IpServiceOrder order = new IpServiceOrder();
        order.setOrderCode(nextCode("SRV-", serviceOrderRepository.findMaxOrderCodeByPrefix("SRV-" + LocalDate.now().format(DATE)), serviceOrderRepository::existsByOrderCode));
        order.setIpAdmission(adm);
        order.setIpid(adm.getIpid());
        order.setPmrn(adm.getPmrn());
        order.setService(master);
        order.setServiceCode(master != null ? master.getCode() : null);
        order.setServiceName(srvName);
        order.setCategoryName(trimOrDefault(r.categoryName(), master != null && master.getCategory() != null ? master.getCategory().getName() : "Ward Services"));
        order.setQuantity(r.quantity() != null ? r.quantity() : 1);
        order.setEstimatedRate(rate);
        order.setPriority(trimOrDefault(r.priority(), "ROUTINE").toUpperCase());
        order.setOrderedBy(trimOrDefault(r.orderedBy(), SecurityUtils.currentUsernameOrSystem()));
        order.setScheduledAt(r.scheduledAt() != null ? r.scheduledAt() : LocalDateTime.now());
        order.setStatus("ORDERED");
        order.setPostToBilling(r.postToBilling() == null || r.postToBilling());
        order.setNotes(trimToNull(r.notes()));

        IpServiceOrder savedOrder = serviceOrderRepository.save(order);
        if (master != null && master.getRadiologyStudy() != null && radiologyOrderServiceProvider != null) {
            RadiologyOrderService radService = radiologyOrderServiceProvider.getIfAvailable();
            if (radService != null) {
                radService.createOrder(new RadiologyDtos.OrderCreateRequest(
                    "IP",
                    adm.getPatient().getId(),
                    adm.getOpid(),
                    adm.getId(),
                    adm.getIpid(),
                    savedOrder.getOrderedBy(),
                    savedOrder.getPriority(),
                    "UNBILLED",
                    savedOrder.getOrderCode(),
                    trimOrDefault(r.notes(), "IP Ward requisition: " + savedOrder.getServiceName()),
                    "Auto-created from IP Ward Service " + savedOrder.getOrderCode(),
                    List.of(master.getRadiologyStudy().getId())
                ));
            }
        }
        return IpServiceOrderResponse.from(savedOrder);
    }

    @Transactional
    public IpServiceOrderResponse updateServiceOrderStatus(Long orderId, String nextStatus) {
        IpServiceOrder order = serviceOrderRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service order not found"));
        String normalized = nextStatus == null ? "" : nextStatus.trim().toUpperCase();
        if (!SERVICE_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported service status: " + nextStatus);
        }

        order.setStatus(normalized);
        if ("COMPLETED".equals(normalized)) {
            order.setCompletedAt(LocalDateTime.now());
            order.setCompletedBy(SecurityUtils.currentUsernameOrSystem());
            if (order.isPostToBilling() && order.getBilledChargeId() == null) {
                IpBillingService billing = billingServiceProvider != null ? billingServiceProvider.getIfAvailable() : null;
                if (billing != null) {
                    IpBillingLedgerResponse ledger = billing.postCharge(new IpChargeRequest(
                        order.getIpAdmission().getId(),
                        order.getService() != null ? order.getService().getId() : null,
                        order.getServiceName() + " (" + order.getOrderCode() + ")",
                        order.getServiceCode(),
                        order.getCategoryName(),
                        order.getQuantity(),
                        order.getEstimatedRate(),
                        BigDecimal.ZERO,
                        "WARD_SERVICE",
                        null,
                        order.getPriority()
                    ));
                    if (ledger != null && ledger.charges() != null && !ledger.charges().isEmpty()) {
                        order.setBilledChargeId(ledger.charges().get(0).id());
                        if (radiologyOrderServiceProvider != null) {
                            RadiologyOrderService radService = radiologyOrderServiceProvider.getIfAvailable();
                            if (radService != null) {
                                radService.markOrderBilledByRef(order.getOrderCode(), "CHG-" + order.getBilledChargeId());
                            }
                        }
                    }
                }
            }
        }

        return IpServiceOrderResponse.from(serviceOrderRepository.save(order));
    }

    private BigDecimal resolveWardRate(ServiceMaster master, String bedType) {
        if (master == null) return BigDecimal.ZERO;
        String bt = bedType != null ? bedType.toUpperCase() : "";
        if (bt.contains("ICU") || bt.contains("NICU")) {
            return master.getIpIcuRate() != null
                ? master.getIpIcuRate()
                : (master.getIpGeneralRate() != null ? master.getIpGeneralRate() : BigDecimal.ZERO);
        }
        if (bt.contains("PRIVATE") || bt.contains("PVT") || bt.contains("SEMI") || bt.contains("SPECIAL")) {
            return master.getIpSpecialRate() != null
                ? master.getIpSpecialRate()
                : (master.getIpGeneralRate() != null ? master.getIpGeneralRate() : BigDecimal.ZERO);
        }
        return master.getIpGeneralRate() != null ? master.getIpGeneralRate() : BigDecimal.ZERO;
    }

    private IpAdmission requireActiveOrDischargedAdmission(String ipid, boolean requireAdmitted) {
        IpAdmission adm = admissionRepository.findByIpidWithPatient(ipid.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "IP admission not found: " + ipid));
        if ("CANCELLED".equalsIgnoreCase(adm.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admission is cancelled");
        }
        if (requireAdmitted && !"ADMITTED".equalsIgnoreCase(adm.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Action allowed only for active ADMITTED patients");
        }
        return adm;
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
