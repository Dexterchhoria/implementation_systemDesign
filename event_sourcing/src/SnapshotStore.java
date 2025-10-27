import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Snapshot Store - Stores point-in-time snapshots
 * Optimizes event replay by avoiding replaying all events
 */
public class SnapshotStore {
    private final Map<String, Snapshot> snapshots;
    private final int snapshotInterval;
    
    public SnapshotStore(int snapshotInterval) {
        this.snapshots = new ConcurrentHashMap<>();
        this.snapshotInterval = snapshotInterval;
    }
    
    /**
     * Save snapshot
     */
    public void saveSnapshot(Snapshot snapshot) {
        snapshots.put(snapshot.getAggregateId(), snapshot);
        System.out.println("[Snapshot Store] Saved: " + snapshot);
    }
    
    /**
     * Get latest snapshot for aggregate
     */
    public Optional<Snapshot> getSnapshot(String aggregateId) {
        return Optional.ofNullable(snapshots.get(aggregateId));
    }
    
    /**
     * Check if snapshot should be created
     */
    public boolean shouldCreateSnapshot(long version) {
        return version > 0 && version % snapshotInterval == 0;
    }
    
    /**
     * Get snapshot interval
     */
    public int getSnapshotInterval() {
        return snapshotInterval;
    }
    
    /**
     * Get statistics
     */
    public void printStats() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("SNAPSHOT STORE STATISTICS");
        System.out.println("=".repeat(60));
        System.out.println("Total Snapshots: " + snapshots.size());
        System.out.println("Snapshot Interval: " + snapshotInterval + " events");
        System.out.println("=".repeat(60));
    }
}
