package com.example.bookingsystem.resource.dtos.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @NotBlank(message = "email is required")
        String email,

        @NotBlank(message = "password is required")
        String password
){
}
