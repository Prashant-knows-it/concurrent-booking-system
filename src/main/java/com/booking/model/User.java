package com.booking.model;

/**
 * Immutable record representing a user who can book tickets.
 * 
 * @param id   Unique identifier for the user
 * @param name Display name of the user
 */
public record User(
        String id,
        String name) {
    /**
     * Compact constructor with validation.
     */
    public User {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be null or blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be null or blank");
        }
    }

    @Override
    public String toString() {
        return String.format("User[%s: %s]", id, name);
    }
}
