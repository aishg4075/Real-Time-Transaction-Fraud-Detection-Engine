package com.frauddetect.dto;

public record LoginResponse(
    String token,
    String username,
    String role,
    String displayName
) {}
