package com.concurrent.lock;

/**
 * Interface defining the contract for resource locking.
 * Implementations provide thread-safe locking mechanisms.
 * 
 * <p>This is part of the reusable locking module - copy this entire package
 * to use in other projects.</p>
 * 
 * <p>Example usage:</p>
 * <pre>{@code
 * ResourceLock lock = new InMemoryResourceLock();
 * LockResult result = lock.tryAcquire("ticket-123", "user-456", 5000);
 * 
 * switch (result) {
 *     case LockResult.Success s -> {
 *         try {
 *             // Perform operation on the locked resource
 *         } finally {
 *             lock.release("ticket-123", "user-456");
 *         }
 *     }
 *     case LockResult.Failure f -> {
 *         System.out.println("Failed: " + f.reason());
 *     }
 * }
 * }</pre>
 * 
 * @author Concurrent Booking System
 * @version 1.0
 */
public interface ResourceLock {

    /**
     * Attempts to acquire a lock on the specified resource.
     * This operation is atomic and thread-safe.
     * 
     * @param resourceId Unique identifier of the resource to lock
     * @param holderId Unique identifier of the entity requesting the lock
     * @param lockDurationMs How long the lock should be held (in milliseconds)
     *                       before automatic expiration
     * @return LockResult.Success if lock acquired, LockResult.Failure otherwise
     */
    LockResult tryAcquire(String resourceId, String holderId, long lockDurationMs);

    /**
     * Releases a previously acquired lock.
     * Only the holder who acquired the lock can release it.
     * 
     * @param resourceId Unique identifier of the locked resource
     * @param holderId Unique identifier of the lock holder
     * @return true if lock was released, false if lock wasn't held by this holder
     */
    boolean release(String resourceId, String holderId);

    /**
     * Checks if a resource is currently locked.
     * 
     * @param resourceId Unique identifier of the resource
     * @return true if resource is locked, false otherwise
     */
    boolean isLocked(String resourceId);

    /**
     * Gets information about who holds the lock on a resource.
     * 
     * @param resourceId Unique identifier of the resource
     * @return The holder ID if locked, null if not locked
     */
    String getLockHolder(String resourceId);

    /**
     * Forces release of all expired locks.
     * Useful for cleanup operations.
     * 
     * @return Number of expired locks that were cleaned up
     */
    int cleanupExpiredLocks();
}
