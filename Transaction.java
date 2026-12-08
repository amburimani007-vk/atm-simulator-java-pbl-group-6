import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Transaction(String id, String accountNumber, LocalDateTime dateTime,
                          Type type, BigDecimal amount, BigDecimal remainingBalance) {
    public enum Type {
        DEPOSIT, WITHDRAWAL
    }

    BigDecimal previousBalance() {
        return type == Type.DEPOSIT ? remainingBalance.subtract(amount)
                : remainingBalance.add(amount);
    }
}
