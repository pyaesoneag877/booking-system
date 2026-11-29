package com.example.bookingsystem.resource.controllers.customer;

import com.example.bookingsystem.resource.dtos.customer.CustomerRequestDTO;
import com.example.bookingsystem.resource.dtos.customer.CustomerResponseDTO;
import com.example.bookingsystem.resource.services.customer.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor

public class CustomerController {
    private final CustomerService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponseDTO create(@Valid @RequestBody CustomerRequestDTO requestDTO){
        return service.create(requestDTO);
    }

    @GetMapping
    public List<CustomerResponseDTO> findAll(){
        return service.findAll();
    }

    @GetMapping("/{id}")
    public CustomerResponseDTO findById(@PathVariable("id") Long id){
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public CustomerResponseDTO update(@PathVariable("id") Long id,
                                      @Valid @RequestBody CustomerRequestDTO requestDTO){
        return service.update(id, requestDTO);
    }

}
