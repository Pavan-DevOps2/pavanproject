package com.hospital.management.dto;

public record OldRegistrationResponse(
    ConsultationResponse consultation,
    PatientResponse patient
) {}
