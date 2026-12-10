// Main.java
// Entry point required by README.md ("Run Main").
// Loads saved data, then opens the login window on the Swing thread.

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        FinanceSystem financeSystem = new FinanceSystem();
        FileManager fileManager = new FileManager();

        try {
            fileManager.loadUsers(financeSystem);
            fileManager.loadTransactions();
            fileManager.loadBudgets();
            fileManager.loadGoals();
        } catch (Exception e) {
            System.out.println("Could not load saved data: " + e.getMessage());
        }

        financeSystem.ensureDefaultAdmin();

        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(financeSystem, fileManager);
            loginFrame.setVisible(true);
        });
    }
}
