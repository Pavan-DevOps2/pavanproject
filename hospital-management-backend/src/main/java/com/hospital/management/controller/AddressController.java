package com.hospital.management.controller;

import com.hospital.management.dto.AddressRequest;
import com.hospital.management.dto.AddressResponse;
import com.hospital.management.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@CrossOrigin(origins = "http://localhost:5173")
public class AddressController {
    private final AddressService service;

    public AddressController(AddressService service) {
        this.service = service;
    }

    @GetMapping
    public List<AddressResponse> list(
        @RequestParam(defaultValue = "false") boolean includeInactive,
        @RequestParam(defaultValue = "true") boolean masterOnly
    ) {
        return service.list(includeInactive, masterOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public AddressResponse create(@Valid @RequestBody AddressRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public AddressResponse update(
        @PathVariable Long id,
        @Valid @RequestBody AddressRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN_MASTER')")
    public AddressResponse toggleStatus(@PathVariable Long id) {
        return service.toggleStatus(id);
    }
}
