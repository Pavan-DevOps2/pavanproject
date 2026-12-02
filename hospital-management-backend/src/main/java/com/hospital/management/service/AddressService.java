package com.hospital.management.service;

import com.hospital.management.dto.AddressRequest;
import com.hospital.management.dto.AddressResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.repository.AddressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AddressService {
    private final AddressRepository repository;

    public AddressService(AddressRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(boolean includeInactive, boolean masterOnly) {
        List<Address> rows;
        if (masterOnly) {
            rows = includeInactive
                ? repository.findByPmrnIsNullOrderByIdDesc()
                : repository.findByPmrnIsNullAndActiveTrueOrderByLocalityAscVillageAsc();
        } else {
            rows = repository.findAllByOrderByIdDesc();
        }
        return rows.stream().map(AddressResponse::from).toList();
    }

    @Transactional
    public synchronized AddressResponse create(AddressRequest request) {
        validateAtLeastOneField(request);
        Address addr = new Address();
        applyFields(addr, request);
        addr.setActive(request.active() == null || request.active());
        return AddressResponse.from(repository.save(addr));
    }

    @Transactional
    public synchronized AddressResponse update(Long id, AddressRequest request) {
        Address addr = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        validateAtLeastOneField(request);
        applyFields(addr, request);
        if (request.active() != null) {
            addr.setActive(request.active());
        }
        return AddressResponse.from(repository.save(addr));
    }

    @Transactional
    public synchronized AddressResponse toggleStatus(Long id) {
        Address addr = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        addr.setActive(!addr.isActive());
        return AddressResponse.from(repository.save(addr));
    }

    private void validateAtLeastOneField(AddressRequest r) {
        if (trimToNull(r.locality()) == null
            && trimToNull(r.village()) == null
            && trimToNull(r.mandal()) == null
            && trimToNull(r.district()) == null
            && trimToNull(r.pin()) == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter at least one of Locality, Village, Mandal, District, or Pin"
            );
        }
    }

    private void applyFields(Address addr, AddressRequest r) {
        addr.setAddressLine(trimToNull(r.addressLine()));
        addr.setLocality(trimToNull(r.locality()));
        addr.setVillage(trimToNull(r.village()));
        addr.setMandal(trimToNull(r.mandal()));
        addr.setDistrict(trimToNull(r.district()));
        addr.setState(trimToNull(r.state()));
        addr.setCountry(trimToNull(r.country()));
        addr.setPin(trimToNull(r.pin()));
        addr.setMobileNumber(trimToNull(r.mobileNumber()));
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
