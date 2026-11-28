import controller.*;
import dao.*;
import javafx.application.Application;
import javafx.stage.Stage;
import model.*;
import view.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public class Main extends Application {
    private Bank bank = new Bank("Gaborone Bank", "GB001");
    private CustomerDAO customerDAO = new CustomerDAO();
    private AccountDAO accountDAO = new AccountDAO();
    private TransactionDAO transactionDAO = new TransactionDAO();

    private RegistrationController regController = new RegistrationController(bank);
    private AuthenticationController authController = new AuthenticationController(bank);
    private AccountController accController = new AccountController(bank);
    private TransactionController txController = new TransactionController(bank);
    private SalaryController salaryController = new SalaryController(bank);

    private Stage stage;
    private LoginView loginView = new LoginView();
    private RegisterCustomerView registerView = new RegisterCustomerView();
    private AccountDetailsView dashboardView = new AccountDetailsView();
    private OpenAccountView openAccountView = new OpenAccountView();
    private DepositView depositView = new DepositView();
    private WithdrawView withdrawView = new WithdrawView();
    private TransactionHistoryView historyView = new TransactionHistoryView();
    private SalaryCreditView salaryView = new SalaryCreditView();

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        DatabaseConnection.initializeDatabase();
        loadDatabaseIntoMemory();
        setupEvents();

        stage.setTitle("Gaborone Bank System");
        stage.setScene(loginView.getScene());
        stage.show();
    }

    private void loadDatabaseIntoMemory() {
        List<Customer> savedCustomers = customerDAO.getAllCustomers();
        for (Customer c : savedCustomers) {
            bank.getCustomers().add(c);
            for (Account acc : accountDAO.getAccountsForCustomer(c)) {
                c.addAccount(acc);
                bank.addAccount(acc);
            }
        }
    }

    private void setupEvents() {
        // 1. Login Screen
        loginView.getLoginButton().setOnAction(e -> {
            Customer c = authController.login(loginView.getUsername(), loginView.getPin());
            if (c != null) {
                refreshDashboard(c);
                stage.setScene(dashboardView.getScene());
            } else {
                loginView.showErrorMessage("Invalid username or PIN.");
            }
        });
        loginView.getRegisterButton().setOnAction(e -> stage.setScene(registerView.getScene()));

        // 2. Registration Screen
        registerView.getSubmitButton().setOnAction(e -> {
            try {
                Customer c = regController.registerCustomer(
                    registerView.getFirstName(), registerView.getSurname(),
                    registerView.getAddress(), registerView.getPhone(),
                    registerView.getUsername(), registerView.getPin(), registerView.isEmployed()
                );
                customerDAO.saveCustomer(c.getCustomerId(), registerView.getFirstName(), registerView.getSurname(),
                    registerView.getAddress(), registerView.getPhone(), c.getUsername(), registerView.getPin(), c.isEmployed());
                registerView.showConfirmation("Registered! ID: " + c.getCustomerId());
            } catch (Exception ex) {
                registerView.showConfirmation("Error: " + ex.getMessage());
            }
        });
        registerView.getBackButton().setOnAction(e -> stage.setScene(loginView.getScene()));

        // 3. Dashboard Navigation
        dashboardView.getAccountList().setOnAction(e -> {
            String accNum = dashboardView.getAccountList().getValue();
            if (accNum != null) {
                Account acc = accController.findAccount(accNum);
                if (acc != null) dashboardView.showAccountSummary(acc.getAccountSummary());
            }
        });
        dashboardView.getOpenAccountBtn().setOnAction(e -> stage.setScene(openAccountView.getScene()));
        dashboardView.getDepositBtn().setOnAction(e -> stage.setScene(depositView.getScene()));
        dashboardView.getWithdrawBtn().setOnAction(e -> stage.setScene(withdrawView.getScene()));
        dashboardView.getSalaryBtn().setOnAction(e -> stage.setScene(salaryView.getScene()));
        dashboardView.getLogoutBtn().setOnAction(e -> {
            authController.logout();
            stage.setScene(loginView.getScene());
        });

        dashboardView.getHistoryBtn().setOnAction(e -> {
            String accNum = dashboardView.getAccountList().getValue();
            if (accNum != null) {
                List<String> logs = transactionDAO.getTransactionsForAccount(accNum);
                historyView.showHistory(logs.isEmpty() ? "No transactions yet." : String.join("\n", logs));
                stage.setScene(historyView.getScene());
            }
        });

        // 4. Open Account Screen
        openAccountView.getCreateButton().setOnAction(e -> {
            try {
                Customer c = authController.getCurrentCustomer();
                double deposit = Double.parseDouble(openAccountView.getInitialDeposit());
                Account acc = accController.openAccount(c, openAccountView.getSelectedType(), deposit,
                    openAccountView.getEmployerName(), openAccountView.getEmployerAddress());
                c.addAccount(acc);
                accountDAO.saveAccount(acc.getAccountNumber(), c.getCustomerId(), openAccountView.getSelectedType(),
                    acc.getBalance(), "Gaborone Main", openAccountView.getEmployerName(), openAccountView.getEmployerAddress());
                openAccountView.showNewAccountNumber("Created: " + acc.getAccountNumber());
            } catch (Exception ex) {
                openAccountView.showNewAccountNumber("Error: " + ex.getMessage());
            }
        });
        openAccountView.getBackButton().setOnAction(e -> {
            refreshDashboard(authController.getCurrentCustomer());
            stage.setScene(dashboardView.getScene());
        });

        // 5. Deposit Screen
        depositView.getSubmitButton().setOnAction(e -> {
            try {
                String accNum = depositView.getAccountNumber();
                double amt = Double.parseDouble(depositView.getAmount());
                txController.deposit(accNum, amt);
                Account acc = accController.findAccount(accNum);
                accountDAO.updateBalance(accNum, acc.getBalance());
                recordTx(accNum, "DEPOSIT", amt, acc.getBalance());
                depositView.showReceipt("Deposited BWP " + amt + " | New Balance: " + acc.getBalance());
            } catch (Exception ex) {
                depositView.showReceipt("Error: " + ex.getMessage());
            }
        });
        depositView.getBackButton().setOnAction(e -> {
            refreshDashboard(authController.getCurrentCustomer());
            stage.setScene(dashboardView.getScene());
        });

        // 6. Withdraw Screen
        withdrawView.getSubmitButton().setOnAction(e -> {
            try {
                String accNum = withdrawView.getAccountNumber();
                double amt = Double.parseDouble(withdrawView.getAmount());
                txController.withdraw(accNum, amt);
                Account acc = accController.findAccount(accNum);
                accountDAO.updateBalance(accNum, acc.getBalance());
                recordTx(accNum, "WITHDRAWAL", amt, acc.getBalance());
                withdrawView.showStatus("Withdrew BWP " + amt + " | New Balance: " + acc.getBalance());
            } catch (Exception ex) {
                withdrawView.showStatus("Error: " + ex.getMessage());
            }
        });
        withdrawView.getBackButton().setOnAction(e -> {
            refreshDashboard(authController.getCurrentCustomer());
            stage.setScene(dashboardView.getScene());
        });

        // 7. Salary Credit Screen
        salaryView.getSubmitButton().setOnAction(e -> {
            try {
                String accNum = salaryView.getAccountNumber();
                double amt = Double.parseDouble(salaryView.getAmount());
                salaryController.creditSalary(accNum, amt, salaryView.getEmployer());
                Account acc = accController.findAccount(accNum);
                accountDAO.updateBalance(accNum, acc.getBalance());
                recordTx(accNum, "SALARY", amt, acc.getBalance());
                salaryView.showConfirmation("Salary credited! New Balance: " + acc.getBalance());
            } catch (Exception ex) {
                salaryView.showConfirmation("Error: " + ex.getMessage());
            }
        });
        salaryView.getBackButton().setOnAction(e -> {
            refreshDashboard(authController.getCurrentCustomer());
            stage.setScene(dashboardView.getScene());
        });

        // 8. History Back Button
        historyView.getBackButton().setOnAction(e -> stage.setScene(dashboardView.getScene()));
    }

    private void refreshDashboard(Customer c) {
        dashboardView.getHeaderLabel().setText("Welcome, " + c.getFullName());
        dashboardView.getAccountList().getItems().clear();
        for (Account acc : c.getAccounts()) {
            dashboardView.getAccountList().getItems().add(acc.getAccountNumber());
        }
        if (!c.getAccounts().isEmpty()) {
            dashboardView.getAccountList().getSelectionModel().selectFirst();
            dashboardView.showAccountSummary(c.getAccounts().get(0).getAccountSummary());
        } else {
            dashboardView.showAccountSummary("No accounts yet. Click 'Open Account' to start.");
        }
    }

    private void recordTx(String accNum, String type, double amount, double balanceAfter) {
        String txId = "TX-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        transactionDAO.saveTransaction(txId, accNum, now, type, amount, balanceAfter);
    }

    public static void main(String[] args) {
        launch(args);
    }
}