package com.hospital.management.controller;

import com.hospital.management.dto.DoctorDashboardResponse;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpPatientSnapshotResponse;
import com.hospital.management.dto.Phase4Dtos.*;
import com.hospital.management.dto.RoundWithOrdersRequest;
import com.hospital.management.dto.RoundWithOrdersResponse;
import com.hospital.management.service.DoctorWorkbenchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctor")
public class DoctorWorkbenchController {

    private final DoctorWorkbenchService doctorWorkbenchService;

    public DoctorWorkbenchController(DoctorWorkbenchService doctorWorkbenchService) {
        this.doctorWorkbenchService = doctorWorkbenchService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'OP_CONSULTATION', 'DOCTOR_ORDERS', 'IP_ROUNDS')")
    public DoctorDashboardResponse getDashboard(
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate opDate
    ) {
        return doctorWorkbenchService.getDoctorDashboard(doctor, specialization, opDate);
    }

    @GetMapping("/ip/{ipid}/chart")
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'IP_ROUNDS', 'DOCTOR_ORDERS', 'IP_VIEW')")
    public IpPatientSnapshotResponse getIpPatientChart(@PathVariable String ipid) {
        return doctorWorkbenchService.getPatientSnapshot(ipid);
    }

    @PostMapping("/ip/{ipid}/round-with-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('IP_ROUNDS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS')")
    public RoundWithOrdersResponse saveRoundWithOrders(
        @PathVariable String ipid,
        @RequestBody RoundWithOrdersRequest request
    ) {
        return doctorWorkbenchService.saveRoundWithOrders(ipid, request);
    }

    @PatchMapping("/ip/{ipid}/safety-profile")
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'DOCTOR_ORDERS', 'IP_ROUNDS')")
    public IpAdmissionResponse updateSafetyProfile(
        @PathVariable String ipid,
        @RequestBody SafetyProfileRequest request
    ) {
        return doctorWorkbenchService.updateSafetyProfile(ipid, request);
    }

    @GetMapping("/ip/{ipid}/referrals")
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'IP_ROUNDS', 'DOCTOR_ORDERS', 'IP_VIEW')")
    public List<SpecialistReferralResponse> listReferrals(@PathVariable String ipid) {
        return doctorWorkbenchService.listReferrals(ipid);
    }

    @PostMapping("/ip/{ipid}/referrals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'IP_ROUNDS', 'DOCTOR_ORDERS')")
    public SpecialistReferralResponse createReferral(
        @PathVariable String ipid,
        @RequestBody SpecialistReferralRequest request
    ) {
        return doctorWorkbenchService.createReferral(ipid, request);
    }

    @PostMapping("/referrals/{id}/reply")
    @PreAuthorize("hasAnyAuthority('DOCTOR_WORKBENCH', 'IP_ROUNDS', 'DOCTOR_ORDERS')")
    public SpecialistReferralResponse replyReferral(
        @PathVariable Long id,
        @RequestBody SpecialistReferralReplyRequest request
    ) {
        return doctorWorkbenchService.replyReferral(id, request);
    }
}
