package com.booking.model;

import java.math.BigDecimal;

/**
 * Immutable record representing a ticket that can be booked.
 * 
 * @param id Unique identifier for the ticket
 * @param eventName Name of the event
 * @param seatNumber Seat number or identifier
 * @param price Price of the ticket
 */
public record Ticket(
    String id,
    String eventName,
    String seatNumber,
    BigDecimal price
) {
    /**
     * Compact constructor with validation.
     */
    public Ticket {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Ticket ID cannot be null or blank");
        }
        if (eventName == null || eventName.isBlank()) {
            throw new IllegalArgumentException("Event name cannot be null or blank");
        }
        if (seatNumber == null || seatNumber.isBlank()) {
            throw new IllegalArgumentException("Seat number cannot be null or blank");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price cannot be null or negative");
        }
    }

    /**
     * Convenience constructor with double price.
     */
    public Ticket(String id, String eventName, String seatNumber, double price) {
        this(id, eventName, seatNumber, BigDecimal.valueOf(price));
    }

    @Override
    public String toString() {
        return String.format("Ticket[%s - %s, Seat: %s, ₹%.2f]", 
            id, eventName, seatNumber, price);
    }
}
