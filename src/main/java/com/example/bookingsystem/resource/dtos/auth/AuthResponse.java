package com.example.bookingsystem.resource.dtos.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserResponseDTO user
) {
}
