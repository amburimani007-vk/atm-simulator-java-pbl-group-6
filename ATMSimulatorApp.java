import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public final class ATMSimulatorApp extends Application {
    private static final DateTimeFormatter STATEMENT_DATE =
            DateTimeFormatter.ofPattern("dd MMM uuuu  HH:mm:ss", java.util.Locale.ENGLISH);
    private Stage stage;
    private BorderPane shell;
    private FileManager files;
    private ATMService atm;
    private String stylesheet;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        URL bundled = getClass().getResource("/style.css");
        stylesheet = bundled == null ? Path.of("style.css").toUri().toString()
                : bundled.toExternalForm();

        shell = new BorderPane();
        Label emblem = label("₹", "emblem");
        VBox brand = new VBox(2, label("ATM Simulator", "brand"),
                label("JavaFX • File handling", "brand-detail"));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, emblem, brand, spacer,
                label("EDUCATIONAL SIMULATION", "header-badge"));
        header.getStyleClass().add("topbar");
        header.setAlignment(Pos.CENTER_LEFT);
        shell.setTop(header);

        HBox footer = new HBox(label("Fictional accounts only", "small"), new Region(),
                label("INR  •  Indian rupees", "small"));
        HBox.setHgrow(footer.getChildren().get(1), Priority.ALWAYS);
        footer.getStyleClass().add("footer");
        shell.setBottom(footer);

        Scene scene = new Scene(shell, 1020, 700);
        scene.getStylesheets().add(stylesheet);
        stage.setTitle("ATM Simulator Using JavaFX and File Handling");
        stage.setMinWidth(780);
        stage.setMinHeight(550);
        stage.setScene(scene);
        try {
            files = new FileManager(Path.of("data"));
            atm = new ATMService(files);
            showLogin();
        } catch (IOException e) {
            VBox card = card(label("Local records unavailable", "heading"),
                    label("Check the data folder and reopen the simulator.", "muted"),
                    label(e.getMessage(), "error"),
                    button("Close", "secondary", stage::close));
            mount(card);
        }
        stage.show();
    }

    @Override
    public void stop() throws IOException {
        if (files != null) {
            atm.logout();
            files.close();
        }
    }

    private void showLogin() {
        TextField number = new TextField();
        number.setPromptText("Enter 8-digit account number");
        number.setMaxWidth(380);
        PasswordField pin = password("Enter 4-digit PIN");
        Label status = status();
        Button login = button("Log in", "primary", () -> attempt(status, () -> {
            try {
                showDashboard(atm.login(number.getText(), pin.getText()));
                number.clear();
            } finally {
                pin.clear();
            }
        }));
        login.setDefaultButton(true);
        Button clear = button("Clear", "secondary", () -> {
            number.clear();
            pin.clear();
            showStatus(status, "", false);
            number.requestFocus();
        });
        VBox form = card(label("ACCOUNT ACCESS", "eyebrow"), label("Log in to your account", "heading"),
                label("Enter the details for a demo account.", "muted"),
                field("Account number", number), field("PIN", pin),
                new HBox(10, login, clear), status);
        form.getStyleClass().add("login-form");

        VBox panel = new VBox(15, label("JAVA MICRO PROJECT", "hero-kicker"),
                label("Your ATM session starts here", "hero-title"),
                label("Check a balance, move simulated cash or review your recent activity.", "hero-copy"));
        Region space = new Region();
        VBox.setVgrow(space, Priority.ALWAYS);
        VBox demo = new VBox(7, label("DEMO ACCOUNTS", "hero-kicker"),
                label("10010001   /   PIN 1234", "demo"),
                label("10010002   /   PIN 5678", "demo"));
        demo.getStyleClass().add("demo-box");
        panel.getChildren().addAll(space, demo);
        panel.getStyleClass().add("hero");
        GridPane grid = columns(42, 58);
        grid.add(panel, 0, 0);
        grid.add(form, 1, 0);
        mount(grid);
        number.requestFocus();
    }

    private void showDashboard(Account account) {
        String ending = account.number().substring(account.number().length() - 4);
        VBox intro = new VBox(8, label("ACCOUNT HOME", "eyebrow"),
                label("Welcome, " + account.name(), "page-title"),
                label("Account  •••• " + ending, "muted"));
        intro.getStyleClass().add("dashboard-intro");
        Label status = status();
        GridPane grid = columns(50, 50);
        grid.add(tile("Balance Enquiry", "See your available balance.",
                () -> attempt(status, this::showBalance)), 0, 0);
        grid.add(tile("Cash Deposit", "Add money to your account.",
                () -> showCash(false)), 1, 0);
        grid.add(tile("Cash Withdrawal", "Enter an amount or choose a preset.",
                () -> showCash(true)), 0, 1);
        grid.add(tile("Mini Statement", "Review deposits and withdrawals.",
                () -> attempt(status, this::showStatement)), 1, 1);
        grid.add(tile("Change PIN", "Update your four-digit access PIN.",
                this::showChangePin), 0, 2);
        grid.add(tile("Logout", "End your current ATM session.", () -> {
            if (confirm("End this session?", "You will return to the login screen.")) {
                atm.logout();
                showLogin();
            }
        }), 1, 2);
        mount(new VBox(14, intro, grid, status));
    }

    private VBox tile(String title, String description, Runnable action) {
        Button open = button(title, "tile-action", action);
        VBox tile = new VBox(5, open, label(description, "muted"));
        tile.getStyleClass().add("tile");
        return tile;
    }

    private void showBalance() throws IOException {
        VBox balance = new VBox(8, label("AVAILABLE BALANCE", "hero-kicker"),
                label(currency(atm.balance()), "money"),
                label("Funds available for withdrawal", "hero-copy"));
        balance.getStyleClass().add("hero");
        mount(page("Balance Enquiry", "View the current balance on this account.", balance));
    }

    private void showCash(boolean withdrawal) {
        String title = withdrawal ? "Cash Withdrawal" : "Cash Deposit";
        TextField amount = new TextField();
        amount.setPromptText("For example, 500.00");
        amount.setMaxWidth(380);
        Label status = status();
        VBox form = card(field("Amount in rupees", amount));
        if (withdrawal) {
            HBox quick = new HBox(9);
            for (int value : new int[] {500, 1000, 2000, 5000}) {
                quick.getChildren().add(button(currency(BigDecimal.valueOf(value)).replace(".00", ""),
                        "secondary", () -> amount.setText(Integer.toString(value))));
            }
            form.getChildren().addAll(label("Quick amounts", "field-label"), quick);
        }
        Button submit = button(withdrawal ? "Withdraw" : "Deposit", "primary",
                () -> attempt(status, () -> {
                    BigDecimal value = ATMService.parseAmount(amount.getText());
                    if (withdrawal && value.compareTo(atm.balance()) > 0) {
                        throw new IllegalArgumentException("Insufficient balance. Enter a smaller amount.");
                    }
                    if (confirm("Confirm " + (withdrawal ? "withdrawal" : "deposit"),
                            currency(value) + " will be " + (withdrawal ? "withdrawn." : "deposited."))) {
                        Transaction receipt = withdrawal ? atm.withdraw(amount.getText())
                                : atm.deposit(amount.getText());
                        amount.clear();
                        showStatus(status, (withdrawal ? "Withdrawal successful." : "Deposit successful.")
                                + " Available balance " + currency(receipt.remainingBalance()) + ".", true);
                    }
                }));
        submit.setDefaultButton(true);
        form.getChildren().addAll(submit, status);
        mount(page(title, withdrawal ? "Choose a preset or enter an amount."
                : "Enter the amount you want to add.", form));
    }

    private void showStatement() throws IOException {
        ObservableList<Transaction> rows = FXCollections.observableArrayList(atm.history());
        TableView<Transaction> table = new TableView<>(rows);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(label("No transactions for this account yet.", "muted"));
        table.getColumns().add(column("Transaction ID", 225, Transaction::id));
        table.getColumns().add(column("Date and time", 154,
                entry -> STATEMENT_DATE.format(entry.dateTime())));
        table.getColumns().add(column("Type", 90,
                entry -> entry.type() == Transaction.Type.DEPOSIT ? "Deposit" : "Withdrawal"));
        table.getColumns().add(column("Amount", 90, entry -> currency(entry.amount())));
        table.getColumns().add(column("Balance", 102, entry -> currency(entry.remainingBalance())));
        table.setPrefHeight(315);
        mount(page("Mini Statement", "Deposits and withdrawals in reverse posting order.", table));
    }

    private TableColumn<Transaction, String> column(String title, double width,
                                                    Function<Transaction, String> text) {
        TableColumn<Transaction, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setMinWidth(width * 0.7);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(text.apply(cell.getValue())));
        return column;
    }

    private void showChangePin() {
        PasswordField current = password("Enter current PIN");
        PasswordField next = password("Enter new PIN");
        PasswordField repeat = password("Re-enter new PIN");
        Label status = status();
        Button save = button("Save new PIN", "primary", () -> attempt(status, () -> {
            try {
                if (confirm("Change your PIN?", "Use the new four-digit PIN for your next login.")) {
                    atm.changePin(current.getText(), next.getText(), repeat.getText());
                    showStatus(status, "PIN updated successfully.", true);
                }
            } finally {
                current.clear();
                next.clear();
                repeat.clear();
            }
        }));
        save.setDefaultButton(true);
        VBox form = card(field("Current PIN", current), field("New PIN", next),
                field("Confirm new PIN", repeat), save, status);
        mount(page("Change PIN", "Choose a new four-digit PIN for your account.", form));
    }

    private VBox page(String title, String subtitle, Node content) {
        Label status = status();
        Button back = button("‹  Back to Dashboard", "back",
                () -> attempt(status, () -> showDashboard(atm.currentAccount())));
        return new VBox(16, back, label(title, "page-title"),
                label(subtitle, "muted"), content, status);
    }

    private void mount(Node content) {
        VBox canvas = new VBox(content);
        canvas.setMaxWidth(1080);
        canvas.setPadding(new Insets(26, 32, 24, 32));
        VBox wrapper = new VBox(canvas);
        wrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroller = new ScrollPane(wrapper);
        scroller.setFitToWidth(true);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        shell.setCenter(scroller);
    }

    private boolean confirm(String heading, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("ATM Simulator");
        alert.setHeaderText(heading);
        alert.getDialogPane().getStylesheets().add(stylesheet);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private static VBox card(Node... nodes) {
        VBox card = new VBox(13, nodes);
        card.getStyleClass().add("card");
        return card;
    }

    private static GridPane columns(int left, int right) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        for (int width : new int[] {left, right}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);
        }
        return grid;
    }

    private static VBox field(String title, TextField input) {
        Label caption = label(title, "field-label");
        caption.setLabelFor(input);
        return new VBox(5, caption, input);
    }

    private static PasswordField password(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.setMaxWidth(380);
        return field;
    }

    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

    private static Button button(String title, String style, Runnable action) {
        Button button = new Button(title);
        button.getStyleClass().add(style);
        button.setOnAction(event -> action.run());
        return button;
    }

    private static Label status() {
        Label status = label("", "status");
        status.setMaxWidth(Double.MAX_VALUE);
        status.setVisible(false);
        status.managedProperty().bind(status.visibleProperty());
        return status;
    }

    private static void showStatus(Label status, String message, boolean success) {
        status.setText(message);
        status.getStyleClass().setAll("label", "status", success ? "success" : "error");
        status.setVisible(!message.isEmpty());
    }

    private static void attempt(Label status, IOAction action) {
        showStatus(status, "", false);
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            showStatus(status, e.getMessage(), false);
        } catch (IOException e) {
            showStatus(status, "Local file error. " + e.getMessage(), false);
        }
    }

    private static String currency(BigDecimal amount) {
        String[] parts = amount.setScale(2).toPlainString().split("\\.");
        return "₹" + parts[0].replaceAll("(?<=\\d)(?=(?:\\d{2})*\\d{3}$)", ",") + "." + parts[1];
    }

    @FunctionalInterface
    private interface IOAction {
        void run() throws IOException;
    }
}
