package com.hospital.management.dto;

import java.util.List;

public record IpDischargeWorklistPageResponse(
    List<IpDischargeWorklistItemResponse> items,
    int page,
    int size,
    long totalElements,
    int totalPages
) {}
