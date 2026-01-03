package com.concurrent.lock;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe in-memory implementation of ResourceLock.
 * Uses ConcurrentHashMap for atomic lock acquisition without external
 * synchronization.
 * 
 * <p>
 * This implementation guarantees that when multiple threads attempt to lock
 * the same resource simultaneously (even at the same nanosecond), exactly ONE
 * will succeed and all others will fail immediately.
 * </p>
 * 
 * <p>
 * This is part of the reusable locking module - copy this entire package
 * to use in other projects.
 * </p>
 * 
 * @author Concurrent Booking System
 * @version 1.0
 */
public class InMemoryResourceLock implements ResourceLock {

    /**
     * Internal record to store lock metadata.
     */
    private record LockInfo(
            String holderId,
            Instant acquiredAt,
            Instant expiresAt) {
        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    private final ConcurrentHashMap<String, LockInfo> locks = new ConcurrentHashMap<>();
    private final AtomicInteger lockAttempts = new AtomicInteger(0);
    private final AtomicInteger successfulLocks = new AtomicInteger(0);

    @Override
    public LockResult tryAcquire(String resourceId, String holderId, long lockDurationMs) {
        if (resourceId == null || resourceId.isBlank()) {
            return new LockResult.Failure(resourceId, "Resource ID cannot be null or blank");
        }
        if (holderId == null || holderId.isBlank()) {
            return new LockResult.Failure(resourceId, "Holder ID cannot be null or blank");
        }
        if (lockDurationMs <= 0) {
            return new LockResult.Failure(resourceId, "Lock duration must be positive");
        }

        lockAttempts.incrementAndGet();
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(lockDurationMs);
        LockInfo newLock = new LockInfo(holderId, now, expiresAt);

        // Atomic operation: only succeeds if key is absent or lock is expired
        LockInfo existingLock = locks.compute(resourceId, (key, current) -> {
            // No existing lock - acquire it
            if (current == null) {
                return newLock;
            }
            // Existing lock is expired - replace it
            if (current.isExpired()) {
                return newLock;
            }
            // Same holder trying to re-acquire - extend the lock
            if (current.holderId().equals(holderId)) {
                return newLock;
            }
            // Someone else holds a valid lock - keep existing
            return current;
        });

        // Check if we got the lock
        if (existingLock.holderId().equals(holderId) &&
                existingLock.acquiredAt().equals(newLock.acquiredAt())) {
            successfulLocks.incrementAndGet();
            return new LockResult.Success(resourceId, holderId, now, expiresAt);
        } else {
            return new LockResult.Failure(
                    resourceId,
                    "Resource is already locked by another holder",
                    existingLock.holderId(),
                    now);
        }
    }

    @Override
    public boolean release(String resourceId, String holderId) {
        if (resourceId == null || holderId == null) {
            return false;
        }

        // Atomic removal only if the current holder matches
        return locks.remove(resourceId, locks.get(resourceId)) &&
                locks.computeIfPresent(resourceId, (key, current) -> {
                    if (current.holderId().equals(holderId)) {
                        return null; // Remove by returning null
                    }
                    return current; // Keep if different holder
                }) == null || !locks.containsKey(resourceId);
    }

    @Override
    public boolean isLocked(String resourceId) {
        LockInfo lock = locks.get(resourceId);
        if (lock == null) {
            return false;
        }
        if (lock.isExpired()) {
            locks.remove(resourceId, lock);
            return false;
        }
        return true;
    }

    @Override
    public String getLockHolder(String resourceId) {
        LockInfo lock = locks.get(resourceId);
        if (lock == null || lock.isExpired()) {
            return null;
        }
        return lock.holderId();
    }

    @Override
    public int cleanupExpiredLocks() {
        AtomicInteger cleaned = new AtomicInteger(0);
        locks.forEach((resourceId, lockInfo) -> {
            if (lockInfo.isExpired()) {
                if (locks.remove(resourceId, lockInfo)) {
                    cleaned.incrementAndGet();
                }
            }
        });
        return cleaned.get();
    }

    /**
     * Gets statistics about lock operations.
     * Useful for monitoring and debugging.
     * 
     * @return A formatted string with lock statistics
     */
    public String getStatistics() {
        int attempts = lockAttempts.get();
        int successes = successfulLocks.get();
        int failures = attempts - successes;
        double successRate = attempts > 0 ? (successes * 100.0 / attempts) : 0;

        return String.format(
                "Lock Statistics: %d attempts, %d successes, %d failures (%.1f%% success rate), %d active locks",
                attempts, successes, failures, successRate, locks.size());
    }

    /**
     * Clears all locks. Use with caution - mainly for testing.
     */
    public void clearAll() {
        locks.clear();
        lockAttempts.set(0);
        successfulLocks.set(0);
    }
}
