package com.booking.demo;

import com.booking.model.*;
import com.booking.repository.TicketRepository;
import com.booking.service.BookingService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple test to verify concurrent booking works correctly.
 */
public class SimpleTest {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== CONCURRENT BOOKING TEST ===");
        System.out.println();

        TicketRepository ticketRepository = new TicketRepository();
        BookingService bookingService = new BookingService(ticketRepository);

        // Create a ticket
        Ticket ticket = new Ticket("TKT-001", "Concert", "A1", 1000.00);
        ticketRepository.add(ticket);

        System.out.println("Ticket created: " + ticket);
        System.out.println();

        int numUsers = 10;
        CountDownLatch readyLatch = new CountDownLatch(numUsers);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numUsers);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        ConcurrentHashMap<String, String> results = new ConcurrentHashMap<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 1; i <= numUsers; i++) {
                final User user = new User("user-" + i, "User " + i);
                executor.submit(() -> {
                    try {
                        readyLatch.countDown();
                        startLatch.await();

                        BookingResult result = bookingService.bookTicket("TKT-001", user);

                        if (result.isSuccess()) {
                            successCount.incrementAndGet();
                            results.put(user.id(), "SUCCESS");
                        } else {
                            failureCount.incrementAndGet();
                            results.put(user.id(), "FAILED");
                        }
                    } catch (Exception e) {
                        results.put(user.id(), "ERROR: " + e.getMessage());
                    } finally {
                        doneLatch.countDown();
                    }
                });
            }

            readyLatch.await();
            System.out.println("All " + numUsers + " users ready...");
            System.out.println("Starting simultaneous booking attempts...");
            System.out.println();

            startLatch.countDown();
            doneLatch.await();
        }

        System.out.println();
        System.out.println("=== RESULTS ===");
        System.out.println("Successes: " + successCount.get());
        System.out.println("Failures: " + failureCount.get());
        System.out.println();

        // Print individual results
        results.forEach((userId, result) -> System.out.println("  " + userId + " -> " + result));

        System.out.println();

        // Validation
        if (successCount.get() == 1 && failureCount.get() == numUsers - 1) {
            System.out.println("[PASS] Race condition handled correctly!");
            System.out.println("       Exactly 1 user booked the ticket.");
        } else {
            System.out.println("[FAIL] Expected 1 success and " + (numUsers - 1) + " failures");
            System.out
                    .println("       Got " + successCount.get() + " successes and " + failureCount.get() + " failures");
        }
    }
}
