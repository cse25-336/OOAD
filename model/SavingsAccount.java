package model;

public class SavingsAccount extends Account implements IInterestBearing {
    private static final double RATE = 0.0005; // 0.05% monthly

    public SavingsAccount(String accountNumber, double balance, String branch, Customer owner) {
        super(accountNumber, balance, branch, owner);
    }

    @Override
    public double calculateInterest() {
        return balance * RATE;
    }

    public void applyMonthlyInterest() {
        double interest = calculateInterest();
        if (interest > 0) {
            balance += interest;
        }
    }

    public void withdraw(double amount) {
        // Withdrawals are not allowed on a Savings account
    }
}