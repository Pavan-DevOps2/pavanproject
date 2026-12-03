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
        NormalizedAddress norm = normalizeAndCanonicalize(request, repository.findByPmrnIsNullOrderByIdDesc());
        validateAtLeastOneField(norm);
        ensureNoDuplicate(norm, null);
        Address addr = new Address();
        applyNormalized(addr, norm);
        addr.setActive(request.active() == null || request.active());
        return AddressResponse.from(repository.save(addr));
    }

    @Transactional
    public synchronized AddressResponse update(Long id, AddressRequest request) {
        Address addr = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
        NormalizedAddress norm = normalizeAndCanonicalize(request, repository.findByPmrnIsNullOrderByIdDesc());
        validateAtLeastOneField(norm);
        if (addr.getPmrn() == null) {
            ensureNoDuplicate(norm, id);
        }
        applyNormalized(addr, norm);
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

    private record NormalizedAddress(
        String addressLine,
        String locality,
        String village,
        String mandal,
        String district,
        String state,
        String country,
        String pin,
        String mobileNumber
    ) {}

    private NormalizedAddress normalizeAndCanonicalize(AddressRequest r, List<Address> existingMasters) {
        String country = canonicalizeLevel(clean(r.country()), existingMasters, null, null, null, null);
        String state = canonicalizeLevel(clean(r.state()), existingMasters, country, null, null, null);
        String district = canonicalizeLevel(clean(r.district()), existingMasters, country, state, null, null);
        String mandal = canonicalizeLevel(clean(r.mandal()), existingMasters, country, state, district, null);
        String village = canonicalizeLevel(clean(r.village()), existingMasters, country, state, district, mandal);
        String locality = clean(r.locality());
        if (locality != null) {
            for (Address m : existingMasters) {
                if (same(m.getCountry(), country)
                    && same(m.getState(), state)
                    && same(m.getDistrict(), district)
                    && same(m.getMandal(), mandal)
                    && same(m.getVillage(), village)
                    && m.getLocality() != null
                    && m.getLocality().equalsIgnoreCase(locality)) {
                    locality = m.getLocality();
                    break;
                }
            }
        }
        return new NormalizedAddress(
            clean(r.addressLine()),
            locality,
            village,
            mandal,
            district,
            state,
            country,
            clean(r.pin()),
            clean(r.mobileNumber())
        );
    }

    private String canonicalizeLevel(
        String value,
        List<Address> existingMasters,
        String countryFilter,
        String stateFilter,
        String districtFilter,
        String mandalFilter
    ) {
        if (value == null) return null;
        for (Address m : existingMasters) {
            if (countryFilter != null && !same(m.getCountry(), countryFilter)) continue;
            if (stateFilter != null && !same(m.getState(), stateFilter)) continue;
            if (districtFilter != null && !same(m.getDistrict(), districtFilter)) continue;
            if (mandalFilter != null && !same(m.getMandal(), mandalFilter)) continue;

            String candidate;
            if (countryFilter == null) candidate = m.getCountry();
            else if (stateFilter == null) candidate = m.getState();
            else if (districtFilter == null) candidate = m.getDistrict();
            else if (mandalFilter == null) candidate = m.getMandal();
            else candidate = m.getVillage();

            if (candidate != null && candidate.equalsIgnoreCase(value)) {
                return candidate;
            }
        }
        return value;
    }

    private void ensureNoDuplicate(NormalizedAddress norm, Long excludeId) {
        List<Address> masters = repository.findByPmrnIsNullOrderByIdDesc();
        boolean exists = masters.stream().anyMatch(m ->
            (excludeId == null || !excludeId.equals(m.getId()))
                && same(m.getCountry(), norm.country())
                && same(m.getState(), norm.state())
                && same(m.getDistrict(), norm.district())
                && same(m.getMandal(), norm.mandal())
                && same(m.getVillage(), norm.village())
                && same(m.getLocality(), norm.locality())
                && same(m.getPin(), norm.pin())
        );
        if (exists) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This address combination already exists in Address Master"
            );
        }
    }

    private void validateAtLeastOneField(NormalizedAddress r) {
        if (r.locality() == null
            && r.village() == null
            && r.mandal() == null
            && r.district() == null
            && r.pin() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Enter at least one of Locality, Village, Mandal, District, or Pin"
            );
        }
    }

    private void applyNormalized(Address addr, NormalizedAddress r) {
        addr.setAddressLine(r.addressLine());
        addr.setLocality(r.locality());
        addr.setVillage(r.village());
        addr.setMandal(r.mandal());
        addr.setDistrict(r.district());
        addr.setState(r.state());
        addr.setCountry(r.country());
        addr.setPin(r.pin());
        addr.setMobileNumber(r.mobileNumber());
    }

    private boolean same(String a, String b) {
        String ca = clean(a);
        String cb = clean(b);
        if (ca == null && cb == null) return true;
        if (ca == null || cb == null) return false;
        return ca.equalsIgnoreCase(cb);
    }

    private String clean(String val) {
        if (val == null) return null;
        String collapsed = val.trim().replaceAll("\\s+", " ");
        return collapsed.isEmpty() ? null : collapsed;
    }
}
