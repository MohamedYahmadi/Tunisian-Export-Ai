package tn.isg.economics.dashboard;

import tn.isg.economics.Utils.ExportDatasetLoader;
import tn.isg.economics.ai.ONNXRuntimeService;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.dashboard.services.ReportExportService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.ProductType;
import tn.isg.economics.services.EconomicIntelligenceService;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MainDashboard extends JFrame {

    private EconomicIntelligenceService intelligenceService;
    private ReportExportService reportExportService;
    private JTextArea statsArea;
    private JTextArea reportArea;

    public MainDashboard() {
        setTitle("🇹🇳 Tunisian Agricultural AI Dashboard (ONNX Runtime)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLayout(new BorderLayout());

        initializeServices();
        createUI();

        setLocationRelativeTo(null);
    }

    private void initializeServices() {
        try {
            System.out.println("🚀 Initializing ONNX Runtime Service...");

            // Use ONNX Runtime instead of DJL
            ONNXRuntimeService onnxService = new ONNXRuntimeService();

            try {
                onnxService.loadModel();
                System.out.println("✅ ONNX Service initialized successfully");
            } catch (ModelException e) {
                System.err.println("⚠️ ONNX model loading warning: " + e.getMessage());
                System.out.println("⚠️ Continuing with mock predictions...");
                // Force loaded status for mock mode
                onnxService.isLoaded = true;
            }

            System.out.println("🚀 Initializing LLM Report Service...");
            LLMReportService qwenService = new LLMReportService("qwen3:8b");

            this.intelligenceService = new EconomicIntelligenceService(onnxService, qwenService);
            this.reportExportService = new ReportExportService(intelligenceService);

            System.out.println("✅ All services initialized successfully!");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to initialize services: " + e.getMessage() +
                            "\n\nSystem will use mock predictions.",
                    "Warning",
                    JOptionPane.WARNING_MESSAGE
            );

            // Try to continue with mock services
            try {
                ONNXRuntimeService mockService = new ONNXRuntimeService();
                mockService.isLoaded = true; // Force loaded for mock mode
                LLMReportService qwenService = new LLMReportService("qwen3:8b");
                this.intelligenceService = new EconomicIntelligenceService(mockService, qwenService);
                this.reportExportService = new ReportExportService(intelligenceService);
                System.out.println("✅ Fallback services initialized");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Critical error: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
                System.exit(1);
            }
        }
    }

    private List<ExportData> loadExportsFromCsv() {
        // Load your specific dataset - CORRECTED FILENAME
        var exportRecords = ExportDatasetLoader.loadFromResources("Data/mixed_exports.csv");

        if (exportRecords.isEmpty()) {
            System.err.println("⚠️ No data loaded from CSV. Check if the file exists at: src/main/resources/Data/mixed_exports.csv");

            // Create some sample data if CSV loading fails
            return createSampleData();
        }

        System.out.println("✅ Loaded " + exportRecords.size() + " records from CSV");
        return exportRecords;
    }

    private List<ExportData> createSampleData() {
        System.out.println("⚠️ Creating sample data for testing...");
        List<ExportData> sampleData = new ArrayList<>();

        // Add some sample Tunisian export data
        sampleData.add(new ExportData(
                LocalDate.of(2024, 6, 15),
                ProductType.OLIVE_OIL,
                100.0, // volume in million TND
                12000.0, // price per ton
                "France",
                true,
                "YEAR_TOTAL"
        ));

        sampleData.add(new ExportData(
                LocalDate.of(2024, 8, 15),
                ProductType.DATES,
                50.0,
                4500.0,
                "Italy",
                true,
                "HIGH_SEASON"
        ));

        sampleData.add(new ExportData(
                LocalDate.of(2024, 2, 15),
                ProductType.CITRUS,
                20.0,
                1800.0,
                "Germany",
                true,
                "LOW_SEASON"
        ));

        sampleData.add(new ExportData(
                LocalDate.of(2024, 7, 15),
                ProductType.FISH_SEAFOOD,
                80.0,
                8500.0,
                "Spain",
                true,
                "STABLE"
        ));

        return sampleData;
    }

    private void analyzeExports() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    statsArea.setText("🔄 Loading Tunisian export dataset...\n");

                    List<ExportData> exports = loadExportsFromCsv();
                    statsArea.append("📊 " + exports.size() + " export records loaded\n\n");

                    // Display dataset statistics
                    statsArea.append("📊 Dataset Statistics:\n");
                    statsArea.append("Total records: " + exports.size() + "\n");

                    // Count by product
                    exports.stream()
                            .collect(java.util.stream.Collectors.groupingBy(ExportData::productType,
                                    java.util.stream.Collectors.counting()))
                            .forEach((product, count) ->
                                    statsArea.append("  • " + product.getFrenchName() + ": " + count + " records\n")
                            );

                    statsArea.append("\n🤖 Predicting prices with ONNX Runtime...\n");
                    var predictions = intelligenceService.analyzeExports(exports);

                    var stats = intelligenceService.calculateStatistics(predictions);
                    statsArea.append("✅ ONNX Analysis complete!\n\n");

                    statsArea.append(stats.toString());
                    statsArea.append("\n\n");

                    var byProduct = intelligenceService.groupByProductType(predictions);
                    statsArea.append("📦 Prediction Distribution:\n");
                    byProduct.forEach((product, preds) ->
                            statsArea.append(String.format("  • %s: %d predictions (avg confidence: %.1f%%)%n",
                                    product,
                                    preds.size(),
                                    preds.stream().mapToDouble(p -> p.confidence()).average().orElse(0.0) * 100
                            ))
                    );

                    statsArea.append("\n────────────────────────────────────────────────\n");

                } catch (Exception e) {
                    statsArea.append("\n❌ Error in analysis: ");
                    statsArea.append(e.getMessage());
                    e.printStackTrace();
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
                    reportArea.setText("🔄 Loading Tunisian export dataset...\n");

                    List<ExportData> exports = loadExportsFromCsv();
                    reportArea.append("📊 " + exports.size() + " export records loaded\n");

                    reportArea.append("🤖 Making price predictions with ONNX...\n");
                    var predictions = intelligenceService.analyzeExports(exports);

                    reportArea.append("📝 Requesting Qwen 3 AI market analysis...\n");
                    reportArea.append("⏳ This may take 10-30 seconds...\n\n");
                    reportArea.append("────────────────────────────────────────────────\n\n");

                    String aiReport = intelligenceService.generateIntelligenceReport(predictions);
                    reportArea.setText(aiReport);

                } catch (Exception e) {
                    reportArea.append("\n❌ Error generating AI report: ");
                    reportArea.append(e.getMessage());
                    e.printStackTrace();
                }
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

    private void createUI() {
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(new Color(0, 102, 204));
        headerPanel.setPreferredSize(new Dimension(1000, 80));

        JLabel titleLabel = new JLabel("🇹🇳 Tunisian Agricultural Export Intelligence System (ONNX)");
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