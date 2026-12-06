import model.*;
import dao.*;

public class IntegrationTest {
    public static void main(String[] args) {
        DatabaseConnection.initializeDatabase();
        CustomerDAO cDao = new CustomerDAO();
        AccountDAO aDao = new AccountDAO();

        // 1. Register & Persist Customer
        String cid = "INT_CUST_1";
        boolean savedCust = cDao.saveCustomer(
            cid, "Thabo", "Mokoena", "Gaborone", "71000000", "thabo_int", "1234", true
        );
        System.out.println("Test 1 - Save Customer: " + (savedCust ? "PASS" : "FAIL"));

        // 2. Open & Persist Accounts (Savings + Investment)
        Customer c = new Customer(cid, "Thabo", "Mokoena", "Gaborone", "71000000", "thabo_int", "1234", true);
        SavingsAccount sav = new SavingsAccount("SAV_INT_1", 1000.0, "Gaborone Main", c);
        InvestmentAccount inv = new InvestmentAccount("INV_INT_1", 600.0, "Gaborone Main", c);

        aDao.saveAccount(sav.getAccountNumber(), cid, "Savings", sav.getBalance(), "Gaborone Main", null, null);
        aDao.saveAccount(inv.getAccountNumber(), cid, "Investment", inv.getBalance(), "Gaborone Main", null, null);

        // 3. Verify Savings Rule (No Withdrawals) & Interest Calculation
        double beforeSav = sav.getBalance();
        sav.withdraw(200.0);
        System.out.println("Test 2 - Block Savings Withdrawal: " + (sav.getBalance() == beforeSav ? "PASS" : "FAIL"));

        double savInterest = sav.calculateInterest(); // 0.05% of 1000 = 0.50
        System.out.println("Test 3 - Savings Interest (0.50): " + (Math.abs(savInterest - 0.50) < 0.001 ? "PASS" : "FAIL"));

        // 4. Verify Database Reload
        int loadedCount = aDao.getAccountsForCustomer(c).size();
        System.out.println("Test 4 - Load Accounts from DB (Expected >= 2): " + (loadedCount >= 2 ? "PASS" : "FAIL"));
    }
}
