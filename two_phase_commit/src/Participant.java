import java.util.*;

/**
 * Participant in 2PC protocol
 * Represents a database or service that participates in distributed transaction
 */
public class Participant {
    private final String id;
    private final String name;
    private TransactionState state;
    private final Map<String, String> data;
    private final Map<String, String> preparedData;
    private boolean available;
    private double failureProbability;
    
    public Participant(String id, String name) {
        this.id = id;
        this.name = name;
        this.state = TransactionState.INIT;
        this.data = new HashMap<>();
        this.preparedData = new HashMap<>();
        this.available = true;
        this.failureProbability = 0.0;
    }
    
    /**
     * Phase 1: Prepare
     * Check if can commit and lock resources
     */
    public VoteResponse prepare(String transactionId, Map<String, String> changes) {
        if (!available) {
            System.out.println("[Participant " + id + "] Unavailable, voting NO");
            return VoteResponse.NO;
        }
        
        // Simulate random failure
        if (Math.random() < failureProbability) {
            System.out.println("[Participant " + id + "] Simulated failure, voting NO");
            return VoteResponse.NO;
        }
        
        System.out.println("[Participant " + id + "] Preparing transaction " + transactionId);
        
        // Validate changes
        if (!validateChanges(changes)) {
            System.out.println("[Participant " + id + "] Validation failed, voting NO");
            state = TransactionState.ABORTED;
            return VoteResponse.NO;
        }
        
        // Lock resources and prepare changes
        preparedData.clear();
        preparedData.putAll(changes);
        state = TransactionState.PREPARED;
        
        System.out.println("[Participant " + id + "] Prepared successfully, voting YES");
        return VoteResponse.YES;
    }
    
    /**
     * Phase 2: Commit
     * Apply prepared changes
     */
    public boolean commit(String transactionId) {
        if (state != TransactionState.PREPARED) {
            System.out.println("[Participant " + id + "] Not prepared, cannot commit");
            return false;
        }
        
        System.out.println("[Participant " + id + "] Committing transaction " + transactionId);
        
        // Apply changes
        data.putAll(preparedData);
        preparedData.clear();
        state = TransactionState.COMMITTED;
        
        System.out.println("[Participant " + id + "] Committed successfully");
        return true;
    }
    
    /**
     * Phase 2: Abort
     * Rollback prepared changes
     */
    public boolean abort(String transactionId) {
        System.out.println("[Participant " + id + "] Aborting transaction " + transactionId);
        
        // Rollback changes
        preparedData.clear();
        state = TransactionState.ABORTED;
        
        System.out.println("[Participant " + id + "] Aborted successfully");
        return true;
    }
    
    /**
     * Validate changes
     */
    private boolean validateChanges(Map<String, String> changes) {
        // Simple validation: check if all values are non-null
        for (String value : changes.values()) {
            if (value == null || value.isEmpty()) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * Get data
     */
    public String get(String key) {
        return data.get(key);
    }
    
    /**
     * Get all data
     */
    public Map<String, String> getAllData() {
        return new HashMap<>(data);
    }
    
    /**
     * Set availability
     */
    public void setAvailable(boolean available) {
        this.available = available;
    }
    
    /**
     * Set failure probability
     */
    public void setFailureProbability(double probability) {
        this.failureProbability = probability;
    }
    
    public String getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }
    
    public TransactionState getState() {
        return state;
    }
    
    public boolean isAvailable() {
        return available;
    }
    
    @Override
    public String toString() {
        return String.format("Participant[id=%s, name=%s, state=%s, data=%d items]",
            id, name, state, data.size());
    }
}
