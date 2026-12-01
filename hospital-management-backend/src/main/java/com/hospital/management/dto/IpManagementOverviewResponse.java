package com.hospital.management.dto;

import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.WardBed;
import java.util.List;

public record IpManagementOverviewResponse(
    List<IpDepartment> departments,
    List<IpWard> wards,
    List<WardBed> beds
) {}
