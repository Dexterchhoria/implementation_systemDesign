import java.util.*;

/**
 * Two-Phase Commit Demonstration
 */
public class TwoPhaseCommitDemo {
    
    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("TWO-PHASE COMMIT (2PC) DEMONSTRATION");
        System.out.println("=".repeat(70));
        
        testSuccessfulTransaction();
        testParticipantFailure();
        testCoordinatorFailure();
        testBankTransfer();
    }
    
    private static void testSuccessfulTransaction() {
        System.out.println("\n1. SUCCESSFUL DISTRIBUTED TRANSACTION");
        System.out.println("-".repeat(70));
        
        // Create coordinator
        TransactionCoordinator coordinator = new TransactionCoordinator("COORD-1");
        
        // Create participants (databases)
        Participant db1 = new Participant("DB-1", "User Database");
        Participant db2 = new Participant("DB-2", "Order Database");
        Participant db3 = new Participant("DB-3", "Inventory Database");
        
        coordinator.registerParticipant(db1);
        coordinator.registerParticipant(db2);
        coordinator.registerParticipant(db3);
        
        System.out.println("\nScenario: Create order across 3 databases");
        
        // Prepare transaction changes
        Map<Participant, Map<String, String>> changes = new HashMap<>();
        
        Map<String, String> userChanges = new HashMap<>();
        userChanges.put("user:123:orders", "order-456");
        changes.put(db1, userChanges);
        
        Map<String, String> orderChanges = new HashMap<>();
        orderChanges.put("order:456", "user=123,item=laptop,qty=1");
        changes.put(db2, orderChanges);
        
        Map<String, String> inventoryChanges = new HashMap<>();
        inventoryChanges.put("item:laptop:stock", "99");
        changes.put(db3, inventoryChanges);
        
        // Execute transaction
        boolean success = coordinator.executeTransaction(changes);
        
        System.out.println("\nResult: " + (success ? "SUCCESS ✓" : "FAILED ✗"));
        
        // Verify data
        System.out.println("\nData after transaction:");
        System.out.println("  DB-1: " + db1.get("user:123:orders"));
        System.out.println("  DB-2: " + db2.get("order:456"));
        System.out.println("  DB-3: " + db3.get("item:laptop:stock"));
        
        System.out.println("\nKey Concept:");
        System.out.println("  • Phase 1: All participants prepare (vote YES/NO)");
        System.out.println("  • Phase 2: If all YES → commit, else → abort");
        System.out.println("  • Atomic: All or nothing");
    }
    
    private static void testParticipantFailure() {
        System.out.println("\n\n2. PARTICIPANT FAILURE (ABORT)");
        System.out.println("-".repeat(70));
        
        TransactionCoordinator coordinator = new TransactionCoordinator("COORD-2");
        
        Participant db1 = new Participant("DB-1", "Account Database");
        Participant db2 = new Participant("DB-2", "Transaction Log");
        Participant db3 = new Participant("DB-3", "Audit Database");
        
        coordinator.registerParticipant(db1);
        coordinator.registerParticipant(db2);
        coordinator.registerParticipant(db3);
        
        System.out.println("\nScenario: DB-2 fails during prepare phase");
        
        // Simulate DB-2 failure
        db2.setAvailable(false);
        
        Map<Participant, Map<String, String>> changes = new HashMap<>();
        
        Map<String, String> changes1 = new HashMap<>();
        changes1.put("account:123:balance", "1000");
        changes.put(db1, changes1);
        
        Map<String, String> changes2 = new HashMap<>();
        changes2.put("txn:789", "debit=100");
        changes.put(db2, changes2);
        
        Map<String, String> changes3 = new HashMap<>();
        changes3.put("audit:789", "timestamp=now");
        changes.put(db3, changes3);
        
        boolean success = coordinator.executeTransaction(changes);
        
        System.out.println("\nResult: " + (success ? "SUCCESS ✓" : "FAILED ✗"));
        
        System.out.println("\nData after transaction:");
        System.out.println("  DB-1: " + db1.get("account:123:balance") + " (null = not committed)");
        System.out.println("  DB-2: " + db2.get("txn:789") + " (null = not committed)");
        System.out.println("  DB-3: " + db3.get("audit:789") + " (null = not committed)");
        
        System.out.println("\nBenefit:");
        System.out.println("  • One failure → entire transaction aborted");
        System.out.println("  • No partial updates");
        System.out.println("  • Data consistency maintained");
    }
    
    private static void testCoordinatorFailure() {
        System.out.println("\n\n3. COORDINATOR FAILURE (BLOCKING PROBLEM)");
        System.out.println("-".repeat(70));
        
        System.out.println("\nScenario: Coordinator crashes after Phase 1");
        System.out.println("\nProblem:");
        System.out.println("  1. Coordinator sends PREPARE to all participants");
        System.out.println("  2. All participants vote YES and wait");
        System.out.println("  3. 💥 Coordinator crashes before sending COMMIT/ABORT");
        System.out.println("  4. Participants are BLOCKED (holding locks)");
        
        System.out.println("\nConsequences:");
        System.out.println("  ✗ Participants cannot commit (no decision from coordinator)");
        System.out.println("  ✗ Participants cannot abort (might have been commit)");
        System.out.println("  ✗ Resources locked indefinitely");
        System.out.println("  ✗ System unavailable");
        
        System.out.println("\nSolutions:");
        System.out.println("  1. Timeout: Abort after timeout (may cause inconsistency)");
        System.out.println("  2. Coordinator recovery: Read log and complete transaction");
        System.out.println("  3. Use 3PC (Three-Phase Commit) instead");
        
        System.out.println("\nThis is the main weakness of 2PC!");
    }
    
    private static void testBankTransfer() {
        System.out.println("\n\n4. REAL-WORLD EXAMPLE: BANK TRANSFER");
        System.out.println("-".repeat(70));
        
        TransactionCoordinator coordinator = new TransactionCoordinator("COORD-BANK");
        
        Participant bankA = new Participant("BANK-A", "Bank A");
        Participant bankB = new Participant("BANK-B", "Bank B");
        Participant clearingHouse = new Participant("CLEARING", "Clearing House");
        
        coordinator.registerParticipant(bankA);
        coordinator.registerParticipant(bankB);
        coordinator.registerParticipant(clearingHouse);
        
        System.out.println("\nScenario: Transfer $500 from Bank A to Bank B");
        
        // Initial balances
        Map<String, String> initA = new HashMap<>();
        initA.put("account:alice:balance", "1000");
        bankA.prepare("INIT", initA);
        bankA.commit("INIT");
        
        Map<String, String> initB = new HashMap<>();
        initB.put("account:bob:balance", "500");
        bankB.prepare("INIT", initB);
        bankB.commit("INIT");
        
        System.out.println("\nInitial state:");
        System.out.println("  Bank A (Alice): $" + bankA.get("account:alice:balance"));
        System.out.println("  Bank B (Bob): $" + bankB.get("account:bob:balance"));
        
        // Transfer transaction
        Map<Participant, Map<String, String>> transfer = new HashMap<>();
        
        Map<String, String> debit = new HashMap<>();
        debit.put("account:alice:balance", "500");  // Deduct $500
        transfer.put(bankA, debit);
        
        Map<String, String> credit = new HashMap<>();
        credit.put("account:bob:balance", "1000");  // Add $500
        transfer.put(bankB, credit);
        
        Map<String, String> record = new HashMap<>();
        record.put("transfer:123", "from=alice,to=bob,amount=500");
        transfer.put(clearingHouse, record);
        
        System.out.println("\nExecuting transfer...");
        boolean success = coordinator.executeTransaction(transfer);
        
        System.out.println("\nFinal state:");
        System.out.println("  Bank A (Alice): $" + bankA.get("account:alice:balance"));
        System.out.println("  Bank B (Bob): $" + bankB.get("account:bob:balance"));
        System.out.println("  Clearing House: " + clearingHouse.get("transfer:123"));
        
        System.out.println("\nResult: " + (success ? "Transfer completed ✓" : "Transfer failed ✗"));
        
        coordinator.printStats();
        
        System.out.println("\nReal-World Usage:");
        System.out.println("  • Banking: Inter-bank transfers");
        System.out.println("  • E-commerce: Order + Payment + Inventory");
        System.out.println("  • Microservices: Distributed transactions");
        System.out.println("  • Databases: XA transactions (MySQL, PostgreSQL)");
    }
    
    public static void main2(String[] args) {
        System.out.println("\n\n5. FAILURE SCENARIOS");
        System.out.println("-".repeat(70));
        
        TransactionCoordinator coordinator = new TransactionCoordinator("COORD-TEST");
        
        Participant db1 = new Participant("DB-1", "Database 1");
        Participant db2 = new Participant("DB-2", "Database 2");
        Participant db3 = new Participant("DB-3", "Database 3");
        
        coordinator.registerParticipant(db1);
        coordinator.registerParticipant(db2);
        coordinator.registerParticipant(db3);
        
        // Set random failure probability
        db2.setFailureProbability(0.5);  // 50% chance of failure
        
        System.out.println("\nRunning 5 transactions with 50% failure rate on DB-2:");
        
        int successCount = 0;
        for (int i = 1; i <= 5; i++) {
            Map<Participant, Map<String, String>> changes = new HashMap<>();
            
            Map<String, String> c1 = new HashMap<>();
            c1.put("key" + i, "value" + i);
            changes.put(db1, c1);
            changes.put(db2, c1);
            changes.put(db3, c1);
            
            System.out.println("\nTransaction " + i + ":");
            boolean success = coordinator.executeTransaction(changes);
            if (success) successCount++;
        }
        
        System.out.println("\n\nResults: " + successCount + "/5 transactions succeeded");
        coordinator.printStats();
    }
}
