package com.hospital.management.dto;

import java.time.LocalDateTime;

public record IpDischargeWorklistItemResponse(
    Long admissionId,
    String ipid,
    String pmrn,
    String patientName,
    String wardName,
    String bedNumber,
    String doctor,
    String specialization,
    LocalDateTime admitDateTime,
    LocalDateTime dischargeDateTime,
    String admissionStatus,
    String summaryCode,
    String summaryStatus
) {
    public IpDischargeWorklistItemResponse {
        patientName = patientName != null ? patientName.replaceAll("\\s+", " ").trim() : "";
        summaryStatus = (summaryStatus == null || summaryStatus.isBlank()) ? "NOT_STARTED" : summaryStatus;
    }
}
