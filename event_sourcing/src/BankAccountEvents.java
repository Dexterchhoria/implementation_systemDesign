import java.math.BigDecimal;

/**
 * Domain events for bank account
 */
public class BankAccountEvents {
    
    public static class AccountCreated extends Event {
        private final String accountHolder;
        private final BigDecimal initialBalance;
        
        public AccountCreated(String aggregateId, long version, String accountHolder, BigDecimal initialBalance) {
            super(aggregateId, version, "AccountCreated");
            this.accountHolder = accountHolder;
            this.initialBalance = initialBalance;
        }
        
        public String getAccountHolder() {
            return accountHolder;
        }
        
        public BigDecimal getInitialBalance() {
            return initialBalance;
        }
    }
    
    public static class MoneyDeposited extends Event {
        private final BigDecimal amount;
        private final String description;
        
        public MoneyDeposited(String aggregateId, long version, BigDecimal amount, String description) {
            super(aggregateId, version, "MoneyDeposited");
            this.amount = amount;
            this.description = description;
        }
        
        public BigDecimal getAmount() {
            return amount;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    public static class MoneyWithdrawn extends Event {
        private final BigDecimal amount;
        private final String description;
        
        public MoneyWithdrawn(String aggregateId, long version, BigDecimal amount, String description) {
            super(aggregateId, version, "MoneyWithdrawn");
            this.amount = amount;
            this.description = description;
        }
        
        public BigDecimal getAmount() {
            return amount;
        }
        
        public String getDescription() {
            return description;
        }
    }
    
    public static class AccountClosed extends Event {
        private final String reason;
        
        public AccountClosed(String aggregateId, long version, String reason) {
            super(aggregateId, version, "AccountClosed");
            this.reason = reason;
        }
        
        public String getReason() {
            return reason;
        }
    }
}
