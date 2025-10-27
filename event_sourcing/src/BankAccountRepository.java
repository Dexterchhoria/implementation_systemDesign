import java.util.List;
import java.util.Optional;

/**
 * Repository for Bank Accounts
 * Handles loading from events and snapshots
 */
public class BankAccountRepository {
    private final EventStore eventStore;
    private final SnapshotStore snapshotStore;
    
    public BankAccountRepository(EventStore eventStore, SnapshotStore snapshotStore) {
        this.eventStore = eventStore;
        this.snapshotStore = snapshotStore;
    }
    
    /**
     * Load account from event store (with snapshot optimization)
     */
    public BankAccount load(String accountId) {
        BankAccount account = new BankAccount();
        
        // Try to load from snapshot first
        Optional<Snapshot> snapshot = snapshotStore.getSnapshot(accountId);
        
        if (snapshot.isPresent()) {
            System.out.println("[Repository] Loading from snapshot at version " + 
                snapshot.get().getVersion());
            
            // Restore from snapshot
            BankAccountState state = (BankAccountState) snapshot.get().getState();
            account = state.toAggregate();
            
            // Load events after snapshot
            List<Event> events = eventStore.getEventsFromVersion(
                accountId, snapshot.get().getVersion() + 1);
            
            System.out.println("[Repository] Replaying " + events.size() + 
                " events after snapshot");
            account.loadFromHistory(events);
            
        } else {
            System.out.println("[Repository] No snapshot found, replaying all events");
            
            // Load all events
            List<Event> events = eventStore.getEvents(accountId);
            System.out.println("[Repository] Replaying " + events.size() + " events");
            account.loadFromHistory(events);
        }
        
        return account;
    }
    
    /**
     * Save account (append events to store)
     */
    public void save(BankAccount account) {
        List<Event> uncommittedEvents = account.getUncommittedEvents();
        
        // Append events to store
        for (Event event : uncommittedEvents) {
            eventStore.append(event);
        }
        
        account.markEventsAsCommitted();
        
        // Create snapshot if needed
        if (snapshotStore.shouldCreateSnapshot(account.getVersion())) {
            BankAccountState state = BankAccountState.fromAggregate(account);
            Snapshot snapshot = new Snapshot(
                account.getAccountId(), 
                account.getVersion(), 
                state);
            snapshotStore.saveSnapshot(snapshot);
        }
    }
}
