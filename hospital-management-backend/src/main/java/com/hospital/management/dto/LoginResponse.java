package com.hospital.management.dto;

public record LoginResponse(
    String token,
    AuthUserResponse user
) {}
