package com.example.bookingsystem.resource.controllers.auth;

import com.example.bookingsystem.resource.dtos.auth.LoginRequestDTO;
import com.example.bookingsystem.resource.dtos.auth.UserResponseDTO;
import com.example.bookingsystem.resource.dtos.registration.RegisterRequestDTO;
import com.example.bookingsystem.resource.services.auth.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO register(@Valid @RequestBody RegisterRequestDTO request) {
        return service.register(request);
    }

    @PostMapping("/login")
    public UserResponseDTO login(@Valid @RequestBody LoginRequestDTO request) {
        return service.login(request);
    }
}