import java.io.IOException;
import java.util.Map;

/**
 * Write-Ahead Log Demonstration
 */
public class WALDemo {
    
    public static void main(String[] args) throws IOException, InterruptedException {
        System.out.println("=".repeat(70));
        System.out.println("WRITE-AHEAD LOG (WAL) DEMONSTRATION");
        System.out.println("=".repeat(70));
        
        testBasicWAL();
        testCrashRecovery();
        testCheckpointing();
        testDurabilityGuarantees();
    }
    
    private static void testBasicWAL() throws IOException {
        System.out.println("\n1. BASIC WRITE-AHEAD LOG");
        System.out.println("-".repeat(70));
        
        Database db = new Database("wal_data/test1.log", 10);
        
        System.out.println("\nPerforming operations:");
        db.put("user:1", "Alice");
        db.put("user:2", "Bob");
        db.put("user:3", "Charlie");
        
        System.out.println("\nReading data:");
        System.out.println("  user:1 = " + db.get("user:1"));
        System.out.println("  user:2 = " + db.get("user:2"));
        System.out.println("  user:3 = " + db.get("user:3"));
        
        db.printStats();
        db.close();
        
        System.out.println("\nKey Concept:");
        System.out.println("  • Every write goes to WAL BEFORE modifying data");
        System.out.println("  • WAL is synced to disk (durability)");
        System.out.println("  • If crash occurs, can replay WAL to recover");
    }
    
    private static void testCrashRecovery() throws IOException {
        System.out.println("\n\n2. CRASH RECOVERY");
        System.out.println("-".repeat(70));
        
        // Phase 1: Normal operations
        System.out.println("\n--- Phase 1: Normal Operations ---");
        Database db = new Database("wal_data/test2.log", 10);
        
        db.put("account:101", "balance=1000");
        db.put("account:102", "balance=2000");
        db.put("account:103", "balance=1500");
        
        System.out.println("\nData before crash:");
        for (Map.Entry<String, String> entry : db.getAllData().entrySet()) {
            System.out.println("  " + entry.getKey() + " = " + entry.getValue());
        }
        
        // Phase 2: Simulate crash (without checkpoint)
        db.simulateCrash();
        
        // Phase 3: Recovery
        System.out.println("\n--- Phase 2: Recovery After Crash ---");
        Database recoveredDb = new Database("wal_data/test2.log", 10);
        
        System.out.println("\nData after recovery:");
        for (Map.Entry<String, String> entry : recoveredDb.getAllData().entrySet()) {
            System.out.println("  " + entry.getKey() + " = " + entry.getValue());
        }
        
        recoveredDb.close();
        
        System.out.println("\nResult: All data recovered! ✓");
        System.out.println("Benefit: No data loss despite crash");
    }
    
    private static void testCheckpointing() throws IOException {
        System.out.println("\n\n3. CHECKPOINTING");
        System.out.println("-".repeat(70));
        
        Database db = new Database("wal_data/test3.log", 5); // Checkpoint every 5 ops
        
        System.out.println("\nPerforming 12 operations...");
        for (int i = 1; i <= 12; i++) {
            db.put("key" + i, "value" + i);
        }
        
        db.printStats();
        
        System.out.println("\nCheckpointing process:");
        System.out.println("  1. Persist in-memory data to disk");
        System.out.println("  2. Truncate WAL (remove old entries)");
        System.out.println("  3. Keep only recent uncommitted entries");
        
        System.out.println("\nBenefit:");
        System.out.println("  • Prevents WAL from growing indefinitely");
        System.out.println("  • Faster recovery (fewer entries to replay)");
        System.out.println("  • Balances durability and performance");
        
        db.close();
    }
    
    private static void testDurabilityGuarantees() throws IOException, InterruptedException {
        System.out.println("\n\n4. DURABILITY GUARANTEES");
        System.out.println("-".repeat(70));
        
        System.out.println("\nScenario: Power failure during write");
        System.out.println("\n--- Without WAL ---");
        System.out.println("1. Start writing to data file");
        System.out.println("2. 💥 Power failure!");
        System.out.println("3. Data file corrupted");
        System.out.println("4. ✗ Data lost");
        
        System.out.println("\n--- With WAL ---");
        Database db = new Database("wal_data/test4.log", 10);
        
        System.out.println("1. Write to WAL (synced to disk)");
        db.put("critical:data", "important_value");
        
        System.out.println("2. 💥 Power failure before data file update!");
        db.simulateCrash();
        
        System.out.println("3. Recovery: Replay WAL");
        Database recoveredDb = new Database("wal_data/test4.log", 10);
        
        System.out.println("4. ✓ Data recovered: " + 
            recoveredDb.get("critical:data"));
        
        recoveredDb.close();
        
        System.out.println("\nDurability Guarantees:");
        System.out.println("  • WAL synced to disk (fsync)");
        System.out.println("  • Survives power failures");
        System.out.println("  • Survives process crashes");
        System.out.println("  • ACID compliance (Durability)");
        
        System.out.println("\nReal-World Usage:");
        System.out.println("  • PostgreSQL: pg_wal directory");
        System.out.println("  • MySQL InnoDB: ib_logfile");
        System.out.println("  • SQLite: WAL mode");
        System.out.println("  • Redis: AOF (Append-Only File)");
        System.out.println("  • Kafka: Commit log");
    }
}
