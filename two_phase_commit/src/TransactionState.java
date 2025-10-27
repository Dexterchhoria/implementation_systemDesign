/**
 * Transaction states in 2PC protocol
 */
public enum TransactionState {
    INIT,           // Transaction initialized
    PREPARING,      // Phase 1: Preparing
    PREPARED,       // Phase 1: Ready to commit
    COMMITTING,     // Phase 2: Committing
    COMMITTED,      // Phase 2: Successfully committed
    ABORTING,       // Phase 2: Aborting
    ABORTED         // Phase 2: Successfully aborted
}
