package com.hospital.management.controller;

import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.ServiceCategoryResponse;
import com.hospital.management.dto.ServiceMasterRequest;
import com.hospital.management.dto.ServiceMasterResponse;
import com.hospital.management.service.ServiceMasterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/billing/services")
public class ServiceMasterController {
    private final ServiceMasterService service;

    public ServiceMasterController(ServiceMasterService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public List<ServiceCategoryResponse> categories() {
        return service.listCategories();
    }

    @GetMapping("/fee-types")
    public List<String> feeTypes() {
        return service.listFeeTypes();
    }

    @GetMapping
    public LabPageResponse<ServiceMasterResponse> list(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) String feeType,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listServices(search, categoryId, feeType, active, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('BILLING_TARIFF')")
    public ServiceMasterResponse create(@Valid @RequestBody ServiceMasterRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BILLING_TARIFF')")
    public ServiceMasterResponse update(
        @PathVariable Long id,
        @Valid @RequestBody ServiceMasterRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('BILLING_TARIFF')")
    public ServiceMasterResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }

    @PostMapping("/sync-lab-tests")
    @PreAuthorize("hasAuthority('BILLING_TARIFF')")
    public Map<String, Integer> syncLabTests() {
        return Map.of("created", service.syncLabTestsToServices());
    }
}
