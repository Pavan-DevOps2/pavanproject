package com.hospital.management.controller;

import com.hospital.management.dto.OpClinicalDtos.*;
import com.hospital.management.service.DoctorOpService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctor/op")
public class DoctorOpController {

    private final DoctorOpService doctorOpService;

    public DoctorOpController(DoctorOpService doctorOpService) {
        this.doctorOpService = doctorOpService;
    }

    @GetMapping("/queue")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'OP_VIEW')")
    public List<OpQueueItemResponse> listQueue(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) String doctor,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) String status
    ) {
        return doctorOpService.listQueue(date, doctor, specialization, status);
    }

    @GetMapping("/admission-advised")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'IP_ADMIT', 'IP_VIEW')")
    public List<OpQueueItemResponse> listAdmissionAdvised() {
        return doctorOpService.listAdmissionAdvised();
    }

    @GetMapping("/{opid}/consultation")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'OP_VIEW')")
    public ConsultationResponse getConsultation(@PathVariable String opid) {
        return doctorOpService.getConsultation(opid);
    }

    @GetMapping("/{opid}/history")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH', 'OP_VIEW')")
    public List<ConsultationResponse> getPatientConsultHistory(@PathVariable String opid) {
        return doctorOpService.getPatientConsultHistory(opid);
    }

    @PutMapping("/{opid}/consultation")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH')")
    public ConsultationResponse saveConsultation(
        @PathVariable String opid,
        @RequestBody ConsultationSaveRequest request
    ) {
        return doctorOpService.saveConsultation(opid, request);
    }

    @PostMapping("/{opid}/complete")
    @PreAuthorize("hasAnyAuthority('OP_CONSULTATION', 'DOCTOR_WORKBENCH')")
    public ConsultationResponse completeConsultation(@PathVariable String opid) {
        return doctorOpService.completeConsultation(opid);
    }
}
