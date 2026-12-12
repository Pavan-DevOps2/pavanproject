package com.hospital.management.service;

import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OpBillPaymentRequest;
import com.hospital.management.dto.OpBillRequest;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.PendingDiagnosticBillingItem;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.LabOrder;
import com.hospital.management.entity.LabOrderTest;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpPayment;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.RadiologyOrder;
import com.hospital.management.entity.RadiologyOrderItem;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.LabOrderRepository;
import com.hospital.management.repository.LabOrderTestRepository;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpPaymentRepository;
import com.hospital.management.repository.PatientRepository;
import com.hospital.management.repository.RadiologyOrderItemRepository;
import com.hospital.management.repository.RadiologyOrderRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OpBillingService {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final OpBillRepository billRepository;
    private final OpBillItemRepository itemRepository;
    private final OpPaymentRepository paymentRepository;
    private final PatientRepository patientRepository;
    private final OpConsultationRepository consultationRepository;
    private final ServiceMasterRepository serviceRepository;
    private ObjectProvider<LabOrderService> labOrderServiceProvider;
    private ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider;
    private LabOrderRepository labOrderRepository;
    private LabOrderTestRepository labOrderTestRepository;
    private RadiologyOrderRepository radiologyOrderRepository;
    private RadiologyOrderItemRepository radiologyOrderItemRepository;

    public OpBillingService(
        OpBillRepository billRepository,
        OpBillItemRepository itemRepository,
        OpPaymentRepository paymentRepository,
        PatientRepository patientRepository,
        OpConsultationRepository consultationRepository,
        ServiceMasterRepository serviceRepository
    ) {
        this.billRepository = billRepository;
        this.itemRepository = itemRepository;
        this.paymentRepository = paymentRepository;
        this.patientRepository = patientRepository;
        this.consultationRepository = consultationRepository;
        this.serviceRepository = serviceRepository;
    }

    @Autowired(required = false)
    public void setLabOrderServiceProvider(ObjectProvider<LabOrderService> labOrderServiceProvider) {
        this.labOrderServiceProvider = labOrderServiceProvider;
    }

    @Autowired(required = false)
    public void setRadiologyOrderServiceProvider(ObjectProvider<RadiologyOrderService> radiologyOrderServiceProvider) {
        this.radiologyOrderServiceProvider = radiologyOrderServiceProvider;
    }

    @Autowired(required = false)
    public void setLabOrderRepository(LabOrderRepository labOrderRepository) {
        this.labOrderRepository = labOrderRepository;
    }

    @Autowired(required = false)
    public void setLabOrderTestRepository(LabOrderTestRepository labOrderTestRepository) {
        this.labOrderTestRepository = labOrderTestRepository;
    }

    @Autowired(required = false)
    public void setRadiologyOrderRepository(RadiologyOrderRepository radiologyOrderRepository) {
        this.radiologyOrderRepository = radiologyOrderRepository;
    }

    @Autowired(required = false)
    public void setRadiologyOrderItemRepository(RadiologyOrderItemRepository radiologyOrderItemRepository) {
        this.radiologyOrderItemRepository = radiologyOrderItemRepository;
    }

    @Transactional(readOnly = true)
    public List<PendingDiagnosticBillingItem> getPendingDoctorOrders(String opid, Long patientId) {
        String normOpid = trimToNull(opid);
        if (normOpid == null && patientId == null) {
            return List.of();
        }
        List<PendingDiagnosticBillingItem> out = new ArrayList<>();

        if (labOrderRepository != null && labOrderTestRepository != null) {
            List<LabOrder> unbilledLabs = labOrderRepository.findUnbilledOrders("OP", normOpid, null, patientId);
            for (LabOrder lo : unbilledLabs) {
                Patient p = lo.getPatient();
                String pName = p != null ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim() : "";
                for (LabOrderTest ot : labOrderTestRepository.findByLabOrderIdOrdered(lo.getId())) {
                    ServiceMaster svc = serviceRepository.findByLabTestId(ot.getLabTest().getId()).orElse(null);
                    BigDecimal rate = svc != null
                        ? svc.getOpRate()
                        : (ot.getLabTest().getTestPrice() != null ? ot.getLabTest().getTestPrice() : BigDecimal.ZERO);
                    out.add(new PendingDiagnosticBillingItem(
                        "LAB",
                        lo.getId(),
                        lo.getLabOrderNo(),
                        lo.getEncounterType(),
                        lo.getOpid(),
                        lo.getIpid(),
                        p != null ? p.getId() : null,
                        pName,
                        lo.getPmrn(),
                        lo.getOrderingDoctor(),
                        lo.getOrderDateTime(),
                        lo.getPriority(),
                        svc != null ? svc.getId() : null,
                        svc != null ? svc.getCode() : ot.getTestCodeSnapshot(),
                        svc != null ? svc.getName() : ot.getTestNameSnapshot(),
                        svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Laboratory",
                        ot.getLabTest().getId(),
                        null,
                        rate != null ? rate : BigDecimal.ZERO
                    ));
                }
            }
        }

        if (radiologyOrderRepository != null && radiologyOrderItemRepository != null) {
            List<RadiologyOrder> unbilledRads = radiologyOrderRepository.findUnbilledOrders("OP", normOpid, null, patientId);
            if (!unbilledRads.isEmpty()) {
                List<Long> radIds = unbilledRads.stream().map(RadiologyOrder::getId).toList();
                var byOrder = radiologyOrderItemRepository.findByOrderIds(radIds).stream()
                    .collect(java.util.stream.Collectors.groupingBy(it -> it.getRadOrder().getId()));
                for (RadiologyOrder ro : unbilledRads) {
                    Patient p = ro.getPatient();
                    String pName = p != null ? (p.getFirstName() + " " + (p.getLastName() != null ? p.getLastName() : "")).trim() : "";
                    for (RadiologyOrderItem item : byOrder.getOrDefault(ro.getId(), List.of())) {
                        if ("CANCELLED".equalsIgnoreCase(item.getItemStatus())) continue;
                        RadiologyStudy study = item.getStudy();
                        ServiceMaster svc = serviceRepository.findByRadiologyStudyId(study.getId()).orElse(null);
                        BigDecimal rate = svc != null
                            ? svc.getOpRate()
                            : (study.getOpRate() != null ? study.getOpRate() : BigDecimal.ZERO);
                        out.add(new PendingDiagnosticBillingItem(
                            "RADIOLOGY",
                            ro.getId(),
                            ro.getRadOrderNo(),
                            ro.getEncounterType(),
                            ro.getOpid(),
                            ro.getIpid(),
                            p != null ? p.getId() : null,
                            pName,
                            ro.getPmrn(),
                            ro.getOrderingDoctor(),
                            ro.getOrderDateTime(),
                            ro.getPriority(),
                            svc != null ? svc.getId() : null,
                            svc != null ? svc.getCode() : item.getStudyCode(),
                            svc != null ? svc.getName() : item.getStudyName(),
                            svc != null && svc.getCategory() != null ? svc.getCategory().getName() : "Radiology",
                            null,
                            study.getId(),
                            rate != null ? rate : BigDecimal.ZERO
                        ));
                    }
                }
            }
        }

        return out;
    }

    @Transactional(readOnly = true)
    public LabPageResponse<OpBillResponse> listBills(
        String search,
        String status,
        LocalDate fromDate,
        LocalDate toDate,
        int page,
        int size
    ) {
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<OpBill> result = billRepository.search(
            trimToNull(search),
            trimToNull(status),
            fromDate,
            toDate,
            pageable
        );
        return LabPageResponse.from(result, b -> OpBillResponse.from(
            b,
            itemRepository.findByOpBillIdOrdered(b.getId()),
            paymentRepository.findByOpBillIdOrderByIdAsc(b.getId())
        ));
    }

    @Transactional(readOnly = true)
    public OpBillResponse getBill(Long id) {
        OpBill bill = billRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP bill not found: " + id));
        return OpBillResponse.from(
            bill,
            itemRepository.findByOpBillIdOrdered(bill.getId()),
            paymentRepository.findByOpBillIdOrderByIdAsc(bill.getId())
        );
    }

    @Transactional
    public OpBillResponse createBill(OpBillRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        OpConsultation consultation = null;
        if (request.opid() != null && !request.opid().isBlank()) {
            consultation = consultationRepository.findByOpid(request.opid().trim())
                .orElse(null);
        }

        List<OpBillItem> itemsToSave = new ArrayList<>();
        List<Long> newRadStudyIds = new ArrayList<>();
        Set<Long> billedLabOrderIds = new HashSet<>();
        Set<Long> billedRadOrderIds = new HashSet<>();
        BigDecimal gross = BigDecimal.ZERO;

        for (OpBillRequest.OpBillItemRequest line : request.items()) {
            ServiceMaster service = null;
            if (line.serviceId() != null) {
                service = serviceRepository.findDetailedById(line.serviceId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
            }
            if (line.labOrderId() != null) {
                billedLabOrderIds.add(line.labOrderId());
            }
            if (line.radiologyOrderId() != null) {
                billedRadOrderIds.add(line.radiologyOrderId());
            } else if (service != null && service.getRadiologyStudy() != null) {
                newRadStudyIds.add(service.getRadiologyStudy().getId());
            }
            BigDecimal lineGross = line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()));
            BigDecimal lineDisc = line.discountAmount() != null ? line.discountAmount() : BigDecimal.ZERO;
            BigDecimal lineNet = lineGross.subtract(lineDisc).max(BigDecimal.ZERO);

            OpBillItem item = new OpBillItem();
            item.setService(service);
            item.setItemCode(line.itemCode() != null ? line.itemCode() : (service != null ? service.getCode() : null));
            item.setItemName(line.itemName().trim());
            item.setCategoryName(
                line.categoryName() != null
                    ? line.categoryName()
                    : (service != null ? service.getCategory().getName() : "General")
            );
            item.setQuantity(line.quantity());
            item.setUnitPrice(line.unitPrice());
            item.setDiscountAmount(lineDisc);
            item.setNetAmount(lineNet);
            item.setLabTestId(
                line.labTestId() != null
                    ? line.labTestId()
                    : (service != null && service.getLabTest() != null ? service.getLabTest().getId() : null)
            );
            item.setLabOrderId(line.labOrderId());
            item.setRadiologyOrderId(line.radiologyOrderId());
            itemsToSave.add(item);
            gross = gross.add(lineNet);
        }

        BigDecimal roundedGross = roundRupee(gross);
        BigDecimal billDiscount = roundRupee(request.discountAmount());
        BigDecimal charity = roundRupee(request.charityAmount());
        BigDecimal net = roundRupee(roundedGross.subtract(billDiscount).subtract(charity).max(BigDecimal.ZERO));

        BigDecimal paid = roundRupee(request.paidAmount() != null ? request.paidAmount() : net);
        if (paid.compareTo(net) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed net bill amount");
        }
        BigDecimal due = roundRupee(net.subtract(paid).max(BigDecimal.ZERO));

        String status;
        if (due.compareTo(BigDecimal.ZERO) == 0) {
            status = "PAID";
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            status = "PARTIAL";
        } else {
            status = "DUE";
        }

        LocalDate today = LocalDate.now();
        OpBill bill = new OpBill();
        bill.setBillNo(nextBillNo(today));
        bill.setPatient(patient);
        bill.setPmrn(patient.getPmrn());
        bill.setConsultation(consultation);
        bill.setOpid(consultation != null ? consultation.getOpid() : trimToNull(request.opid()));
        bill.setBillDate(today);
        bill.setGrossAmount(gross);
        bill.setDiscountAmount(billDiscount);
        bill.setCharityAmount(charity);
        bill.setNetAmount(net);
        bill.setPaidAmount(paid);
        bill.setDueAmount(due);
        bill.setPaymentMode(request.paymentMode().trim().toUpperCase());
        bill.setStatus(status);
        bill.setRemarks(trimToNull(request.remarks()));

        OpBill savedBill = billRepository.save(bill);
        for (OpBillItem item : itemsToSave) {
            item.setOpBill(savedBill);
        }
        List<OpBillItem> savedItems = itemRepository.saveAll(itemsToSave);

        List<OpPayment> savedPayments = new ArrayList<>();
        if (paid.compareTo(BigDecimal.ZERO) > 0) {
            OpPayment payment = new OpPayment();
            payment.setReceiptNo(nextReceiptNo(today));
            payment.setOpBill(savedBill);
            payment.setAmount(paid);
            payment.setPaymentMode(savedBill.getPaymentMode());
            payment.setReferenceNo(trimToNull(request.referenceNo()));
            payment.setRemarks("Initial payment against " + savedBill.getBillNo());
            savedPayments.add(paymentRepository.save(payment));
        }

        if (!billedLabOrderIds.isEmpty() && labOrderRepository != null) {
            for (Long labOrderId : billedLabOrderIds) {
                labOrderRepository.findById(labOrderId).ifPresent(lo -> {
                    lo.setBillingStatus("BILLED");
                    lo.setBillRefNo(savedBill.getBillNo());
                    labOrderRepository.save(lo);
                });
            }
        }

        List<Long> newLabTestIds = savedItems.stream()
            .filter(it -> it.getLabOrderId() == null)
            .map(OpBillItem::getLabTestId)
            .filter(id -> id != null)
            .distinct()
            .toList();
        if (!newLabTestIds.isEmpty() && labOrderServiceProvider != null) {
            LabOrderService labOrderService = labOrderServiceProvider.getIfAvailable();
            if (labOrderService != null) {
                labOrderService.createOrder(new LabOrderCreateRequest(
                    "OP",
                    patient.getId(),
                    savedBill.getOpid(),
                    null,
                    null,
                    consultation != null ? consultation.getDoctor() : null,
                    "ROUTINE",
                    "BILLED",
                    savedBill.getBillNo(),
                    false,
                    "Auto-created from OP Bill " + savedBill.getBillNo(),
                    newLabTestIds
                ));
            }
        }

        if (!billedRadOrderIds.isEmpty() && radiologyOrderRepository != null) {
            for (Long radOrderId : billedRadOrderIds) {
                radiologyOrderRepository.findById(radOrderId).ifPresent(ro -> {
                    ro.setBillingStatus("BILLED");
                    ro.setBillRefNo(savedBill.getBillNo());
                    radiologyOrderRepository.save(ro);
                });
            }
        }

        List<Long> distinctRadStudyIds = newRadStudyIds.stream().distinct().toList();
        if (!distinctRadStudyIds.isEmpty() && radiologyOrderServiceProvider != null) {
            RadiologyOrderService radOrderService = radiologyOrderServiceProvider.getIfAvailable();
            if (radOrderService != null) {
                radOrderService.createOrder(new RadiologyDtos.OrderCreateRequest(
                    "OP",
                    patient.getId(),
                    savedBill.getOpid(),
                    null,
                    null,
                    consultation != null ? consultation.getDoctor() : null,
                    "ROUTINE",
                    "BILLED",
                    savedBill.getBillNo(),
                    "Ordered via OP Bill " + savedBill.getBillNo(),
                    "Auto-created from OP Bill " + savedBill.getBillNo(),
                    distinctRadStudyIds
                ));
            }
        }

        return OpBillResponse.from(savedBill, savedItems, savedPayments);
    }

    @Transactional
    public OpBillResponse collectPayment(Long billId, OpBillPaymentRequest request) {
        OpBill bill = billRepository.findDetailedById(billId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP bill not found: " + billId));
        if ("CANCELLED".equals(bill.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot collect payment on a cancelled bill");
        }
        if (bill.getDueAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This bill has no due balance");
        }
        BigDecimal payAmount = roundRupee(request.amount());
        if (payAmount.compareTo(bill.getDueAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds remaining due amount");
        }

        OpPayment payment = new OpPayment();
        payment.setReceiptNo(nextReceiptNo(LocalDate.now()));
        payment.setOpBill(bill);
        payment.setAmount(payAmount);
        payment.setPaymentMode(request.paymentMode().trim().toUpperCase());
        payment.setReferenceNo(trimToNull(request.referenceNo()));
        payment.setRemarks(trimToNull(request.remarks()));
        paymentRepository.save(payment);

        BigDecimal newPaid = roundRupee(bill.getPaidAmount().add(payAmount));
        BigDecimal newDue = roundRupee(bill.getNetAmount().subtract(newPaid).max(BigDecimal.ZERO));
        bill.setPaidAmount(newPaid);
        bill.setDueAmount(newDue);
        bill.setStatus(newDue.compareTo(BigDecimal.ZERO) == 0 ? "PAID" : "PARTIAL");
        OpBill saved = billRepository.save(bill);

        return OpBillResponse.from(
            saved,
            itemRepository.findByOpBillIdOrdered(saved.getId()),
            paymentRepository.findByOpBillIdOrderByIdAsc(saved.getId())
        );
    }

    @Transactional
    public OpBillResponse cancelBill(Long billId) {
        OpBill bill = billRepository.findDetailedById(billId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP bill not found: " + billId));
        if ("CANCELLED".equals(bill.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bill is already cancelled");
        }
        bill.setStatus("CANCELLED");
        bill.setDueAmount(BigDecimal.ZERO);
        OpBill saved = billRepository.save(bill);
        return OpBillResponse.from(
            saved,
            itemRepository.findByOpBillIdOrdered(saved.getId()),
            paymentRepository.findByOpBillIdOrderByIdAsc(saved.getId())
        );
    }

    public String nextBillNo(LocalDate date) {
        String prefix = "OPB-" + date.format(DATE_FMT);
        int nextSeq = billRepository.findMaxBillNoByPrefix(prefix)
            .map(max -> Integer.parseInt(max.substring(prefix.length())) + 1)
            .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }

    private String nextReceiptNo(LocalDate date) {
        String prefix = "OPR-" + date.format(DATE_FMT);
        int nextSeq = paymentRepository.findMaxReceiptNoByPrefix(prefix)
            .map(max -> Integer.parseInt(max.substring(prefix.length())) + 1)
            .orElse(1);
        return prefix + String.format("%04d", nextSeq);
    }

    private BigDecimal roundRupee(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
