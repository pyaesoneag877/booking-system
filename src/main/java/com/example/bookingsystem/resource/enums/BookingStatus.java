package com.example.bookingsystem.resource.enums;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    COMPLETED;

    public boolean canTransitionTo(BookingStatus target){
        return switch (this){
            case PENDING -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == COMPLETED || target == CANCELLED;
            case CANCELLED, COMPLETED ->  false;
        };
    }

    public boolean isOpen(){
        return this == PENDING || this == CONFIRMED;
    }
}
