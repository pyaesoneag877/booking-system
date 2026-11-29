package com.example.bookingsystem.resource.domain;

import com.example.bookingsystem.resource.entities.booking.Booking;
import com.example.bookingsystem.resource.enums.BookingStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class BookingSpecifications {
    private BookingSpecifications() {
    }

    public static Specification<Booking> search(Long organizationId, Long resourceId, Long customerId,
                                                BookingStatus status, Instant from, Instant to) {
        Specification<Booking> spec =
                (root, query, cb) -> cb.equal(root.get("organizationId"), organizationId);

        if (resourceId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("resourceId"), resourceId));
        }
        if (customerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("customerId"), customerId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (from != null) {
            // bookings that end after "from"
            spec = spec.and((root, query, cb) -> cb.greaterThan(root.<Instant>get("endTime"), from));
        }
        if (to != null) {
            // bookings that start before "to"
            spec = spec.and((root, query, cb) -> cb.lessThan(root.<Instant>get("startTime"), to));
        }
        return spec;
    }
}
