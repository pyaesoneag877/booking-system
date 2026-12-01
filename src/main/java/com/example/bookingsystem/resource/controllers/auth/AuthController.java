package com.example.bookingsystem.resource.controllers.auth;

import com.example.bookingsystem.resource.dtos.auth.AuthResponse;
import com.example.bookingsystem.resource.dtos.auth.ChangePasswordRequestDTO;
import com.example.bookingsystem.resource.dtos.auth.LoginRequestDTO;
import com.example.bookingsystem.resource.dtos.auth.UserResponseDTO;
import com.example.bookingsystem.resource.dtos.registration.RegisterRequestDTO;
import com.example.bookingsystem.resource.services.auth.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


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
    public AuthResponse login(@Valid @RequestBody LoginRequestDTO request) {
        return service.login(request);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequestDTO request) {
        service.changePassword(request);
    }

    @GetMapping("/me")
    public UserResponseDTO me() {
        return service.me();
    }
}