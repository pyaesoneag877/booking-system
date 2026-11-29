package com.example.bookingsystem.resource.dtos.customer;

import com.example.bookingsystem.resource.entities.customer.Customer;

import java.time.Instant;

public record CustomerResponseDTO(
        Long id,
        String fullName,
        String email,
        String phone,
        Instant createdAt
) {
    public static CustomerResponseDTO from (Customer customer){
        return new CustomerResponseDTO(
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getCreatedAt()
        );
    }
}
