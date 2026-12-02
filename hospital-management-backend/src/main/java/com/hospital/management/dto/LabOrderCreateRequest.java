package com.hospital.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record LabOrderCreateRequest(
    @NotBlank(message = "Encounter type (OP or IP) is required")
    String encounterType,

    Long patientId,
    String opid,
    Long ipAdmissionId,
    String ipid,

    String orderingDoctor,
    String priority,
    String billingStatus,
    String billRefNo,
    Boolean postChargeToIp,
    String notes,

    @NotEmpty(message = "Select at least one lab test")
    List<Long> testIds
) {}
