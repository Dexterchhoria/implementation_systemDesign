import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple Database with Write-Ahead Logging
 * Demonstrates durability and crash recovery
 */
public class Database {
    private final Map<String, String> data;
    private final WriteAheadLog wal;
    private long lastCheckpointSeq;
    private final int checkpointInterval;
    
    public Database(String walPath, int checkpointInterval) throws IOException {
        this.data = new ConcurrentHashMap<>();
        this.wal = new WriteAheadLog(walPath);
        this.lastCheckpointSeq = 0;
        this.checkpointInterval = checkpointInterval;
        
        // Recover from WAL if exists
        recover();
    }
    
    /**
     * PUT operation (write to WAL first, then modify data)
     */
    public void put(String key, String value) throws IOException {
        // Step 1: Write to WAL (DURABILITY)
        LogEntry entry = wal.append("PUT", key, value);
        
        // Step 2: Modify in-memory data
        data.put(key, value);
        
        System.out.println("[Database] PUT: " + key + " = " + value);
        
        // Step 3: Checkpoint if needed
        checkpointIfNeeded();
    }
    
    /**
     * DELETE operation
     */
    public void delete(String key) throws IOException {
        // Step 1: Write to WAL
        LogEntry entry = wal.append("DELETE", key, null);
        
        // Step 2: Modify in-memory data
        data.remove(key);
        
        System.out.println("[Database] DELETE: " + key);
        
        // Step 3: Checkpoint if needed
        checkpointIfNeeded();
    }
    
    /**
     * GET operation (read-only, no WAL needed)
     */
    public String get(String key) {
        return data.get(key);
    }
    
    /**
     * Recover from WAL after crash
     */
    private void recover() throws IOException {
        System.out.println("\n[Database] Starting recovery from WAL...");
        
        List<LogEntry> entries = wal.readAllEntries();
        
        if (entries.isEmpty()) {
            System.out.println("[Database] No entries to recover");
            return;
        }
        
        System.out.println("[Database] Replaying " + entries.size() + " log entries...");
        
        for (LogEntry entry : entries) {
            applyLogEntry(entry);
        }
        
        lastCheckpointSeq = entries.get(entries.size() - 1).getSequenceNumber();
        
        System.out.println("[Database] Recovery complete. Data size: " + data.size());
        System.out.println();
    }
    
    /**
     * Apply log entry to data
     */
    private void applyLogEntry(LogEntry entry) {
        switch (entry.getOperation()) {
            case "PUT":
                data.put(entry.getKey(), entry.getValue());
                System.out.println("  Replayed: PUT " + entry.getKey() + " = " + 
                    entry.getValue());
                break;
                
            case "DELETE":
                data.remove(entry.getKey());
                System.out.println("  Replayed: DELETE " + entry.getKey());
                break;
                
            default:
                System.err.println("  Unknown operation: " + entry.getOperation());
        }
    }
    
    /**
     * Checkpoint - persist data and truncate WAL
     */
    private void checkpointIfNeeded() throws IOException {
        long currentSeq = wal.getCurrentSequenceNumber();
        
        if (currentSeq - lastCheckpointSeq >= checkpointInterval) {
            checkpoint();
        }
    }
    
    public void checkpoint() throws IOException {
        long currentSeq = wal.getCurrentSequenceNumber();
        
        System.out.println("\n[Database] Starting checkpoint...");
        System.out.println("[Database] Persisting " + data.size() + " records to disk");
        
        // In real database, this would write to data files
        // For demo, we just simulate persistence
        simulatePersistence();
        
        // Truncate WAL
        wal.checkpoint(currentSeq);
        lastCheckpointSeq = currentSeq;
        
        System.out.println("[Database] Checkpoint complete\n");
    }
    
    /**
     * Simulate persisting data to disk
     */
    private void simulatePersistence() {
        // In real database: write B-tree pages, flush buffers, etc.
        try {
            Thread.sleep(100); // Simulate I/O
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Simulate crash (for testing recovery)
     */
    public void simulateCrash() throws IOException {
        System.out.println("\n💥 [Database] CRASH! (simulated)");
        System.out.println("[Database] In-memory data lost!");
        
        // Close WAL (but keep log file)
        wal.close();
        
        // Clear in-memory data
        data.clear();
    }
    
    /**
     * Get all data
     */
    public Map<String, String> getAllData() {
        return new HashMap<>(data);
    }
    
    /**
     * Get statistics
     */
    public void printStats() throws IOException {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("DATABASE STATISTICS");
        System.out.println("=".repeat(60));
        System.out.println("Records in memory: " + data.size());
        System.out.println("WAL sequence number: " + wal.getCurrentSequenceNumber());
        System.out.println("Last checkpoint: " + lastCheckpointSeq);
        System.out.println("WAL size: " + wal.getLogSize() + " bytes");
        System.out.println("=".repeat(60));
    }
    
    /**
     * Close database
     */
    public void close() throws IOException {
        checkpoint(); // Final checkpoint
        wal.close();
        System.out.println("[Database] Closed");
    }
}
