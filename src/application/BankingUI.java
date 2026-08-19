package application;

import models.Account;
import models.TransactionRecord;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class BankingUI extends JFrame {
    private BankingSystem system;
    private JPanel mainCards;
    private CardLayout cardLayout;

    // Colors
    private final Color SIDEBAR_COLOR = new Color(15, 23, 42);
    private final Color BG_COLOR = new Color(248, 250, 252);
    private final Color BLUE_COLOR = new Color(37, 99, 235);
    private final Color TEXT_DARK = new Color(30, 41, 59);

    // Sidebar active state variables
    private JPanel activeMenuPanel = null;
    private JLabel activeMenuLabel = null;
    private final Color MENU_ACTIVE_BG = new Color(30, 41, 59);
    private final Color MENU_TEXT_DEFAULT = new Color(200, 210, 230);

    // Dynamic Labels for Dashboard
    private JLabel totalBankBalanceLabel, totalAccountsLabel, totalTxLabel;

    // Tables
    private DefaultTableModel accountsTableModel;
    private DefaultTableModel transactionsTableModel;

    public BankingUI() {
        system = new BankingSystem();

        setTitle("SanaAllMayPeraBank - Admin Portal");
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_COLOR);

        cardLayout = new CardLayout();
        mainCards = new JPanel(cardLayout);
        mainCards.setBackground(BG_COLOR);

        mainCards.add(createDashboardCard(), "Dashboard");
        mainCards.add(createAccountsCard(), "Accounts");
        mainCards.add(createTransferCard(), "Transfer");
        mainCards.add(createTransactionsCard(), "Transactions");

        add(createSidebar(), BorderLayout.WEST);
        add(mainCards, BorderLayout.CENTER);

        setLocationRelativeTo(null);
        setVisible(true);
        updateDashboardStats();
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_COLOR);
        sidebar.setPreferredSize(new Dimension(250, 800));
        sidebar.setBorder(new EmptyBorder(30, 20, 20, 20));

        JLabel logo = new JLabel("<html><b><font size='5' color='white'>SanaAllMayPeraBank</font></b></html>");
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(logo);
        sidebar.add(Box.createRigidArea(new Dimension(0, 50)));

        JPanel dashboardBtn = createMenuButton("Dashboard");
        JPanel accountsBtn = createMenuButton("Accounts");
        JPanel transferBtn = createMenuButton("Transfer");
        JPanel transactionsBtn = createMenuButton("Transactions");

        sidebar.add(dashboardBtn);
        sidebar.add(accountsBtn);
        sidebar.add(transferBtn);
        sidebar.add(transactionsBtn);

        activeMenuPanel = dashboardBtn;
        activeMenuLabel = (JLabel) dashboardBtn.getComponent(0);
        activeMenuPanel.setBackground(MENU_ACTIVE_BG);
        activeMenuLabel.setForeground(Color.WHITE);

        sidebar.add(Box.createVerticalGlue());
        return sidebar;
    }

    private JPanel createMenuButton(String text) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        panel.setBackground(SIDEBAR_COLOR);
        panel.setMaximumSize(new Dimension(250, 45));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel label = new JLabel(text);
        label.setForeground(MENU_TEXT_DEFAULT);
        label.setFont(new Font("Arial", Font.BOLD, 15));
        panel.add(label);

        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (activeMenuPanel != null && activeMenuLabel != null) {
                    activeMenuPanel.setBackground(SIDEBAR_COLOR);
                    activeMenuLabel.setForeground(MENU_TEXT_DEFAULT);
                }

                activeMenuPanel = panel;
                activeMenuLabel = label;
                panel.setBackground(MENU_ACTIVE_BG);
                label.setForeground(Color.WHITE);

                cardLayout.show(mainCards, text);
                if(text.equals("Dashboard")) updateDashboardStats();
                if(text.equals("Accounts")) refreshAccountsTable();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (panel != activeMenuPanel) {
                    panel.setBackground(MENU_ACTIVE_BG);
                    label.setForeground(Color.WHITE);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (panel != activeMenuPanel) {
                    panel.setBackground(SIDEBAR_COLOR);
                    label.setForeground(MENU_TEXT_DEFAULT);
                }
            }
        });
        return panel;
    }

    // DASHBOARD
    private JPanel createDashboardCard() {
        JPanel panel = new JPanel(new BorderLayout(20, 20));
        panel.setBackground(BG_COLOR);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("Dashboard Overview");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(TEXT_DARK);
        panel.add(title, BorderLayout.NORTH);

        JPanel statsRow = new JPanel(new GridLayout(1, 3, 20, 0));
        statsRow.setBackground(BG_COLOR);
        statsRow.setPreferredSize(new Dimension(1000, 120));

        totalBankBalanceLabel = new JLabel("₱ 0.00");
        totalAccountsLabel = new JLabel("0");
        totalTxLabel = new JLabel("0");

        statsRow.add(createStatCard("Total Bank Funds", totalBankBalanceLabel, BLUE_COLOR, Color.WHITE));
        statsRow.add(createStatCard("Registered Accounts", totalAccountsLabel, Color.WHITE, TEXT_DARK));
        statsRow.add(createStatCard("Total Transactions", totalTxLabel, Color.WHITE, TEXT_DARK));

        JPanel actionsRow = new JPanel(new GridLayout(1, 3, 20, 0));
        actionsRow.setBackground(BG_COLOR);
        actionsRow.setBorder(new EmptyBorder(40, 0, 0, 0));

        actionsRow.add(createActionBtn("Balance Inquiry", e -> executeBalanceInquiry()));
        actionsRow.add(createActionBtn("Deposit Funds", e -> executeDeposit()));
        actionsRow.add(createActionBtn("Withdraw Funds", e -> executeWithdraw()));

        JPanel centerContainer = new JPanel(new BorderLayout());
        centerContainer.setBackground(BG_COLOR);
        centerContainer.add(statsRow, BorderLayout.NORTH);
        centerContainer.add(actionsRow, BorderLayout.CENTER);

        panel.add(centerContainer, BorderLayout.NORTH);
        return panel;
    }

    // ACCOUNTS
    private JPanel createAccountsCard() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(BG_COLOR);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_COLOR);
        JLabel title = new JLabel("Manage Accounts");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(TEXT_DARK);

        JButton createBtn = new JButton("+ Create New Account");
        createBtn.setBackground(BLUE_COLOR);
        createBtn.setForeground(Color.WHITE);
        createBtn.setFont(new Font("Arial", Font.BOLD, 14));
        createBtn.setFocusPainted(false);
        createBtn.addActionListener(e -> executeCreateAccount());

        header.add(title, BorderLayout.WEST);
        header.add(createBtn, BorderLayout.EAST);

        String[] cols = {"Account Number", "Account Holder", "Balance"};
        accountsTableModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(accountsTableModel);
        styleTable(table);

        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    // TRANSFER
    private JPanel createTransferCard() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BG_COLOR);

        JPanel box = new JPanel(new GridLayout(4, 2, 10, 25));
        box.setBackground(BG_COLOR);
        box.setPreferredSize(new Dimension(500, 250));

        JTextField srcField = new JTextField();
        JTextField destField = new JTextField();
        JTextField amtField = new JTextField();

        Font labelFont = new Font("Arial", Font.BOLD, 14);
        JLabel srcLbl = new JLabel("Source Account Number:"); srcLbl.setFont(labelFont);
        JLabel destLbl = new JLabel("Destination Account Number:"); destLbl.setFont(labelFont);
        JLabel amtLbl = new JLabel("Transfer Amount (₱):"); amtLbl.setFont(labelFont);

        box.add(srcLbl); box.add(srcField);
        box.add(destLbl); box.add(destField);
        box.add(amtLbl); box.add(amtField);

        JButton transferBtn = new JButton("Execute Transfer");
        transferBtn.setBackground(BLUE_COLOR);
        transferBtn.setForeground(Color.WHITE);
        transferBtn.setFont(new Font("Arial", Font.BOLD, 16));
        transferBtn.setFocusPainted(false);
        transferBtn.addActionListener(e -> {
            try {
                String result = system.transfer(srcField.getText(), destField.getText(), Double.parseDouble(amtField.getText()));
                JOptionPane.showMessageDialog(this, result);
                updateDashboardStats();

                if(result.contains("successful")) {
                    srcField.setText(""); destField.setText(""); amtField.setText("");
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid amount.");
            }
        });

        box.add(new JLabel("")); // Spacer
        box.add(transferBtn);
        panel.add(box);
        return panel;
    }

    // TRANSACTIONS
    private JPanel createTransactionsCard() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(BG_COLOR);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        header.setBackground(BG_COLOR);

        JLabel titleLbl = new JLabel("Enter Account Number: ");
        titleLbl.setFont(new Font("Arial", Font.BOLD, 16));
        titleLbl.setForeground(TEXT_DARK);

        JTextField searchField = new JTextField(20);
        searchField.setPreferredSize(new Dimension(200, 35));

        JButton searchBtn = new JButton("View History");
        searchBtn.setBackground(BLUE_COLOR);
        searchBtn.setForeground(Color.WHITE);
        searchBtn.setFocusPainted(false);
        searchBtn.setPreferredSize(new Dimension(120, 35));

        header.add(titleLbl);
        header.add(searchField);
        header.add(searchBtn);

        String[] cols = {"Txn ID", "Date", "Type", "Amount", "Balance After"};
        transactionsTableModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(transactionsTableModel);
        styleTable(table);

        searchBtn.addActionListener(e -> {
            transactionsTableModel.setRowCount(0); // clear
            List<TransactionRecord> records = system.getTransactions(searchField.getText());
            if(records.isEmpty()) JOptionPane.showMessageDialog(this, "No records found.");
            for(TransactionRecord r : records) {
                transactionsTableModel.addRow(new Object[]{
                        r.getTxId(), r.getDate(), r.getType(),
                        String.format("₱%,.2f", r.getAmount()),
                        String.format("₱%,.2f", r.getBalanceAfter())
                });
            }
        });

        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    // ACTION EXECUTORS
    private void executeCreateAccount() {
        JTextField accNum = new JTextField();
        JTextField accName = new JTextField();
        JTextField initDep = new JTextField();
        Object[] msg = {"Account Number:", accNum, "Account Holder Name:", accName, "Initial Deposit:", initDep};

        if (JOptionPane.showConfirmDialog(this, msg, "Create Account", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String result = system.createAccount(accNum.getText(), accName.getText(), Double.parseDouble(initDep.getText().isEmpty() ? "0" : initDep.getText()));
                JOptionPane.showMessageDialog(this, result);
                refreshAccountsTable();
                updateDashboardStats();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Invalid number format."); }
        }
    }

    private void executeBalanceInquiry() {
        String acc = JOptionPane.showInputDialog("Enter Account Number:");
        if (acc != null && !acc.trim().isEmpty()) JOptionPane.showMessageDialog(this, system.balanceInquiry(acc));
    }

    private void executeDeposit() {
        String acc = JOptionPane.showInputDialog("Enter Account Number:");
        if (acc == null || acc.trim().isEmpty()) return;
        String amt = JOptionPane.showInputDialog("Enter Deposit Amount:");
        if (amt != null) {
            try { JOptionPane.showMessageDialog(this, system.deposit(acc, Double.parseDouble(amt))); updateDashboardStats(); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, "Invalid amount."); }
        }
    }

    private void executeWithdraw() {
        String acc = JOptionPane.showInputDialog("Enter Account Number:");
        if (acc == null || acc.trim().isEmpty()) return;
        String amt = JOptionPane.showInputDialog("Enter Withdrawal Amount:");
        if (amt != null) {
            try { JOptionPane.showMessageDialog(this, system.withdraw(acc, Double.parseDouble(amt))); updateDashboardStats(); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, "Invalid amount."); }
        }
    }

    // UI HELPERS

    private void styleTable(JTable table) {
        table.setRowHeight(35);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(241, 245, 249));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT_DARK);
        table.setShowVerticalLines(false);
    }

    private void updateDashboardStats() {
        totalBankBalanceLabel.setText(String.format("₱ %,.2f", system.getTotalBankBalance()));
        totalAccountsLabel.setText(String.valueOf(system.getAllAccounts().size()));
        totalTxLabel.setText(String.valueOf(system.getTotalTransactionsCount()));
    }

    private void refreshAccountsTable() {
        accountsTableModel.setRowCount(0);
        for(Account acc : system.getAllAccounts()) {
            accountsTableModel.addRow(new Object[]{acc.getAccountNumber(), acc.getAccountName(), String.format("₱%,.2f", acc.getBalance())});
        }
    }

    private JPanel createStatCard(String title, JLabel valueLabel, Color bg, Color fg) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(bg);
        card.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(fg == Color.WHITE ? new Color(219, 234, 254) : Color.GRAY);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        valueLabel.setForeground(fg);

        card.add(titleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 10)));
        card.add(valueLabel);
        return card;
    }

    private JButton createActionBtn(String text, java.awt.event.ActionListener action) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setBackground(Color.WHITE);
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false); // Removes ugly dotted line when clicked
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(0, 60)); // Make button taller
        btn.addActionListener(action);
        return btn;
    }
}