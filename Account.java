import java.math.BigDecimal;

public final class Account {
    private final String number;
    private final String name;
    private final String pinHash;
    private final String salt;
    private final BigDecimal balance;

    public Account(String number, String name, String pinHash, String salt, BigDecimal balance) {
        this.number = number;
        this.name = name;
        this.pinHash = pinHash;
        this.salt = salt;
        this.balance = balance;
    }

    public String number() { return number; }
    public String name() { return name; }
    public BigDecimal balance() { return balance; }
    String pinHash() { return pinHash; }
    String salt() { return salt; }

    Account withBalance(BigDecimal newBalance) {
        return new Account(number, name, pinHash, salt, newBalance);
    }

    Account withPin(String newHash, String newSalt) {
        return new Account(number, name, newHash, newSalt, balance);
    }
}
