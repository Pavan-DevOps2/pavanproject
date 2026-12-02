package com.hospital.management.controller;

import com.hospital.management.dto.LabOrderCreateRequest;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.LabResultEntryRequest;
import com.hospital.management.dto.LabVerifyTestRequest;
import com.hospital.management.service.LabOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lab/orders")
@CrossOrigin(origins = "http://localhost:5173")
public class LabOrderController {
    private final LabOrderService service;

    public LabOrderController(LabOrderService service) {
        this.service = service;
    }

    @GetMapping
    public LabPageResponse<LabOrderResponse> list(
        @RequestParam(defaultValue = "OP") String encounterType,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String billingStatus,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        return service.listByEncounter(encounterType, search, status, priority, billingStatus, page, size);
    }

    @GetMapping("/{id}")
    public LabOrderResponse getOrder(@PathVariable Long id) {
        return service.getOrder(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LabOrderResponse createOrder(@Valid @RequestBody LabOrderCreateRequest request) {
        return service.createOrder(request);
    }

    @PostMapping("/tests/{orderTestId}/collect")
    public LabOrderResponse collectSample(@PathVariable Long orderTestId) {
        return service.collectSample(orderTestId);
    }

    @PostMapping("/tests/{orderTestId}/results")
    public LabOrderResponse enterResults(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabResultEntryRequest request
    ) {
        return service.enterResults(orderTestId, request);
    }

    @PostMapping("/tests/{orderTestId}/verify")
    public LabOrderResponse verifyTest(
        @PathVariable Long orderTestId,
        @Valid @RequestBody LabVerifyTestRequest request
    ) {
        return service.verifyTest(orderTestId, request);
    }
}
