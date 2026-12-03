package com.hospital.management.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LabResultEntryRequest(
    String enteredBy,
    String descriptiveFindings,
    String descriptiveImpression,
    String cultureOrganism,
    String cultureColonyCount,
    String sensitivityJson,
    String pathologistNote,

    @Valid
    List<ResultValueItem> values
) {
    public record ResultValueItem(
        @NotNull(message = "Result value ID is required")
        Long id,
        String resultValue,
        String abnormalFlag,
        String remarks
    ) {}
}
