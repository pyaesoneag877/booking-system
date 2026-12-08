package com.example.bookingsystem.resource.enums;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    COMPLETED,
    NO_SHOW;

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == COMPLETED || target == NO_SHOW || target == CANCELLED;
            case CANCELLED, COMPLETED, NO_SHOW -> false;
        };
    }

    public boolean isOpen(){
        return this == PENDING || this == CONFIRMED;
    }
}
