package models;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TransactionRecord {
    private String txId;
    private String type;
    private double amount;
    private double balanceAfter;
    private String date;

    public TransactionRecord(String txId, String type, double amount, double balanceAfter) {
        this.txId = txId;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public String getTxId() { return txId; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public double getBalanceAfter() { return balanceAfter; }
    public String getDate() { return date; }
}
