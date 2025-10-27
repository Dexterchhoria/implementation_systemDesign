import java.math.BigDecimal;
import java.util.List;

/**
 * Event Sourcing Demonstration
 */
public class EventSourcingDemo {
    
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=".repeat(70));
        System.out.println("EVENT SOURCING DEMONSTRATION");
        System.out.println("=".repeat(70));
        
        testBasicEventSourcing();
        testEventReplay();
        testSnapshots();
        testCQRS();
        testConcurrencyControl();
    }
    
    private static void testBasicEventSourcing() {
        System.out.println("\n1. BASIC EVENT SOURCING");
        System.out.println("-".repeat(70));
        
        EventStore eventStore = new EventStore();
        SnapshotStore snapshotStore = new SnapshotStore(5);
        BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);
        
        System.out.println("Creating bank account...");
        BankAccount account = new BankAccount();
        account.createAccount("ACC-001", "Alice", new BigDecimal("1000.00"));
        repository.save(account);
        
        System.out.println("\nPerforming transactions...");
        account.deposit(new BigDecimal("500.00"), "Salary");
        account.withdraw(new BigDecimal("200.00"), "Rent");
        account.deposit(new BigDecimal("100.00"), "Freelance");
        repository.save(account);
        
        System.out.println("\nFinal state: " + account);
        
        eventStore.printStats();
        
        System.out.println("\nKey Concept:");
        System.out.println("  • State is derived from events, not stored directly");
        System.out.println("  • Events are immutable and append-only");
        System.out.println("  • Complete audit trail of all changes");
    }
    
    private static void testEventReplay() {
        System.out.println("\n\n2. EVENT REPLAY");
        System.out.println("-".repeat(70));
        
        EventStore eventStore = new EventStore();
        SnapshotStore snapshotStore = new SnapshotStore(5);
        BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);
        
        System.out.println("Creating account and performing transactions...");
        BankAccount account = new BankAccount();
        account.createAccount("ACC-002", "Bob", new BigDecimal("2000.00"));
        account.deposit(new BigDecimal("300.00"), "Bonus");
        account.withdraw(new BigDecimal("150.00"), "Shopping");
        account.deposit(new BigDecimal("250.00"), "Gift");
        repository.save(account);
        
        System.out.println("\nCurrent state: " + account);
        
        System.out.println("\n--- Time Travel: Replaying Events ---");
        System.out.println("\nRebuilding account state from events:");
        
        List<Event> events = eventStore.getEvents("ACC-002");
        BankAccount replayedAccount = new BankAccount();
        
        for (int i = 0; i < events.size(); i++) {
            Event event = events.get(i);
            replayedAccount.loadFromHistory(List.of(event));
            System.out.println("  After event " + (i + 1) + ": " + replayedAccount);
        }
        
        System.out.println("\nBenefit: Can reconstruct state at any point in time!");
    }
    
    private static void testSnapshots() {
        System.out.println("\n\n3. SNAPSHOTS (PERFORMANCE OPTIMIZATION)");
        System.out.println("-".repeat(70));
        
        EventStore eventStore = new EventStore();
        SnapshotStore snapshotStore = new SnapshotStore(5); // Snapshot every 5 events
        BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);
        
        System.out.println("Creating account with many transactions...");
        BankAccount account = new BankAccount();
        account.createAccount("ACC-003", "Charlie", new BigDecimal("5000.00"));
        repository.save(account);
        
        System.out.println("\nPerforming 12 transactions...");
        for (int i = 1; i <= 12; i++) {
            if (i % 2 == 0) {
                account.deposit(new BigDecimal("100.00"), "Transaction " + i);
            } else {
                account.withdraw(new BigDecimal("50.00"), "Transaction " + i);
            }
            repository.save(account);
        }
        
        System.out.println("\nFinal state: " + account);
        
        snapshotStore.printStats();
        
        System.out.println("\n--- Loading Account (with snapshot optimization) ---");
        BankAccount loadedAccount = repository.load("ACC-003");
        System.out.println("Loaded state: " + loadedAccount);
        
        System.out.println("\nBenefit:");
        System.out.println("  • Without snapshot: Replay 13 events");
        System.out.println("  • With snapshot: Load snapshot + replay 3 events");
        System.out.println("  • Performance improvement for aggregates with many events");
    }
    
    private static void testCQRS() {
        System.out.println("\n\n4. CQRS (COMMAND QUERY RESPONSIBILITY SEGREGATION)");
        System.out.println("-".repeat(70));
        
        EventStore eventStore = new EventStore();
        SnapshotStore snapshotStore = new SnapshotStore(10);
        BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);
        AccountBalanceProjection projection = new AccountBalanceProjection();
        
        System.out.println("Creating multiple accounts...");
        
        // Account 1
        BankAccount account1 = new BankAccount();
        account1.createAccount("ACC-101", "Alice", new BigDecimal("1000.00"));
        account1.deposit(new BigDecimal("500.00"), "Salary");
        repository.save(account1);
        
        // Account 2
        BankAccount account2 = new BankAccount();
        account2.createAccount("ACC-102", "Bob", new BigDecimal("2000.00"));
        account2.withdraw(new BigDecimal("300.00"), "Rent");
        repository.save(account2);
        
        // Account 3
        BankAccount account3 = new BankAccount();
        account3.createAccount("ACC-103", "Charlie", new BigDecimal("1500.00"));
        account3.deposit(new BigDecimal("200.00"), "Bonus");
        account3.closeAccount("Moving to another bank");
        repository.save(account3);
        
        System.out.println("\n--- Building Read Model (Projection) ---");
        List<Event> allEvents = eventStore.getAllEvents();
        projection.rebuild(allEvents);
        
        projection.printStats();
        
        System.out.println("\nCQRS Benefits:");
        System.out.println("  • Write model (events): Optimized for commands");
        System.out.println("  • Read model (projection): Optimized for queries");
        System.out.println("  • Can have multiple projections for different views");
        System.out.println("  • Scales reads and writes independently");
    }
    
    private static void testConcurrencyControl() {
        System.out.println("\n\n5. OPTIMISTIC CONCURRENCY CONTROL");
        System.out.println("-".repeat(70));
        
        EventStore eventStore = new EventStore();
        SnapshotStore snapshotStore = new SnapshotStore(10);
        BankAccountRepository repository = new BankAccountRepository(eventStore, snapshotStore);
        
        System.out.println("Creating account...");
        BankAccount account = new BankAccount();
        account.createAccount("ACC-201", "David", new BigDecimal("1000.00"));
        repository.save(account);
        
        System.out.println("\nSimulating concurrent modifications:");
        
        // User 1 loads account
        System.out.println("\nUser 1: Loading account (version 1)");
        BankAccount user1Account = repository.load("ACC-201");
        
        // User 2 loads account
        System.out.println("User 2: Loading account (version 1)");
        BankAccount user2Account = repository.load("ACC-201");
        
        // User 1 makes a deposit
        System.out.println("\nUser 1: Depositing $500");
        user1Account.deposit(new BigDecimal("500.00"), "User 1 deposit");
        repository.save(user1Account);
        System.out.println("User 1: Success! (version now 2)");
        
        // User 2 tries to withdraw (will fail due to version conflict)
        System.out.println("\nUser 2: Attempting to withdraw $200");
        user2Account.withdraw(new BigDecimal("200.00"), "User 2 withdrawal");
        
        try {
            repository.save(user2Account);
            System.out.println("User 2: Success!");
        } catch (EventStore.ConcurrencyException e) {
            System.out.println("User 2: FAILED - " + e.getMessage());
            System.out.println("User 2: Must reload and retry");
            
            // Reload and retry
            user2Account = repository.load("ACC-201");
            user2Account.withdraw(new BigDecimal("200.00"), "User 2 withdrawal (retry)");
            repository.save(user2Account);
            System.out.println("User 2: Retry successful!");
        }
        
        System.out.println("\nFinal state: " + user2Account);
        
        System.out.println("\nBenefit:");
        System.out.println("  • Prevents lost updates");
        System.out.println("  • Version-based conflict detection");
        System.out.println("  • No database locks needed");
    }
}
