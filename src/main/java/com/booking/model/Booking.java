package com.booking.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable record representing a confirmed booking.
 * 
 * @param bookingId Unique identifier for this booking
 * @param ticket    The booked ticket
 * @param user      The user who made the booking
 * @param bookedAt  Timestamp when the booking was confirmed
 */
public record Booking(
        String bookingId,
        Ticket ticket,
        User user,
        Instant bookedAt) {
    /**
     * Compact constructor with validation.
     */
    public Booking {
        if (bookingId == null || bookingId.isBlank()) {
            throw new IllegalArgumentException("Booking ID cannot be null or blank");
        }
        if (ticket == null) {
            throw new IllegalArgumentException("Ticket cannot be null");
        }
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }
        if (bookedAt == null) {
            bookedAt = Instant.now();
        }
    }

    /**
     * Factory method to create a new booking with auto-generated ID.
     */
    public static Booking create(Ticket ticket, User user) {
        return new Booking(
                "BKG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                ticket,
                user,
                Instant.now());
    }

    @Override
    public String toString() {
        return String.format("Booking[%s - %s booked %s at %s]",
                bookingId, user.name(), ticket.seatNumber(), bookedAt);
    }
}
