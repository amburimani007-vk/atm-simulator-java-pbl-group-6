import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public final class FileManager implements AutoCloseable {
    private static final String ACCOUNT_HEADER = "account_number,name,pin_hash,salt,balance";
    private static final String TRANSACTION_HEADER =
            "transaction_id,account_number,date_time,type,amount,remaining_balance";
    private final Path directory;
    private final Path accountFile;
    private final Path transactionFile;
    private final Path pendingFile;
    private final FileChannel lockChannel;
    private final FileLock lock;
    private Map<String, Account> accounts = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private boolean recoveryRequired;

    public FileManager(Path directory) throws IOException {
        this.directory = directory;
        accountFile = directory.resolve("accounts.csv");
        transactionFile = directory.resolve("transactions.csv");
        pendingFile = directory.resolve("pending.csv");
        Files.createDirectories(directory);
        lockChannel = FileChannel.open(directory.resolve(".atm.lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = lockChannel.tryLock();
            if (lock == null) {
                throw new IOException("Another simulator window is using this data folder.");
            }
            initialize();
        } catch (IOException | RuntimeException e) {
            lockChannel.close();
            if (e instanceof OverlappingFileLockException) {
                throw new IOException("Another simulator window is using this data folder.", e);
            }
            throw e;
        }
    }

    private void initialize() throws IOException {
        if (Files.notExists(accountFile) && Files.notExists(transactionFile)
                && Files.notExists(pendingFile)) {
            List<Account> demo = List.of(demo("10010001", "Student One", "1234", "10000.00"),
                    demo("10010002", "Student Two", "5678", "5000.00"));
            writeCsv(accountFile, ACCOUNT_HEADER, demo, FileManager::accountRow);
            try {
                writeCsv(transactionFile, TRANSACTION_HEADER, List.<Transaction>of(),
                        FileManager::transactionRow);
            } catch (IOException e) {
                try {
                    Files.delete(accountFile);
                } catch (IOException cleanup) {
                    e.addSuppressed(cleanup);
                }
                throw e;
            }
        }
        for (Account account : readCsv(accountFile, ACCOUNT_HEADER, FileManager::parseAccount)) {
            if (accounts.putIfAbsent(account.number(), account) != null) {
                throw new IOException("Duplicate account number in accounts.csv.");
            }
        }
        if (accounts.isEmpty()) {
            throw new IOException("accounts.csv has no accounts.");
        }
        transactions.addAll(readCsv(transactionFile, TRANSACTION_HEADER,
                FileManager::parseTransaction));
        if (Files.exists(pendingFile)) {
            List<Transaction> pending = readCsv(pendingFile, TRANSACTION_HEADER,
                    FileManager::parseTransaction);
            if (pending.size() != 1) {
                throw new IOException("Invalid pending.csv. Expected one transaction.");
            }
            applyTransaction(pending.getFirst());
        }
        validateHistory();
    }

    private static Account demo(String number, String name, String pin, String balance) {
        return ATMService.accountWithPin(
                new Account(number, name, "", "", new BigDecimal(balance)), pin);
    }

    Account findAccount(String number) throws IOException {
        requireAvailable();
        return accounts.get(number);
    }

    List<Transaction> history(String accountNumber) throws IOException {
        requireAvailable();
        return transactions.reversed().stream()
                .filter(transaction -> transaction.accountNumber().equals(accountNumber)).toList();
    }

    void savePin(Account updated) throws IOException {
        requireAvailable();
        writeAccount(updated);
    }

    void saveTransaction(Transaction transaction) throws IOException {
        requireAvailable();
        try {
            writeCsv(pendingFile, TRANSACTION_HEADER, List.of(transaction), FileManager::transactionRow);
            applyTransaction(transaction);
        } catch (IOException e) {
            recoveryRequired = true;
            throw new IOException(e.getMessage()
                    + " Reopen the simulator to check the outcome before retrying.", e);
        }
    }

    // Replaying the same journal row completes interrupted writes without a duplicate entry.
    private void applyTransaction(Transaction transaction) throws IOException {
        Account account = accounts.get(transaction.accountNumber());
        Transaction recorded = transactions.stream()
                .filter(entry -> entry.id().equals(transaction.id())).findFirst().orElse(null);
        if (account == null || (recorded != null && !recorded.equals(transaction))
                || (account.balance().compareTo(transaction.previousBalance()) != 0
                && account.balance().compareTo(transaction.remainingBalance()) != 0)) {
            throw new IOException("The pending transaction does not match the stored records.");
        }
        if (account.balance().compareTo(transaction.remainingBalance()) != 0) {
            writeAccount(account.withBalance(transaction.remainingBalance()));
        }
        if (recorded == null) {
            List<Transaction> updated = new ArrayList<>(transactions);
            updated.add(transaction);
            // Append a row to the staged history, then replace the live CSV in one move.
            writeCsv(transactionFile, TRANSACTION_HEADER, updated, FileManager::transactionRow);
            transactions.add(transaction);
        }
        Files.delete(pendingFile);
    }

    private void validateHistory() throws IOException {
        Set<String> ids = new HashSet<>();
        Map<String, BigDecimal> balances = new HashMap<>();
        for (Transaction transaction : transactions) {
            String number = transaction.accountNumber();
            BigDecimal previous = balances.put(number, transaction.remainingBalance());
            if (!ids.add(transaction.id()) || !accounts.containsKey(number)
                    || (previous != null && previous.compareTo(transaction.previousBalance()) != 0)) {
                throw new IOException("Invalid transaction sequence in transactions.csv.");
            }
        }
        for (var entry : balances.entrySet()) {
            if (accounts.get(entry.getKey()).balance().compareTo(entry.getValue()) != 0) {
                throw new IOException("Account balance and latest transaction do not match.");
            }
        }
    }

    private void writeAccount(Account updated) throws IOException {
        Map<String, Account> replacement = new LinkedHashMap<>(accounts);
        replacement.put(updated.number(), updated);
        writeCsv(accountFile, ACCOUNT_HEADER, replacement.values(), FileManager::accountRow);
        accounts = replacement;
    }

    private void requireAvailable() throws IOException {
        if (recoveryRequired) {
            throw new IOException("Reopen the simulator to recover the local records.");
        }
    }

    private <T> void writeCsv(Path target, String header, Iterable<T> records,
                              Function<T, String> format) throws IOException {
        Path temp = Files.createTempFile(directory, ".atm-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp,
                    StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                writer.write(header);
                writer.newLine();
                for (T record : records) {
                    writer.write(format.apply(record));
                    writer.newLine();
                }
            }
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static <T> List<T> readCsv(Path file, String header, Function<String, T> parse)
            throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            if (!header.equals(reader.readLine())) {
                throw new IOException("Invalid header in " + file.getFileName() + ".");
            }
            List<T> records = new ArrayList<>();
            int lineNumber = 1;
            for (String row; (row = reader.readLine()) != null;) {
                lineNumber++;
                try {
                    records.add(parse.apply(row));
                } catch (RuntimeException e) {
                    throw new IOException("Malformed " + file.getFileName()
                            + " at line " + lineNumber + ".", e);
                }
            }
            return records;
        }
    }

    private static Account parseAccount(String row) {
        String[] values = row.split(",", -1);
        var decoder = Base64.getDecoder();
        if (values.length != 5 || !values[0].matches("[0-9]{8}") || values[1].isBlank()
                || decoder.decode(values[2]).length != 32 || decoder.decode(values[3]).length != 16) {
            throw new IllegalArgumentException("Invalid account fields");
        }
        return new Account(values[0], values[1], values[2], values[3], storedMoney(values[4]));
    }

    private static Transaction parseTransaction(String row) {
        String[] values = row.split(",", -1);
        if (values.length != 6 || !UUID.fromString(values[0]).toString().equals(values[0])
                || !values[1].matches("[0-9]{8}")) {
            throw new IllegalArgumentException("Invalid transaction fields");
        }
        Transaction transaction = new Transaction(values[0], values[1], LocalDateTime.parse(values[2]),
                Transaction.Type.valueOf(values[3]), storedMoney(values[4]), storedMoney(values[5]));
        if (transaction.amount().signum() <= 0 || transaction.previousBalance().signum() < 0) {
            throw new IllegalArgumentException("Invalid transaction amount or balance");
        }
        return transaction;
    }

    private static BigDecimal storedMoney(String value) {
        if (!value.matches("[0-9]+\\.[0-9]{2}")) {
            throw new IllegalArgumentException("Invalid money field");
        }
        return new BigDecimal(value);
    }

    private static String accountRow(Account account) {
        return String.join(",", account.number(), account.name(), account.pinHash(),
                account.salt(), account.balance().toPlainString());
    }

    private static String transactionRow(Transaction transaction) {
        return String.join(",", transaction.id(), transaction.accountNumber(),
                transaction.dateTime().toString(), transaction.type().name(),
                transaction.amount().toPlainString(), transaction.remainingBalance().toPlainString());
    }

    @Override
    public void close() throws IOException {
        try (lockChannel) {
            lock.release();
        }
    }
}
