package com.booking.model;

import java.time.Instant;

/**
 * Sealed interface representing the result of a booking attempt.
 * Uses Java 21 sealed types for exhaustive pattern matching.
 */
public sealed interface BookingResult permits BookingResult.Success, BookingResult.Failure {

    /**
     * Indicates whether the booking was successful.
     * 
     * @return true if booking succeeded, false otherwise
     */
    boolean isSuccess();

    /**
     * Returns the ticket ID that was being booked.
     * 
     * @return the ticket identifier
     */
    String ticketId();

    /**
     * Returns the user ID who attempted the booking.
     * 
     * @return the user identifier
     */
    String userId();

    /**
     * Successful booking result.
     * 
     * @param booking  The confirmed booking details
     * @param ticketId The ID of the booked ticket
     * @param userId   The ID of the user who booked
     * @param message  Success message
     */
    record Success(
            Booking booking,
            String ticketId,
            String userId,
            String message) implements BookingResult {

        public Success(Booking booking) {
            this(
                    booking,
                    booking.ticket().id(),
                    booking.user().id(),
                    "Booking confirmed successfully!");
        }

        @Override
        public boolean isSuccess() {
            return true;
        }
    }

    /**
     * Failed booking result.
     * 
     * @param ticketId        The ID of the ticket that couldn't be booked
     * @param userId          The ID of the user who attempted booking
     * @param reason          Human-readable reason for failure
     * @param failedAt        Timestamp of the failed attempt
     * @param currentHolderId ID of the user who currently holds the ticket (if
     *                        applicable)
     */
    record Failure(
            String ticketId,
            String userId,
            String reason,
            Instant failedAt,
            String currentHolderId) implements BookingResult {

        /**
         * Convenience constructor without holder info.
         */
        public Failure(String ticketId, String userId, String reason) {
            this(ticketId, userId, reason, Instant.now(), null);
        }

        @Override
        public boolean isSuccess() {
            return false;
        }
    }
}
