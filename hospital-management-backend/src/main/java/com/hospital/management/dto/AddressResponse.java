package com.hospital.management.dto;

import com.hospital.management.entity.Address;

public record AddressResponse(
    Long id,
    String pmrn,
    String addressLine,
    String locality,
    String village,
    String mandal,
    String district,
    String state,
    String country,
    String pin,
    String mobileNumber,
    boolean active
) {
    public static AddressResponse from(Address a) {
        return new AddressResponse(
            a.getId(),
            a.getPmrn(),
            a.getAddressLine(),
            a.getLocality(),
            a.getVillage(),
            a.getMandal(),
            a.getDistrict(),
            a.getState(),
            a.getCountry(),
            a.getPin(),
            a.getMobileNumber(),
            a.isActive()
        );
    }
}
