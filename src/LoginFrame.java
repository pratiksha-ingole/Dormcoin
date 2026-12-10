// LoginFrame.java
// Simple placeholder login window. Opens first, and MainFrame.logout()
// returns here. The login/register logic is fully wired to FinanceSystem,
// so the member who owns this screen only needs to improve the design.
//
// Styled with the DormCoin design system (see Theme.java / STYLE_GUIDE.md):
// cream canvas, white card surface, sandstone inputs, pill buttons with
// chromatic action dots.

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.BasicStroke;
import java.awt.RenderingHints;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginFrame extends JFrame {

    private FinanceSystem financeSystem;
    private FileManager fileManager;

    private JTextField usernameField = new JTextField(15);
    private JPasswordField passwordField = new JPasswordField(15);

    public LoginFrame(FinanceSystem financeSystem, FileManager fileManager) {
        this.financeSystem = financeSystem;
        this.fileManager = fileManager;

        Theme.init();

        setTitle("Personal Finance System - Login");
        setSize(900, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);  // window centered on screen

        // cream canvas with soft decorative gradient circles + arc strokes
        JPanel canvas = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();

                // large translucent gradient circles in corners/edges
                // (logo palette, 15-25% alpha)
                paintGlow(g2, -120, -120, 380, Theme.SKY, 60);       // top-left
                paintGlow(g2, w - 260, -140, 420, Theme.GOLD, 55);   // top-right
                paintGlow(g2, -150, h - 260, 400, Theme.MINT, 50);   // bottom-left
                paintGlow(g2, w - 220, h - 240, 380, Theme.CORAL, 55); // bottom-right
                paintGlow(g2, w / 2 - 130, h - 170, 300, Theme.SKY, 40); // bottom-center

                // subtle curved arc strokes framing the card area
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(Theme.SKY.getRed(), Theme.SKY.getGreen(),
                        Theme.SKY.getBlue(), 60));
                g2.drawArc(40, 30, w - 80, h - 60, 110, 65);
                g2.setColor(new Color(Theme.CORAL.getRed(), Theme.CORAL.getGreen(),
                        Theme.CORAL.getBlue(), 55));
                g2.drawArc(60, 50, w - 120, h - 100, 290, 55);
                g2.setColor(new Color(Theme.GOLD.getRed(), Theme.GOLD.getGreen(),
                        Theme.GOLD.getBlue(), 60));
                g2.drawArc(-60, h / 2 - 60, w + 120, 220, 180, 80);

                g2.dispose();
            }

            // one soft radial-gradient circle with limited alpha
            private void paintGlow(Graphics2D g2, int x, int y,
                                   int d, Color base, int alpha) {
                g2.setPaint(new RadialGradientPaint(
                        new java.awt.geom.Point2D.Float(x + d / 2f, y + d / 2f),
                        d / 2f,
                        new float[]{0f, 1f},
                        new Color[]{
                            new Color(base.getRed(), base.getGreen(),
                                    base.getBlue(), alpha),
                            new Color(base.getRed(), base.getGreen(),
                                    base.getBlue(), 0)}));
                g2.fillOval(x, y, d, d);
            }
        };
        canvas.setBackground(Theme.CREAM);
        canvas.setBorder(javax.swing.BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // white rounded card floats on the cream canvas (no shadow)
        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(javax.swing.BorderFactory.createEmptyBorder(30, 30, 40, 30));
        card.setPreferredSize(new java.awt.Dimension(520, 470));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 20, 0);
        gbc.anchor = GridBagConstraints.WEST;

        // DormCoin logo (image, or drawn coin fallback) + wordmark
        gbc.anchor = GridBagConstraints.CENTER;
        JPanel brandBox = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.CENTER, 12, 0));
        brandBox.setOpaque(false);
        javax.swing.JComponent logo = Theme.loadLogo(44);
        logo.setOpaque(false);
        brandBox.add(logo);
        JLabel brandName = new JLabel("DormCoin");
        brandName.setFont(Theme.fontDisplay(30));
        brandName.setForeground(Theme.INK);
        brandBox.add(brandName);
        card.add(brandBox, gbc);

        gbc.gridy++;
        JLabel tagline = Theme.mutedLabel("BUDGET \u00B7 ADVISE \u00B7 SAVE", 12);
        tagline.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        card.add(tagline, gbc);

        gbc.gridy++;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(18, 0, 8, 0);
        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.fontMedium(24));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        JLabel subtitle = Theme.mutedLabel("Log in to your finance dashboard", 15);
        gbc.insets = new Insets(0, 0, 16, 0);
        card.add(subtitle, gbc);

        gbc.gridwidth = 1;
        gbc.insets = new Insets(0, 0, 8, 8);
        gbc.gridy++;
        JLabel userLabel = Theme.mutedLabel("Username", 15);
        card.add(userLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;                       // stretch the input column
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 8, 0);
        Theme.styleInput(usernameField);
        usernameField.setColumns(18);            // minimum sensible width
        card.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.insets = new Insets(8, 0, 8, 8);
        JLabel passLabel = Theme.mutedLabel("Password", 15);
        card.add(passLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);
        Theme.styleInput(passwordField);
        passwordField.setColumns(18);
        card.add(passwordField, gbc);

        // actions: coral pill is the main action, ghost pill is secondary
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 0, 8, 0);
        // centered button row: coral Login + sky-blue Register
        JPanel buttonRow = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.CENTER, 16, 0));
        buttonRow.setOpaque(false);
        JButton loginBtn = Theme.centeredPill("Login", Theme.CORAL, Color.WHITE);
        JButton registerBtn = Theme.centeredPill("Register (Student)",
                Theme.SKY, Color.WHITE);
        buttonRow.add(loginBtn);
        buttonRow.add(registerBtn);
        card.add(buttonRow, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(16, 0, 0, 0);
        card.add(Theme.mutedLabel("Personal Finance System", 13), gbc);

        // GridBagLayout centers the card horizontally AND vertically
        GridBagConstraints canvasGbc = new GridBagConstraints();
        canvasGbc.anchor = GridBagConstraints.CENTER;
        canvasGbc.fill = GridBagConstraints.NONE;
        canvas.add(card, canvasGbc);
        add(canvas, BorderLayout.CENTER);

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());
    }

    private void doLogin() {
        try {
            User user = financeSystem.login(
                    usernameField.getText(), new String(passwordField.getPassword()));
            this.dispose();  // close the login window
            // role-based switch: admins get the dedicated Admin Dashboard,
            // everyone else gets the normal student MainFrame
            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                AdminFrame adminFrame = new AdminFrame(financeSystem, fileManager);
                adminFrame.setVisible(true);
            } else {
                MainFrame mainFrame = new MainFrame(financeSystem, fileManager);
                mainFrame.setVisible(true);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Login failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Themed registration screen: a centered white rounded card on the
    // cream canvas, DormCoin palette, labels above inputs, primary/secondary
    // pill buttons - same look as the login card.
    private void doRegister() {
        JTextField fullName = new JTextField(16);
        JTextField username = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        JTextField matricNo = new JTextField(16);
        Theme.styleInput(fullName);
        Theme.styleInput(username);
        Theme.styleInput(password);
        Theme.styleInput(matricNo);

        // frame-style dialog holding the card
        final javax.swing.JDialog dialog = new javax.swing.JDialog(this, "DormCoin - Register as Student", true);
        dialog.setSize(460, 560);
        dialog.setLocationRelativeTo(this);

        JPanel canvas = new JPanel(new GridBagLayout());
        canvas.setBackground(Theme.CREAM);

        JPanel card = Theme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(javax.swing.BorderFactory.createEmptyBorder(28, 30, 28, 30));
        card.setPreferredSize(new java.awt.Dimension(400, 470));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 14, 0);
        JLabel title = new JLabel("Join DormCoin");
        title.setFont(Theme.fontDisplay(26));
        title.setForeground(Theme.INK);
        card.add(title, gbc);

        gbc.gridy++;
        gbc.insets = new Insets(0, 0, 18, 0);
        card.add(Theme.mutedLabel("Create your student account", 14), gbc);

        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;

        // helper: label above its own input, one row each
        JTextField[] inputs = {fullName, username, password, matricNo};
        String[] labels = {"Full name", "Username", "Password", "Matric number"};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridy++;
            gbc.gridx = 0; gbc.gridwidth = 2;
            gbc.insets = new Insets(6, 0, 2, 0);
            card.add(Theme.mutedLabel(labels[i], 13), gbc);
            gbc.gridy++;
            gbc.weightx = 1.0;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(0, 0, 6, 0);
            inputs[i].setColumns(18);
            card.add(inputs[i], gbc);
        }

        // primary + secondary pill buttons
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(16, 0, 0, 0);
        JPanel btnRow = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);
        JButton createBtn = Theme.actionPill("Create Account");
        JButton cancelBtn = Theme.ghostPill("Cancel", Theme.SKY);
        btnRow.add(createBtn);
        btnRow.add(cancelBtn);
        card.add(btnRow, gbc);

        canvas.add(card, new GridBagConstraints());
        dialog.add(canvas, java.awt.BorderLayout.CENTER);

        createBtn.addActionListener(e -> {
            try {
                financeSystem.register(fullName.getText().trim(),
                        username.getText().trim(),
                        new String(password.getPassword()), matricNo.getText().trim());
                financeSystem.saveUsersQuietly();  // persist the new user right away
                dialog.dispose();
                JOptionPane.showMessageDialog(this,
                        "Registered! You can now log in.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                        "Registration failed", JOptionPane.ERROR_MESSAGE);
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);
    }
}
