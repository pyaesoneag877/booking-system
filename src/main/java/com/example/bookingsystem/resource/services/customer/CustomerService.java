package com.example.bookingsystem.resource.services.customer;

import com.example.bookingsystem.common.exception.ConflictException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.customer.CustomerRequestDTO;
import com.example.bookingsystem.resource.dtos.customer.CustomerResponseDTO;
import com.example.bookingsystem.resource.entities.customer.Customer;
import com.example.bookingsystem.resource.repositories.customer.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private static final Long DEFAULT_ORGANIZATION_ID = 1L;

    private final CustomerRepository repository;

    @Transactional
    public CustomerResponseDTO create(CustomerRequestDTO request) {
        String email = normalize(request.email());
        if(repository.existsByOrganizationIdAndEmail(DEFAULT_ORGANIZATION_ID, email)){
            throw new ConflictException("A customer with this email already exists");
        }
        Customer customer = new Customer();
        customer.setOrganizationId(DEFAULT_ORGANIZATION_ID);
        apply(customer, request, email);
        return CustomerResponseDTO.from(repository.save(customer));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> findAll(){
        return repository.findByOrganizationIdOrderByFullNameAsc(DEFAULT_ORGANIZATION_ID)
                .stream().map(CustomerResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO findById(Long id){
        return CustomerResponseDTO.from(getOrThrow(id));
    }
    @Transactional
    public CustomerResponseDTO update(Long id, CustomerRequestDTO request) {
        Customer customer = getOrThrow(id);
        String email = normalize(request.email());
        if (repository.existsByOrganizationIdAndEmailAndIdNot(DEFAULT_ORGANIZATION_ID, email, id)) {
            throw new ConflictException("A customer with this email already exists");
        }
        apply(customer, request, email);
        return CustomerResponseDTO.from(customer);
    }

    private Customer getOrThrow(Long id){
        return repository.findByIdAndOrganizationId(id, DEFAULT_ORGANIZATION_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Customer " + id + " not found"));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private void apply(Customer customer, CustomerRequestDTO request, String email){
        customer.setFullName(request.fullName().trim());
        customer.setEmail(email);
        customer.setPhone(request.phone());
    }

}
