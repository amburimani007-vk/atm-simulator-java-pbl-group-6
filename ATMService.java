import java.io.IOException;
import java.math.BigDecimal;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class ATMService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final FileManager files;
    private String accountNumber;

    public ATMService(FileManager files) {
        this.files = files;
    }

    public Account login(String number, String pin) throws IOException {
        number = number.strip();
        require(!number.isEmpty() && !pin.isEmpty(), "Enter your account number and PIN.");
        require(number.matches("[0-9]{8}"), "Account number must have eight digits.");
        require(pin.matches("[0-9]{4}"), "PIN must have four digits.");
        Account account = files.findAccount(number);
        require(account != null, "Account number was not found.");
        require(matchesPin(account, pin), "Incorrect PIN.");
        accountNumber = number;
        return account;
    }

    public void logout() {
        accountNumber = null;
    }

    public Account currentAccount() throws IOException {
        require(accountNumber != null, "Log in to continue.");
        return files.findAccount(accountNumber);
    }

    public BigDecimal balance() throws IOException {
        return currentAccount().balance();
    }

    public Transaction deposit(String input) throws IOException {
        return moveCash(input, Transaction.Type.DEPOSIT);
    }

    public Transaction withdraw(String input) throws IOException {
        return moveCash(input, Transaction.Type.WITHDRAWAL);
    }

    private Transaction moveCash(String input, Transaction.Type type) throws IOException {
        Account account = currentAccount();
        BigDecimal amount = parseAmount(input);
        BigDecimal remaining = type == Transaction.Type.DEPOSIT
                ? account.balance().add(amount) : account.balance().subtract(amount);
        require(remaining.signum() >= 0, "Insufficient balance. Enter a smaller amount.");
        Transaction transaction = new Transaction(UUID.randomUUID().toString(), account.number(),
                LocalDateTime.now(), type, amount, remaining);
        files.saveTransaction(transaction);
        return transaction;
    }

    public List<Transaction> history() throws IOException {
        return files.history(currentAccount().number());
    }

    public void changePin(String currentPin, String newPin, String confirmation) throws IOException {
        Account account = currentAccount();
        require(matchesPin(account, currentPin), "Current PIN is incorrect.");
        require(newPin.matches("[0-9]{4}"), "New PIN must have four digits.");
        require(newPin.equals(confirmation), "The new PIN and confirmation do not match.");
        Account updated = accountWithPin(account, newPin);
        files.savePin(updated);
    }

    static BigDecimal parseAmount(String input) {
        String amount = input.strip();
        require(amount.matches("-?(?:[0-9]+(?:\\.[0-9]+)?|\\.[0-9]+)"),
                "Enter a numeric amount, for example 500 or 500.50.");
        BigDecimal value = new BigDecimal(amount);
        require(value.scale() <= 2, "Use at most two decimal places.");
        require(value.signum() > 0, "Amount must be greater than zero.");
        return value.setScale(2);
    }

    static Account accountWithPin(Account account, String pin) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return account.withPin(Base64.getEncoder().encodeToString(hash(pin, salt)),
                Base64.getEncoder().encodeToString(salt));
    }

    private static boolean matchesPin(Account account, String pin) {
        if (!pin.matches("[0-9]{4}")) {
            return false;
        }
        Base64.Decoder decoder = Base64.getDecoder();
        return MessageDigest.isEqual(decoder.decode(account.pinHash()),
                hash(pin, decoder.decode(account.salt())));
    }

    private static byte[] hash(String pin, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 120_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The Java runtime could not hash the PIN.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
