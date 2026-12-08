package com.example.bookingsystem.ratelimit;

import java.io.IOException;
import java.time.Duration;
import java.util.regex.Pattern;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final Pattern PUBLIC_BOOKING =
            Pattern.compile("^/api/public/[^/]+/bookings(/[^/]+/cancel)?$");

    private final RateLimiter limiter;
    private final RateLimitProperties properties;

    public RateLimitFilter(RateLimiter limiter, RateLimitProperties properties) {
        this.limiter = limiter;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!properties.isEnabled() || !path.startsWith("/api/")) {
            chain.doFilter(request, response);
            return;
        }

        String ip = request.getRemoteAddr();
        boolean post = "POST".equals(request.getMethod());

        if (post && path.equals("/api/auth/login")
                && rejected(response, "login", ip, properties.getLoginLimit(), Duration.ofMinutes(1))) {
            return;
        }
        if (post && path.equals("/api/auth/register")
                && rejected(response, "register", ip, properties.getRegisterLimit(), Duration.ofHours(1))) {
            return;
        }
        if (post && PUBLIC_BOOKING.matcher(path).matches()
                && rejected(response, "public-booking", ip, properties.getPublicBookingLimit(),
                Duration.ofMinutes(10))) {
            return;
        }
        if (rejected(response, "general", ip, properties.getGeneralLimit(), Duration.ofMinutes(1))) {
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean rejected(HttpServletResponse response, String group, String ip,
                             int limit, Duration window) throws IOException {
        RateLimiter.Decision decision = limiter.check(group + ":" + ip, limit, window);
        if (decision.allowed()) {
            return false;
        }
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"title":"Too many requests","status":429,"detail":"Too many attempts. Please try again in %d seconds."}"""
                .formatted(decision.retryAfterSeconds()));
        return true;
    }
}