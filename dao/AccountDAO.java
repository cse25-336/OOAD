package dao;

import model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AccountDAO {
    public boolean saveAccount(String accountNumber, String customerId, String accountType,
                               double balance, String branch, String employerName, String employerAddress) {
        String sql = "INSERT OR REPLACE INTO accounts " +
                     "(account_number, customer_id, account_type, balance, branch, employer_name, employer_address) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, accountNumber);
            pstmt.setString(2, customerId);
            pstmt.setString(3, accountType);
            pstmt.setDouble(4, balance);
            pstmt.setString(5, branch);
            pstmt.setString(6, employerName);
            pstmt.setString(7, employerAddress);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateBalance(String accountNumber, double balance) {
        String sql = "UPDATE accounts SET balance = ? WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, balance);
            pstmt.setString(2, accountNumber);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Account> getAccountsForCustomer(Customer customer) {
        List<Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, customer.getCustomerId());
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String num = rs.getString("account_number");
                String type = rs.getString("account_type");
                double bal = rs.getDouble("balance");
                String branch = rs.getString("branch");
                if ("Cheque".equalsIgnoreCase(type)) {
                    list.add(new ChequeAccount(num, bal, branch, customer,
                        rs.getString("employer_name"), rs.getString("employer_address")));
                } else if ("Investment".equalsIgnoreCase(type)) {
                    list.add(new InvestmentAccount(num, bal, branch, customer));
                } else {
                    list.add(new SavingsAccount(num, bal, branch, customer));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}