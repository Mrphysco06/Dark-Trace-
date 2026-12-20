package ui;

import model.AnalysisResult;
import service.PasswordGenerator;
import service.RiskAnalyzer;

import javax.swing.*;
import java.awt.*;
import java.net.URL;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

public class MainUI extends JFrame {

    private JPasswordField passwordField;
    private JButton analyzeButton;
    private JTextArea resultArea;
    private final RiskAnalyzer analyzer;

    public MainUI() {

        analyzer = new RiskAnalyzer();

        setTitle("DarkTrace - Password Breach Analyzer");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        //  Colors
        Color bgColor = new Color(18, 18, 18);
        Color panelColor = new Color(28, 28, 28);
        Color textColor = new Color(220, 220, 220);
        Color accentColor = new Color(0, 200, 150);

        //  BACKGROUND PANEL
        JPanel mainPanel = new BackgroundPanel("/background.png");

        // Card Panel
        JPanel cardPanel = new JPanel(new BorderLayout(15, 15));
        cardPanel.setBackground(panelColor); // stays SOLID
        cardPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        //  Top Panel
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setBackground(panelColor);

        // Title row
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        titleRow.setBackground(panelColor);

        // LOGO (skipped gracefully if the file is missing)
        URL logoUrl = getClass().getResource("/logo.png");
        if (logoUrl != null) {
            Image img = new ImageIcon(logoUrl).getImage()
                    .getScaledInstance(100, 100, Image.SCALE_SMOOTH);
            titleRow.add(new JLabel(new ImageIcon(img)));
        }

        JLabel titleLabel = new JLabel("DARKTRACE");
        titleLabel.setForeground(accentColor);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
        titleRow.add(titleLabel);

        // Subtitle
        JLabel subtitle = new JLabel(
                "Password Breach & Risk Analyzer",
                SwingConstants.CENTER
        );
        subtitle.setForeground(Color.GRAY);
        subtitle.setFont(new Font("Arial", Font.PLAIN, 12));

        // Input section
        JPanel inputPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        inputPanel.setBackground(panelColor);

        passwordField = new JPasswordField();
        passwordField.setBackground(bgColor);
        passwordField.setForeground(textColor);
        passwordField.setCaretColor(accentColor);
        passwordField.setBorder(BorderFactory.createLineBorder(accentColor));

        analyzeButton = new JButton("Analyze Password");
        analyzeButton.setBackground(accentColor);
        analyzeButton.setForeground(Color.BLACK);
        analyzeButton.setFocusPainted(false);

        inputPanel.add(passwordField);
        inputPanel.add(analyzeButton);

        // Assemble top
        topPanel.add(titleRow, BorderLayout.NORTH);
        topPanel.add(subtitle, BorderLayout.CENTER);
        topPanel.add(inputPanel, BorderLayout.SOUTH);

        //  Result Area
        resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setBackground(bgColor);
        resultArea.setForeground(textColor);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        resultArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(resultArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setPreferredSize(new Dimension(500, 250));

        // Add to card
        cardPanel.add(topPanel, BorderLayout.NORTH);
        cardPanel.add(scrollPane, BorderLayout.CENTER);

        // Center card
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.NONE;

        mainPanel.add(cardPanel, gbc);
        cardPanel.setMinimumSize(new Dimension(600, 450));
        cardPanel.setMaximumSize(new Dimension(1000, 700));

        add(mainPanel);

        //  Button Action (Enter key works too)
        analyzeButton.addActionListener(e -> runAnalysis());
        getRootPane().setDefaultButton(analyzeButton);

        setVisible(true);
    }

    // The database lookup runs on a background thread so the window never freezes.
    private void runAnalysis() {

        char[] chars = passwordField.getPassword();

        if (chars.length == 0) {
            Arrays.fill(chars, '\0');
            JOptionPane.showMessageDialog(this, "Please enter a password!");
            return;
        }

        // Used exactly as typed (no trimming: spaces can be part of a password)
        final String password = new String(chars);
        Arrays.fill(chars, '\0');

        analyzeButton.setEnabled(false);
        resultArea.setText("Analyzing...");

        new SwingWorker<AnalysisResult, Void>() {

            @Override
            protected AnalysisResult doInBackground() throws Exception {
                return analyzer.analyze(password);
            }

            @Override
            protected void done() {
                analyzeButton.setEnabled(true);

                try {
                    showResult(get());

                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();

                } catch (ExecutionException ex) {
                    showError(ex.getCause());
                }
            }
        }.execute();
    }

    private void showResult(AnalysisResult r) {

        String breachLine = r.isBreached() ? "YES"
                : r.isVariantOfBreached() ? "NO (but it is a small variation of a very common password)"
                : "NO";

        resultArea.setText(
                "=== PASSWORD ANALYSIS ===\n\n" +
                "Found in breach database: " + breachLine + "\n" +
                "Password Rank: " + r.getRankText() + "\n" +
                "Password Strength: " + r.getStrength() + "\n\n" +
                "Risk Score: " + r.getRiskScore() + "\n" +
                "Risk Level: " + r.getRiskLevel() + "\n\n" +
                "Recommendation:\n" + r.getRecommendation() + "\n\n" +
                "Suggested Strong Password (random):\n" + PasswordGenerator.generate(16)
        );
        resultArea.setCaretPosition(0);
    }

    private void showError(Throwable cause) {

        // An error is NOT a "safe" result, so say so clearly.
        resultArea.setText(
                "=== COULD NOT CHECK THIS PASSWORD ===\n\n" +
                "The breach database could not be reached, so no result is available.\n" +
                "This does NOT mean the password is safe.\n\n" +
                "Details: " + (cause == null ? "unknown error" : cause.getMessage())
        );
        resultArea.setCaretPosition(0);
    }
}
