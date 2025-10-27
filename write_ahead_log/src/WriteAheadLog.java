import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Write-Ahead Log (WAL) Implementation
 * 
 * Key principle: Write to log BEFORE modifying data
 * Guarantees durability and crash recovery
 */
public class WriteAheadLog {
    private final String logFilePath;
    private final ReentrantReadWriteLock lock;
    private long currentSequenceNumber;
    private RandomAccessFile logFile;
    private boolean closed;
    
    public WriteAheadLog(String logFilePath) throws IOException {
        this.logFilePath = logFilePath;
        this.lock = new ReentrantReadWriteLock();
        this.currentSequenceNumber = 0;
        this.closed = false;
        
        // Create or open log file
        File file = new File(logFilePath);
        file.getParentFile().mkdirs();
        this.logFile = new RandomAccessFile(file, "rwd"); // rwd = sync writes
        
        // Read existing entries to get last sequence number
        List<LogEntry> existingEntries = readAllEntries();
        if (!existingEntries.isEmpty()) {
            currentSequenceNumber = existingEntries.get(existingEntries.size() - 1)
                .getSequenceNumber();
        }
        
        System.out.println("[WAL] Initialized: " + logFilePath);
        System.out.println("[WAL] Starting sequence number: " + currentSequenceNumber);
    }
    
    /**
     * Append entry to WAL (must be called BEFORE data modification)
     */
    public LogEntry append(String operation, String key, String value) throws IOException {
        lock.writeLock().lock();
        try {
            if (closed) {
                throw new IllegalStateException("WAL is closed");
            }
            
            // Create log entry
            currentSequenceNumber++;
            LogEntry entry = new LogEntry(currentSequenceNumber, operation, key, value);
            
            // Write to log file (SYNC to disk)
            writeEntry(entry);
            
            // Force sync to disk (durability guarantee)
            logFile.getFD().sync();
            
            System.out.println("[WAL] Appended: " + entry);
            return entry;
            
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Write entry to log file
     */
    private void writeEntry(LogEntry entry) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(entry);
        oos.flush();
        
        byte[] data = baos.toByteArray();
        
        // Write length prefix (for reading)
        logFile.writeInt(data.length);
        logFile.write(data);
    }
    
    /**
     * Read all entries from log (for recovery)
     */
    public List<LogEntry> readAllEntries() throws IOException {
        lock.readLock().lock();
        try {
            List<LogEntry> entries = new ArrayList<>();
            
            // Save current position
            long currentPos = logFile.getFilePointer();
            
            // Read from beginning
            logFile.seek(0);
            
            while (logFile.getFilePointer() < logFile.length()) {
                try {
                    // Read length prefix
                    int length = logFile.readInt();
                    
                    // Read entry data
                    byte[] data = new byte[length];
                    logFile.readFully(data);
                    
                    // Deserialize
                    ByteArrayInputStream bais = new ByteArrayInputStream(data);
                    ObjectInputStream ois = new ObjectInputStream(bais);
                    LogEntry entry = (LogEntry) ois.readObject();
                    
                    // Validate checksum
                    if (entry.isValid()) {
                        entries.add(entry);
                    } else {
                        System.err.println("[WAL] Corrupted entry detected: " + entry);
                        break; // Stop reading on corruption
                    }
                    
                } catch (EOFException e) {
                    break; // End of file
                } catch (ClassNotFoundException e) {
                    System.err.println("[WAL] Failed to deserialize entry: " + e.getMessage());
                    break;
                } catch (Exception e) {
                    System.err.println("[WAL] Error reading entry: " + e.getMessage());
                    break;
                }
            }
            
            // Restore position
            logFile.seek(currentPos);
            
            return entries;
            
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Checkpoint - truncate log after successful data persistence
     */
    public void checkpoint(long upToSequenceNumber) throws IOException {
        lock.writeLock().lock();
        try {
            System.out.println("[WAL] Checkpoint: Truncating log up to seq " + 
                upToSequenceNumber);
            
            // Read all entries
            List<LogEntry> allEntries = readAllEntries();
            
            // Keep only entries after checkpoint
            List<LogEntry> remainingEntries = new ArrayList<>();
            for (LogEntry entry : allEntries) {
                if (entry.getSequenceNumber() > upToSequenceNumber) {
                    remainingEntries.add(entry);
                }
            }
            
            // Rewrite log file
            logFile.close();
            logFile = new RandomAccessFile(logFilePath, "rwd");
            
            for (LogEntry entry : remainingEntries) {
                writeEntry(entry);
            }
            
            logFile.getFD().sync();
            
            System.out.println("[WAL] Checkpoint complete. Entries remaining: " + 
                remainingEntries.size());
            
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Get current sequence number
     */
    public long getCurrentSequenceNumber() {
        lock.readLock().lock();
        try {
            return currentSequenceNumber;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Close WAL
     */
    public void close() throws IOException {
        lock.writeLock().lock();
        try {
            if (!closed) {
                logFile.close();
                closed = true;
                System.out.println("[WAL] Closed");
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Get log file size
     */
    public long getLogSize() throws IOException {
        lock.readLock().lock();
        try {
            return logFile.length();
        } finally {
            lock.readLock().unlock();
        }
    }
}
