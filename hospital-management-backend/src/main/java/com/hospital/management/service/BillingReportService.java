package com.hospital.management.service;

import com.hospital.management.dto.IpBillingReportResponse;
import com.hospital.management.dto.OpBillingReportResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpAdvance;
import com.hospital.management.entity.IpCharge;
import com.hospital.management.entity.IpFinalBill;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdvanceRepository;
import com.hospital.management.repository.IpChargeRepository;
import com.hospital.management.repository.IpFinalBillRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.OpBillItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class BillingReportService {

    private static final Set<String> OP_ITEM_GROUP_BY = Set.of("category", "labDepartment", "investigation");

    private final OpBillItemRepository opBillItemRepository;
    private final IpChargeRepository ipChargeRepository;
    private final IpAdvanceRepository ipAdvanceRepository;
    private final IpFinalBillRepository ipFinalBillRepository;
    private final LabTestRepository labTestRepository;

    public BillingReportService(
        OpBillItemRepository opBillItemRepository,
        IpChargeRepository ipChargeRepository,
        IpAdvanceRepository ipAdvanceRepository,
        IpFinalBillRepository ipFinalBillRepository,
        LabTestRepository labTestRepository
    ) {
        this.opBillItemRepository = opBillItemRepository;
        this.ipChargeRepository = ipChargeRepository;
        this.ipAdvanceRepository = ipAdvanceRepository;
        this.ipFinalBillRepository = ipFinalBillRepository;
        this.labTestRepository = labTestRepository;
    }

    @Transactional(readOnly = true)
    public OpBillingReportResponse getOpBillingReport(
        LocalDate fromDate,
        LocalDate toDate,
        String search,
        String status,
        String paymentMode,
        String serviceCategory,
        String labDepartment,
        Long serviceId,
        Long labTestId,
        String investigation,
        String specialization,
        String doctor,
        String patientType,
        String unitName,
        String feeType,
        String caseType,
        String gender,
        String dataSource,
        String address,
        Boolean onlyLab,
        Boolean dueOnly,
        String groupBy
    ) {
        Map<Long, LabTest> labTestsById = loadLabTestsMap();
        List<String> addressTokens = splitTokens(address);
        String normSearch = trimToNull(search);
        String normInvestigation = trimToNull(investigation);

        List<OpBillItem> filteredEntities = opBillItemRepository
            .findForBillingReport(fromDate, toDate)
            .stream()
            .filter(item -> matchesOpFilters(
                item, labTestsById, addressTokens, normSearch, status, paymentMode,
                serviceCategory, labDepartment, serviceId, labTestId, normInvestigation,
                specialization, doctor, patientType, unitName, feeType, caseType,
                gender, dataSource, Boolean.TRUE.equals(onlyLab), Boolean.TRUE.equals(dueOnly)
            ))
            .toList();

        List<OpBillingReportResponse.OpBillingItemRow> matchedItems = new java.util.ArrayList<>(filteredEntities.size());
        // Deduplicate bill headers so bill-level totals (gross, discount, charity, paid, due) are never inflated by multiple line items.
        Map<Long, OpBillAcc> billsById = new LinkedHashMap<>();
        for (OpBillItem entity : filteredEntities) {
            OpBillingReportResponse.OpBillingItemRow row = toOpItemRow(entity, labTestsById);
            matchedItems.add(row);
            OpBill b = entity.getOpBill();
            billsById.computeIfAbsent(row.billId(), id -> new OpBillAcc(
                row, safe(b.getGrossAmount()), safe(b.getDiscountAmount()), safe(b.getCharityAmount())
            )).addItem();
        }

        List<OpBillingReportResponse.OpBillingBillRow> uniqueBills = billsById.values().stream()
            .map(OpBillAcc::toRow)
            .toList();

        long totalBills = uniqueBills.size();
        long paidBills = uniqueBills.stream().filter(b -> "PAID".equalsIgnoreCase(b.status())).count();
        long partialBills = uniqueBills.stream().filter(b -> "PARTIAL".equalsIgnoreCase(b.status())).count();
        long dueBills = uniqueBills.stream().filter(b -> "DUE".equalsIgnoreCase(b.status())).count();
        long cancelledBills = uniqueBills.stream().filter(b -> "CANCELLED".equalsIgnoreCase(b.status())).count();
        long activeBills = totalBills - cancelledBills;

        long totalLineItems = matchedItems.size();
        long totalQuantity = 0L;
        BigDecimal itemsGross = BigDecimal.ZERO;
        BigDecimal itemsDiscount = BigDecimal.ZERO;
        BigDecimal itemsNet = BigDecimal.ZERO;
        for (OpBillingReportResponse.OpBillingItemRow row : matchedItems) {
            if (!"CANCELLED".equalsIgnoreCase(row.billStatus())) {
                totalQuantity += row.quantity();
                itemsGross = itemsGross.add(safe(row.itemGrossAmount()));
                itemsDiscount = itemsDiscount.add(safe(row.itemDiscountAmount()));
                itemsNet = itemsNet.add(safe(row.itemNetAmount()));
            }
        }

        BigDecimal billGross = BigDecimal.ZERO;
        BigDecimal billDiscount = BigDecimal.ZERO;
        BigDecimal billCharity = BigDecimal.ZERO;
        BigDecimal billNet = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal cancelledAmount = BigDecimal.ZERO;
        for (OpBillingReportResponse.OpBillingBillRow b : uniqueBills) {
            if ("CANCELLED".equalsIgnoreCase(b.status())) {
                cancelledAmount = cancelledAmount.add(safe(b.netAmount()));
            } else {
                billGross = billGross.add(safe(b.grossAmount()));
                billDiscount = billDiscount.add(safe(b.discountAmount()));
                billCharity = billCharity.add(safe(b.charityAmount()));
                billNet = billNet.add(safe(b.netAmount()));
                totalPaid = totalPaid.add(safe(b.paidAmount()));
                totalDue = totalDue.add(safe(b.dueAmount()));
            }
        }

        String effectiveGroupBy = normalizeOpGroupBy(groupBy);
        boolean itemLevelGrouping = OP_ITEM_GROUP_BY.contains(effectiveGroupBy);
        List<OpBillingReportResponse.OpBillingSummaryRow> breakdown = itemLevelGrouping
            ? buildOpItemSummary(matchedItems, effectiveGroupBy)
            : buildOpBillSummary(uniqueBills, effectiveGroupBy);

        return new OpBillingReportResponse(
            effectiveGroupBy,
            itemLevelGrouping,
            totalBills,
            activeBills,
            paidBills,
            partialBills,
            dueBills,
            cancelledBills,
            totalLineItems,
            totalQuantity,
            itemsGross,
            itemsDiscount,
            itemsNet,
            billGross,
            billDiscount,
            billCharity,
            billNet,
            totalPaid,
            totalDue,
            cancelledAmount,
            breakdown,
            matchedItems,
            uniqueBills
        );
    }

    @Transactional(readOnly = true)
    public IpBillingReportResponse getIpBillingReport(
        String reportType,
        LocalDate fromDate,
        LocalDate toDate,
        String search,
        String specialization,
        String subDepartment,
        String doctor,
        String wardName,
        String bedType,
        String admissionStatus,
        String admissionType,
        String patientType,
        String unitName,
        String feeType,
        String gender,
        String dataSource,
        String serviceCategory,
        String labDepartment,
        Long serviceId,
        Long labTestId,
        String investigation,
        String sourceType,
        String chargeState,
        String paymentMode,
        String entryType,
        String finalBillStatus,
        Boolean onlyLab,
        Boolean dueOnly,
        String address,
        String groupBy
    ) {
        String effectiveType = normalizeIpReportType(reportType);
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        Map<Long, LabTest> labTestsById = loadLabTestsMap();
        List<String> addressTokens = splitTokens(address);
        String normSearch = trimToNull(search);
        String normInvestigation = trimToNull(investigation);

        List<IpBillingReportResponse.IpChargeReportRow> chargeRows = ipChargeRepository
            .findForBillingReport(fromDt, toDt)
            .stream()
            .filter(c -> matchesIpChargeFilters(
                c, labTestsById, addressTokens, normSearch, specialization, subDepartment, doctor,
                wardName, bedType, admissionStatus, admissionType, patientType, unitName, feeType,
                gender, dataSource, serviceCategory, labDepartment, serviceId, labTestId,
                normInvestigation, sourceType, chargeState, Boolean.TRUE.equals(onlyLab)
            ))
            .map(c -> toIpChargeRow(c, labTestsById))
            .toList();

        List<IpBillingReportResponse.IpAdvanceReportRow> advanceRows = ipAdvanceRepository
            .findForBillingReport(fromDt, toDt)
            .stream()
            .filter(adv -> matchesIpCommonAdmissionFilters(
                adv.getIpAdmission(), adv.getPatient(), addressTokens, specialization, subDepartment,
                doctor, wardName, bedType, admissionStatus, admissionType, patientType, unitName,
                feeType, gender, dataSource
            ))
            .filter(adv -> matchesAdvanceFilters(adv, normSearch, paymentMode, entryType))
            .map(this::toIpAdvanceRow)
            .toList();

        List<IpBillingReportResponse.IpFinalBillReportRow> finalBillRows = ipFinalBillRepository
            .findForBillingReport(fromDate, toDate)
            .stream()
            .filter(fb -> matchesIpCommonAdmissionFilters(
                fb.getIpAdmission(), fb.getPatient(), addressTokens, specialization, subDepartment,
                doctor, wardName, bedType, admissionStatus, admissionType, patientType, unitName,
                feeType, gender, dataSource
            ))
            .filter(fb -> matchesFinalBillFilters(fb, normSearch, finalBillStatus, Boolean.TRUE.equals(dueOnly)))
            .map(this::toIpFinalBillRow)
            .toList();

        Set<Long> activeAdmissions = switch (effectiveType) {
            case "ADVANCES" -> advanceRows.stream().map(IpBillingReportResponse.IpAdvanceReportRow::admissionId).collect(Collectors.toSet());
            case "FINAL_BILLS" -> finalBillRows.stream().map(IpBillingReportResponse.IpFinalBillReportRow::admissionId).collect(Collectors.toSet());
            default -> chargeRows.stream().map(IpBillingReportResponse.IpChargeReportRow::admissionId).collect(Collectors.toSet());
        };

        long totalChargeRows = chargeRows.size();
        long activeChargeRows = 0L;
        long cancelledChargeRows = 0L;
        long totalChargeQuantity = 0L;
        BigDecimal activeChargesGross = BigDecimal.ZERO;
        BigDecimal activeChargesDiscount = BigDecimal.ZERO;
        BigDecimal activeChargesNet = BigDecimal.ZERO;
        BigDecimal unbilledChargesNet = BigDecimal.ZERO;
        BigDecimal finalBilledChargesNet = BigDecimal.ZERO;
        BigDecimal cancelledChargesNet = BigDecimal.ZERO;
        BigDecimal labChargesNet = BigDecimal.ZERO;
        BigDecimal bedChargesNet = BigDecimal.ZERO;
        BigDecimal otherChargesNet = BigDecimal.ZERO;

        for (IpBillingReportResponse.IpChargeReportRow c : chargeRows) {
            if ("CANCELLED".equals(c.billingState())) {
                cancelledChargeRows++;
                cancelledChargesNet = cancelledChargesNet.add(safe(c.netAmount()));
            } else {
                activeChargeRows++;
                totalChargeQuantity += c.quantity();
                activeChargesGross = activeChargesGross.add(safe(c.grossAmount()));
                activeChargesDiscount = activeChargesDiscount.add(safe(c.discountAmount()));
                activeChargesNet = activeChargesNet.add(safe(c.netAmount()));
                if ("FINALIZED".equals(c.billingState())) {
                    finalBilledChargesNet = finalBilledChargesNet.add(safe(c.netAmount()));
                } else {
                    unbilledChargesNet = unbilledChargesNet.add(safe(c.netAmount()));
                }
                if ("LAB".equalsIgnoreCase(c.sourceType()) || c.labTestId() != null) {
                    labChargesNet = labChargesNet.add(safe(c.netAmount()));
                } else if ("BED_RENT".equalsIgnoreCase(c.sourceType()) || "BED_CHARGE".equalsIgnoreCase(c.sourceType())) {
                    bedChargesNet = bedChargesNet.add(safe(c.netAmount()));
                } else {
                    otherChargesNet = otherChargesNet.add(safe(c.netAmount()));
                }
            }
        }

        BigDecimal totalAdvanceCollected = BigDecimal.ZERO;
        BigDecimal totalAdvanceRefunded = BigDecimal.ZERO;
        long advanceCount = 0L;
        for (IpBillingReportResponse.IpAdvanceReportRow a : advanceRows) {
            if (a.cancelled()) continue;
            advanceCount++;
            if ("REFUND".equalsIgnoreCase(a.entryType())) {
                totalAdvanceRefunded = totalAdvanceRefunded.add(safe(a.amount()));
            } else {
                totalAdvanceCollected = totalAdvanceCollected.add(safe(a.amount()));
            }
        }
        BigDecimal netAdvanceHeld = totalAdvanceCollected.subtract(totalAdvanceRefunded);

        long finalBillCount = 0L;
        BigDecimal finalBillGross = BigDecimal.ZERO;
        BigDecimal finalBillDiscount = BigDecimal.ZERO;
        BigDecimal finalBillCharity = BigDecimal.ZERO;
        BigDecimal finalBillNet = BigDecimal.ZERO;
        BigDecimal finalBillAdvAdj = BigDecimal.ZERO;
        BigDecimal finalBillBalPaid = BigDecimal.ZERO;
        BigDecimal finalBillRefund = BigDecimal.ZERO;
        BigDecimal finalBillDue = BigDecimal.ZERO;
        for (IpBillingReportResponse.IpFinalBillReportRow fb : finalBillRows) {
            if ("CANCELLED".equalsIgnoreCase(fb.status())) continue;
            finalBillCount++;
            finalBillGross = finalBillGross.add(safe(fb.grossAmount()));
            finalBillDiscount = finalBillDiscount.add(safe(fb.discountAmount()));
            finalBillCharity = finalBillCharity.add(safe(fb.charityAmount()));
            finalBillNet = finalBillNet.add(safe(fb.netAmount()));
            finalBillAdvAdj = finalBillAdvAdj.add(safe(fb.advanceAdjusted()));
            finalBillBalPaid = finalBillBalPaid.add(safe(fb.balancePaid()));
            finalBillRefund = finalBillRefund.add(safe(fb.refundAmount()));
            finalBillDue = finalBillDue.add(safe(fb.dueAmount()));
        }

        String effectiveGroupBy = normalizeIpGroupBy(effectiveType, groupBy);
        List<IpBillingReportResponse.IpBillingSummaryRow> breakdown = switch (effectiveType) {
            case "ADVANCES" -> buildIpAdvanceSummary(advanceRows, effectiveGroupBy);
            case "FINAL_BILLS" -> buildIpFinalBillSummary(finalBillRows, effectiveGroupBy);
            default -> buildIpChargeSummary(chargeRows, effectiveGroupBy);
        };

        return new IpBillingReportResponse(
            effectiveType,
            effectiveGroupBy,
            activeAdmissions.size(),
            totalChargeRows,
            activeChargeRows,
            cancelledChargeRows,
            totalChargeQuantity,
            activeChargesGross,
            activeChargesDiscount,
            activeChargesNet,
            unbilledChargesNet,
            finalBilledChargesNet,
            cancelledChargesNet,
            labChargesNet,
            bedChargesNet,
            otherChargesNet,
            advanceCount,
            totalAdvanceCollected,
            totalAdvanceRefunded,
            netAdvanceHeld,
            finalBillCount,
            finalBillGross,
            finalBillDiscount,
            finalBillCharity,
            finalBillNet,
            finalBillAdvAdj,
            finalBillBalPaid,
            finalBillRefund,
            finalBillDue,
            breakdown,
            chargeRows,
            advanceRows,
            finalBillRows
        );
    }

    private Map<Long, LabTest> loadLabTestsMap() {
        return labTestRepository.findAllWithDepartment().stream()
            .collect(Collectors.toMap(LabTest::getId, Function.identity(), (a, b) -> a));
    }

    private boolean matchesOpFilters(
        OpBillItem item,
        Map<Long, LabTest> labTestsById,
        List<String> addressTokens,
        String search,
        String status,
        String paymentMode,
        String serviceCategory,
        String labDepartment,
        Long serviceId,
        Long labTestId,
        String investigation,
        String specialization,
        String doctor,
        String patientType,
        String unitName,
        String feeType,
        String caseType,
        String gender,
        String dataSource,
        boolean onlyLab,
        boolean dueOnly
    ) {
        OpBill b = item.getOpBill();
        Patient p = b.getPatient();
        OpConsultation c = b.getConsultation();

        if (!matchesOptionalExact(status, b.getStatus())) return false;
        if (!matchesOptionalExact(paymentMode, b.getPaymentMode())) return false;
        if (dueOnly && safe(b.getDueAmount()).compareTo(BigDecimal.ZERO) <= 0) return false;

        String resolvedCategory = resolveCategoryName(item.getCategoryName(), item.getService());
        if (!matchesOptionalEquals(serviceCategory, resolvedCategory)) return false;

        Long effectiveLabTestId = resolveLabTestId(item.getLabTestId(), item.getService());
        if (onlyLab && effectiveLabTestId == null && !"Laboratory".equalsIgnoreCase(resolvedCategory)) {
            return false;
        }
        String resolvedLabDept = resolveLabDepartmentName(effectiveLabTestId, labTestsById);
        if (!matchesOptionalEquals(labDepartment, resolvedLabDept)) return false;

        if (serviceId != null && (item.getService() == null || !Objects.equals(serviceId, item.getService().getId()))) {
            return false;
        }
        if (labTestId != null && !Objects.equals(labTestId, effectiveLabTestId)) {
            return false;
        }
        if (investigation != null && !containsIgnoreCase(item.getItemName(), investigation)
            && !containsIgnoreCase(item.getItemCode(), investigation)) {
            return false;
        }

        String effSpec = firstNonBlank(c != null ? c.getSpecialization() : null, p.getSpecialization());
        String effDoc = firstNonBlank(c != null ? c.getDoctor() : null, p.getDoctor());
        String effPatType = firstNonBlank(c != null ? c.getPatientType() : null, p.getPatientType());
        String effUnit = firstNonBlank(c != null ? c.getUnitName() : null, p.getUnitName());
        String effFeeType = firstNonBlank(c != null ? c.getFeeType() : null, p.getFeeType());
        String effCaseType = firstNonBlank(c != null ? c.getCaseType() : null, p.getCaseType());
        String effSource = firstNonBlank(c != null ? c.getDataSource() : null, p.getDataSource());

        if (!matchesOptionalEquals(specialization, effSpec)) return false;
        if (!matchesOptionalEquals(doctor, effDoc)) return false;
        if (!matchesOptionalEquals(patientType, effPatType)) return false;
        if (!matchesOptionalEquals(unitName, effUnit)) return false;
        if (!matchesOptionalEquals(feeType, effFeeType)) return false;
        if (!matchesOptionalEquals(caseType, effCaseType)) return false;
        if (!matchesOptionalEquals(gender, p.getGender())) return false;
        if (!matchesOptionalExact(dataSource, effSource)) return false;
        if (!addressTokens.isEmpty() && !matchesAllAddressTokens(p, addressTokens)) return false;

        if (search != null) {
            String fullName = formatFullName(p);
            boolean hit = containsIgnoreCase(b.getBillNo(), search)
                || containsIgnoreCase(b.getPmrn(), search)
                || containsIgnoreCase(b.getOpid(), search)
                || containsIgnoreCase(fullName, search)
                || containsIgnoreCase(p.getMobileNumber(), search)
                || containsIgnoreCase(item.getItemName(), search)
                || containsIgnoreCase(item.getItemCode(), search)
                || containsIgnoreCase(effDoc, search)
                || containsIgnoreCase(resolvedLabDept, search);
            if (!hit) return false;
        }

        return true;
    }

    private boolean matchesIpChargeFilters(
        IpCharge charge,
        Map<Long, LabTest> labTestsById,
        List<String> addressTokens,
        String search,
        String specialization,
        String subDepartment,
        String doctor,
        String wardName,
        String bedType,
        String admissionStatus,
        String admissionType,
        String patientType,
        String unitName,
        String feeType,
        String gender,
        String dataSource,
        String serviceCategory,
        String labDepartment,
        Long serviceId,
        Long labTestId,
        String investigation,
        String sourceType,
        String chargeState,
        boolean onlyLab
    ) {
        IpAdmission a = charge.getIpAdmission();
        Patient p = charge.getPatient();
        if (!matchesIpCommonAdmissionFilters(
            a, p, addressTokens, specialization, subDepartment, doctor, wardName, bedType,
            admissionStatus, admissionType, patientType, unitName, feeType, gender, dataSource
        )) {
            return false;
        }

        String billingState = resolveChargeBillingState(charge);
        if (!matchesOptionalExact(chargeState, billingState)) return false;
        if (!matchesOptionalExact(sourceType, charge.getSourceType())) return false;

        String resolvedCategory = resolveCategoryName(charge.getCategoryName(), charge.getService());
        if (!matchesOptionalEquals(serviceCategory, resolvedCategory)) return false;

        Long effectiveLabTestId = resolveLabTestId(charge.getLabTestId(), charge.getService());
        if (onlyLab && effectiveLabTestId == null && !"LAB".equalsIgnoreCase(charge.getSourceType())
            && !"Laboratory".equalsIgnoreCase(resolvedCategory)) {
            return false;
        }
        String resolvedLabDept = resolveLabDepartmentName(effectiveLabTestId, labTestsById);
        if (!matchesOptionalEquals(labDepartment, resolvedLabDept)) return false;

        if (serviceId != null && (charge.getService() == null || !Objects.equals(serviceId, charge.getService().getId()))) {
            return false;
        }
        if (labTestId != null && !Objects.equals(labTestId, effectiveLabTestId)) {
            return false;
        }
        if (investigation != null && !containsIgnoreCase(charge.getDescription(), investigation)
            && !containsIgnoreCase(charge.getItemCode(), investigation)) {
            return false;
        }

        if (search != null) {
            String fullName = formatFullName(p);
            boolean hit = containsIgnoreCase(a.getIpid(), search)
                || containsIgnoreCase(a.getOpid(), search)
                || containsIgnoreCase(a.getPmrn(), search)
                || containsIgnoreCase(fullName, search)
                || containsIgnoreCase(p.getMobileNumber(), search)
                || containsIgnoreCase(charge.getDescription(), search)
                || containsIgnoreCase(charge.getItemCode(), search)
                || containsIgnoreCase(a.getDoctor(), search)
                || containsIgnoreCase(resolvedLabDept, search);
            if (!hit) return false;
        }
        return true;
    }

    private boolean matchesIpCommonAdmissionFilters(
        IpAdmission a,
        Patient p,
        List<String> addressTokens,
        String specialization,
        String subDepartment,
        String doctor,
        String wardName,
        String bedType,
        String admissionStatus,
        String admissionType,
        String patientType,
        String unitName,
        String feeType,
        String gender,
        String dataSource
    ) {
        if (!matchesOptionalEquals(specialization, a.getSpecialization())) return false;
        if (!matchesOptionalEquals(subDepartment, a.getSubDepartment())) return false;
        if (!matchesOptionalEquals(doctor, a.getDoctor())) return false;
        if (!matchesOptionalEquals(wardName, a.getWardName())) return false;
        if (!matchesOptionalExact(bedType, a.getBedType())) return false;
        if (!matchesOptionalExact(admissionStatus, a.getStatus())) return false;
        if (!matchesOptionalEquals(admissionType, a.getAdmissionType())) return false;
        if (!matchesOptionalEquals(patientType, a.getPatientType())) return false;
        if (!matchesOptionalEquals(unitName, a.getUnitName())) return false;
        if (!matchesOptionalEquals(feeType, a.getFeeType())) return false;
        if (!matchesOptionalEquals(gender, p != null ? p.getGender() : null)) return false;
        if (!matchesOptionalExact(dataSource, a.getDataSource())) return false;
        return addressTokens.isEmpty() || matchesAllAddressTokens(p, addressTokens);
    }

    private boolean matchesAdvanceFilters(IpAdvance adv, String search, String paymentMode, String entryType) {
        if (!matchesOptionalExact(paymentMode, adv.getPaymentMode())) return false;
        if (!matchesOptionalExact(entryType, adv.getEntryType())) return false;
        if (search != null) {
            IpAdmission a = adv.getIpAdmission();
            Patient p = adv.getPatient();
            boolean hit = containsIgnoreCase(adv.getReceiptNo(), search)
                || containsIgnoreCase(a.getIpid(), search)
                || containsIgnoreCase(a.getPmrn(), search)
                || containsIgnoreCase(formatFullName(p), search)
                || containsIgnoreCase(p != null ? p.getMobileNumber() : null, search)
                || containsIgnoreCase(adv.getReferenceNo(), search);
            if (!hit) return false;
        }
        return true;
    }

    private boolean matchesFinalBillFilters(IpFinalBill fb, String search, String finalBillStatus, boolean dueOnly) {
        if (finalBillStatus != null && !finalBillStatus.isBlank()) {
            String filter = finalBillStatus.trim().toUpperCase();
            String status = fb.getStatus() != null ? fb.getStatus().trim().toUpperCase() : "";
            BigDecimal due = safe(fb.getDueAmount());
            boolean matched = switch (filter) {
                case "SETTLED" -> "SETTLED".equals(status) || ("FINALIZED".equals(status) && due.compareTo(BigDecimal.ZERO) <= 0);
                case "DUE" -> !"CANCELLED".equals(status) && ("DUE".equals(status) || "PARTIAL".equals(status) || due.compareTo(BigDecimal.ZERO) > 0);
                default -> filter.equals(status);
            };
            if (!matched) return false;
        }
        if (dueOnly && ("CANCELLED".equalsIgnoreCase(fb.getStatus()) || safe(fb.getDueAmount()).compareTo(BigDecimal.ZERO) <= 0)) {
            return false;
        }
        if (search != null) {
            IpAdmission a = fb.getIpAdmission();
            Patient p = fb.getPatient();
            boolean hit = containsIgnoreCase(fb.getBillNo(), search)
                || containsIgnoreCase(a.getIpid(), search)
                || containsIgnoreCase(a.getPmrn(), search)
                || containsIgnoreCase(formatFullName(p), search)
                || containsIgnoreCase(p != null ? p.getMobileNumber() : null, search);
            if (!hit) return false;
        }
        return true;
    }

    private OpBillingReportResponse.OpBillingItemRow toOpItemRow(OpBillItem item, Map<Long, LabTest> labTestsById) {
        OpBill b = item.getOpBill();
        Patient p = b.getPatient();
        OpConsultation c = b.getConsultation();
        Long effLabTestId = resolveLabTestId(item.getLabTestId(), item.getService());
        String resolvedCat = resolveCategoryName(item.getCategoryName(), item.getService());
        String resolvedLabDept = resolveLabDepartmentName(effLabTestId, labTestsById);
        int qty = item.getQuantity() != null ? item.getQuantity() : 1;
        BigDecimal itemGross = safe(item.getUnitPrice()).multiply(BigDecimal.valueOf(qty));

        return new OpBillingReportResponse.OpBillingItemRow(
            item.getId(),
            b.getId(),
            b.getBillNo(),
            b.getBillDate(),
            p.getId(),
            b.getPmrn(),
            firstNonBlank(b.getOpid(), p.getOpid()),
            formatFullName(p),
            p.getGender(),
            p.getMobileNumber(),
            formatAddress(p),
            firstNonBlank(c != null ? c.getSpecialization() : null, p.getSpecialization()),
            firstNonBlank(c != null ? c.getDoctor() : null, p.getDoctor()),
            firstNonBlank(c != null ? c.getPatientType() : null, p.getPatientType()),
            firstNonBlank(c != null ? c.getUnitName() : null, p.getUnitName()),
            firstNonBlank(c != null ? c.getFeeType() : null, p.getFeeType()),
            firstNonBlank(c != null ? c.getCaseType() : null, p.getCaseType()),
            firstNonBlank(c != null ? c.getDataSource() : null, p.getDataSource()),
            resolvedCat,
            resolvedLabDept,
            item.getItemCode(),
            item.getItemName(),
            item.getService() != null ? item.getService().getId() : null,
            effLabTestId,
            qty,
            safe(item.getUnitPrice()),
            itemGross,
            safe(item.getDiscountAmount()),
            safe(item.getNetAmount()),
            safe(b.getNetAmount()),
            safe(b.getPaidAmount()),
            safe(b.getDueAmount()),
            b.getPaymentMode(),
            b.getStatus(),
            b.getRemarks()
        );
    }

    private IpBillingReportResponse.IpChargeReportRow toIpChargeRow(IpCharge c, Map<Long, LabTest> labTestsById) {
        IpAdmission a = c.getIpAdmission();
        Patient p = c.getPatient();
        Long effLabTestId = resolveLabTestId(c.getLabTestId(), c.getService());
        String resolvedCat = resolveCategoryName(c.getCategoryName(), c.getService());
        String resolvedLabDept = resolveLabDepartmentName(effLabTestId, labTestsById);
        int qty = c.getQuantity() != null ? c.getQuantity() : 1;
        BigDecimal gross = safe(c.getUnitPrice()).multiply(BigDecimal.valueOf(qty));

        return new IpBillingReportResponse.IpChargeReportRow(
            c.getId(),
            c.getChargeDate(),
            a.getId(),
            a.getIpid(),
            a.getOpid(),
            a.getPmrn(),
            formatFullName(p),
            p != null ? p.getGender() : null,
            p != null ? p.getMobileNumber() : null,
            formatAddress(p),
            a.getSpecialization(),
            a.getSubDepartment(),
            a.getDoctor(),
            firstNonBlank(c.getWardName(), a.getWardName()),
            firstNonBlank(c.getBedNumber(), a.getBedNumber()),
            a.getBedType(),
            a.getStatus(),
            a.getAdmissionType(),
            a.getPatientType(),
            a.getUnitName(),
            a.getFeeType(),
            a.getDataSource(),
            resolvedCat,
            resolvedLabDept,
            c.getItemCode(),
            c.getDescription(),
            c.getService() != null ? c.getService().getId() : null,
            effLabTestId,
            c.getSourceType(),
            resolveChargeBillingState(c),
            c.getFinalBillId(),
            qty,
            safe(c.getUnitPrice()),
            gross,
            safe(c.getDiscountAmount()),
            safe(c.getNetAmount())
        );
    }

    private IpBillingReportResponse.IpAdvanceReportRow toIpAdvanceRow(IpAdvance adv) {
        IpAdmission a = adv.getIpAdmission();
        Patient p = adv.getPatient();
        return new IpBillingReportResponse.IpAdvanceReportRow(
            adv.getId(),
            adv.getReceiptNo(),
            adv.getReceivedAt(),
            a.getId(),
            a.getIpid(),
            a.getPmrn(),
            formatFullName(p),
            p != null ? p.getMobileNumber() : null,
            a.getSpecialization(),
            a.getSubDepartment(),
            a.getDoctor(),
            a.getWardName(),
            a.getBedType(),
            a.getStatus(),
            a.getPatientType(),
            adv.getEntryType(),
            adv.getPaymentMode(),
            adv.getReferenceNo(),
            safe(adv.getAmount()),
            adv.isCancelled(),
            adv.getRemarks()
        );
    }

    private IpBillingReportResponse.IpFinalBillReportRow toIpFinalBillRow(IpFinalBill fb) {
        IpAdmission a = fb.getIpAdmission();
        Patient p = fb.getPatient();
        return new IpBillingReportResponse.IpFinalBillReportRow(
            fb.getId(),
            fb.getBillNo(),
            fb.getBillDate(),
            a.getId(),
            a.getIpid(),
            a.getPmrn(),
            formatFullName(p),
            p != null ? p.getMobileNumber() : null,
            a.getSpecialization(),
            a.getSubDepartment(),
            a.getDoctor(),
            a.getWardName(),
            a.getBedType(),
            a.getStatus(),
            a.getPatientType(),
            safe(fb.getGrossAmount()),
            safe(fb.getDiscountAmount()),
            safe(fb.getCharityAmount()),
            safe(fb.getNetAmount()),
            safe(fb.getAdvanceAdjusted()),
            safe(fb.getBalancePaid()),
            safe(fb.getRefundAmount()),
            safe(fb.getDueAmount()),
            fb.getStatus(),
            fb.getRemarks()
        );
    }

    private List<OpBillingReportResponse.OpBillingSummaryRow> buildOpItemSummary(
        List<OpBillingReportResponse.OpBillingItemRow> rows,
        String groupBy
    ) {
        Map<String, OpGroupAcc> groups = new LinkedHashMap<>();
        for (OpBillingReportResponse.OpBillingItemRow r : rows) {
            if ("CANCELLED".equalsIgnoreCase(r.billStatus())) continue;
            String key = switch (groupBy) {
                case "labDepartment" -> defaultLabel(r.labDepartment(), "Non-Lab / General");
                case "investigation" -> r.itemCode() != null && !r.itemCode().isBlank()
                    ? r.itemName() + " (" + r.itemCode() + ")"
                    : defaultLabel(r.itemName(), "Unspecified");
                default -> defaultLabel(r.serviceCategory(), "Uncategorized");
            };
            String sub = switch (groupBy) {
                case "investigation" -> defaultLabel(r.labDepartment(), r.serviceCategory());
                case "labDepartment" -> "Laboratory";
                default -> "";
            };
            OpGroupAcc acc = groups.computeIfAbsent(key, k -> new OpGroupAcc(k, sub));
            acc.billIds.add(r.billId());
            acc.itemCount++;
            acc.qty += r.quantity();
            acc.gross = acc.gross.add(safe(r.itemGrossAmount()));
            acc.discount = acc.discount.add(safe(r.itemDiscountAmount()));
            acc.net = acc.net.add(safe(r.itemNetAmount()));
        }
        return groups.values().stream()
            .map(OpGroupAcc::toRow)
            .sorted(Comparator.comparing(OpBillingReportResponse.OpBillingSummaryRow::netAmount).reversed()
                .thenComparing(OpBillingReportResponse.OpBillingSummaryRow::label))
            .toList();
    }

    private List<OpBillingReportResponse.OpBillingSummaryRow> buildOpBillSummary(
        List<OpBillingReportResponse.OpBillingBillRow> bills,
        String groupBy
    ) {
        Map<String, OpGroupAcc> groups = new LinkedHashMap<>();
        for (OpBillingReportResponse.OpBillingBillRow b : bills) {
            boolean cancelled = "CANCELLED".equalsIgnoreCase(b.status());
            if (cancelled && !"status".equals(groupBy)) continue;
            String key = switch (groupBy) {
                case "doctor" -> defaultLabel(b.doctor(), "Unspecified");
                case "paymentMode" -> defaultLabel(b.paymentMode(), "Unspecified");
                case "status" -> defaultLabel(b.status(), "Unspecified");
                case "patientType" -> defaultLabel(b.patientType(), "Unspecified");
                case "unitName" -> defaultLabel(b.unitName(), "Unspecified");
                case "feeType" -> defaultLabel(b.feeType(), "Unspecified");
                case "caseType" -> defaultLabel(b.caseType(), "Unspecified");
                case "billDate" -> b.billDate() != null ? b.billDate().toString() : "Unspecified";
                case "patient" -> b.patientName() + " (" + b.pmrn() + ")";
                default -> defaultLabel(b.specialization(), "Unspecified");
            };
            String sub = "patient".equals(groupBy) ? defaultLabel(b.opid(), "") : "";
            OpGroupAcc acc = groups.computeIfAbsent(key, k -> new OpGroupAcc(k, sub));
            acc.billIds.add(b.billId());
            acc.itemCount += b.matchedItemCount();
            acc.gross = acc.gross.add(safe(b.grossAmount()));
            acc.discount = acc.discount.add(safe(b.discountAmount()));
            acc.charity = acc.charity.add(safe(b.charityAmount()));
            acc.net = acc.net.add(safe(b.netAmount()));
            acc.paid = acc.paid.add(safe(b.paidAmount()));
            acc.due = acc.due.add(safe(b.dueAmount()));
        }
        return groups.values().stream()
            .map(OpGroupAcc::toRow)
            .sorted(Comparator.comparing(OpBillingReportResponse.OpBillingSummaryRow::netAmount).reversed()
                .thenComparing(OpBillingReportResponse.OpBillingSummaryRow::label))
            .toList();
    }

    private List<IpBillingReportResponse.IpBillingSummaryRow> buildIpChargeSummary(
        List<IpBillingReportResponse.IpChargeReportRow> rows,
        String groupBy
    ) {
        Map<String, IpGroupAcc> groups = new LinkedHashMap<>();
        for (IpBillingReportResponse.IpChargeReportRow r : rows) {
            boolean cancelled = "CANCELLED".equals(r.billingState());
            if (cancelled && !"chargeState".equals(groupBy)) continue;
            String key = switch (groupBy) {
                case "labDepartment" -> defaultLabel(r.labDepartment(), "Non-Lab / General");
                case "investigation" -> r.itemCode() != null && !r.itemCode().isBlank()
                    ? r.description() + " (" + r.itemCode() + ")"
                    : defaultLabel(r.description(), "Unspecified");
                case "specialization" -> defaultLabel(r.specialization(), "Unspecified");
                case "subDepartment" -> defaultLabel(r.subDepartment(), "Unspecified");
                case "doctor" -> defaultLabel(r.doctor(), "Unspecified");
                case "wardName" -> defaultLabel(r.wardName(), "Unspecified");
                case "bedType" -> defaultLabel(r.bedType(), "Unspecified");
                case "sourceType" -> defaultLabel(r.sourceType(), "Unspecified");
                case "chargeState" -> defaultLabel(r.billingState(), "Unspecified");
                case "admissionStatus" -> defaultLabel(r.admissionStatus(), "Unspecified");
                case "patientType" -> defaultLabel(r.patientType(), "Unspecified");
                case "unitName" -> defaultLabel(r.unitName(), "Unspecified");
                case "feeType" -> defaultLabel(r.feeType(), "Unspecified");
                case "date" -> r.chargeDate() != null ? r.chargeDate().toLocalDate().toString() : "Unspecified";
                case "patient" -> r.patientName() + " (" + r.ipid() + ")";
                default -> defaultLabel(r.serviceCategory(), "Uncategorized");
            };
            String sub = switch (groupBy) {
                case "investigation" -> defaultLabel(r.labDepartment(), r.serviceCategory());
                case "patient" -> defaultLabel(r.wardName(), r.pmrn());
                default -> "";
            };
            IpGroupAcc acc = groups.computeIfAbsent(key, k -> new IpGroupAcc(k, sub));
            acc.admissionIds.add(r.admissionId());
            acc.recordCount++;
            acc.qty += r.quantity();
            acc.gross = acc.gross.add(safe(r.grossAmount()));
            acc.discount = acc.discount.add(safe(r.discountAmount()));
            acc.net = acc.net.add(safe(r.netAmount()));
            if ("UNBILLED".equals(r.billingState())) {
                acc.secondary = acc.secondary.add(safe(r.netAmount()));
            }
        }
        return groups.values().stream()
            .map(IpGroupAcc::toRow)
            .sorted(Comparator.comparing(IpBillingReportResponse.IpBillingSummaryRow::netAmount).reversed()
                .thenComparing(IpBillingReportResponse.IpBillingSummaryRow::label))
            .toList();
    }

    private List<IpBillingReportResponse.IpBillingSummaryRow> buildIpAdvanceSummary(
        List<IpBillingReportResponse.IpAdvanceReportRow> rows,
        String groupBy
    ) {
        Map<String, IpGroupAcc> groups = new LinkedHashMap<>();
        for (IpBillingReportResponse.IpAdvanceReportRow r : rows) {
            if (r.cancelled()) continue;
            String key = switch (groupBy) {
                case "entryType" -> defaultLabel(r.entryType(), "ADVANCE");
                case "specialization" -> defaultLabel(r.specialization(), "Unspecified");
                case "doctor" -> defaultLabel(r.doctor(), "Unspecified");
                case "wardName" -> defaultLabel(r.wardName(), "Unspecified");
                case "patient" -> r.patientName() + " (" + r.ipid() + ")";
                case "date" -> r.receivedAt() != null ? r.receivedAt().toLocalDate().toString() : "Unspecified";
                default -> defaultLabel(r.paymentMode(), "Unspecified");
            };
            IpGroupAcc acc = groups.computeIfAbsent(key, k -> new IpGroupAcc(k, ""));
            acc.admissionIds.add(r.admissionId());
            acc.recordCount++;
            if ("REFUND".equalsIgnoreCase(r.entryType())) {
                acc.secondary = acc.secondary.add(safe(r.amount()));
            } else {
                acc.gross = acc.gross.add(safe(r.amount()));
                acc.net = acc.net.add(safe(r.amount()));
            }
        }
        return groups.values().stream()
            .map(IpGroupAcc::toRow)
            .sorted(Comparator.comparing(IpBillingReportResponse.IpBillingSummaryRow::netAmount).reversed()
                .thenComparing(IpBillingReportResponse.IpBillingSummaryRow::label))
            .toList();
    }

    private List<IpBillingReportResponse.IpBillingSummaryRow> buildIpFinalBillSummary(
        List<IpBillingReportResponse.IpFinalBillReportRow> rows,
        String groupBy
    ) {
        Map<String, IpGroupAcc> groups = new LinkedHashMap<>();
        for (IpBillingReportResponse.IpFinalBillReportRow r : rows) {
            if ("CANCELLED".equalsIgnoreCase(r.status()) && !"status".equals(groupBy)) continue;
            String key = switch (groupBy) {
                case "doctor" -> defaultLabel(r.doctor(), "Unspecified");
                case "wardName" -> defaultLabel(r.wardName(), "Unspecified");
                case "bedType" -> defaultLabel(r.bedType(), "Unspecified");
                case "status" -> defaultLabel(r.status(), "FINALIZED");
                case "patientType" -> defaultLabel(r.patientType(), "Unspecified");
                case "date" -> r.billDate() != null ? r.billDate().toString() : "Unspecified";
                case "patient" -> r.patientName() + " (" + r.ipid() + ")";
                default -> defaultLabel(r.specialization(), "Unspecified");
            };
            IpGroupAcc acc = groups.computeIfAbsent(key, k -> new IpGroupAcc(k, ""));
            acc.admissionIds.add(r.admissionId());
            acc.recordCount++;
            acc.gross = acc.gross.add(safe(r.grossAmount()));
            acc.discount = acc.discount.add(safe(r.discountAmount()).add(safe(r.charityAmount())));
            acc.net = acc.net.add(safe(r.netAmount()));
            acc.secondary = acc.secondary.add(safe(r.dueAmount()));
        }
        return groups.values().stream()
            .map(IpGroupAcc::toRow)
            .sorted(Comparator.comparing(IpBillingReportResponse.IpBillingSummaryRow::netAmount).reversed()
                .thenComparing(IpBillingReportResponse.IpBillingSummaryRow::label))
            .toList();
    }

    private String normalizeOpGroupBy(String groupBy) {
        if (groupBy == null || groupBy.isBlank()) return "category";
        return switch (groupBy) {
            case "category", "labDepartment", "investigation", "specialization", "doctor",
                "paymentMode", "status", "patientType", "unitName", "feeType", "caseType", "billDate", "patient" -> groupBy;
            default -> "category";
        };
    }

    private String normalizeIpReportType(String reportType) {
        if (reportType == null || reportType.isBlank()) return "CHARGES";
        String upper = reportType.trim().toUpperCase();
        return switch (upper) {
            case "ADVANCES", "FINAL_BILLS", "CHARGES" -> upper;
            default -> "CHARGES";
        };
    }

    private String normalizeIpGroupBy(String reportType, String groupBy) {
        String trimmed = groupBy == null ? "" : groupBy.trim();
        if ("ADVANCES".equals(reportType)) {
            return switch (trimmed) {
                case "paymentMode", "entryType", "specialization", "doctor", "wardName", "patient", "date" -> trimmed;
                default -> "paymentMode";
            };
        }
        if ("FINAL_BILLS".equals(reportType)) {
            return switch (trimmed) {
                case "specialization", "doctor", "wardName", "bedType", "status", "patientType", "date", "patient" -> trimmed;
                default -> "specialization";
            };
        }
        return switch (trimmed) {
            case "category", "labDepartment", "investigation", "specialization", "subDepartment",
                "doctor", "wardName", "bedType", "sourceType", "chargeState", "admissionStatus",
                "patientType", "unitName", "feeType", "date", "patient" -> trimmed;
            default -> "category";
        };
    }

    private Long resolveLabTestId(Long directLabTestId, ServiceMaster service) {
        if (directLabTestId != null) return directLabTestId;
        return service != null && service.getLabTest() != null ? service.getLabTest().getId() : null;
    }

    private String resolveCategoryName(String storedCategory, ServiceMaster service) {
        if (storedCategory != null && !storedCategory.isBlank()) return storedCategory.trim();
        if (service != null && service.getCategory() != null) return service.getCategory().getName();
        return "General";
    }

    private String resolveLabDepartmentName(Long labTestId, Map<Long, LabTest> labTestsById) {
        if (labTestId == null) return null;
        LabTest test = labTestsById.get(labTestId);
        return test != null && test.getDepartment() != null ? test.getDepartment().getName() : null;
    }

    private String resolveChargeBillingState(IpCharge c) {
        if (c.isCancelled()) return "CANCELLED";
        return c.getFinalBillId() != null ? "FINALIZED" : "UNBILLED";
    }

    private String formatFullName(Patient p) {
        if (p == null) return "";
        return Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));
    }

    private String formatAddress(Patient p) {
        if (p == null) return "";
        Address addr = p.getAddressRecord();
        if (addr != null) {
            return Stream.of(addr.getAddressLine(), addr.getLocality(), addr.getVillage(), addr.getMandal(),
                    addr.getDistrict(), addr.getState(), addr.getCountry(), addr.getPin())
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
        }
        return Stream.of(p.getAddress(), p.getArea(), p.getCity(), p.getState(), p.getCountry())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(", "));
    }

    private boolean matchesAllAddressTokens(Patient patient, List<String> tokens) {
        if (patient == null) return false;
        Address addr = patient.getAddressRecord();
        for (String token : tokens) {
            String needle = token.toLowerCase();
            boolean matched = containsIgnoreCase(patient.getAddress(), needle)
                || containsIgnoreCase(patient.getArea(), needle)
                || containsIgnoreCase(patient.getCity(), needle)
                || containsIgnoreCase(patient.getState(), needle)
                || containsIgnoreCase(patient.getCountry(), needle)
                || (addr != null && (
                    containsIgnoreCase(addr.getAddressLine(), needle)
                    || containsIgnoreCase(addr.getLocality(), needle)
                    || containsIgnoreCase(addr.getVillage(), needle)
                    || containsIgnoreCase(addr.getMandal(), needle)
                    || containsIgnoreCase(addr.getDistrict(), needle)
                    || containsIgnoreCase(addr.getState(), needle)
                    || containsIgnoreCase(addr.getCountry(), needle)
                    || containsIgnoreCase(addr.getPin(), needle)
                ));
            if (!matched) return false;
        }
        return true;
    }

    private boolean matchesOptionalExact(String filter, String actual) {
        String norm = trimToNull(filter);
        if (norm == null || "ALL".equalsIgnoreCase(norm)) return true;
        return actual != null && actual.trim().equalsIgnoreCase(norm);
    }

    private boolean matchesOptionalEquals(String filter, String actual) {
        String norm = trimToNull(filter);
        if (norm == null || "ALL".equalsIgnoreCase(norm)) return true;
        return actual != null && actual.trim().equalsIgnoreCase(norm);
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle.toLowerCase());
    }

    private List<String> splitTokens(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a.trim();
        return b != null && !b.isBlank() ? b.trim() : null;
    }

    private String defaultLabel(String val, String fallback) {
        return val == null || val.isBlank() ? fallback : val;
    }

    private BigDecimal safe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static class OpBillAcc {
        private final OpBillingReportResponse.OpBillingItemRow sample;
        private final BigDecimal billGross;
        private final BigDecimal billDiscount;
        private final BigDecimal billCharity;
        private long matchedItemCount = 0;

        OpBillAcc(
            OpBillingReportResponse.OpBillingItemRow sample,
            BigDecimal billGross,
            BigDecimal billDiscount,
            BigDecimal billCharity
        ) {
            this.sample = sample;
            this.billGross = billGross;
            this.billDiscount = billDiscount;
            this.billCharity = billCharity;
        }

        void addItem() {
            matchedItemCount++;
        }

        OpBillingReportResponse.OpBillingBillRow toRow() {
            return new OpBillingReportResponse.OpBillingBillRow(
                sample.billId(),
                sample.billNo(),
                sample.billDate(),
                sample.patientId(),
                sample.pmrn(),
                sample.opid(),
                sample.patientName(),
                sample.gender(),
                sample.mobileNumber(),
                sample.formattedAddress(),
                sample.specialization(),
                sample.doctor(),
                sample.patientType(),
                sample.unitName(),
                sample.feeType(),
                sample.caseType(),
                sample.dataSource(),
                matchedItemCount,
                billGross,
                billDiscount,
                billCharity,
                sample.billNetAmount(),
                sample.billPaidAmount(),
                sample.billDueAmount(),
                sample.paymentMode(),
                sample.billStatus(),
                sample.remarks()
            );
        }
    }

    private static class OpGroupAcc {
        final String label;
        final String subLabel;
        final Set<Long> billIds = new java.util.HashSet<>();
        long itemCount = 0;
        long qty = 0;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal charity = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal due = BigDecimal.ZERO;

        OpGroupAcc(String label, String subLabel) {
            this.label = label;
            this.subLabel = subLabel == null ? "" : subLabel;
        }

        OpBillingReportResponse.OpBillingSummaryRow toRow() {
            return new OpBillingReportResponse.OpBillingSummaryRow(
                label, subLabel, billIds.size(), itemCount, qty, gross, discount, charity, net, paid, due
            );
        }
    }

    private static class IpGroupAcc {
        final String label;
        final String subLabel;
        final Set<Long> admissionIds = new java.util.HashSet<>();
        long recordCount = 0;
        long qty = 0;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal secondary = BigDecimal.ZERO;

        IpGroupAcc(String label, String subLabel) {
            this.label = label;
            this.subLabel = subLabel == null ? "" : subLabel;
        }

        IpBillingReportResponse.IpBillingSummaryRow toRow() {
            return new IpBillingReportResponse.IpBillingSummaryRow(
                label, subLabel, admissionIds.size(), recordCount, qty, gross, discount, net, secondary
            );
        }
    }
}
