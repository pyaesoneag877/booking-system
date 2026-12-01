package com.example.bookingsystem.resource.services.staff;

import com.example.bookingsystem.common.exception.BadRequestException;
import com.example.bookingsystem.common.exception.ConflictException;
import com.example.bookingsystem.common.exception.ResourceNotFoundException;
import com.example.bookingsystem.resource.dtos.staff.StaffCreateRequestDTO;
import com.example.bookingsystem.resource.dtos.staff.StaffResponseDTO;
import com.example.bookingsystem.resource.entities.user.AppUser;
import com.example.bookingsystem.resource.enums.UserRole;
import com.example.bookingsystem.resource.repositories.user.UserRepository;
import com.example.bookingsystem.resource.services.auth.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    @Transactional
    public StaffResponseDTO create(StaffCreateRequestDTO request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("This email is already registered");
        }
        AppUser user = new AppUser();
        user.setOrganizationId(currentUser.organizationId());
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.STAFF);
        user.setEnabled(true);
        return StaffResponseDTO.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<StaffResponseDTO> findAll() {
        return userRepository.findByOrganizationIdOrderByFullNameAsc(currentUser.organizationId())
                .stream().map(StaffResponseDTO::from).toList();
    }

    @Transactional
    public StaffResponseDTO setEnabled(Long id, boolean enabled) {
        AppUser user = userRepository.findByIdAndOrganizationId(id, currentUser.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found"));
        if (user.getRole() != UserRole.STAFF) {
            throw new BadRequestException("Only STAFF accounts can be enabled or disabled here");
        }
        user.setEnabled(enabled);
        return StaffResponseDTO.from(user);
    }
}
