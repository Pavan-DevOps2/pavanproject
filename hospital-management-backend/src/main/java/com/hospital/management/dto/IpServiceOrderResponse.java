package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpServiceOrder;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record IpServiceOrderResponse(
    Long id,
    String orderCode,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    Long serviceId,
    String serviceCode,
    String serviceName,
    String categoryName,
    Integer quantity,
    BigDecimal estimatedRate,
    String priority,
    String orderedBy,
    LocalDateTime scheduledAt,
    String status,
    LocalDateTime completedAt,
    String completedBy,
    boolean postToBilling,
    Long billedChargeId,
    String notes
) {
    public static IpServiceOrderResponse from(IpServiceOrder s) {
        IpAdmission adm = s.getIpAdmission();
        String pName = adm != null && adm.getPatient() != null
            ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
            : "";
        return new IpServiceOrderResponse(
            s.getId(),
            s.getOrderCode(),
            s.getIpid(),
            s.getPmrn(),
            pName,
            adm != null ? adm.getWardName() : null,
            adm != null ? adm.getBedNumber() : null,
            s.getService() != null ? s.getService().getId() : null,
            s.getServiceCode(),
            s.getServiceName(),
            s.getCategoryName(),
            s.getQuantity(),
            s.getEstimatedRate(),
            s.getPriority(),
            s.getOrderedBy(),
            s.getScheduledAt(),
            s.getStatus(),
            s.getCompletedAt(),
            s.getCompletedBy(),
            s.isPostToBilling(),
            s.getBilledChargeId(),
            s.getNotes()
        );
    }
}
