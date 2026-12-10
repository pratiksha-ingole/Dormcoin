import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

// GoalPanel: set a savings target for a month and see the progress
// (saved vs target in RM and %) as a modern progress card.
//
// Styled with the DormCoin design system: cream canvas, white rounded
// cards, sky-blue progress fill, plain arrays only.
//
// ASSUMPTION: FinanceSystem has setSavingsGoal(double target, String month)
public class GoalPanel extends JPanel {

    private FinanceSystem system;
    private JTextField targetField = new JTextField(10);
    private DateChooser dateChooser;   // full calendar date picker (yyyy-MM-dd)
    private JPanel progressArea;

    private Runnable dashboardListener;

    // dedicated stack that hosts the transient banner above the form card;
    // declared in the constructor before any banner can be shown
    private JPanel northStack;

    public GoalPanel(FinanceSystem system) {
        this(system, null);
    }

    public GoalPanel(FinanceSystem system, Runnable dashboardListener) {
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

        JLabel title = new JLabel("My Savings Goals");
        title.setFont(Theme.fontDisplay(28));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 20, 0);
        card.add(Theme.mutedLabel("Set how much you want to save each month", 15), gbc);

        gbc.gridwidth = 1;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 12);
        card.add(Theme.mutedLabel("Target amount (RM)", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(targetField);
        card.add(targetField, gbc);

        // month picker: spinner stepping by month, shown as yyyy-MM
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 12);
        card.add(Theme.mutedLabel("Target date", 15), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(8, 0, 8, 0);
        dateChooser = new DateChooser(DateChooser.MODE_DATE);
        card.add(dateChooser, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(18, 0, 0, 0);
        JButton save = Theme.actionPill("Set Goal");
        card.add(save, gbc);

        northStack.add(card, BorderLayout.CENTER);
        add(northStack, BorderLayout.NORTH);

        // ----- progress card -----
        progressArea = new JPanel(new BorderLayout());
        progressArea.setBackground(Theme.CREAM);
        progressArea.setBorder(new EmptyBorder(16, 0, 0, 0));

        JScrollPane scroll = new JScrollPane(progressArea);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.CREAM);
        add(scroll, BorderLayout.CENTER);

        save.addActionListener(e -> saveGoal());
        refreshGoal();   // show any previously saved goal right away
    }

    // inline green banner at the top. Uses a dedicated banner layer so the
    // form card below is NEVER removed (fixes the blank-window bug).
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

    private void saveGoal() {
        try {
            double target = Double.parseDouble(targetField.getText().trim());
            // save the FULL day, month and year (dd/MM/yyyy)
            String targetDate = new SimpleDateFormat("dd/MM/yyyy").format(dateChooser.getDate());
            system.setSavingsGoal(target, targetDate);
            showSavedBanner("Goal saved for " + targetDate + "!");
            targetField.setText("");
            refreshGoal();
            if (dashboardListener != null) dashboardListener.run();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Target must be a number",
                    "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            // InvalidGoalException message shows here
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Rebuilds the bottom progress card: totalSaved = |amount| summed over
    // ALL Savings-category transactions (Income or Expense), vs the target.
    public void refreshGoal() {
        progressArea.removeAll();

        String targetDate = system.getGoalMonth();   // full dd/MM/yyyy
        JPanel card = Theme.card();
        card.setLayout(new BorderLayout(10, 10));
        card.setBorder(new EmptyBorder(24, 30, 24, 30));

        if (targetDate.isEmpty()) {
            card.add(Theme.mutedLabel(
                    "No goal yet - set your first savings target above!", 14),
                    BorderLayout.NORTH);
        } else {
            double target = system.getGoalTarget(targetDate);
            // live totalSaved, always recalculated (never a stored field)
            double totalSaved = system.getTotalSavedAmount();
            int percent = target > 0 ? (int) Math.min(100, Math.max(0,
                    (totalSaved / target) * 100)) : 0;

            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            top.setOpaque(false);
            JLabel title = new JLabel("Target " + targetDate);
            title.setFont(Theme.fontMedium(15));
            title.setForeground(Theme.INK);
            top.add(title);
            top.add(Theme.mutedLabel("RM " + String.format("%.2f", totalSaved)
                    + " of RM " + String.format("%.2f", target)
                    + " (" + percent + "%)", 13));
            if (percent >= 100) {
                top.add(statusBadge("REACHED", Theme.MINT));
            } else {
                top.add(statusBadge("IN PROGRESS", Theme.SKY));
            }
            card.add(top, BorderLayout.NORTH);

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
                        g2.setColor(Theme.SKY);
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
            card.add(bar, BorderLayout.CENTER);
        }

        progressArea.add(card, BorderLayout.NORTH);
        // revalidate upward so the enclosing scroll pane/dialog relayouts
        // in the same frame - not just the inner progress container
        progressArea.revalidate();
        progressArea.repaint();
        revalidate();
        repaint();
    }

    // Pill-shaped status badge.
    private JLabel statusBadge(String text, Color color) {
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
