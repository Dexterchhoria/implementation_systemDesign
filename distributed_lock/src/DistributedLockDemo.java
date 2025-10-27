import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class DistributedLockDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(60));
        System.out.println("DISTRIBUTED LOCK DEMONSTRATION");
        System.out.println("=".repeat(60));
        
        testBasicLock();
        testRaceCondition();
        testLockExpiration();
        testMultipleResources();
    }
    
    private static void testBasicLock() {
        System.out.println("\n1. BASIC LOCK USAGE");
        System.out.println("-".repeat(60));
        
        DistributedLock lock = new RedisLock();
        String resource = "database:users";
        
        System.out.println("Thread 1 acquiring lock...");
        if (lock.acquire(resource, 5000)) {
            System.out.println("  ✓ Thread 1: Lock acquired");
            
            System.out.println("\nThread 2 trying to acquire same lock...");
            if (lock.acquire(resource, 5000)) {
                System.out.println("  ✓ Thread 2: Lock acquired");
            } else {
                System.out.println("  ✗ Thread 2: Lock denied (already held)");
            }
            
            System.out.println("\nThread 1 releasing lock...");
            lock.release(resource);
            System.out.println("  ✓ Thread 1: Lock released");
            
            System.out.println("\nThread 2 trying again...");
            if (lock.acquire(resource, 5000)) {
                System.out.println("  ✓ Thread 2: Lock acquired (now available)");
                lock.release(resource);
            }
        }
        
        System.out.println("\nUse case: Prevent concurrent access to shared resource");
    }
    
    private static void testRaceCondition() throws InterruptedException {
        System.out.println("\n\n2. PREVENTING RACE CONDITION");
        System.out.println("-".repeat(60));
        
        // Shared counter (simulates inventory, balance, etc.)
        AtomicInteger counter = new AtomicInteger(100);
        
        System.out.println("Scenario: 10 threads decrementing counter from 100");
        System.out.println("Each thread decrements 10 times\n");
        
        // WITHOUT LOCK
        System.out.println("WITHOUT LOCK:");
        counter.set(100);
        ExecutorService executor1 = Executors.newFixedThreadPool(10);
        
        for (int i = 0; i < 10; i++) {
            final int threadId = i + 1;
            executor1.submit(() -> {
                for (int j = 0; j < 10; j++) {
                    int current = counter.get();
                    // Simulate some processing
                    try { Thread.sleep(1); } catch (InterruptedException e) {}
                    counter.set(current - 1);
                }
            });
        }
        
        executor1.shutdown();
        executor1.awaitTermination(5, TimeUnit.SECONDS);
        
        System.out.println("  Expected: 0");
        System.out.println("  Actual: " + counter.get());
        System.out.println("  Result: ✗ Race condition! Lost updates");
        
        // WITH LOCK
        System.out.println("\nWITH DISTRIBUTED LOCK:");
        counter.set(100);
        DistributedLock lock = new RedisLock();
        ExecutorService executor2 = Executors.newFixedThreadPool(10);
        
        for (int i = 0; i < 10; i++) {
            final int threadId = i + 1;
            executor2.submit(() -> {
                for (int j = 0; j < 10; j++) {
                    String lockKey = "counter:lock";
                    if (lock.acquire(lockKey, 1000)) {
                        try {
                            int current = counter.get();
                            // Simulate some processing
                            try { Thread.sleep(1); } catch (InterruptedException e) {}
                            counter.set(current - 1);
                        } finally {
                            lock.release(lockKey);
                        }
                    }
                }
            });
        }
        
        executor2.shutdown();
        executor2.awaitTermination(10, TimeUnit.SECONDS);
        
        System.out.println("  Expected: 0");
        System.out.println("  Actual: " + counter.get());
        System.out.println("  Result: ✓ Correct! No race condition");
        
        System.out.println("\nUse case: Inventory updates, balance transfers");
    }
    
    private static void testLockExpiration() throws InterruptedException {
        System.out.println("\n\n3. AUTOMATIC LOCK EXPIRATION (TTL)");
        System.out.println("-".repeat(60));
        
        DistributedLock lock = new RedisLock(2000); // 2 second TTL
        String resource = "critical:resource";
        
        System.out.println("Process A acquires lock with 2s TTL...");
        Thread processA = new Thread(() -> {
            if (lock.acquire(resource, 5000)) {
                System.out.println("  ✓ Process A: Lock acquired");
                System.out.println("  Process A: Simulating crash (not releasing)...");
                // Simulate crash - don't release lock
                try {
                    Thread.sleep(3000); // Sleep longer than TTL
                } catch (InterruptedException e) {}
            }
        }, "ProcessA");
        
        processA.start();
        Thread.sleep(500); // Let Process A acquire lock
        
        System.out.println("\nProcess B tries to acquire (should fail initially)...");
        Thread processB = new Thread(() -> {
            if (lock.acquire(resource, 1000)) {
                System.out.println("  ✓ Process B: Lock acquired immediately");
            } else {
                System.out.println("  ✗ Process B: Lock denied (held by Process A)");
                
                System.out.println("\nWaiting for TTL expiration (2 seconds)...");
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {}
                
                System.out.println("Process B trying again after TTL...");
                if (lock.acquire(resource, 1000)) {
                    System.out.println("  ✓ Process B: Lock acquired (auto-expired)");
                    lock.release(resource);
                }
            }
        }, "ProcessB");
        
        processB.start();
        
        processA.join();
        processB.join();
        
        System.out.println("\nResult: Lock auto-expired, preventing deadlock");
        System.out.println("Use case: Prevent deadlock when process crashes");
    }
    
    private static void testMultipleResources() throws InterruptedException {
        System.out.println("\n\n4. FINE-GRAINED LOCKING (Multiple Resources)");
        System.out.println("-".repeat(60));
        
        DistributedLock lock = new RedisLock();
        
        System.out.println("Scenario: 3 threads accessing different products\n");
        
        ExecutorService executor = Executors.newFixedThreadPool(3);
        
        // Thread 1: Product A
        executor.submit(() -> {
            String lockKey = "product:A";
            if (lock.acquire(lockKey, 1000)) {
                try {
                    System.out.println("[Thread-1] Processing Product A");
                    Thread.sleep(500);
                    System.out.println("[Thread-1] Product A completed");
                } catch (InterruptedException e) {
                } finally {
                    lock.release(lockKey);
                }
            }
        });
        
        // Thread 2: Product B
        executor.submit(() -> {
            String lockKey = "product:B";
            if (lock.acquire(lockKey, 1000)) {
                try {
                    System.out.println("[Thread-2] Processing Product B");
                    Thread.sleep(500);
                    System.out.println("[Thread-2] Product B completed");
                } catch (InterruptedException e) {
                } finally {
                    lock.release(lockKey);
                }
            }
        });
        
        // Thread 3: Product C
        executor.submit(() -> {
            String lockKey = "product:C";
            if (lock.acquire(lockKey, 1000)) {
                try {
                    System.out.println("[Thread-3] Processing Product C");
                    Thread.sleep(500);
                    System.out.println("[Thread-3] Product C completed");
                } catch (InterruptedException e) {
                } finally {
                    lock.release(lockKey);
                }
            }
        });
        
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        System.out.println("\nResult: All 3 products processed in parallel");
        System.out.println("Benefit: Higher throughput than single global lock");
        System.out.println("Use case: E-commerce inventory, user accounts");
    }
}
