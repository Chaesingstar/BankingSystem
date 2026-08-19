package application;

import models.Account;
import models.TransactionRecord;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BankingSystem {

    // Db Credentials
    private final String DB_URL = "jdbc:mysql://localhost:3306/banking_db";
    private final String DB_USER = "root";
    private final String DB_PASS = "";

    // Helper method for connection
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // Helper method to for generations of unique Transaction Reference
    private String generateTxRef() {
        return "TXN-" + System.currentTimeMillis();
    }

    // Create Account
    public String createAccount(String accNum, String name, double initialDeposit) {
        if (accNum.isEmpty() || name.trim().isEmpty()) return "Error: Name and Account Number cannot be empty.";
        if (initialDeposit < 0) return "Error: Initial deposit must be zero or greater.";

        String checkSql = "SELECT * FROM accounts WHERE account_number = ?";
        String insertAccSql = "INSERT INTO accounts (account_number, account_name, balance) VALUES (?, ?, ?)";

        try (Connection conn = getConnection()) {
            PreparedStatement checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setString(1, accNum);
            if (checkStmt.executeQuery().next()) {
                return "Error: Account number must be unique.";
            }

            PreparedStatement insertStmt = conn.prepareStatement(insertAccSql);
            insertStmt.setString(1, accNum);
            insertStmt.setString(2, name);
            insertStmt.setDouble(3, initialDeposit);
            insertStmt.executeUpdate();

            if (initialDeposit > 0) {
                recordTransaction(conn, accNum, "DEPOSIT", initialDeposit, initialDeposit, null);
            }

            return String.format("Account created successfully!\nNumber: %s\nName: %s\nBalance: ₱%,.2f", accNum, name, initialDeposit);

        } catch (SQLException e) {
            e.printStackTrace();
            return "Error: Database connection failed.";
        }
    }

    // Balance Inquiry
    public String balanceInquiry(String accNum) {
        String sql = "SELECT * FROM accounts WHERE account_number = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, accNum);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return String.format("Account Number: %s\nAccount Holder: %s\nCurrent Balance: ₱%,.2f",
                        rs.getString("account_number"), rs.getString("account_name"), rs.getDouble("balance"));
            } else {
                return "Error: Account does not exist.";
            }
        } catch (SQLException e) {
            return "Error: Database error.";
        }
    }

    // Deposit
    public String deposit(String accNum, double amount) {
        if (amount <= 0) return "Error: Amount must be greater than zero.";

        String selectSql = "SELECT balance FROM accounts WHERE account_number = ?";
        String updateSql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";

        try (Connection conn = getConnection()) {
            PreparedStatement selectStmt = conn.prepareStatement(selectSql);
            selectStmt.setString(1, accNum);
            ResultSet rs = selectStmt.executeQuery();

            if (!rs.next()) return "Error: Account does not exist.";

            double newBalance = rs.getDouble("balance") + amount;

            PreparedStatement updateStmt = conn.prepareStatement(updateSql);
            updateStmt.setDouble(1, amount);
            updateStmt.setString(2, accNum);
            updateStmt.executeUpdate();

            recordTransaction(conn, accNum, "DEPOSIT", amount, newBalance, null);

            return String.format("Deposit successful!\nNew Balance: ₱%,.2f", newBalance);

        } catch (SQLException e) {
            return "Error: Database error.";
        }
    }

    // Withdraw
    public String withdraw(String accNum, double amount) {
        if (amount <= 0) return "Error: Amount must be greater than zero.";

        String selectSql = "SELECT balance FROM accounts WHERE account_number = ?";
        String updateSql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";

        try (Connection conn = getConnection()) {
            PreparedStatement selectStmt = conn.prepareStatement(selectSql);
            selectStmt.setString(1, accNum);
            ResultSet rs = selectStmt.executeQuery();

            if (!rs.next()) return "Error: Account does not exist.";

            double currentBalance = rs.getDouble("balance");
            if (amount > currentBalance) return "Error: Insufficient funds.";

            double newBalance = currentBalance - amount;

            PreparedStatement updateStmt = conn.prepareStatement(updateSql);
            updateStmt.setDouble(1, amount);
            updateStmt.setString(2, accNum);
            updateStmt.executeUpdate();

            recordTransaction(conn, accNum, "WITHDRAW", amount, newBalance, null);

            return String.format("Withdrawal successful!\nNew Balance: ₱%,.2f", newBalance);

        } catch (SQLException e) {
            return "Error: Database error.";
        }
    }

    // Transfer (One Db Transaction)
    public String transfer(String srcAcc, String destAcc, double amount) {
        if (srcAcc.equals(destAcc)) return "Error: Source and destination must be different.";
        if (amount <= 0) return "Error: Transfer amount must be greater than zero.";

        String selectSql = "SELECT balance FROM accounts WHERE account_number = ?";
        String updateSql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            try {
                PreparedStatement srcStmt = conn.prepareStatement(selectSql);
                srcStmt.setString(1, srcAcc);
                ResultSet rsSrc = srcStmt.executeQuery();
                if (!rsSrc.next()) throw new Exception("Error: Source account does not exist.");
                double srcBalance = rsSrc.getDouble("balance");
                if (amount > srcBalance) throw new Exception("Error: Source account has insufficient funds.");

                PreparedStatement destStmt = conn.prepareStatement(selectSql);
                destStmt.setString(1, destAcc);
                ResultSet rsDest = destStmt.executeQuery();
                if (!rsDest.next()) throw new Exception("Error: Destination account does not exist.");
                double destBalance = rsDest.getDouble("balance");

                PreparedStatement deductStmt = conn.prepareStatement(updateSql);
                deductStmt.setDouble(1, -amount);
                deductStmt.setString(2, srcAcc);
                deductStmt.executeUpdate();

                PreparedStatement addStmt = conn.prepareStatement(updateSql);
                addStmt.setDouble(1, amount);
                addStmt.setString(2, destAcc);
                addStmt.executeUpdate();

                String txRef = generateTxRef();
                recordTransaction(conn, srcAcc, "TRANSFER", amount, srcBalance - amount, destAcc, txRef);
                recordTransaction(conn, destAcc, "TRANSFER", amount, destBalance + amount, srcAcc, txRef);

                conn.commit();
                return "Transfer successful!";

            } catch (Exception e) {
                conn.rollback();
                return e.getMessage() != null ? e.getMessage() : "Error: Transfer failed.";
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Error: Database connection failed.";
        }
    }

    private void recordTransaction(Connection conn, String accNum, String type, double amount, double newBalance, String refAcc) throws SQLException {
        recordTransaction(conn, accNum, type, amount, newBalance, refAcc, generateTxRef());
    }

    private void recordTransaction(Connection conn, String accNum, String type, double amount, double newBalance, String refAcc, String txRef) throws SQLException {
        String sql = "INSERT INTO transactions (transaction_reference, account_number, transaction_type, amount, balance, reference_account) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, txRef);
            stmt.setString(2, accNum);
            stmt.setString(3, type);
            stmt.setDouble(4, amount);
            stmt.setDouble(5, newBalance);
            stmt.setString(6, refAcc);
            stmt.executeUpdate();
        }
    }

    // Helper for UI
    public List<Account> getAllAccounts() {
        List<Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(new Account(rs.getString("account_number"), rs.getString("account_name"), rs.getDouble("balance")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<TransactionRecord> getTransactions(String accNum) {
        List<TransactionRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE account_number = ? ORDER BY created_at DESC";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, accNum);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                TransactionRecord tr = new TransactionRecord(
                        rs.getString("transaction_reference"),
                        rs.getString("transaction_type"),
                        rs.getDouble("amount"),
                        rs.getDouble("balance")
                );
                list.add(tr);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public double getTotalBankBalance() {
        String sql = "SELECT SUM(balance) AS total FROM accounts";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getDouble("total");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }

    public int getTotalTransactionsCount() {
        String sql = "SELECT COUNT(*) AS total FROM transactions";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getInt("total");
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }
}