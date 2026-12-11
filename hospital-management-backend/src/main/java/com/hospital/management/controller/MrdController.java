package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MrdDtos.*;
import com.hospital.management.security.SecurityUtils;
import com.hospital.management.service.MrdFileService;
import com.hospital.management.service.MrdMasterService;
import com.hospital.management.service.MrdReportService;
import com.hospital.management.service.MrdStatutoryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/mrd")
public class MrdController {

    private final MrdMasterService masterService;
    private final MrdFileService fileService;
    private final MrdStatutoryService statutoryService;
    private final MrdReportService reportService;

    public MrdController(
        MrdMasterService masterService,
        MrdFileService fileService,
        MrdStatutoryService statutoryService,
        MrdReportService reportService
    ) {
        this.masterService = masterService;
        this.fileService = fileService;
        this.statutoryService = statutoryService;
        this.reportService = reportService;
    }

    // ---- Dashboard & Reports ----

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_CODING', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public MrdDashboardResponse getDashboard(@RequestParam(defaultValue = "ALL") String patientSource) {
        return reportService.getDashboard(SecurityUtils.resolveReportSource(patientSource));
    }

    @GetMapping("/reports/analytics")
    @PreAuthorize("hasAnyAuthority('MRD_REPORTS', 'MRD_VIEW')")
    public MrdAnalyticsResponse getAnalytics(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "ALL") String patientSource
    ) {
        return reportService.getAnalytics(fromDate, toDate, SecurityUtils.resolveReportSource(patientSource));
    }

    // ---- Masters ----

    @GetMapping("/racks")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS', 'MRD_REPORTS')")
    public List<RackResponse> listRacks(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listRacks(q, activeOnly);
    }

    @PostMapping("/racks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public RackResponse createRack(@Valid @RequestBody RackRequest req) {
        return masterService.createRack(req);
    }

    @PutMapping("/racks/{id}")
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public RackResponse updateRack(@PathVariable Long id, @Valid @RequestBody RackRequest req) {
        return masterService.updateRack(id, req);
    }

    @PostMapping("/racks/{id}/toggle-status")
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public RackResponse toggleRackStatus(@PathVariable Long id) {
        return masterService.toggleRackStatus(id);
    }

    @GetMapping("/deficiency-templates")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS', 'MRD_REPORTS')")
    public List<DeficiencyTemplateResponse> listTemplates(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return masterService.listTemplates(q, activeOnly);
    }

    @PostMapping("/deficiency-templates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public DeficiencyTemplateResponse createTemplate(@Valid @RequestBody DeficiencyTemplateRequest req) {
        return masterService.createTemplate(req);
    }

    @PutMapping("/deficiency-templates/{id}")
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public DeficiencyTemplateResponse updateTemplate(@PathVariable Long id, @Valid @RequestBody DeficiencyTemplateRequest req) {
        return masterService.updateTemplate(id, req);
    }

    @PostMapping("/deficiency-templates/{id}/toggle-status")
    @PreAuthorize("hasAuthority('MRD_MASTERS')")
    public DeficiencyTemplateResponse toggleTemplateStatus(@PathVariable Long id) {
        return masterService.toggleTemplateStatus(id);
    }

    @GetMapping("/icd-codes")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_CODING', 'MRD_STATUTORY', 'MRD_MASTERS', 'MRD_REPORTS', 'DOCTOR_WORKBENCH', 'OP_CONSULTATION')")
    public List<IcdCodeResponse> searchIcdCodes(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "true") boolean activeOnly,
        @RequestParam(defaultValue = "50") int limit
    ) {
        return masterService.searchIcdCodes(q, category, activeOnly, limit);
    }

    @PostMapping("/icd-codes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('MRD_MASTERS', 'MRD_CODING')")
    public IcdCodeResponse createIcdCode(@Valid @RequestBody IcdCodeRequest req) {
        return masterService.createIcdCode(req);
    }

    @PutMapping("/icd-codes/{id}")
    @PreAuthorize("hasAnyAuthority('MRD_MASTERS', 'MRD_CODING')")
    public IcdCodeResponse updateIcdCode(@PathVariable Long id, @Valid @RequestBody IcdCodeRequest req) {
        return masterService.updateIcdCode(id, req);
    }

    @PostMapping("/icd-codes/{id}/toggle-status")
    @PreAuthorize("hasAnyAuthority('MRD_MASTERS', 'MRD_CODING')")
    public IcdCodeResponse toggleIcdCodeStatus(@PathVariable Long id) {
        return masterService.toggleIcdCodeStatus(id);
    }

    // ---- File Tracking, Deficiencies, Movements, ICD Coding ----

    @GetMapping("/files/pending-ip")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES')")
    public List<PendingReceiptIpResponse> listPendingReceiptIp(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "ALL") String patientSource
    ) {
        return fileService.listPendingReceiptIp(q, SecurityUtils.resolveReportSource(patientSource));
    }

    @GetMapping("/files")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_CODING', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public LabPageResponse<FileRecordResponse> listFiles(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String encounterType,
        @RequestParam(required = false) String movementStatus,
        @RequestParam(defaultValue = "false") boolean mlcOnly,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return fileService.listFiles(
            q, status, encounterType, movementStatus, mlcOnly,
            SecurityUtils.resolveReportSource(patientSource), page, size
        );
    }

    @GetMapping("/files/{id}")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_CODING', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public FileDetailResponse getFileDetail(@PathVariable Long id) {
        return fileService.getFileDetail(id);
    }

    @PostMapping("/files/receive")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public FileRecordResponse receiveFile(@Valid @RequestBody ReceiveFileRequest req) {
        return fileService.receiveFile(req);
    }

    @PutMapping("/files/{id}/location")
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public FileRecordResponse updateFileLocation(
        @PathVariable Long id,
        @Valid @RequestBody UpdateFileLocationRequest req
    ) {
        return fileService.updateFileLocation(id, req);
    }

    @PostMapping("/files/{id}/archive")
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public FileRecordResponse archiveFile(@PathVariable Long id) {
        return fileService.archiveFile(id);
    }

    @PostMapping("/files/{id}/deficiencies/seed-checklist")
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public List<DeficiencyResponse> seedStandardDeficiencies(@PathVariable Long id) {
        return fileService.seedStandardDeficiencies(id);
    }

    @PostMapping("/files/{id}/deficiencies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public DeficiencyResponse addDeficiency(@PathVariable Long id, @Valid @RequestBody DeficiencyRequest req) {
        return fileService.addDeficiency(id, req);
    }

    @PostMapping("/deficiencies/{deficiencyId}/resolve")
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public DeficiencyResponse resolveDeficiency(
        @PathVariable Long deficiencyId,
        @Valid @RequestBody ResolveDeficiencyRequest req
    ) {
        return fileService.resolveDeficiency(deficiencyId, req);
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_FILES', 'MRD_REPORTS')")
    public List<FileMovementResponse> listMovements(@RequestParam(required = false) String status) {
        return fileService.listMovements(status);
    }

    @PostMapping("/files/{id}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public FileMovementResponse checkoutFile(@PathVariable Long id, @Valid @RequestBody FileCheckoutRequest req) {
        return fileService.checkoutFile(id, req);
    }

    @PostMapping("/files/{id}/return")
    @PreAuthorize("hasAuthority('MRD_FILES')")
    public FileMovementResponse returnFile(
        @PathVariable Long id,
        @RequestBody(required = false) FileReturnRequest req
    ) {
        return fileService.returnFile(id, req);
    }

    @PostMapping("/files/{id}/diagnoses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_CODING')")
    public EncounterDiagnosisResponse addDiagnosis(
        @PathVariable Long id,
        @Valid @RequestBody EncounterDiagnosisRequest req
    ) {
        return fileService.addDiagnosis(id, req);
    }

    @PostMapping("/diagnoses/{diagnosisId}/verify")
    @PreAuthorize("hasAuthority('MRD_CODING')")
    public EncounterDiagnosisResponse verifyDiagnosis(@PathVariable Long diagnosisId) {
        return fileService.verifyDiagnosis(diagnosisId);
    }

    @DeleteMapping("/diagnoses/{diagnosisId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('MRD_CODING')")
    public void deleteDiagnosis(@PathVariable Long diagnosisId) {
        fileService.deleteDiagnosis(diagnosisId);
    }

    @PostMapping("/files/{id}/mark-coded")
    @PreAuthorize("hasAuthority('MRD_CODING')")
    public FileRecordResponse markCoded(@PathVariable Long id) {
        return fileService.markCoded(id);
    }

    // ---- Statutory Registers & ROI ----

    @GetMapping("/mlc")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public LabPageResponse<MlcRegisterResponse> listMlc(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return statutoryService.listMlc(q, status, SecurityUtils.resolveReportSource(patientSource), page, size);
    }

    @PostMapping("/mlc")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public MlcRegisterResponse createMlc(@Valid @RequestBody MlcRegisterRequest req) {
        return statutoryService.createMlc(req);
    }

    @PutMapping("/mlc/{id}")
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public MlcRegisterResponse updateMlc(@PathVariable Long id, @Valid @RequestBody MlcRegisterRequest req) {
        return statutoryService.updateMlc(id, req);
    }

    @GetMapping("/births")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public LabPageResponse<BirthRecordResponse> listBirths(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return statutoryService.listBirths(q, SecurityUtils.resolveReportSource(patientSource), page, size);
    }

    @PostMapping("/births")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public BirthRecordResponse createBirth(@Valid @RequestBody BirthRecordRequest req) {
        return statutoryService.createBirth(req);
    }

    @PutMapping("/births/{id}")
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public BirthRecordResponse updateBirth(@PathVariable Long id, @Valid @RequestBody BirthRecordRequest req) {
        return statutoryService.updateBirth(id, req);
    }

    @GetMapping("/deaths")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public LabPageResponse<DeathRecordResponse> listDeaths(
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return statutoryService.listDeaths(q, SecurityUtils.resolveReportSource(patientSource), page, size);
    }

    @PostMapping("/deaths")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public DeathRecordResponse createDeath(@Valid @RequestBody DeathRecordRequest req) {
        return statutoryService.createDeath(req);
    }

    @PutMapping("/deaths/{id}")
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public DeathRecordResponse updateDeath(@PathVariable Long id, @Valid @RequestBody DeathRecordRequest req) {
        return statutoryService.updateDeath(id, req);
    }

    @GetMapping("/release-requests")
    @PreAuthorize("hasAnyAuthority('MRD_VIEW', 'MRD_STATUTORY', 'MRD_REPORTS')")
    public LabPageResponse<ReleaseRequestResponse> listReleaseRequests(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "ALL") String patientSource,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return statutoryService.listReleaseRequests(q, status, SecurityUtils.resolveReportSource(patientSource), page, size);
    }

    @PostMapping("/release-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public ReleaseRequestResponse createReleaseRequest(@Valid @RequestBody ReleaseRequestCreate req) {
        return statutoryService.createReleaseRequest(req);
    }

    @PatchMapping("/release-requests/{id}/status")
    @PreAuthorize("hasAuthority('MRD_STATUTORY')")
    public ReleaseRequestResponse updateReleaseRequestStatus(
        @PathVariable Long id,
        @Valid @RequestBody ReleaseRequestUpdate req
    ) {
        return statutoryService.updateReleaseRequestStatus(id, req);
    }
}
