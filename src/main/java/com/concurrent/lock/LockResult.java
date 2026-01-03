package com.concurrent.lock;

import java.time.Instant;

/**
 * Sealed interface representing the result of a lock acquisition attempt.
 * Uses Java 21 sealed types for exhaustive pattern matching.
 * 
 * <p>This is part of the reusable locking module - copy this entire package
 * to use in other projects.</p>
 * 
 * @author Concurrent Booking System
 * @version 1.0
 */
public sealed interface LockResult permits LockResult.Success, LockResult.Failure {

    /**
     * Indicates whether the lock was successfully acquired.
     * @return true if lock acquired, false otherwise
     */
    boolean isSuccess();

    /**
     * Returns the resource ID that was locked/attempted to lock.
     * @return the resource identifier
     */
    String resourceId();

    /**
     * Successful lock acquisition result.
     * 
     * @param resourceId The ID of the locked resource
     * @param holderId The ID of the entity holding the lock
     * @param acquiredAt Timestamp when lock was acquired
     * @param expiresAt Timestamp when lock will expire (if not released)
     */
    record Success(
        String resourceId,
        String holderId,
        Instant acquiredAt,
        Instant expiresAt
    ) implements LockResult {
        
        @Override
        public boolean isSuccess() {
            return true;
        }
    }

    /**
     * Failed lock acquisition result.
     * 
     * @param resourceId The ID of the resource that couldn't be locked
     * @param reason Human-readable reason for failure
     * @param currentHolderId ID of the entity currently holding the lock (if known)
     * @param attemptedAt Timestamp of the failed attempt
     */
    record Failure(
        String resourceId,
        String reason,
        String currentHolderId,
        Instant attemptedAt
    ) implements LockResult {
        
        /**
         * Convenience constructor when current holder is unknown.
         */
        public Failure(String resourceId, String reason) {
            this(resourceId, reason, null, Instant.now());
        }
        
        @Override
        public boolean isSuccess() {
            return false;
        }
    }
}
