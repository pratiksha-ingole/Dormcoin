// AdminFrame.java
// Dedicated admin dashboard shown instead of the student MainFrame when a
// user with the ADMIN role logs in.
//
// What it does:
//   - completely replaces the student dashboard (no personal income KPIs,
//     savings goal, budgets or Add Transaction form)
//   - dark slate/navy visual identity: ADMIN | SYSTEM MANAGER badge,
//     slate header accents
//   - admin nav tabs: OVERVIEW · USERS · CATEGORIES · SYSTEM LOGS
//   - Overview: 4 platform-wide KPI cards + a category breakdown bar chart
//     aggregated across ALL students' expense transactions
//   - Logout returns to the login screen
//
// Styled with the DormCoin design system but with a darker slate accent
// palette so admins instantly see they are in a different interface.

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.RenderingHints;
import java.util.Calendar;

public class AdminFrame extends JFrame {

    // darker slate/navy accents for the admin identity
    private static final Color SLATE      = new Color(0x2B3A55);  // header accents
    private static final Color SLATE_DEEP = new Color(0x1E2B3C);  // badge fill (Theme.INK)
    private static final Color SLATE_SOFT = new Color(0x46587A);  // chart/secondary accent

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    private JLabel welcomeLabel;
    private JLabel roleBadge;

    private java.awt.CardLayout cardsLayout;
    private JPanel cardsHolder;

    public AdminFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;
        // CRITICAL: connect FinanceSystem to the shared FileManager so its
        // budget/goal arrays are populated (same as MainFrame does) -
        // without this the budget-based KPIs and System Logs read zeros.
        financeSystem.setFileManager(fileManager);

        Theme.init();

        setTitle("DormCoin - Admin Dashboard");
        setSize(1160, 800);
        setMinimumSize(new Dimension(1120, 740));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        buildLayout();
    }

    private void buildLayout() {
        JPanel canvas = new JPanel(new BorderLayout());
        canvas.setBackground(Theme.CREAM);
        canvas.setBorder(new EmptyBorder(16, 16, 16, 16));

        // ----- top: slate pill navigation bar (admin identity) -----
        JPanel navPill = Theme.surface(SLATE, Theme.RADIUS_PILL, false);
        navPill.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 8));
        navPill.setBorder(new EmptyBorder(8, 16, 8, 16));

        JComponent logo = Theme.loadLogo(40);
        logo.setOpaque(false);
        navPill.add(logo);

        JPanel brandBox = new JPanel(new GridLayout(2, 1, 0, 0));
        brandBox.setOpaque(false);
        JLabel brand = new JLabel("DormCoin Admin");
        brand.setFont(Theme.fontDisplay(17));
        brand.setForeground(Color.WHITE);
        // admin nav tabs replace the student BUDGET · ADVISE · SAVE tagline
        JLabel tagline = new JLabel("OVERVIEW \u00B7 USERS \u00B7 CATEGORIES \u00B7 SYSTEM LOGS");
        tagline.setFont(Theme.font(9));
        tagline.setForeground(new Color(0xB9C2D4));
        brandBox.add(brand);
        brandBox.add(tagline);
        navPill.add(brandBox);

        // nav tabs as ghost pills on the slate bar
        JButton overviewBtn = adminTabPill("Overview");
        JButton usersBtn = adminTabPill("Users");
        JButton categoriesBtn = adminTabPill("Categories");
        JButton logsBtn = adminTabPill("System Logs");
        navPill.add(overviewBtn);
        navPill.add(usersBtn);
        navPill.add(categoriesBtn);
        navPill.add(logsBtn);

        // ADMIN | SYSTEM MANAGER badge - dark navy pill with white text
        roleBadge = new JLabel("ADMIN | SYSTEM MANAGER") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SLATE_DEEP);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(),
                        getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        roleBadge.setOpaque(false);
        roleBadge.setForeground(Color.WHITE);
        roleBadge.setFont(Theme.fontMedium(12));
        roleBadge.setBorder(new EmptyBorder(8, 16, 8, 16));
        navPill.add(roleBadge);

        JButton logoutBtn = Theme.actionPill("Logout");
        navPill.add(logoutBtn);

        // ----- center: admin header + card views -----
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.CREAM);
        center.setBorder(new EmptyBorder(24, 32, 8, 32));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        welcomeLabel = new JLabel();
        welcomeLabel.setFont(Theme.fontDisplay(26));
        welcomeLabel.setForeground(SLATE_DEEP);
        welcomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(welcomeLabel);

        User admin = financeSystem.getCurrentUser();
        if (admin != null) {
            welcomeLabel.setText("Admin Dashboard - " + admin.getFullName());
            setTitle("DormCoin - Admin Dashboard (" + admin.getUsername() + ")");
        }

        center.add(header, BorderLayout.NORTH);

        // ----- four admin card views -----
        JPanel overviewPanel = buildOverviewPanel();

        cardsLayout = new CardLayout();
        cardsHolder = new JPanel(cardsLayout);
        cardsHolder.setOpaque(false);
        cardsHolder.add(wrapInScroll(overviewPanel), "overview");
        cardsHolder.add(wrapInScroll(buildUsersPanel()), "users");
        cardsHolder.add(wrapInScroll(buildCategoriesPanel()), "categories");
        cardsHolder.add(wrapInScroll(buildLogsPanel()), "logs");

        center.add(cardsHolder, BorderLayout.CENTER);

        overviewBtn.addActionListener(e -> showCard("overview"));
        usersBtn.addActionListener(e -> showCard("users"));
        categoriesBtn.addActionListener(e -> showCard("categories"));
        logsBtn.addActionListener(e -> showCard("logs"));
        logoutBtn.addActionListener(e -> doLogout());

        canvas.add(navPill, BorderLayout.NORTH);
        canvas.add(center, BorderLayout.CENTER);
        add(canvas, BorderLayout.CENTER);
        showCard("overview");
    }

    // slate ghost pill for the admin nav tabs
    private JButton adminTabPill(String text) {
        return Theme.pill(text, new Color(0x3A4C6E), Color.WHITE, null);
    }

    private void showCard(String name) {
        cardsLayout.show(cardsHolder, name);
    }

    private JScrollPane wrapInScroll(JPanel panel) {
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(Theme.CREAM);
        return scroll;
    }

    // ====================================================================
    //  OVERVIEW TAB: 4 platform KPI cards + category breakdown chart
    // ====================================================================

    private JPanel buildOverviewPanel() {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.CREAM);
        page.setBorder(new EmptyBorder(8, 0, 16, 0));

        // ----- KPI row -----
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        // 1. Total Registered Students
        kpiRow.add(kpiCard("REGISTERED STUDENTS",
                String.valueOf(countStudents()),
                SLATE_SOFT, Color.WHITE));

        // 2. Platform Cash Flow (combined income + expense across all students)
        double[] flow = platformCashFlow();
        JPanel flowCard = kpiCardWithSub("PLATFORM CASH FLOW",
                "RM " + String.format("%.2f", flow[0] + flow[1]),
                "In RM " + String.format("%.2f", flow[0])
                        + " | Out RM " + String.format("%.2f", flow[1]),
                SLATE, Color.WHITE);
        kpiRow.add(flowCard);

        // 3. Average Monthly Savings Rate (% across students)
        kpiRow.add(kpiCard("AVG SAVINGS RATE",
                String.format("%.1f%%", averageSavingsRate()),
                Theme.MINT, Color.WHITE));

        // 4. Most Overspent Category
        String over = mostOverspentCategory();
        kpiRow.add(kpiCard("MOST OVERSPENT",
                over.isEmpty() ? "None" : over,
                Theme.CORAL, Color.WHITE));

        page.add(kpiRow);
        page.add(Box.createVerticalStrut(16));

        // ----- category breakdown chart -----
        JPanel chartCard = Theme.card();
        chartCard.setLayout(new BorderLayout(10, 10));
        chartCard.setBorder(new EmptyBorder(24, 30, 24, 30));
        chartCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 600));

        JLabel chartTitle = new JLabel("CATEGORY BREAKDOWN - ALL STUDENTS");
        chartTitle.setFont(Theme.fontMedium(13));
        chartTitle.setForeground(Theme.STONE);
        chartCard.add(chartTitle, BorderLayout.NORTH);
        chartCard.add(new CategoryChart(), BorderLayout.CENTER);

        page.add(chartCard);
        page.add(Box.createVerticalGlue());
        return page;
    }

    // one fully colored rounded KPI card (same style as student dashboard)
    private JPanel kpiCard(String title, String value, Color fill, Color fg) {
        return kpiCardWithSub(title, value, null, fill, fg);
    }

    private JPanel kpiCardWithSub(String title, String value, String sub,
                                  Color fill, Color fg) {
        JPanel card = Theme.surface(fill, Theme.RADIUS_SMALL, false);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.fontMedium(13));
        titleLabel.setForeground(new Color(
                (fg.getRed() + fill.getRed()) / 2,
                (fg.getGreen() + fill.getGreen()) / 2,
                (fg.getBlue() + fill.getBlue()) / 2));

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.fontMedium(value.length() > 12 ? 20 : 30));
        valueLabel.setForeground(fg);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        if (sub != null) {
            JLabel subLabel = new JLabel(sub);
            subLabel.setFont(Theme.font(11));
            subLabel.setForeground(new Color(
                    (fg.getRed() + fill.getRed()) / 2,
                    (fg.getGreen() + fill.getGreen()) / 2,
                    (fg.getBlue() + fill.getBlue()) / 2));
            card.add(subLabel, BorderLayout.SOUTH);
        }
        return card;
    }

    // ----- platform-wide metric calculations (plain arrays only) -----

    private int countStudents() {
        int count = 0;
        for (int i = 0; i < financeSystem.getUserCount(); i++) {
            if (financeSystem.getUsers()[i] instanceof Student) count++;
        }
        return count;
    }

    // [0] = total income, [1] = total expense across ALL student accounts
    private double[] platformCashFlow() {
        double income = 0;
        double expense = 0;
        Transaction[] all = fileManager.getTransactions();
        int count = fileManager.getTransactionCount();
        for (int i = 0; i < count; i++) {
            double signed = all[i].getSignedAmount();
            if (signed >= 0) income += signed;
            else expense += -signed;
        }
        return new double[] { income, expense };
    }

    // average savings rate: per student, (income - expense) / income, as %;
    // averaged over students who have any income
    private double averageSavingsRate() {
        User[] users = financeSystem.getUsers();
        int userCount = financeSystem.getUserCount();
        Transaction[] all = fileManager.getTransactions();
        int txCount = fileManager.getTransactionCount();

        double sum = 0;
        int counted = 0;
        for (int u = 0; u < userCount; u++) {
            if (!(users[u] instanceof Student)) continue;
            String username = users[u].getUsername();
            double income = 0;
            double expense = 0;
            for (int i = 0; i < txCount; i++) {
                if (!all[i].getUsername().equalsIgnoreCase(username)) continue;
                double signed = all[i].getSignedAmount();
                if (signed >= 0) income += signed;
                else expense += -signed;
            }
            if (income > 0) {
                double rate = (income - expense) / income * 100.0;
                sum += Math.max(0, Math.min(100, rate));
                counted++;
            }
        }
        return counted == 0 ? 0 : sum / counted;
    }

    // the category that exceeds its budget most often across all students
    // (count of over-budget budget-rows per category); ties broken by the
    // larger total overspend amount
    private String mostOverspentCategory() {
        String[] usernames = financeSystem.getBudgetUsernames();
        String[] categories = financeSystem.getBudgetCategories();
        double[] limits = financeSystem.getBudgetLimits();
        int budgetCount = financeSystem.getBudgetCount();
        Transaction[] all = fileManager.getTransactions();
        int txCount = fileManager.getTransactionCount();

        String[] overCats = new String[50];
        int[] overCounts = new int[50];
        double[] overAmounts = new double[50];
        int overCount = 0;

        for (int b = 0; b < budgetCount; b++) {
            double spent = 0;
            for (int i = 0; i < txCount; i++) {
                if (all[i].getUsername().equalsIgnoreCase(usernames[b])
                        && all[i].getType().equals("EXPENSE")
                        && all[i].getCategory().equalsIgnoreCase(categories[b])) {
                    spent += all[i].getAmount();
                }
            }
            if (spent <= limits[b]) continue;
            double over = spent - limits[b];
            int found = -1;
            for (int c = 0; c < overCount; c++) {
                if (overCats[c].equalsIgnoreCase(categories[b])) { found = c; break; }
            }
            if (found < 0 && overCount < overCats.length) {
                overCats[overCount] = categories[b];
                overCounts[overCount] = 0;
                overAmounts[overCount] = 0;
                found = overCount;
                overCount++;
            }
            if (found >= 0) {
                overCounts[found]++;
                overAmounts[found] += over;
            }
        }

        String bestCat = "";
        int bestCount = 0;
        double bestAmount = 0;
        for (int c = 0; c < overCount; c++) {
            if (overCounts[c] > bestCount
                    || (overCounts[c] == bestCount
                        && overAmounts[c] > bestAmount)) {
                bestCat = overCats[c];
                bestCount = overCounts[c];
                bestAmount = overAmounts[c];
            }
        }
        return bestCat;
    }

    // ----- Category Breakdown bar chart (custom-painted, no collections) -----

    // Aggregates every student's EXPENSE transactions by category and draws
    // one rounded horizontal bar per category: emoji + name label on the
    // left, "RM total (p%)" on the right, bar length proportional to spend.
    private class CategoryChart extends JPanel {

        String[] cats = new String[50];
        double[] totals = new double[50];
        int count = 0;
        double grandTotal = 0;

        CategoryChart() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(900, 380));

            Transaction[] all = fileManager.getTransactions();
            int txCount = fileManager.getTransactionCount();
            for (int i = 0; i < txCount; i++) {
                if (!all[i].getType().equals("EXPENSE")) continue;
                String cat = all[i].getCategory();
                double amount = all[i].getAmount();
                int found = -1;
                for (int c = 0; c < count; c++) {
                    if (cats[c].equalsIgnoreCase(cat)) { found = c; break; }
                }
                if (found < 0 && count < cats.length) {
                    cats[count] = cat;
                    totals[count] = 0;
                    found = count;
                    count++;
                }
                if (found >= 0) totals[found] += amount;
            }
            for (int c = 0; c < count; c++) grandTotal += totals[c];
            // sort descending by total (simple insertion sort on plain arrays)
            for (int a = 1; a < count; a++) {
                double tv = totals[a];
                String cv = cats[a];
                int b = a - 1;
                while (b >= 0 && totals[b] < tv) {
                    totals[b + 1] = totals[b];
                    cats[b + 1] = cats[b];
                    b--;
                }
                totals[b + 1] = tv;
                cats[b + 1] = cv;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            if (count == 0) {
                g2.setColor(Theme.STONE);
                g2.setFont(Theme.font(15));
                g2.drawString("No expense transactions recorded yet.",
                        30, getHeight() / 2);
                g2.dispose();
                return;
            }

            int rowHeight = 46;
            int labelWidth = 170;
            int valueWidth = 150;
            int barMaxWidth = getWidth() - labelWidth - valueWidth - 60;
            int y = 20;

            for (int c = 0; c < count; c++) {
                int percent = grandTotal > 0
                        ? (int) Math.round(totals[c] / grandTotal * 100.0) : 0;
                int barWidth = grandTotal > 0
                        ? (int) (barMaxWidth * (totals[c] / grandTotal)) : 0;

                // label: emoji + category name
                g2.setColor(Theme.INK);
                g2.setFont(Theme.fontMedium(14));
                g2.drawString(Theme.categoryEmoji(cats[c]) + " " + cats[c],
                        20, y + rowHeight / 2 + 5);

                // track + bar
                int barX = labelWidth;
                int barY = y + 8;
                int barH = rowHeight - 16;
                g2.setColor(Theme.SANDSTONE);
                g2.fillRoundRect(barX, barY, barMaxWidth, barH, barH, barH);
                g2.setColor(Theme.categoryColor(cats[c]));
                g2.fillRoundRect(barX, barY, Math.max(barH, barWidth), barH,
                        barH, barH);

                // value: RM total (percent)
                g2.setColor(SLATE_SOFT);
                g2.setFont(Theme.fontMedium(13));
                String valueText = "RM " + String.format("%.2f", totals[c])
                        + "  (" + percent + "%)";
                g2.drawString(valueText,
                        labelWidth + barMaxWidth + 16, y + rowHeight / 2 + 5);

                y += rowHeight;
            }
            g2.dispose();
        }
    }

    // ====================================================================
    //  USERS TAB: registered accounts overview
    // ====================================================================

    private JPanel buildUsersPanel() {
        JPanel page = sectionPage("REGISTERED USERS");

        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 30, 20, 30));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 520));

        User[] users = financeSystem.getUsers();
        int userCount = financeSystem.getUserCount();
        boolean any = false;
        for (int i = 0; i < userCount; i++) {
            boolean isAdmin = users[i] instanceof Admin;
            JLabel row = new JLabel(
                    (isAdmin ? "\uD83D\uDD12 " : "\uD83C\uDF93 ")
                    + users[i].toString());
            row.setFont(Theme.font(15));
            row.setForeground(isAdmin ? SLATE_SOFT : Theme.INK);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(row);
            card.add(Box.createVerticalStrut(10));
            any = true;
        }
        if (!any) {
            card.add(Theme.mutedLabel("No users registered.", 14));
        }
        page.add(card);
        page.add(Box.createVerticalGlue());
        return page;
    }

    // ====================================================================
    //  CATEGORIES TAB: per-category spending totals across all students
    // ====================================================================

    private JPanel buildCategoriesPanel() {
        JPanel page = sectionPage("CATEGORY SPEND - PLATFORM-WIDE");

        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 30, 20, 30));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 520));

        Transaction[] all = fileManager.getTransactions();
        int txCount = fileManager.getTransactionCount();
        String[] cats = new String[50];
        double[] totals = new double[50];
        int count = 0;
        for (int i = 0; i < txCount; i++) {
            if (!all[i].getType().equals("EXPENSE")) continue;
            String cat = all[i].getCategory();
            int found = -1;
            for (int c = 0; c < count; c++) {
                if (cats[c].equalsIgnoreCase(cat)) { found = c; break; }
            }
            if (found < 0 && count < cats.length) {
                cats[count] = cat;
                totals[count] = 0;
                found = count;
                count++;
            }
            if (found >= 0) totals[found] += all[i].getAmount();
        }

        boolean any = false;
        for (int c = 0; c < count; c++) {
            JLabel row = new JLabel(Theme.categoryEmoji(cats[c]) + "  "
                    + cats[c] + "  -  RM " + String.format("%.2f", totals[c])
                    + " total spent");
            row.setFont(Theme.font(15));
            row.setForeground(Theme.INK);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(row);
            card.add(Box.createVerticalStrut(10));
            any = true;
        }
        if (!any) {
            card.add(Theme.mutedLabel("No expense data yet.", 14));
        }
        page.add(card);
        page.add(Box.createVerticalGlue());
        return page;
    }

    // ====================================================================
    //  SYSTEM LOGS TAB: activity snapshot
    // ====================================================================

    private JPanel buildLogsPanel() {
        JPanel page = sectionPage("SYSTEM LOGS");

        JTextArea logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(Theme.font(13));
        logArea.setBackground(Color.WHITE);
        logArea.setForeground(Theme.INK);
        logArea.setBorder(new EmptyBorder(16, 16, 16, 16));

        double[] flow = platformCashFlow();
        Calendar now = Calendar.getInstance();
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(now.getTime()).append("] System snapshot\n");
        sb.append("- Registered accounts: ")
          .append(financeSystem.getUserCount())
          .append(" (students: ").append(countStudents()).append(")\n");
        sb.append("- Transactions on file: ")
          .append(fileManager.getTransactionCount()).append("\n");
        sb.append("- Budgets on file: ")
          .append(financeSystem.getBudgetCount()).append("\n");
        sb.append("- Savings goals on file: ")
          .append(fileManager.getGoalCount()).append("\n");
        sb.append("- Platform income: RM ")
          .append(String.format("%.2f", flow[0])).append("\n");
        sb.append("- Platform expense: RM ")
          .append(String.format("%.2f", flow[1])).append("\n");
        logArea.setText(sb.toString());

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(900, 420));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(scroll);
        page.add(Box.createVerticalGlue());
        return page;
    }

    // shared page shell: stone section heading on the cream canvas
    private JPanel sectionPage(String title) {
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.CREAM);
        page.setBorder(new EmptyBorder(8, 0, 16, 0));

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.fontMedium(13));
        heading.setForeground(Theme.STONE);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(heading);
        page.add(Box.createVerticalStrut(10));
        return page;
    }

    // Logs out and returns to the login screen (same behavior as MainFrame).
    private void doLogout() {
        try {
            financeSystem.logout();
            this.dispose();
            LoginFrame loginFrame = new LoginFrame(financeSystem, fileManager);
            loginFrame.setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Logout failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
