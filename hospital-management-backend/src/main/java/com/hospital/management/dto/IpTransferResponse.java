package com.hospital.management.dto;

import com.hospital.management.entity.IpBedTransfer;
import java.time.LocalDateTime;

public record IpTransferResponse(
    Long id,
    String ipid,
    String pmrn,
    String fromBedType,
    String fromWardName,
    String fromBedNumber,
    String requestedBedType,
    String allottedBedType,
    String tariffToBill,
    String toWardName,
    String toBedNumber,
    LocalDateTime transferredAt,
    IpAdmissionResponse admission
) {
    public static IpTransferResponse from(IpBedTransfer t, IpAdmissionResponse admission) {
        return new IpTransferResponse(
            t.getId(),
            t.getIpid(),
            t.getPmrn(),
            t.getFromBedType(),
            t.getFromWardName(),
            t.getFromBedNumber(),
            t.getRequestedBedType(),
            t.getAllottedBedType(),
            t.getTariffToBill(),
            t.getToWardName(),
            t.getToBedNumber(),
            t.getTransferredAt(),
            admission
        );
    }
}
