import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Read Model (CQRS) - Optimized for queries
 * Updated by listening to events
 */
public class AccountBalanceProjection {
    private final Map<String, AccountBalance> balances;
    
    public AccountBalanceProjection() {
        this.balances = new ConcurrentHashMap<>();
    }
    
    /**
     * Handle events to update read model
     */
    public void handleEvent(Event event) {
        if (event instanceof BankAccountEvents.AccountCreated) {
            handleAccountCreated((BankAccountEvents.AccountCreated) event);
        } else if (event instanceof BankAccountEvents.MoneyDeposited) {
            handleMoneyDeposited((BankAccountEvents.MoneyDeposited) event);
        } else if (event instanceof BankAccountEvents.MoneyWithdrawn) {
            handleMoneyWithdrawn((BankAccountEvents.MoneyWithdrawn) event);
        } else if (event instanceof BankAccountEvents.AccountClosed) {
            handleAccountClosed((BankAccountEvents.AccountClosed) event);
        }
    }
    
    private void handleAccountCreated(BankAccountEvents.AccountCreated event) {
        balances.put(event.getAggregateId(), new AccountBalance(
            event.getAggregateId(),
            event.getAccountHolder(),
            event.getInitialBalance(),
            false
        ));
    }
    
    private void handleMoneyDeposited(BankAccountEvents.MoneyDeposited event) {
        AccountBalance balance = balances.get(event.getAggregateId());
        if (balance != null) {
            balance.balance = balance.balance.add(event.getAmount());
            balance.transactionCount++;
        }
    }
    
    private void handleMoneyWithdrawn(BankAccountEvents.MoneyWithdrawn event) {
        AccountBalance balance = balances.get(event.getAggregateId());
        if (balance != null) {
            balance.balance = balance.balance.subtract(event.getAmount());
            balance.transactionCount++;
        }
    }
    
    private void handleAccountClosed(BankAccountEvents.AccountClosed event) {
        AccountBalance balance = balances.get(event.getAggregateId());
        if (balance != null) {
            balance.closed = true;
        }
    }
    
    /**
     * Query methods (optimized for reads)
     */
    public AccountBalance getBalance(String accountId) {
        return balances.get(accountId);
    }
    
    public List<AccountBalance> getAllBalances() {
        return new ArrayList<>(balances.values());
    }
    
    public List<AccountBalance> getActiveAccounts() {
        List<AccountBalance> active = new ArrayList<>();
        for (AccountBalance balance : balances.values()) {
            if (!balance.closed) {
                active.add(balance);
            }
        }
        return active;
    }
    
    public BigDecimal getTotalBalance() {
        return balances.values().stream()
            .filter(b -> !b.closed)
            .map(b -> b.balance)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    
    /**
     * Rebuild projection from events (event replay)
     */
    public void rebuild(List<Event> events) {
        balances.clear();
        System.out.println("[Projection] Rebuilding from " + events.size() + " events...");
        for (Event event : events) {
            handleEvent(event);
        }
        System.out.println("[Projection] Rebuild complete");
    }
    
    public void printStats() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("ACCOUNT BALANCE PROJECTION (READ MODEL)");
        System.out.println("=".repeat(60));
        System.out.println("Total Accounts: " + balances.size());
        System.out.println("Active Accounts: " + getActiveAccounts().size());
        System.out.println("Total Balance: $" + getTotalBalance());
        System.out.println("\nAccount Details:");
        for (AccountBalance balance : balances.values()) {
            System.out.println("  " + balance);
        }
        System.out.println("=".repeat(60));
    }
    
    /**
     * Read model data structure
     */
    public static class AccountBalance {
        private final String accountId;
        private final String accountHolder;
        private BigDecimal balance;
        private boolean closed;
        private int transactionCount;
        
        public AccountBalance(String accountId, String accountHolder, 
                            BigDecimal balance, boolean closed) {
            this.accountId = accountId;
            this.accountHolder = accountHolder;
            this.balance = balance;
            this.closed = closed;
            this.transactionCount = 0;
        }
        
        @Override
        public String toString() {
            return String.format("%s (%s): $%.2f [%d txns] %s",
                accountHolder, accountId, balance, transactionCount,
                closed ? "(CLOSED)" : "");
        }
    }
}
