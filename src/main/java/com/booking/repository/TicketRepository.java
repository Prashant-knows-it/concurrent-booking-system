package com.booking.repository;

import com.booking.model.Ticket;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory repository for tickets.
 * Provides CRUD operations with concurrent access support.
 */
public class TicketRepository {

    private final ConcurrentHashMap<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Boolean> bookedStatus = new ConcurrentHashMap<>();

    /**
     * Adds a ticket to the repository.
     * 
     * @param ticket The ticket to add
     * @return true if added, false if ticket with same ID already exists
     */
    public boolean add(Ticket ticket) {
        return tickets.putIfAbsent(ticket.id(), ticket) == null;
    }

    /**
     * Finds a ticket by its ID.
     * 
     * @param ticketId The ticket ID to search for
     * @return Optional containing the ticket if found
     */
    public Optional<Ticket> findById(String ticketId) {
        return Optional.ofNullable(tickets.get(ticketId));
    }

    /**
     * Returns all tickets in the repository.
     * 
     * @return Collection of all tickets
     */
    public Collection<Ticket> findAll() {
        return tickets.values();
    }

    /**
     * Checks if a ticket exists.
     * 
     * @param ticketId The ticket ID to check
     * @return true if exists, false otherwise
     */
    public boolean exists(String ticketId) {
        return tickets.containsKey(ticketId);
    }

    /**
     * Marks a ticket as booked.
     * This is an atomic operation.
     * 
     * @param ticketId The ticket ID to mark as booked
     * @return true if successfully marked (was not already booked), false otherwise
     */
    public boolean markAsBooked(String ticketId) {
        return bookedStatus.putIfAbsent(ticketId, Boolean.TRUE) == null;
    }

    /**
     * Checks if a ticket is already booked.
     * 
     * @param ticketId The ticket ID to check
     * @return true if booked, false otherwise
     */
    public boolean isBooked(String ticketId) {
        return bookedStatus.getOrDefault(ticketId, Boolean.FALSE);
    }

    /**
     * Unmarks a ticket as booked (for cancellation scenarios).
     * 
     * @param ticketId The ticket ID to unmark
     * @return true if was booked and now unbooked, false otherwise
     */
    public boolean unmarkAsBooked(String ticketId) {
        return bookedStatus.remove(ticketId) != null;
    }

    /**
     * Returns count of all tickets.
     * 
     * @return Total number of tickets
     */
    public int count() {
        return tickets.size();
    }

    /**
     * Returns count of booked tickets.
     * 
     * @return Number of booked tickets
     */
    public int bookedCount() {
        return bookedStatus.size();
    }

    /**
     * Returns count of available (unbooked) tickets.
     * 
     * @return Number of available tickets
     */
    public int availableCount() {
        return tickets.size() - bookedStatus.size();
    }

    /**
     * Clears all tickets and booking status.
     * Use with caution - mainly for testing.
     */
    public void clear() {
        tickets.clear();
        bookedStatus.clear();
    }
}
