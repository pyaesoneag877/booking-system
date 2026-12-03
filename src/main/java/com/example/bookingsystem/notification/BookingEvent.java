package com.example.bookingsystem.notification;

import com.example.bookingsystem.resource.enums.notification.BookingEventType;

public record BookingEvent(Long bookingId, BookingEventType type) {
}