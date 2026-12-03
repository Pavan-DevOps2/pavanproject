package com.hospital.management.dto;

import com.hospital.management.entity.OpBill;
import com.hospital.management.entity.OpBillItem;
import com.hospital.management.entity.OpPayment;
import com.hospital.management.entity.Patient;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record OpBillResponse(
    Long id,
    String billNo,
    Long patientId,
    String pmrn,
    String patientName,
    Integer age,
    String ageUnit,
    String gender,
    String mobileNumber,
    String opid,
    LocalDate billDate,
    BigDecimal grossAmount,
    BigDecimal discountAmount,
    BigDecimal charityAmount,
    BigDecimal netAmount,
    BigDecimal paidAmount,
    BigDecimal dueAmount,
    String paymentMode,
    String status,
    String remarks,
    LocalDateTime createdAt,
    List<OpBillItemDto> items,
    List<OpPaymentDto> payments
) {
    public record OpBillItemDto(
        Long id,
        Long serviceId,
        String itemCode,
        String itemName,
        String categoryName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal discountAmount,
        BigDecimal netAmount,
        Long labTestId
    ) {
        public static OpBillItemDto from(OpBillItem item) {
            return new OpBillItemDto(
                item.getId(),
                item.getService() != null ? item.getService().getId() : null,
                item.getItemCode(),
                item.getItemName(),
                item.getCategoryName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getDiscountAmount(),
                item.getNetAmount(),
                item.getLabTestId()
            );
        }
    }

    public record OpPaymentDto(
        Long id,
        String receiptNo,
        BigDecimal amount,
        String paymentMode,
        String referenceNo,
        String remarks,
        LocalDateTime paidAt
    ) {
        public static OpPaymentDto from(OpPayment payment) {
            return new OpPaymentDto(
                payment.getId(),
                payment.getReceiptNo(),
                payment.getAmount(),
                payment.getPaymentMode(),
                payment.getReferenceNo(),
                payment.getRemarks(),
                payment.getCreatedAt()
            );
        }
    }

    public static OpBillResponse from(
        OpBill bill,
        List<OpBillItem> items,
        List<OpPayment> payments
    ) {
        Patient p = bill.getPatient();
        String fullName = Stream.of(p.getTitle(), p.getFirstName(), p.getMiddleName(), p.getLastName())
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.joining(" "));

        return new OpBillResponse(
            bill.getId(),
            bill.getBillNo(),
            p.getId(),
            bill.getPmrn(),
            fullName,
            p.getAge(),
            p.getAgeUnit(),
            p.getGender(),
            p.getMobileNumber(),
            bill.getOpid(),
            bill.getBillDate(),
            bill.getGrossAmount(),
            bill.getDiscountAmount(),
            bill.getCharityAmount(),
            bill.getNetAmount(),
            bill.getPaidAmount(),
            bill.getDueAmount(),
            bill.getPaymentMode(),
            bill.getStatus(),
            bill.getRemarks(),
            bill.getCreatedAt(),
            items.stream().map(OpBillItemDto::from).toList(),
            payments.stream().map(OpPaymentDto::from).toList()
        );
    }
}
