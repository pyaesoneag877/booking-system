package com.example.bookingsystem.resource.services.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.example.bookingsystem.common.exception.UnauthorizedException;

@Component
public class CurrentUser {

    public Long userId() {
        return Long.valueOf(jwt().getSubject());
    }

    public Long organizationId() {
        Object organization = jwt().getClaim("org");
        if (organization instanceof Number number) {
            return number.longValue();
        }
        throw new UnauthorizedException("Token has no organization");
    }

    private Jwt jwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token) {
            return token.getToken();
        }
        throw new UnauthorizedException("Not authenticated");
    }
}