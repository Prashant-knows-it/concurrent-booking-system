# Concurrent Booking System

[![Java](https://img.shields.io/badge/Java-21-orange)](https://openjdk.java.net/projects/jdk/21/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

A pure Java 21 solution for handling race conditions when multiple users attempt to book the same ticket simultaneously. This project demonstrates thread-safe booking operations using virtual threads, atomic operations, and sealed interfaces.

## Table of Contents

- [🎯 Problem Statement](#-problem-statement)
- [🏗️ Architecture](#️-architecture)
- [🚀 Quick Start](#-quick-start)
- [✨ Java 21 Features Used](#-java-21-features-used)
- [🔒 How Concurrency is Handled](#-how-concurrency-is-handled)
- [📦 Reusing the Lock Module](#-reusing-the-lock-module)
- [🧪 Testing](#-testing)
- [📁 Project Structure](#-project-structure)
- [📜 License](#-license)

## 🎯 Problem Statement

When two users try to book the same ticket at the exact same millisecond:
- Only **ONE** should succeed
- The other should get **immediate feedback** (no waiting)
- The system should remain **deadlock-free**

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    REUSABLE LOCKING MODULE                      │
│                   (Copy to any Java project)                    │
├─────────────────────────────────────────────────────────────────┤
│  ResourceLock.java      - Interface for locking operations      │
│  LockResult.java        - Sealed interface for lock results     │
│  InMemoryResourceLock   - Thread-safe implementation            │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                     BOOKING DOMAIN                              │
├─────────────────────────────────────────────────────────────────┤
│  Ticket.java           - Immutable ticket record                │
│  User.java             - Immutable user record                  │
│  Booking.java          - Confirmed booking record               │
│  BookingResult.java    - Success/Failure sealed interface       │
│  TicketRepository.java - Thread-safe ticket storage             │
│  BookingService.java   - Core booking logic with concurrency    │
└─────────────────────────────────────────────────────────────────┘
```

## 🚀 Quick Start

### Prerequisites

- Java 21 or higher
- Command line interface

### Compile
```bash
javac -d out src/main/java/com/concurrent/lock/*.java src/main/java/com/booking/model/*.java src/main/java/com/booking/repository/*.java src/main/java/com/booking/service/*.java src/main/java/com/booking/demo/*.java
```

### Run Demo
```bash
java -cp out com.booking.demo.ConcurrentBookingDemo
```

## ✨ Java 21 Features Used

| Feature | Usage |
|---------|-------|
| **Records** | All model classes (Ticket, User, Booking) |
| **Sealed Interfaces** | LockResult, BookingResult for exhaustive pattern matching |
| **Pattern Matching** | Switch expressions in BookingService |
| **Virtual Threads** | Lightweight concurrency in demo |

## 🔒 How Concurrency is Handled

```
User A ────┐
           │
           ├──→ ConcurrentHashMap.compute() ──→ ATOMIC OPERATION
           │         │
User B ────┘         │
                     ▼
              ┌──────────────┐
              │ Only ONE     │
              │ gets the     │
              │ lock!        │
              └──────────────┘
                     │
         ┌───────────┴───────────┐
         ▼                       ▼
    Lock SUCCESS            Lock FAILURE
         │                       │
         ▼                       ▼
    Book ticket            Return failure
    immediately            with reason
```

### Key Insight

The `ConcurrentHashMap.compute()` method is **atomic**. When multiple threads call it simultaneously for the same key, only ONE executes the lambda at a time. This is the foundation of our race condition handling.

## 📦 Reusing the Lock Module

The `com.concurrent.lock` package is completely independent. To use it in other projects:

1. Copy these files:
   - `ResourceLock.java`
   - `LockResult.java`
   - `InMemoryResourceLock.java`

2. Use in your code:
```java
ResourceLock lock = new InMemoryResourceLock();

LockResult result = lock.tryAcquire("resource-123", "holder-456", 5000);

switch (result) {
    case LockResult.Success s -> {
        try {
            // Do something with the locked resource
        } finally {
            lock.release("resource-123", "holder-456");
        }
    }
    case LockResult.Failure f -> {
        System.out.println("Failed: " + f.reason());
    }
}
```

## 🧪 Testing

Run the demo to see 10 virtual threads attempting to book the same ticket simultaneously. You'll see:
- Exactly 1 success
- 9 failures with clear reasons
- No exceptions or deadlocks

## 📁 Project Structure

```
src/main/java/com/
├── concurrent/lock/          ← REUSABLE MODULE
│   ├── ResourceLock.java
│   ├── LockResult.java
│   └── InMemoryResourceLock.java
│
└── booking/                  ← DOMAIN-SPECIFIC
    ├── model/
    │   ├── Ticket.java
    │   ├── User.java
    │   ├── Booking.java
    │   └── BookingResult.java
    ├── repository/
    │   └── TicketRepository.java
    ├── service/
    │   └── BookingService.java
    └── demo/
        └── ConcurrentBookingDemo.java
```

## 📜 License

MIT - Use freely in your projects!
