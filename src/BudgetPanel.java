import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// BudgetPanel: set a monthly limit per category and see live progress
// (spent vs limit in RM and %) for every budget of the logged-in user.
//
// Styled with the DormCoin design system: cream canvas, white rounded
// cards, pill status badges, mint/coral progress fills, plain arrays only.
//
// ASSUMPTION: FinanceSystem has setBudget(String category, double limit)
// plus budget accessors (getBudgetUsernames/Categories/Limits/Count).
public class BudgetPanel extends JPanel {

    private FinanceSystem system;
    private JComboBox<String> categoryBox = new JComboBox<>(Theme.DROPDOWN_CATEGORIES);
    private JTextField limitField = new JTextField(10);
    private JPanel barsPanel;   // one progress row per saved budget

    private Runnable dashboardListener;

    // dedicated stack that hosts the transient banner above the form card;
    // declared here and built in the constructor before any banner shows
    private JPanel northStack;

    public BudgetPanel(FinanceSystem system) {
        this(system, null);
    }

    public BudgetPanel(FinanceSystem system, Runnable dashboardListener) {
        this.system = system;
        this.dashboardListener = dashboardListener;
        // northStack holds [bannerLayer | form card] in an inner BorderLayout
        // so the banner NEVER competes with the form card for the panel's
        // own NORTH region (fixes the layout collision after saving)
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);
        setMinimumSize(new Dimension(640, 520));   // roomy, never clips
        northStack = new JPanel(new BorderLayout());
        northStack.setOpaque(false);
        northStack.setName("northStack");

        // ----- form card -----
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(28, 30, 28, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, 0);

        JLabel title = new JLabel("My Budgets");
        title.setFont(Theme.fontDisplay(28));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 20, 0);
        card.add(Theme.mutedLabel("Set a monthly spending limit per category", 15), gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 12);
        card.add(Theme.mutedLabel("Category", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        card.add(categoryBox, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 12);
        card.add(Theme.mutedLabel("Limit (RM)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(limitField);
        card.add(limitField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(18, 0, 0, 0);
        JButton save = Theme.actionPill("Set Budget");
        card.add(save, gbc);

        northStack.add(card, BorderLayout.CENTER);
        add(northStack, BorderLayout.NORTH);

        // ----- live progress section: one row per saved budget -----
        barsPanel = new JPanel();
        barsPanel.setLayout(new BoxLayout(barsPanel, BoxLayout.Y_AXIS));
        barsPanel.setBackground(Theme.CREAM);
        barsPanel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel barsCard = Theme.card();
        barsCard.setLayout(new BorderLayout());
        barsCard.setBorder(new EmptyBorder(20, 30, 20, 30));
        barsCard.add(barsPanel, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(barsCard);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.CREAM);
        add(scroll, BorderLayout.CENTER);

        save.addActionListener(e -> saveBudget());
        refreshBudgets();   // show previously saved budgets right away
    }

    // inline green banner at the top of the window. Uses a dedicated
    // banner layer so the form card below is NEVER removed (fixes the
    // blank-window bug after saving).
    private JPanel bannerLayer;

    private void showSavedBanner(String text) {
        SwingUtilities.invokeLater(() -> {
            if (northStack == null) return;   // panel not fully built yet
            if (bannerLayer == null) {
                bannerLayer = new JPanel(new BorderLayout());
                bannerLayer.setOpaque(false);
                bannerLayer.setName("bannerLayer");
                // banner sits INSIDE northStack, above the form card -
                // the panel's own NORTH region stays owned by northStack,
                // so the form card can never be evicted by a save
                northStack.add(bannerLayer, BorderLayout.NORTH);
            }
            bannerLayer.removeAll();
            JLabel banner = new JLabel("\u2713  " + text);
            banner.setFont(Theme.fontMedium(13));
            banner.setForeground(Color.WHITE);
            banner.setOpaque(true);
            banner.setBackground(Theme.MINT);
            banner.setBorder(new EmptyBorder(8, 14, 8, 14));
            bannerLayer.add(banner, BorderLayout.CENTER);
            bannerLayer.revalidate();
            bannerLayer.repaint();
            revalidate();
            repaint();
            new Thread(() -> {
                try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
                SwingUtilities.invokeLater(() -> {
                    bannerLayer.removeAll();
                    bannerLayer.revalidate();
                    bannerLayer.repaint();
                    revalidate();
                    repaint();
                });
            }).start();
        });
    }

    private void saveBudget() {
        try {
            String category = (String) categoryBox.getSelectedItem();
            double limit = Double.parseDouble(limitField.getText().trim());
            if (limit <= 0) throw new Exception("Limit must be more than 0");
            system.setBudget(category, limit);
            showSavedBanner("Budget saved for " + category + "!");
            limitField.setText("");
            refreshBudgets();
            if (dashboardListener != null) dashboardListener.run();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Limit must be a number",
                    "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Rebuilds the progress rows: spent vs limit in RM and %, with a pill
    // badge (OK mint / NEAR gold / OVER coral) per saved budget.
    public void refreshBudgets() {
        barsPanel.removeAll();
        String username = system.getCurrentUser().getUsername();
        String[] usernames = system.getBudgetUsernames();
        String[] categories = system.getBudgetCategories();
        double[] limits = system.getBudgetLimits();
        int count = system.getBudgetCount();

        boolean any = false;
        for (int i = 0; i < count; i++) {
            if (!usernames[i].equalsIgnoreCase(username)) continue;
            any = true;
            barsPanel.add(budgetRow(categories[i], limits[i]));
            barsPanel.add(Box.createVerticalStrut(14));
        }
        if (!any) {
            JLabel empty = Theme.mutedLabel("No budgets yet - set your first one above!", 14);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            barsPanel.add(empty);
        }
        barsPanel.revalidate();
        barsPanel.repaint();
        // revalidate upward so the enclosing scroll pane/dialog relayouts
        // in the same frame - not just the inner bars container
        revalidate();
        repaint();
    }

    // One budget row: category + badge, RM text, progress bar.
    private JPanel budgetRow(String category, double limit) {
        double spent = spentIn(category);
        int percent = limit > 0 ? (int) Math.min(100, (spent / limit) * 100) : 0;

        JPanel row = new JPanel(new BorderLayout(10, 4));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        // top line: name + spent/limit + status badge
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        top.setOpaque(false);
        JLabel name = new JLabel(category);
        name.setFont(Theme.fontMedium(15));
        name.setForeground(Theme.INK);
        top.add(name);

        JLabel amounts = Theme.mutedLabel(
                "RM " + String.format("%.2f", spent) + " of RM "
                + String.format("%.2f", limit) + " (" + percent + "%)", 13);
        top.add(amounts);

        String status;
        Color badgeColor;
        if (spent > limit) { status = "OVER"; badgeColor = Theme.CORAL; }
        else if (percent >= 80) { status = "NEAR"; badgeColor = Theme.GOLD; }
        else { status = "OK"; badgeColor = Theme.MINT; }
        top.add(badge(status, badgeColor));

        row.add(top, BorderLayout.NORTH);
        row.add(progressBar(percent, badgeColor), BorderLayout.CENTER);
        return row;
    }

    // Totals this user's EXPENSE transactions in one category (plain arrays).
    private double spentIn(String category) {
        double spent = 0;
        Transaction[] all = system.getTransactions();
        int count = system.getTransactionCount();
        String username = system.getCurrentUser().getUsername();
        for (int i = 0; i < count; i++) {
            if (all[i].getUsername().equalsIgnoreCase(username)
                    && all[i].getType().equals("EXPENSE")
                    && all[i].getCategory().equalsIgnoreCase(category)) {
                spent += all[i].getAmount();
            }
        }
        return spent;
    }

    // Rounded progress bar: sandstone track, colored fill.
    private JProgressBar progressBar(int percent, Color fill) {
        JProgressBar bar = new JProgressBar(0, 100) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int height = Math.min(12, getHeight());
                int y = (getHeight() - height) / 2;
                g2.setColor(Theme.SANDSTONE);
                g2.fillRoundRect(0, y, getWidth(), height, height, height);
                int w = (int) (getWidth() * Math.min(1.0, getPercentComplete()));
                if (w > 0) {
                    g2.setColor(fill);
                    g2.fillRoundRect(0, y, w, height, height, height);
                }
                g2.dispose();
            }
        };
        bar.setValue(percent);
        bar.setOpaque(false);
        bar.setBorderPainted(false);
        bar.setStringPainted(false);
        bar.setPreferredSize(new Dimension(400, 16));
        return bar;
    }

    // Pill-shaped status badge (OK / NEAR / OVER).
    private JLabel badge(String text, Color color) {
        JLabel badge = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(),
                        getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setOpaque(false);
        badge.setForeground(Color.WHITE);
        badge.setFont(Theme.fontMedium(11));
        badge.setBorder(new EmptyBorder(4, 12, 4, 12));
        return badge;
    }
}
