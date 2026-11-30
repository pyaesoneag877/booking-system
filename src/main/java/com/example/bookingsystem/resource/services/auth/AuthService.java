package com.example.bookingsystem.resource.services.auth;

import com.example.bookingsystem.common.exception.ConflictException;
import com.example.bookingsystem.common.exception.UnauthorizedException;
import com.example.bookingsystem.resource.dtos.auth.LoginRequestDTO;
import com.example.bookingsystem.resource.dtos.auth.UserResponseDTO;
import com.example.bookingsystem.resource.dtos.registration.RegisterRequestDTO;
import com.example.bookingsystem.resource.entities.tenant.Organization;
import com.example.bookingsystem.resource.entities.user.AppUser;
import com.example.bookingsystem.resource.enums.UserRole;
import com.example.bookingsystem.resource.repositories.tenant.OrganizationRepository;
import com.example.bookingsystem.resource.repositories.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponseDTO register(RegisterRequestDTO request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("This email is already registered");
        }

        Organization organization = new Organization();
        organization.setName(request.organizationName().trim());
        organization.setSlug(uniqueSlug(request.organizationName()));
        organizationRepository.save(organization);

        AppUser user = new AppUser();
        user.setOrganizationId(organization.getId());
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.OWNER);
        user.setEnabled(true);

        return UserResponseDTO.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponseDTO login(LoginRequestDTO request) {
        AppUser user = userRepository.findByEmail(normalize(request.email()))
                .filter(AppUser::isEnabled)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return UserResponseDTO.from(user);
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private String uniqueSlug(String name) {
        String base = name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.length() > 80) {
            base = base.substring(0, 80).replaceAll("-+$", "");
        }
        if (base.isEmpty()) {
            base = "org";
        }
        String slug = base;
        int counter = 2;
        while (organizationRepository.existsBySlug(slug)) {
            slug = base + "-" + counter++;
        }
        return slug;
    }
}
