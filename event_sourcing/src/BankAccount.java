import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Bank Account Aggregate
 * State is rebuilt from events (event replay)
 */
public class BankAccount {
    private String accountId;
    private String accountHolder;
    private BigDecimal balance;
    private long version;
    private boolean closed;
    private List<Event> uncommittedEvents;
    
    public BankAccount() {
        this.uncommittedEvents = new ArrayList<>();
        this.balance = BigDecimal.ZERO;
        this.version = 0;
        this.closed = false;
    }
    
    // ========== Commands (write operations) ==========
    
    public void createAccount(String accountId, String accountHolder, BigDecimal initialBalance) {
        if (this.accountId != null) {
            throw new IllegalStateException("Account already created");
        }
        
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Initial balance cannot be negative");
        }
        
        applyEvent(new BankAccountEvents.AccountCreated(
            accountId, version + 1, accountHolder, initialBalance));
    }
    
    public void deposit(BigDecimal amount, String description) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        
        applyEvent(new BankAccountEvents.MoneyDeposited(
            accountId, version + 1, amount, description));
    }
    
    public void withdraw(BigDecimal amount, String description) {
        if (closed) {
            throw new IllegalStateException("Account is closed");
        }
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        
        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        
        applyEvent(new BankAccountEvents.MoneyWithdrawn(
            accountId, version + 1, amount, description));
    }
    
    public void closeAccount(String reason) {
        if (closed) {
            throw new IllegalStateException("Account already closed");
        }
        
        applyEvent(new BankAccountEvents.AccountClosed(
            accountId, version + 1, reason));
    }
    
    // ========== Event Application (state changes) ==========
    
    private void applyEvent(Event event) {
        apply(event);
        uncommittedEvents.add(event);
    }
    
    private void apply(Event event) {
        if (event instanceof BankAccountEvents.AccountCreated) {
            applyAccountCreated((BankAccountEvents.AccountCreated) event);
        } else if (event instanceof BankAccountEvents.MoneyDeposited) {
            applyMoneyDeposited((BankAccountEvents.MoneyDeposited) event);
        } else if (event instanceof BankAccountEvents.MoneyWithdrawn) {
            applyMoneyWithdrawn((BankAccountEvents.MoneyWithdrawn) event);
        } else if (event instanceof BankAccountEvents.AccountClosed) {
            applyAccountClosed((BankAccountEvents.AccountClosed) event);
        }
        
        this.version = event.getVersion();
    }
    
    private void applyAccountCreated(BankAccountEvents.AccountCreated event) {
        this.accountId = event.getAggregateId();
        this.accountHolder = event.getAccountHolder();
        this.balance = event.getInitialBalance();
    }
    
    private void applyMoneyDeposited(BankAccountEvents.MoneyDeposited event) {
        this.balance = this.balance.add(event.getAmount());
    }
    
    private void applyMoneyWithdrawn(BankAccountEvents.MoneyWithdrawn event) {
        this.balance = this.balance.subtract(event.getAmount());
    }
    
    private void applyAccountClosed(BankAccountEvents.AccountClosed event) {
        this.closed = true;
    }
    
    // ========== Event Replay ==========
    
    public void loadFromHistory(List<Event> events) {
        for (Event event : events) {
            apply(event);
        }
    }
    
    // ========== Getters ==========
    
    public List<Event> getUncommittedEvents() {
        return new ArrayList<>(uncommittedEvents);
    }
    
    public void markEventsAsCommitted() {
        uncommittedEvents.clear();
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
    
    @Override
    public String toString() {
        return String.format("BankAccount[id=%s, holder=%s, balance=$%.2f, version=%d, closed=%s]",
            accountId, accountHolder, balance, version, closed);
    }
}
