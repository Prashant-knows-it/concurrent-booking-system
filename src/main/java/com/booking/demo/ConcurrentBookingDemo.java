package com.booking.demo;

import com.booking.model.*;
import com.booking.repository.TicketRepository;
import com.booking.service.BookingService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstration of concurrent booking handling.
 * 
 * <p>
 * This demo simulates a real-world scenario where multiple users
 * try to book the exact same ticket at the same millisecond.
 * </p>
 * 
 * <p>
 * It uses:
 * </p>
 * <ul>
 * <li>Virtual Threads (Java 21) for lightweight concurrency</li>
 * <li>CountDownLatch to synchronize exact simultaneous booking attempts</li>
 * <li>The decoupled locking mechanism to handle race conditions</li>
 * </ul>
 */
public class ConcurrentBookingDemo {

    private static final int NUM_CONCURRENT_USERS = 10;
    private static final String TARGET_TICKET_ID = "TKT-001";

    public static void main(String[] args) throws InterruptedException {
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("       CONCURRENT BOOKING SYSTEM - RACE CONDITION DEMO         ");
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println();

        // Setup
        TicketRepository ticketRepository = new TicketRepository();
        BookingService bookingService = new BookingService(ticketRepository);

        // Create a ticket that everyone will try to book
        Ticket hotTicket = new Ticket(TARGET_TICKET_ID, "Taylor Swift - Eras Tour", "A1", 15000.00);
        ticketRepository.add(hotTicket);

        System.out.printf("🎫 Created ticket: %s%n", hotTicket);
        System.out.printf("👥 %d users will attempt to book this ticket SIMULTANEOUSLY%n", NUM_CONCURRENT_USERS);
        System.out.println();
        System.out.println("─────────────────────────────────────────────────────────────────");
        System.out.println("                     BOOKING ATTEMPTS                            ");
        System.out.println("─────────────────────────────────────────────────────────────────");

        // Create users
        List<User> users = new ArrayList<>();
        for (int i = 1; i <= NUM_CONCURRENT_USERS; i++) {
            users.add(new User("user-" + i, "User " + i));
        }

        // CountDownLatch to sync all threads to start at EXACTLY the same moment
        CountDownLatch readyLatch = new CountDownLatch(NUM_CONCURRENT_USERS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(NUM_CONCURRENT_USERS);

        // Store results
        ConcurrentHashMap<String, BookingResult> results = new ConcurrentHashMap<>();
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Use Virtual Threads (Java 21 feature)
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Submit all booking tasks
            for (User user : users) {
                executor.submit(() -> {
                    try {
                        // Signal that this thread is ready
                        readyLatch.countDown();

                        // Wait for the go signal (all threads wait here)
                        startLatch.await();

                        // NOW! Everyone tries to book at the same instant
                        BookingResult result = bookingService.bookTicket(TARGET_TICKET_ID, user);
                        results.put(user.id(), result);

                        if (result.isSuccess()) {
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        doneLatch.countDown();
                    }
                });
            }

            // Wait for all threads to be ready
            readyLatch.await();

            System.out.printf("%n⏱️  All %d users ready... GO!%n%n", NUM_CONCURRENT_USERS);

            // Release all threads at once!
            startLatch.countDown();

            // Wait for all to complete
            doneLatch.await();
        }

        // Print results
        System.out.println();
        System.out.println("─────────────────────────────────────────────────────────────────");
        System.out.println("                         RESULTS                                 ");
        System.out.println("─────────────────────────────────────────────────────────────────");
        System.out.println();

        // Find the winner
        BookingResult.Success winner = null;
        for (BookingResult result : results.values()) {
            if (result instanceof BookingResult.Success success) {
                winner = success;
                break;
            }
        }

        if (winner != null) {
            System.out.printf("🏆 WINNER: %s%n", winner.booking().user().name());
            System.out.printf("   Booking ID: %s%n", winner.booking().bookingId());
            System.out.printf("   Seat: %s%n", winner.booking().ticket().seatNumber());
            System.out.printf("   Booked At: %s%n", winner.booking().bookedAt());
        }

        System.out.println();
        System.out.printf("📊 Summary: %d SUCCESS, %d FAILED%n",
                successCount.get(), failureCount.get());
        System.out.println();

        // Verify exactly 1 success
        if (successCount.get() == 1 && failureCount.get() == NUM_CONCURRENT_USERS - 1) {
            System.out.println("✅ RACE CONDITION HANDLED CORRECTLY!");
            System.out.println("   Only ONE user successfully booked the ticket.");
            System.out.println("   All others received immediate failure notifications.");
        } else {
            System.out.println("❌ ERROR: Race condition not handled properly!");
            System.out.printf("   Expected: 1 success, %d failures%n", NUM_CONCURRENT_USERS - 1);
            System.out.printf("   Got: %d successes, %d failures%n", successCount.get(), failureCount.get());
        }

        System.out.println();
        System.out.println("─────────────────────────────────────────────────────────────────");
        System.out.println("                    DETAILED RESULTS                             ");
        System.out.println("─────────────────────────────────────────────────────────────────");

        results.forEach((userId, result) -> {
            String status = result.isSuccess() ? "✅ SUCCESS" : "❌ FAILED";
            String detail = switch (result) {
                case BookingResult.Success s -> "Booking: " + s.booking().bookingId();
                case BookingResult.Failure f -> "Reason: " + f.reason();
            };
            System.out.printf("  %s - %s - %s%n", userId, status, detail);
        });

        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("                        DEMO COMPLETE                          ");
        System.out.println("═══════════════════════════════════════════════════════════════");
    }
}
