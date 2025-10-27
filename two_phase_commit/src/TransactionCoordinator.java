import java.util.*;

/**
 * Transaction Coordinator (2PC)
 * Coordinates distributed transactions across multiple participants
 */
public class TransactionCoordinator {
    private final String id;
    private final List<Participant> participants;
    private final Map<String, TransactionState> transactions;
    private int transactionCounter;
    
    public TransactionCoordinator(String id) {
        this.id = id;
        this.participants = new ArrayList<>();
        this.transactions = new HashMap<>();
        this.transactionCounter = 0;
    }
    
    /**
     * Register participant
     */
    public void registerParticipant(Participant participant) {
        participants.add(participant);
        System.out.println("[Coordinator] Registered participant: " + participant.getName());
    }
    
    /**
     * Execute distributed transaction using 2PC
     */
    public boolean executeTransaction(Map<Participant, Map<String, String>> changes) {
        String txnId = generateTransactionId();
        transactions.put(txnId, TransactionState.INIT);
        
        System.out.println("\n" + "=".repeat(60));
        System.out.println("STARTING TRANSACTION: " + txnId);
        System.out.println("=".repeat(60));
        
        // Phase 1: Prepare
        boolean prepareSuccess = preparePhase(txnId, changes);
        
        if (!prepareSuccess) {
            // Phase 2: Abort
            abortPhase(txnId, changes.keySet());
            return false;
        }
        
        // Phase 2: Commit
        boolean commitSuccess = commitPhase(txnId, changes.keySet());
        
        return commitSuccess;
    }
    
    /**
     * Phase 1: Prepare
     * Ask all participants if they can commit
     */
    private boolean preparePhase(String txnId, Map<Participant, Map<String, String>> changes) {
        System.out.println("\n--- PHASE 1: PREPARE ---");
        transactions.put(txnId, TransactionState.PREPARING);
        
        List<VoteResponse> votes = new ArrayList<>();
        
        // Send prepare request to all participants
        for (Map.Entry<Participant, Map<String, String>> entry : changes.entrySet()) {
            Participant participant = entry.getKey();
            Map<String, String> participantChanges = entry.getValue();
            
            System.out.println("[Coordinator] Sending PREPARE to " + participant.getName());
            VoteResponse vote = participant.prepare(txnId, participantChanges);
            votes.add(vote);
            
            System.out.println("[Coordinator] Received vote: " + vote + " from " + 
                participant.getName());
        }
        
        // Check if all voted YES
        boolean allYes = votes.stream().allMatch(v -> v == VoteResponse.YES);
        
        if (allYes) {
            System.out.println("\n[Coordinator] All participants voted YES");
            transactions.put(txnId, TransactionState.PREPARED);
            return true;
        } else {
            System.out.println("\n[Coordinator] At least one participant voted NO");
            return false;
        }
    }
    
    /**
     * Phase 2: Commit
     * Tell all participants to commit
     */
    private boolean commitPhase(String txnId, Set<Participant> participants) {
        System.out.println("\n--- PHASE 2: COMMIT ---");
        transactions.put(txnId, TransactionState.COMMITTING);
        
        boolean allCommitted = true;
        
        // Send commit request to all participants
        for (Participant participant : participants) {
            System.out.println("[Coordinator] Sending COMMIT to " + participant.getName());
            boolean success = participant.commit(txnId);
            
            if (!success) {
                allCommitted = false;
                System.out.println("[Coordinator] COMMIT failed for " + participant.getName());
            }
        }
        
        if (allCommitted) {
            transactions.put(txnId, TransactionState.COMMITTED);
            System.out.println("\n[Coordinator] Transaction COMMITTED successfully");
            System.out.println("=".repeat(60));
            return true;
        } else {
            System.out.println("\n[Coordinator] Transaction COMMIT failed");
            System.out.println("=".repeat(60));
            return false;
        }
    }
    
    /**
     * Phase 2: Abort
     * Tell all participants to abort
     */
    private void abortPhase(String txnId, Set<Participant> participants) {
        System.out.println("\n--- PHASE 2: ABORT ---");
        transactions.put(txnId, TransactionState.ABORTING);
        
        // Send abort request to all participants
        for (Participant participant : participants) {
            System.out.println("[Coordinator] Sending ABORT to " + participant.getName());
            participant.abort(txnId);
        }
        
        transactions.put(txnId, TransactionState.ABORTED);
        System.out.println("\n[Coordinator] Transaction ABORTED");
        System.out.println("=".repeat(60));
    }
    
    /**
     * Generate unique transaction ID
     */
    private String generateTransactionId() {
        return "TXN-" + (++transactionCounter);
    }
    
    /**
     * Get transaction state
     */
    public TransactionState getTransactionState(String txnId) {
        return transactions.get(txnId);
    }
    
    /**
     * Get statistics
     */
    public void printStats() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("COORDINATOR STATISTICS");
        System.out.println("=".repeat(60));
        System.out.println("Coordinator ID: " + id);
        System.out.println("Participants: " + participants.size());
        System.out.println("Total Transactions: " + transactions.size());
        
        long committed = transactions.values().stream()
            .filter(s -> s == TransactionState.COMMITTED)
            .count();
        long aborted = transactions.values().stream()
            .filter(s -> s == TransactionState.ABORTED)
            .count();
        
        System.out.println("Committed: " + committed);
        System.out.println("Aborted: " + aborted);
        System.out.println("=".repeat(60));
    }
}
