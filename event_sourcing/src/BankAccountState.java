import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Serializable state for snapshots
 */
public class BankAccountState implements Serializable {
    private final String accountId;
    private final String accountHolder;
    private final BigDecimal balance;
    private final long version;
    private final boolean closed;
    
    public BankAccountState(String accountId, String accountHolder, 
                           BigDecimal balance, long version, boolean closed) {
        this.accountId = accountId;
        this.accountHolder = accountHolder;
        this.balance = balance;
        this.version = version;
        this.closed = closed;
    }
    
    public static BankAccountState fromAggregate(BankAccount account) {
        return new BankAccountState(
            account.getAccountId(),
            account.getAccountHolder(),
            account.getBalance(),
            account.getVersion(),
            account.isClosed()
        );
    }
    
    public BankAccount toAggregate() {
        BankAccount account = new BankAccount();
        // Use reflection or a special constructor to restore state
        // For simplicity, we'll replay from events in the repository
        return account;
    }
    
    public String getAccountId() {
        return accountId;
    }
    
    public String getAccountHolder() {
        return accountHolder;
    }
    
    public BigDecimal getBalance() {
        return balance;
    }
    
    public long getVersion() {
        return version;
    }
    
    public boolean isClosed() {
        return closed;
    }
}
