package tn.isg.economics.dashboard;

import tn.isg.economics.Utils.DatasetToExportDataMapper;
import tn.isg.economics.Utils.MixedExportCsvLoader;
import tn.isg.economics.ai.DJLPredictionService;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.dashboard.services.ReportExportService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.services.EconomicIntelligenceService;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.List;

public class MainDashboard extends JFrame {

    private EconomicIntelligenceService intelligenceService;
    private ReportExportService reportExportService;
    private JTextArea statsArea;
    private JTextArea reportArea;

    public MainDashboard() {
        setTitle("🇹🇳 Tunisian Agricultural AI Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLayout(new BorderLayout());

        initializeServices();
        createUI();

        setLocationRelativeTo(null);
    }

    private void initializeServices() {
        try {
            DJLPredictionService djlService = new DJLPredictionService();
            djlService.loadModel();

            LLMReportService qwenService = new LLMReportService("qwen3:8b");

            this.intelligenceService = new EconomicIntelligenceService(djlService, qwenService);
            this.reportExportService = new ReportExportService(intelligenceService);
        } catch (ModelException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to initialize AI services: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void createUI() {
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(0, 102, 204));
        headerPanel.setPreferredSize(new Dimension(1000, 80));

        JLabel titleLabel = new JLabel("🇹🇳 Tunisian Agricultural Export Intelligence System");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel);

        add(headerPanel, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        contentPanel.add(createStatsPanel());
        contentPanel.add(createReportPanel());

        add(contentPanel, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new FlowLayout());

        JButton analyzeButton = new JButton("🤖 Analyze Exports");
        analyzeButton.addActionListener(e -> analyzeExports());

        JButton generateReportButton = new JButton("📝 Generate AI Report");
        generateReportButton.addActionListener(e -> generateAIReport());

        JButton exportReportButton = new JButton("💾 Export Report");
        exportReportButton.addActionListener(e -> exportReport());

        JButton clearButton = new JButton("🗑️ Clear");
        clearButton.addActionListener(e -> clearDisplays());

        JButton exitButton = new JButton("🚪 Exit");
        exitButton.addActionListener(e -> System.exit(0));

        footerPanel.add(analyzeButton);
        footerPanel.add(generateReportButton);
        footerPanel.add(exportReportButton);
        footerPanel.add(clearButton);
        footerPanel.add(exitButton);

        add(footerPanel, BorderLayout.SOUTH);
    }

    private JPanel createStatsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("📊 Statistics Dashboard"));

        statsArea = new JTextArea();
        statsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        statsArea.setEditable(false);

        panel.add(new JScrollPane(statsArea), BorderLayout.CENTER);

        resetStatsText();
        return panel;
    }

    private JPanel createReportPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("🤖 AI Market Intelligence"));

        reportArea = new JTextArea();
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        reportArea.setEditable(false);

        panel.add(new JScrollPane(reportArea), BorderLayout.CENTER);

        resetReportText();
        return panel;
    }

    private List<ExportData> loadExportsFromCsv() {
        // Uses resources/Data/mixed_exports.csv (case sensitive)
        var mixedRecords = MixedExportCsvLoader.loadFromResources("Data/mixed_exports.csv");

        // Keep dashboard fast: only first 50 rows
        var first50 = mixedRecords.stream().limit(50).toList();

        return DatasetToExportDataMapper.toExportData(first50);
    }


    private void analyzeExports() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    statsArea.setText("🔄 Loading dataset from CSV...\n");

                    List<ExportData> exports = loadExportsFromCsv();
                    statsArea.append("📊 " + exports.size() + " export rows loaded\n\n");

                    statsArea.append("🤖 Predicting prices with DJL...\n");
                    var predictions = intelligenceService.analyzeExports(exports);

                    var stats = intelligenceService.calculateStatistics(predictions);
                    statsArea.append("✅ Analysis complete!\n\n");

                    // FIX: no chaining on append()
                    statsArea.append(stats.toString());
                    statsArea.append("\n\n");

                    var byProduct = intelligenceService.groupByProductType(predictions);
                    statsArea.append("📦 Product Distribution:\n");
                    byProduct.forEach((product, preds) ->
                            statsArea.append(String.format("  • %s: %d predictions%n", product, preds.size()))
                    );

                    statsArea.append("\n────────────────────────────────────────────────\n");
                } catch (Exception e) {
                    // FIX: no chaining on append()
                    statsArea.append("\n❌ Error: ");
                    statsArea.append(e.getMessage());
                }
                return null;
            }
        };

        worker.execute();
    }


    private void generateAIReport() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    reportArea.setText("🔄 Loading dataset from CSV...\n");

                    List<ExportData> exports = loadExportsFromCsv();
                    reportArea.append("📊 " + exports.size() + " export rows loaded\n");

                    reportArea.append("🤖 Making price predictions...\n");
                    var predictions = intelligenceService.analyzeExports(exports);

                    reportArea.append("📝 Requesting Qwen 3 AI analysis...\n");
                    reportArea.append("⏳ This may take 10-30 seconds...\n\n");
                    reportArea.append("────────────────────────────────────────────────\n\n");

                    String aiReport = intelligenceService.generateIntelligenceReport(predictions);
                    reportArea.setText(aiReport);
                } catch (Exception e) {
                    reportArea.append("\n❌ Error: ");
                    reportArea.append(String.valueOf(e.getMessage()));                }
                return null;
            }
        };

        worker.execute();
    }

    private void exportReport() {
        try {
            List<ExportData> exports = loadExportsFromCsv();
            var predictions = intelligenceService.analyzeExports(exports);
            String aiAnalysis = intelligenceService.generateIntelligenceReport(predictions);

            String[] options = {"PDF", "HTML", "Markdown"};
            String format = (String) JOptionPane.showInputDialog(
                    this,
                    "Select report format:",
                    "Export Report",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (format == null) return;

            String filePath = switch (format) {
                case "PDF" -> reportExportService.generatePDFReport(predictions, aiAnalysis);
                case "HTML" -> reportExportService.generateHTMLReport(predictions, aiAnalysis);
                case "Markdown" -> reportExportService.generateMarkdownReport(predictions, aiAnalysis);
                default -> throw new IllegalArgumentException("Unknown format: " + format);
            };

            File file = new File(filePath);

            String message = String.format(
                    "✅ Report exported successfully!%n%nFormat: %s%nFile: %s%n%nSaved to:%n%s",
                    format,
                    file.getName(),
                    file.getParent()
            );

            JOptionPane.showMessageDialog(this, message, "Export Complete", JOptionPane.INFORMATION_MESSAGE);

            if (Desktop.isDesktopSupported()) {
                int response = JOptionPane.showConfirmDialog(
                        this,
                        "Would you like to open the report now?",
                        "Open Report",
                        JOptionPane.YES_NO_OPTION
                );
                if (response == JOptionPane.YES_OPTION) {
                    Desktop.getDesktop().open(file);
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "❌ Failed to export report: " + e.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void clearDisplays() {
        int response = JOptionPane.showConfirmDialog(
                this,
                "Clear all display areas?",
                "Clear Displays",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (response == JOptionPane.YES_OPTION) {
            resetStatsText();
            resetReportText();
        }
    }

    private void resetStatsText() {
        if (statsArea == null) return;
        statsArea.setText("Welcome to Tunisian Agricultural Export Intelligence System!\n\n");
        statsArea.append("Click 'Analyze Exports' to generate predictions and statistics.\n");
        statsArea.append("Click 'Generate AI Report' for Qwen 3 market analysis.\n");
        statsArea.append("Click 'Export Report' to save reports in PDF/HTML/Markdown.\n\n");
        statsArea.append("────────────────────────────────────────────────\n");
    }

    private void resetReportText() {
        if (reportArea == null) return;
        reportArea.setText("AI Market Intelligence Panel\n\n");
        reportArea.append("This panel displays AI-generated market analysis from Qwen 3 8B.\n");
        reportArea.append("The analysis includes:\n");
        reportArea.append("• Price trend predictions\n");
        reportArea.append("• Market opportunities\n");
        reportArea.append("• Risk assessment\n");
        reportArea.append("• Strategic recommendations\n\n");
        reportArea.append("────────────────────────────────────────────────\n");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainDashboard().setVisible(true));
    }
}
