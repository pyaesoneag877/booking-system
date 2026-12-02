package com.example.bookingsystem.resource.repositories.customer;

import com.example.bookingsystem.resource.entities.customer.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findByOrganizationIdOrderByFullNameAsc(Long organizationId);
    Optional<Customer> findByIdAndOrganizationId(Long id, Long organizationId);
    boolean existsByOrganizationIdAndEmail(Long organizationId, String email);
    Optional<Customer> findByOrganizationIdAndEmail(Long organizationId, String email);
    boolean existsByOrganizationIdAndEmailAndIdNot(Long organizationId, String email, Long id);
}
