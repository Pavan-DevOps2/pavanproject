package com.hospital.management.controller;

import com.hospital.management.dto.IpCaseSheetDossierResponse;
import com.hospital.management.service.IpCaseSheetDossierService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ip/admissions")
public class IpCaseSheetDossierController {

    private final IpCaseSheetDossierService dossierService;

    public IpCaseSheetDossierController(IpCaseSheetDossierService dossierService) {
        this.dossierService = dossierService;
    }

    @GetMapping("/{ipid}/case-sheet-dossier")
    @PreAuthorize("hasAnyAuthority('IP_DISCHARGE_SUMMARY', 'IP_ADMIT', 'IP_VIEW', 'IP_REPORTS', 'NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public IpCaseSheetDossierResponse getCaseSheetDossier(@PathVariable String ipid) {
        return dossierService.getDossier(ipid);
    }
}
