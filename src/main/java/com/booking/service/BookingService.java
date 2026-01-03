package com.booking.service;

import com.booking.model.*;
import com.booking.repository.TicketRepository;
import com.concurrent.lock.InMemoryResourceLock;
import com.concurrent.lock.LockResult;
import com.concurrent.lock.ResourceLock;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service handling all booking operations with concurrency control.
 * Uses the decoupled ResourceLock for thread-safe ticket locking.
 * 
 * <p>
 * This service ensures that when multiple users try to book the same ticket
 * simultaneously (even at the same millisecond), exactly ONE will succeed.
 * </p>
 */
public class BookingService {

    private static final long DEFAULT_LOCK_DURATION_MS = 30_000; // 30 seconds

    private final TicketRepository ticketRepository;
    private final ResourceLock resourceLock;
    private final ConcurrentHashMap<String, Booking> confirmedBookings = new ConcurrentHashMap<>();
    private final List<BookingResult> bookingHistory = Collections.synchronizedList(new ArrayList<>());

    /**
     * Creates a BookingService with default in-memory lock.
     */
    public BookingService(TicketRepository ticketRepository) {
        this(ticketRepository, new InMemoryResourceLock());
    }

    /**
     * Creates a BookingService with a custom lock implementation.
     * This allows for different locking strategies (e.g., Redis-based for
     * distributed systems).
     * 
     * @param ticketRepository The ticket repository
     * @param resourceLock     Custom lock implementation
     */
    public BookingService(TicketRepository ticketRepository, ResourceLock resourceLock) {
        this.ticketRepository = ticketRepository;
        this.resourceLock = resourceLock;
    }

    /**
     * Attempts to book a ticket for a user.
     * This is the main method that handles concurrency.
     * 
     * <p>
     * Flow:
     * </p>
     * <ol>
     * <li>Validate ticket exists and is not already booked</li>
     * <li>Attempt to acquire lock on the ticket</li>
     * <li>If lock acquired, mark ticket as booked and confirm</li>
     * <li>If lock failed, return failure with reason</li>
     * <li>Release lock after operation</li>
     * </ol>
     * 
     * @param ticketId The ID of the ticket to book
     * @param user     The user attempting to book
     * @return BookingResult indicating success or failure
     */
    public BookingResult bookTicket(String ticketId, User user) {
        Instant attemptTime = Instant.now();

        // Step 1: Basic validation
        if (ticketId == null || ticketId.isBlank()) {
            return createFailure(ticketId, user.id(), "Ticket ID is required", attemptTime, null);
        }

        var ticketOpt = ticketRepository.findById(ticketId);
        if (ticketOpt.isEmpty()) {
            return createFailure(ticketId, user.id(), "Ticket not found", attemptTime, null);
        }

        Ticket ticket = ticketOpt.get();

        // Step 2: Check if already booked (fast path)
        if (ticketRepository.isBooked(ticketId)) {
            Booking existingBooking = confirmedBookings.get(ticketId);
            String holderId = existingBooking != null ? existingBooking.user().id() : "unknown";
            return createFailure(ticketId, user.id(),
                    "Ticket is already booked", attemptTime, holderId);
        }

        // Step 3: Try to acquire lock
        LockResult lockResult = resourceLock.tryAcquire(ticketId, user.id(), DEFAULT_LOCK_DURATION_MS);

        try {
            return switch (lockResult) {
                case LockResult.Success success -> {
                    // Step 4: Double-check after acquiring lock (another thread might have booked)
                    if (ticketRepository.isBooked(ticketId)) {
                        yield createFailure(ticketId, user.id(),
                                "Ticket was booked by another user (race condition handled)",
                                attemptTime, resourceLock.getLockHolder(ticketId));
                    }

                    // Step 5: Mark as booked atomically
                    if (!ticketRepository.markAsBooked(ticketId)) {
                        yield createFailure(ticketId, user.id(),
                                "Failed to mark ticket as booked (concurrent modification)",
                                attemptTime, null);
                    }

                    // Step 6: Create confirmed booking
                    Booking booking = Booking.create(ticket, user);
                    confirmedBookings.put(ticketId, booking);

                    BookingResult.Success result = new BookingResult.Success(booking);
                    bookingHistory.add(result);

                    System.out.printf("[%s] ✅ SUCCESS: %s booked ticket %s (Seat: %s)%n",
                            Thread.currentThread().getName(),
                            user.name(),
                            ticketId,
                            ticket.seatNumber());

                    yield result;
                }

                case LockResult.Failure failure -> {
                    BookingResult.Failure result = createFailure(
                            ticketId,
                            user.id(),
                            "Could not acquire lock: " + failure.reason(),
                            attemptTime,
                            failure.currentHolderId());

                    System.out.printf("[%s] ❌ FAILED: %s could not book ticket %s - %s%n",
                            Thread.currentThread().getName(),
                            user.name(),
                            ticketId,
                            failure.reason());

                    yield result;
                }
            };
        } finally {
            // Step 7: Always release lock
            if (lockResult.isSuccess()) {
                resourceLock.release(ticketId, user.id());
            }
        }
    }

    /**
     * Gets a confirmed booking by ticket ID.
     * 
     * @param ticketId The ticket ID
     * @return The booking if exists and confirmed
     */
    public Booking getBooking(String ticketId) {
        return confirmedBookings.get(ticketId);
    }

    /**
     * Gets all confirmed bookings.
     * 
     * @return List of all confirmed bookings
     */
    public List<Booking> getAllBookings() {
        return new ArrayList<>(confirmedBookings.values());
    }

    /**
     * Gets the complete booking history (successes and failures).
     * 
     * @return List of all booking attempts
     */
    public List<BookingResult> getBookingHistory() {
        return new ArrayList<>(bookingHistory);
    }

    /**
     * Gets booking statistics.
     * 
     * @return Formatted statistics string
     */
    public String getStatistics() {
        long successes = bookingHistory.stream().filter(BookingResult::isSuccess).count();
        long failures = bookingHistory.size() - successes;

        return String.format(
                "Booking Statistics: %d total attempts, %d successful, %d failed, %d confirmed bookings",
                bookingHistory.size(), successes, failures, confirmedBookings.size());
    }

    private BookingResult.Failure createFailure(String ticketId, String userId,
            String reason, Instant failedAt, String currentHolderId) {
        BookingResult.Failure failure = new BookingResult.Failure(
                ticketId, userId, reason, failedAt, currentHolderId);
        bookingHistory.add(failure);
        return failure;
    }
}
