package com.hospital.management.service;

import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.OpBillPaymentRequest;
import com.hospital.management.dto.OpBillRequest;
import com.hospital.management.dto.OpBillResponse;
import com.hospital.management.dto.RadiologyDtos;
import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.OpPayment;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.OpBillItemRepository;
import com.hospital.management.repository.OpBillRepository;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpPaymentRepository;
import com.hospital.management.repository.PatientRepository;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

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
        List<Long> radStudyIds = new ArrayList<>();
        BigDecimal gross = BigDecimal.ZERO;

        for (OpBillRequest.OpBillItemRequest line : request.items()) {
            ServiceMaster service = null;
            if (line.serviceId() != null) {
                service = serviceRepository.findDetailedById(line.serviceId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
            }
            if (service != null && service.getRadiologyStudy() != null) {
                radStudyIds.add(service.getRadiologyStudy().getId());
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
            itemsToSave.add(item);
            gross = gross.add(lineNet);
        }

        BigDecimal billDiscount = request.discountAmount() != null ? request.discountAmount() : BigDecimal.ZERO;
        BigDecimal charity = request.charityAmount() != null ? request.charityAmount() : BigDecimal.ZERO;
        BigDecimal net = gross.subtract(billDiscount).subtract(charity).max(BigDecimal.ZERO);

        BigDecimal paid = request.paidAmount() != null ? request.paidAmount() : net;
        if (paid.compareTo(net) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paid amount cannot exceed net bill amount");
        }
        BigDecimal due = net.subtract(paid);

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

        List<Long> labTestIds = savedItems.stream()
            .map(OpBillItem::getLabTestId)
            .filter(id -> id != null)
            .distinct()
            .toList();
        if (!labTestIds.isEmpty() && labOrderServiceProvider != null) {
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
                    labTestIds
                ));
            }
        }

        List<Long> distinctRadStudyIds = radStudyIds.stream().distinct().toList();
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
        if (request.amount().compareTo(bill.getDueAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds remaining due amount");
        }

        OpPayment payment = new OpPayment();
        payment.setReceiptNo(nextReceiptNo(LocalDate.now()));
        payment.setOpBill(bill);
        payment.setAmount(request.amount());
        payment.setPaymentMode(request.paymentMode().trim().toUpperCase());
        payment.setReferenceNo(trimToNull(request.referenceNo()));
        payment.setRemarks(trimToNull(request.remarks()));
        paymentRepository.save(payment);

        BigDecimal newPaid = bill.getPaidAmount().add(request.amount());
        BigDecimal newDue = bill.getNetAmount().subtract(newPaid).max(BigDecimal.ZERO);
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

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
