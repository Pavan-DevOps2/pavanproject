package com.hospital.management.controller;

import com.hospital.management.dto.IpDietMealLogResponse;
import com.hospital.management.dto.IpDietOrderRequest;
import com.hospital.management.dto.IpDietOrderResponse;
import com.hospital.management.dto.IpRoundRequest;
import com.hospital.management.dto.IpRoundResponse;
import com.hospital.management.dto.IpServiceOrderRequest;
import com.hospital.management.dto.IpServiceOrderResponse;
import com.hospital.management.service.IpClinicalService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ip")
public class IpClinicalController {

    private final IpClinicalService clinicalService;

    public IpClinicalController(IpClinicalService clinicalService) {
        this.clinicalService = clinicalService;
    }

    // ---- Daily Rounds ----

    @GetMapping("/rounds")
    @PreAuthorize("hasAnyAuthority('IP_ROUNDS', 'IP_ADMIT', 'IP_VIEW', 'NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH')")
    public List<IpRoundResponse> listRounds(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName
    ) {
        return clinicalService.listRounds(ipid, wardName);
    }

    @PostMapping("/rounds")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('IP_ROUNDS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS')")
    public IpRoundResponse createRound(@Valid @RequestBody IpRoundRequest request) {
        return clinicalService.createRound(request);
    }

    // ---- Diet & Meal Management ----

    @GetMapping("/diet-orders")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'IP_ADMIT', 'IP_VIEW', 'NURSING_VIEW', 'NURSING_CARE', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS')")
    public List<IpDietOrderResponse> listDietOrders(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return clinicalService.listDietOrders(ipid, wardName, status);
    }

    @PostMapping("/diet-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'DOCTOR_ORDERS')")
    public IpDietOrderResponse createDietOrder(@Valid @RequestBody IpDietOrderRequest request) {
        return clinicalService.createDietOrder(request);
    }

    @PatchMapping("/diet-orders/{id}/status")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'DOCTOR_ORDERS')")
    public IpDietOrderResponse updateDietOrderStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return clinicalService.updateDietOrderStatus(id, body.get("status"));
    }

    @GetMapping("/diet-orders/meals")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'NURSING_VIEW', 'NURSING_CARE')")
    public List<IpDietMealLogResponse> listWardMeals(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate mealDate,
        @RequestParam(defaultValue = "LUNCH") String mealSlot,
        @RequestParam(required = false) String wardName
    ) {
        return clinicalService.generateOrListWardMeals(mealDate, mealSlot, wardName);
    }

    @PatchMapping("/diet-orders/meals/{mealId}/status")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'NURSING_CARE')")
    public IpDietMealLogResponse updateMealStatus(
        @PathVariable Long mealId,
        @RequestBody Map<String, String> body
    ) {
        return clinicalService.updateMealStatus(
            mealId,
            body.get("status"),
            body.get("notes"),
            body.get("intakePercent"),
            body.get("toleranceNotes")
        );
    }

    // ---- Ward Service Orders ----

    @GetMapping("/service-orders")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'IP_ADMIT', 'IP_VIEW', 'NURSING_VIEW', 'NURSING_CARE', 'BILLING_IP', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS')")
    public List<IpServiceOrderResponse> listServiceOrders(
        @RequestParam(required = false) String ipid,
        @RequestParam(required = false) String wardName,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return clinicalService.listServiceOrders(ipid, wardName, status);
    }

    @PostMapping("/service-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'NURSING_CARE', 'DOCTOR_ORDERS')")
    public IpServiceOrderResponse createServiceOrder(@Valid @RequestBody IpServiceOrderRequest request) {
        return clinicalService.createServiceOrder(request);
    }

    @PatchMapping("/service-orders/{id}/status")
    @PreAuthorize("hasAnyAuthority('IP_DIET_SERVICES', 'NURSING_CARE')")
    public IpServiceOrderResponse updateServiceOrderStatus(
        @PathVariable Long id,
        @RequestBody Map<String, String> body
    ) {
        return clinicalService.updateServiceOrderStatus(id, body.get("status"));
    }
}
