package tn.isg.economics.dashboard;

        import tn.isg.economics.services.EconomicIntelligenceService;
        import tn.isg.economics.ai.ONNXRuntimeService;
        import tn.isg.economics.ai.LLMReportService;
        import tn.isg.economics.models.*;
        import tn.isg.economics.dashboard.view.components.ChartPanel;
        import tn.isg.economics.dashboard.services.ChartService;
        import tn.isg.economics.dashboard.services.ReportExportService;

        import javax.swing.*;
        import javax.swing.border.TitledBorder;
        import javax.swing.table.DefaultTableModel;
        import java.awt.*;
        import java.awt.Desktop;
        import java.io.*;
        import java.text.DecimalFormat;
        import java.time.LocalDate;
        import java.util.*;
        import java.util.List;
        import java.util.stream.Collectors;

        public class MainDashboard extends JFrame {
            // Services
            private ONNXRuntimeService onnxService;
            private EconomicIntelligenceService intelligenceService;
            private ChartService chartService;
            private ReportExportService reportExportService;

            // UI Components
            private JPanel mainPanel;
            private JPanel metricsPanel;
            private JPanel controlPanel;
            private JPanel chartPanel;
            private JPanel dataPanel;

            // Data Components
            private JTable dataTable;
            private DefaultTableModel tableModel;
            private JTextArea statsArea;
            private JTextArea reportArea;
            private JLabel statusLabel;
            private ChartPanel priceChart;
            private JProgressBar progressBar;
            private String lastGeneratedReportPath;
            private String lastGeneratedReportFormat;

            // Metric Cards
            private JLabel avgPriceLabel;
            private JLabel predictionsLabel;
            private JLabel confidenceLabel;
            private JLabel maxPriceLabel;

            // Buttons
            private JButton refreshButton;
            private JButton generateReportButton;
            private JButton exportButton;
            private JButton downloadReportButton;
            private JButton previousButton;
            private JButton nextButton;
            private JButton runPredictionsButton;
            private JComboBox<String> productFilter;
            private JComboBox<String> confidenceFilter;
            private JComboBox<String> chartTypeCombo;
            private JLabel productLabel;

            // Chart state
            private String currentChartType = "BAR"; // BAR, LINE, HISTORICAL
            private int currentProductIndex = 0;
            private int barPageIndex = -1; // -1 = All products, >=0 specific product index
            private ProductType[] allProducts = ProductType.values();

            // Data
            private List<PricePrediction> currentPredictions;
            private List<ExportData> exportData;

            // Formatters
            private final DecimalFormat decimalFormat = new DecimalFormat("#,##0.00");

            public MainDashboard() {
                setTitle("Tunisian Economic Intelligence Dashboard");
                setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                setSize(1400, 800);
                setLocationRelativeTo(null);

                // Initialize services
                initializeServices();

                // Initialize UI
                initializeUI();

                // Load initial data
                loadData();

                // Make visible
                setVisible(true);
            }

            private void initializeServices() {
                try {
                    System.out.println("🚀 Initializing ONNX Runtime Service...");
                    onnxService = new ONNXRuntimeService();
                    onnxService.loadModel();

                    System.out.println("🚀 Initializing LLM Report Service...");
                    LLMReportService llmService = new LLMReportService();

                    System.out.println("🚀 Initializing Intelligence Service...");
                    intelligenceService = new EconomicIntelligenceService(onnxService, llmService);

                    System.out.println("🚀 Initializing Chart Service...");
                    chartService = new ChartService();

                    System.out.println("🚀 Initializing Report Export Service...");
                    reportExportService = new ReportExportService(intelligenceService);

                    System.out.println("✅ All services initialized successfully!");

                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this,
                            "Failed to initialize services: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                    System.exit(1);
                }
            }

            private void initializeUI() {
                // Main panel with enhanced styling
                mainPanel = new JPanel(new BorderLayout(10, 10));
                mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
                mainPanel.setBackground(new Color(248, 249, 250));

                // Metrics panel (top)
                createMetricsPanel();

                // Control panel (below metrics)
                createControlPanel();

                // Chart panel (center)
                createChartPanel();

                // Data panel (bottom) - table and stats
                createDataPanel();

                // Report panel (hidden by default, shown when report is generated)
                createReportPanel();

                // Status bar
                JPanel statusBarPanel = createStatusBar();

                // Add panels
                JPanel topPanel = new JPanel(new BorderLayout(10, 10));
                topPanel.add(metricsPanel, BorderLayout.NORTH);
                topPanel.add(controlPanel, BorderLayout.CENTER);
                topPanel.setOpaque(false);

                JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
                centerPanel.add(chartPanel, BorderLayout.CENTER);
                centerPanel.setOpaque(false);

                mainPanel.add(topPanel, BorderLayout.NORTH);
                mainPanel.add(centerPanel, BorderLayout.CENTER);
                mainPanel.add(dataPanel, BorderLayout.SOUTH);
                mainPanel.add(statusBarPanel, BorderLayout.PAGE_END);

                setContentPane(mainPanel);
            }

            private void createMetricsPanel() {
                metricsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
                metricsPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
                metricsPanel.setOpaque(false);

                // Avg Price Card
                JPanel avgPriceCard = createMetricCard("Avg Price", "0.00 DT", new Color(70, 130, 180));
                avgPriceLabel = (JLabel) ((JPanel) avgPriceCard.getComponent(1)).getComponent(0);
                metricsPanel.add(avgPriceCard);

                // Predictions Card
                JPanel predictionsCard = createMetricCard("Predictions", "0", new Color(34, 139, 34));
                predictionsLabel = (JLabel) ((JPanel) predictionsCard.getComponent(1)).getComponent(0);
                metricsPanel.add(predictionsCard);

                // Confidence Card
                JPanel confidenceCard = createMetricCard("Confidence", "0.0%", new Color(255, 140, 0));
                confidenceLabel = (JLabel) ((JPanel) confidenceCard.getComponent(1)).getComponent(0);
                metricsPanel.add(confidenceCard);

                // Max Price Card
                JPanel maxPriceCard = createMetricCard("Max Price", "0.00 DT", new Color(138, 43, 226));
                maxPriceLabel = (JLabel) ((JPanel) maxPriceCard.getComponent(1)).getComponent(0);
                metricsPanel.add(maxPriceCard);
            }

            private JPanel createMetricCard(String title, String value, Color color) {
                JPanel card = new JPanel(new BorderLayout(10, 10));
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(230, 230, 230), 1),
                        BorderFactory.createEmptyBorder(18, 18, 18, 18)
                ));
                card.setBackground(Color.WHITE);

                // Add subtle shadow effect
                card.setOpaque(true);

                JLabel titleLabel = new JLabel(title);
                titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                titleLabel.setForeground(new Color(120, 120, 120));

                JLabel valueLabel = new JLabel(value);
                valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
                valueLabel.setForeground(color);

                JPanel valuePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                valuePanel.setOpaque(false);
                valuePanel.add(valueLabel);

                card.add(titleLabel, BorderLayout.NORTH);
                card.add(valuePanel, BorderLayout.CENTER);

                return card;
            }

            private void createControlPanel() {
                controlPanel = new JPanel(new BorderLayout(10, 5));
                controlPanel.setOpaque(false);

                // Left side - Action buttons
                JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
                leftPanel.setOpaque(false);

                // Export CSV button with enhanced styling
                exportButton = new JButton("Export CSV");
                styleButton(exportButton, new Color(34, 139, 34), Color.WHITE);
                exportButton.addActionListener(e -> exportCSV());
                leftPanel.add(exportButton);

                // Run Predictions button (manual trigger)
                runPredictionsButton = new JButton("Run Predictions");
                styleButton(runPredictionsButton, new Color(70, 130, 180), Color.WHITE);
                runPredictionsButton.addActionListener(e -> runPredictions());
                leftPanel.add(runPredictionsButton);

                // Generate AI Report button with enhanced styling
                generateReportButton = new JButton("Generate AI Report");
                styleButton(generateReportButton, new Color(138, 43, 226), Color.WHITE);
                generateReportButton.addActionListener(e -> generateAIReportWithProgress());
                leftPanel.add(generateReportButton);

                // Download Report button (initially hidden) with enhanced styling
                downloadReportButton = new JButton("Download Report");
                styleButton(downloadReportButton, new Color(70, 130, 180), Color.WHITE);
                downloadReportButton.setVisible(false);
                downloadReportButton.addActionListener(e -> downloadReportWithFormat());
                leftPanel.add(downloadReportButton);

                // Center - Product navigation and chart type
                JPanel centerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
                centerPanel.setOpaque(false);

                // Previous button with enhanced styling
                previousButton = new JButton("< Previous");
                styleButton(previousButton, new Color(220, 220, 220), Color.BLACK);
                previousButton.addActionListener(e -> previousProduct());
                centerPanel.add(previousButton);

                // Product label with enhanced styling
                productLabel = new JLabel("AI Model: Predictions");
                productLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
                productLabel.setForeground(new Color(60, 60, 60));
                centerPanel.add(productLabel);

                // Next button with enhanced styling
                nextButton = new JButton("Next >");
                styleButton(nextButton, new Color(220, 220, 220), Color.BLACK);
                nextButton.addActionListener(e -> nextProduct());
                centerPanel.add(nextButton);

                // Right side - Chart type and switch view
                JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
                rightPanel.setOpaque(false);

                // Chart type selector
                chartTypeCombo = new JComboBox<>(new String[]{"Bar Chart", "Line Chart", "Historical"});
                chartTypeCombo.setSelectedIndex(0);
                chartTypeCombo.addActionListener(e -> switchChartType());
                rightPanel.add(new JLabel("Chart Type:"));
                rightPanel.add(chartTypeCombo);

                controlPanel.add(leftPanel, BorderLayout.WEST);
                controlPanel.add(centerPanel, BorderLayout.CENTER);
                controlPanel.add(rightPanel, BorderLayout.EAST);
            }

            private void createChartPanel() {
                chartPanel = new JPanel(new BorderLayout(10, 10));
                chartPanel.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
                        BorderFactory.createTitledBorder(
                                BorderFactory.createEmptyBorder(),
                                "Predicted Prices by Product",
                                TitledBorder.LEFT,
                                TitledBorder.TOP,
                                new Font("Segoe UI", Font.BOLD, 15),
                                new Color(50, 50, 50)
                        )
                ));
                chartPanel.setBackground(Color.WHITE);

                priceChart = new ChartPanel();
                priceChart.setPreferredSize(new Dimension(0, 350));
                chartPanel.add(priceChart, BorderLayout.CENTER);
            }

            private void createDataPanel() {
                dataPanel = new JPanel(new BorderLayout(10, 10));
                dataPanel.setOpaque(false);

                // Table
                String[] columns = {"Date", "Product", "Price (TND)", "Confidence", "Model", "Status"};
                tableModel = new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return false;
                    }
                };
                dataTable = new JTable(tableModel);
                dataTable.setRowHeight(25);
                dataTable.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                JScrollPane tableScroll = new JScrollPane(dataTable);
                tableScroll.setBorder(BorderFactory.createTitledBorder("Predictions"));
                tableScroll.setPreferredSize(new Dimension(0, 200));

                // Stats panel
                statsArea = new JTextArea(8, 30);
                statsArea.setEditable(false);
                statsArea.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                statsArea.setBorder(BorderFactory.createTitledBorder("Statistics"));
                JScrollPane statsScroll = new JScrollPane(statsArea);
                statsScroll.setPreferredSize(new Dimension(300, 200));

                dataPanel.add(tableScroll, BorderLayout.CENTER);
                dataPanel.add(statsScroll, BorderLayout.EAST);
            }

            private void createReportPanel() {
                reportArea = new JTextArea(6, 50);
                reportArea.setEditable(false);
                reportArea.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                reportArea.setBorder(BorderFactory.createTitledBorder("AI Report"));
                reportArea.setPreferredSize(new Dimension(0, 120));
                // Initially hidden, shown when report is generated
                reportArea.setVisible(false);
            }

            private JPanel createStatusBar() {
                JPanel statusPanel = new JPanel(new BorderLayout(5, 5));
                statusPanel.setBorder(BorderFactory.createEtchedBorder());
                statusPanel.setBackground(new Color(250, 250, 250));
                statusPanel.setPreferredSize(new Dimension(0, 30));

                statusLabel = new JLabel(" Ready");
                statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                statusPanel.add(statusLabel, BorderLayout.WEST);

                // Progress bar (initially hidden)
                progressBar = new JProgressBar(0, 100);
                progressBar.setStringPainted(true);
                progressBar.setString("Ready");
                progressBar.setVisible(false);
                progressBar.setPreferredSize(new Dimension(250, 22));
                progressBar.setBorderPainted(true);
                progressBar.setBackground(new Color(240, 240, 240));
                progressBar.setForeground(new Color(70, 130, 180));
                progressBar.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
                statusPanel.add(progressBar, BorderLayout.EAST);

                return statusPanel;
            }

            private void loadData() {
                SwingWorker<Void, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        updateStatus("Loading data from CSV...");

                        // Load CSV data
                        exportData = loadCSVData();
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get(); // Check for exceptions
                            updateStatus("Data loaded. Click Run Predictions to generate charts.");
                        } catch (Exception e) {
                            updateStatus("Error: " + e.getMessage());
                            JOptionPane.showMessageDialog(MainDashboard.this,
                                    "Error loading data: " + e.getMessage(),
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };

                worker.execute();
            }

            private void runPredictions() {
                if (exportData == null || exportData.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "No CSV data loaded. Cannot run predictions.",
                            "Error",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                runPredictionsButton.setEnabled(false);
                updateStatus("Running predictions...");

                SwingWorker<Void, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        currentPredictions = intelligenceService.analyzeExports(exportData);
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            if (currentPredictions != null && !currentPredictions.isEmpty()) {
                                currentProductIndex = 0;
                                updateTable();
                                updateStatistics();
                                updateProductLabel();
                                updateStatus("Loaded " + currentPredictions.size() + " predictions");
                            } else {
                                updateStatus("No predictions generated");
                                JOptionPane.showMessageDialog(MainDashboard.this,
                                        "No predictions were generated.",
                                        "Warning",
                                        JOptionPane.WARNING_MESSAGE);
                            }
                        } catch (Exception e) {
                            updateStatus("Error: " + e.getMessage());
                            JOptionPane.showMessageDialog(MainDashboard.this,
                                    "Error running predictions: " + e.getMessage(),
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE);
                        } finally {
                            runPredictionsButton.setEnabled(true);
                        }
                    }
                };

                worker.execute();
            }

            private List<ExportData> loadCSVData() {
                List<ExportData> data = new ArrayList<>();

                try {
                    // Load from classpath/resources folder
                    InputStream inputStream = getClass().getClassLoader()
                            .getResourceAsStream("Data/mixed_exports.csv");

                    if (inputStream == null) {
                        JOptionPane.showMessageDialog(this,
                                "CSV file not found in resources: Data/mixed_exports.csv\n" +
                                        "Make sure the file is in src/main/resources/Data/ folder.",
                                "File Error",
                                JOptionPane.ERROR_MESSAGE);
                        return data;
                    }

                    // Read all lines
                    List<String> lines;
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                        lines = reader.lines().collect(Collectors.toList());
                    }

                    System.out.println("Found " + (lines.size() - 1) + " data rows in CSV");

                    // Skip header
                    for (int i = 1; i < lines.size(); i++) {
                        String line = lines.get(i);
                        if (line.trim().isEmpty()) continue;

                        try {
                            String[] parts = line.split(",");
                            if (parts.length >= 7) {
                                int year = Integer.parseInt(parts[0].trim());
                                String monthStr = parts[1].trim();
                                String productStr = parts[2].trim();
                                double volume = Double.parseDouble(parts[3].trim());
                                String season = parts[4].trim();
                                boolean isRealData = Boolean.parseBoolean(parts[5].trim());

                                ProductType productType = ProductType.valueOf(productStr);
                                int month = monthStr.equals("ALL") ? 6 : Integer.parseInt(monthStr);
                                LocalDate date = LocalDate.of(year, month, 15);
                                double pricePerTon = calculatePrice(productType, volume, year);

                                ExportData exportData = new ExportData(
                                        date,
                                        productType,
                                        volume,
                                        pricePerTon,
                                        "Tunisia",
                                        isRealData,
                                        season
                                );

                                data.add(exportData);
                            }
                        } catch (Exception e) {
                            System.err.println("Error parsing line " + (i+1) + ": " + line);
                        }
                    }

                    System.out.println("Successfully loaded " + data.size() + " records");

                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this,
                            "Error loading CSV: " + e.getMessage(),
                            "File Error",
                            JOptionPane.ERROR_MESSAGE);
                }

                return data;
            }

            private double calculatePrice(ProductType productType, double volume, int year) {
                // Simple price calculation
                double basePrice = switch (productType) {
                    case OLIVE_OIL -> 12000.0;
                    case DATES -> 4500.0;
                    case CITRUS -> 1800.0;
                    case FISH_SEAFOOD -> 8500.0;
                };

                // Adjust for year (inflation)
                double yearAdjustment = 1.0 + ((year - 2020) * 0.05);

                return basePrice * yearAdjustment;
            }

            private void updateTable() {
                // Clear table
                tableModel.setRowCount(0);

                if (currentPredictions == null) return;

                // Apply filters if they exist
                List<PricePrediction> filtered = currentPredictions;
                if (productFilter != null && confidenceFilter != null) {
                    String selectedProduct = (String) productFilter.getSelectedItem();
                    String selectedConfidence = (String) confidenceFilter.getSelectedItem();

                    filtered = currentPredictions.stream()
                            .filter(p -> selectedProduct == null || selectedProduct.equals("All") || p.productType().name().equals(selectedProduct))
                            .filter(p -> selectedConfidence == null || selectedConfidence.equals("All") || p.confidence() >= Double.parseDouble(selectedConfidence))
                            .collect(Collectors.toList());
                }

                // Add to table
                for (PricePrediction p : filtered) {
                    Object[] row = {
                            p.predictionDate(),
                            getProductEnglishName(p.productType()),
                            decimalFormat.format(p.predictedPrice()),
                            String.format("%.1f%%", p.confidence() * 100),
                            p.modelName(),
                            p.status()
                    };
                    tableModel.addRow(row);
                }
            }

            private void updateStatistics() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    statsArea.setText("No data available");
                    updateMetrics(0, 0, 0.0, 0.0);
                    return;
                }

                // Calculate overall statistics
                double overallAvgPrice = currentPredictions.stream()
                        .mapToDouble(PricePrediction::predictedPrice)
                        .average()
                        .orElse(0.0);

                double overallMinPrice = currentPredictions.stream()
                        .mapToDouble(PricePrediction::predictedPrice)
                        .min()
                        .orElse(0.0);

                double overallMaxPrice = currentPredictions.stream()
                        .mapToDouble(PricePrediction::predictedPrice)
                        .max()
                        .orElse(0.0);

                double overallAvgConfidence = currentPredictions.stream()
                        .mapToDouble(PricePrediction::confidence)
                        .average()
                        .orElse(0.0);

                // Count by product
                Map<String, Long> productCounts = currentPredictions.stream()
                        .collect(Collectors.groupingBy(
                                p -> getProductEnglishName(p.productType()),
                                Collectors.counting()
                        ));

                // Update stats area (overall + per product counts)
                StringBuilder stats = new StringBuilder();
                stats.append("Total Predictions: ").append(currentPredictions.size()).append("\n");
                stats.append("Average Price: ").append(decimalFormat.format(overallAvgPrice)).append(" TND\n");
                stats.append("Price Range: ").append(decimalFormat.format(overallMinPrice))
                        .append(" - ").append(decimalFormat.format(overallMaxPrice)).append(" TND\n");
                stats.append("Average Confidence: ").append(String.format("%.1f%%", overallAvgConfidence * 100)).append("\n\n");

                stats.append("Predictions by Product:\n");
                productCounts.forEach((product, count) -> {
                    stats.append("  ").append(product).append(": ").append(count).append("\n");
                });

                statsArea.setText(stats.toString());

                // Metrics should reflect current context (selected product or all)
                Optional<ProductType> contextProduct = getContextProduct();
                if (contextProduct.isPresent()) {
                    ProductType pt = contextProduct.get();
                    List<PricePrediction> slice = currentPredictions.stream()
                            .filter(p -> p.productType() == pt)
                            .collect(Collectors.toList());
                    if (!slice.isEmpty()) {
                        double avgPrice = slice.stream().mapToDouble(PricePrediction::predictedPrice).average().orElse(0.0);
                        double maxPrice = slice.stream().mapToDouble(PricePrediction::predictedPrice).max().orElse(0.0);
                        double avgConfidence = slice.stream().mapToDouble(PricePrediction::confidence).average().orElse(0.0);
                        updateMetrics(avgPrice, maxPrice, avgConfidence, (double) slice.size());
                    } else {
                        updateMetrics(0, 0, 0.0, 0.0);
                    }
                } else {
                    // Show overall
                    updateMetrics(overallAvgPrice, overallMaxPrice, overallAvgConfidence, (double) currentPredictions.size());
                }

                // Update chart
                updateChart();
            }

            private Optional<ProductType> getContextProduct() {
                return switch (currentChartType) {
                    case "BAR" -> (barPageIndex >= 0) ? Optional.of(allProducts[barPageIndex]) : Optional.empty();
                    case "LINE", "HISTORICAL" -> Optional.of(allProducts[currentProductIndex]);
                    default -> Optional.empty();
                };
            }

            private void updateMetrics(double avgPrice, double maxPrice, double avgConfidence, double predictions) {
                if (avgPriceLabel != null) {
                    avgPriceLabel.setText(decimalFormat.format(avgPrice) + " DT");
                }
                if (maxPriceLabel != null) {
                    maxPriceLabel.setText(decimalFormat.format(maxPrice) + " DT");
                }
                if (confidenceLabel != null) {
                    confidenceLabel.setText(String.format("%.1f%%", avgConfidence * 100));
                }
                if (predictionsLabel != null) {
                    predictionsLabel.setText(String.valueOf((int) predictions));
                }
            }

            private void updateChart() {
                if (priceChart == null) return;

                switch (currentChartType) {
                    case "BAR" -> updateBarChart();
                    case "LINE" -> updateLineChart();
                    case "HISTORICAL" -> updateHistoricalChart();
                    default -> updateBarChart();
                }
            }

            private void updateBarChart() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    return;
                }

                if (barPageIndex < 0) {
                    // All products aggregated: average predicted prices per product
                    Map<ProductType, Double> avgPricesByProduct = currentPredictions.stream()
                            .collect(Collectors.groupingBy(
                                    PricePrediction::productType,
                                    Collectors.averagingDouble(PricePrediction::predictedPrice)
                            ));

                    List<String> labels = new ArrayList<>();
                    List<Double> values = new ArrayList<>();

                    avgPricesByProduct.entrySet().stream()
                            .sorted(Map.Entry.comparingByKey())
                            .forEach(entry -> {
                                labels.add(getProductEnglishName(entry.getKey()));
                                values.add(entry.getValue());
                            });

                    var chartData = tn.isg.economics.dashboard.models.ChartData.builder()
                            .title("Predicted Prices by Product")
                            .labels(labels)
                            .values(values)
                            .chartType(tn.isg.economics.dashboard.models.ChartData.ChartType.BAR)
                            .build();

                    priceChart.setChartData(chartData);
                    updateProductLabel();
                    return;
                }

                // Per-product evolution as BAR across time
                ProductType selectedProduct = allProducts[barPageIndex];
                Map<LocalDate, Double> pricesByDate = currentPredictions.stream()
                        .filter(p -> p.productType() == selectedProduct)
                        .collect(Collectors.groupingBy(
                                PricePrediction::predictionDate,
                                Collectors.averagingDouble(PricePrediction::predictedPrice)
                        ));

                if (pricesByDate.isEmpty()) {
                    return;
                }

                List<String> labels = new ArrayList<>();
                List<Double> values = new ArrayList<>();

                pricesByDate.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .forEach(entry -> {
                            labels.add(entry.getKey().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")));
                            values.add(entry.getValue());
                        });

                var chartData = tn.isg.economics.dashboard.models.ChartData.builder()
                        .title("Predicted Prices - " + getProductEnglishName(selectedProduct))
                        .labels(labels)
                        .values(values)
                        .chartType(tn.isg.economics.dashboard.models.ChartData.ChartType.BAR)
                        .build();

                priceChart.setChartData(chartData);
                updateProductLabel();
            }

            private void updateLineChart() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    return;
                }

                ProductType selectedProduct = allProducts[currentProductIndex];

                // Group predictions by date for the selected product
                Map<LocalDate, Double> pricesByDate = currentPredictions.stream()
                        .filter(p -> p.productType() == selectedProduct)
                        .collect(Collectors.groupingBy(
                                PricePrediction::predictionDate,
                                Collectors.averagingDouble(PricePrediction::predictedPrice)
                        ));

                if (pricesByDate.isEmpty()) {
                    return;
                }

                List<String> labels = new ArrayList<>();
                List<Double> values = new ArrayList<>();

                pricesByDate.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .forEach(entry -> {
                            labels.add(entry.getKey().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")));
                            values.add(entry.getValue());
                        });

                String title = "Predicted Price Evolution - " + getProductEnglishName(selectedProduct);

                var chartData = tn.isg.economics.dashboard.models.ChartData.builder()
                        .title(title)
                        .labels(labels)
                        .values(values)
                        .chartType(tn.isg.economics.dashboard.models.ChartData.ChartType.LINE)
                        .build();

                priceChart.setChartData(chartData);
                updateProductLabel();
            }

            private void updateHistoricalChart() {
                if (exportData == null || exportData.isEmpty()) {
                    return;
                }

                ProductType selectedProduct = allProducts[currentProductIndex];

                // Filter data for selected product and sort by date
                List<ExportData> productData = exportData.stream()
                        .filter(data -> data.productType() == selectedProduct)
                        .sorted(Comparator.comparing(ExportData::exportDate))
                        .collect(Collectors.toList());

                if (productData.isEmpty()) {
                    return;
                }

                List<String> labels = new ArrayList<>();
                List<Double> values = new ArrayList<>();

                productData.forEach(data -> {
                    labels.add(data.exportDate().format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy")));
                    values.add(data.pricePerTon());
                });

                String productName = getProductEnglishName(selectedProduct);
                String title = productName + (productData.get(0).isRealData() ? " (Real)" : " (Predicted)");

                var chartData = tn.isg.economics.dashboard.models.ChartData.builder()
                        .title(title)
                        .labels(labels)
                        .values(values)
                        .chartType(tn.isg.economics.dashboard.models.ChartData.ChartType.LINE)
                        .build();

                priceChart.setChartData(chartData);
                updateProductLabel();
            }

            private void switchChartType() {
                String selected = (String) chartTypeCombo.getSelectedItem();
                if (selected == null) return;

                switch (selected) {
                    case "Bar Chart" -> currentChartType = "BAR";
                    case "Line Chart" -> currentChartType = "LINE";
                    case "Historical" -> currentChartType = "HISTORICAL";
                }
                updateChart();
                updateStatistics();
            }

            private void previousProduct() {
                if (currentChartType.equals("BAR")) {
                    if (barPageIndex == -1) {
                        barPageIndex = allProducts.length - 1;
                    } else if (barPageIndex == 0) {
                        barPageIndex = -1; // go back to All
                    } else {
                        barPageIndex--;
                    }
                    updateBarChart();
                    updateStatistics();
                    return;
                }
                if (currentChartType.equals("LINE") || currentChartType.equals("HISTORICAL")) {
                    currentProductIndex = (currentProductIndex - 1 + allProducts.length) % allProducts.length;
                    if (currentChartType.equals("LINE")) {
                        updateLineChart();
                    } else {
                        updateHistoricalChart();
                    }
                    updateStatistics();
                }
            }

            private void nextProduct() {
                if (currentChartType.equals("BAR")) {
                    if (barPageIndex == -1) {
                        barPageIndex = 0; // move from All to first product
                    } else if (barPageIndex == allProducts.length - 1) {
                        barPageIndex = -1; // wrap to All
                    } else {
                        barPageIndex++;
                    }
                    updateBarChart();
                    updateStatistics();
                    return;
                }
                if (currentChartType.equals("LINE") || currentChartType.equals("HISTORICAL")) {
                    currentProductIndex = (currentProductIndex + 1) % allProducts.length;
                    if (currentChartType.equals("LINE")) {
                        updateLineChart();
                    } else {
                        updateHistoricalChart();
                    }
                    updateStatistics();
                }
            }

            private void updateProductLabel() {
                if (productLabel != null) {
                    if (currentChartType.equals("HISTORICAL")) {
                        ProductType product = allProducts[currentProductIndex];
                        productLabel.setText("History: " + getProductEnglishName(product));
                    } else if (currentChartType.equals("LINE")) {
                        ProductType product = allProducts[currentProductIndex];
                        productLabel.setText("Predictions: " + getProductEnglishName(product));
                    } else { // BAR
                        if (barPageIndex < 0) {
                            productLabel.setText("Bar: All Products");
                        } else {
                            ProductType product = allProducts[barPageIndex];
                            productLabel.setText("Bar: " + getProductEnglishName(product));
                        }
                    }
                }
            }

            private String getProductEnglishName(ProductType productType) {
                return switch (productType) {
                    case OLIVE_OIL -> "Olive Oil";
                    case DATES -> "Dates";
                    case CITRUS -> "Citrus";
                    case FISH_SEAFOOD -> "Fish & Seafood";
                };
            }

            private void generateAIReportWithProgress() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "No predictions available to generate report.",
                            "Error",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Show progress bar
                progressBar.setVisible(true);
                progressBar.setIndeterminate(true);
                progressBar.setString("Generating AI report...");
                downloadReportButton.setVisible(false);
                generateReportButton.setEnabled(false);

                SwingWorker<String, Void> worker = new SwingWorker<>() {
                    @Override
                    protected String doInBackground() throws Exception {
                        updateProgress(10, "Analyzing predictions...");
                        Thread.sleep(300);

                        updateProgress(30, "Generating AI analysis...");
                        String aiReport = intelligenceService.generateIntelligenceReport(currentPredictions);

                        updateProgress(70, "Preparing report...");
                        Thread.sleep(200);

                        updateProgress(100, "Report ready!");
                        return aiReport;
                    }

                    private void updateProgress(int value, String message) {
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(value);
                            progressBar.setString(message);
                            updateStatus(message);
                        });
                    }

                    @Override
                    protected void done() {
                        try {
                            String report = get();
                            reportArea.setText(report);
                            reportArea.setVisible(true);

                            // Hide progress bar and show download button
                            progressBar.setVisible(false);
                            progressBar.setIndeterminate(false);
                            progressBar.setValue(0);
                            downloadReportButton.setVisible(true);
                            generateReportButton.setEnabled(true);

                            updateStatus("AI report generated successfully");
                            lastGeneratedReportPath = null; // Will be set when downloaded

                        } catch (Exception e) {
                            progressBar.setVisible(false);
                            progressBar.setIndeterminate(false);
                            generateReportButton.setEnabled(true);
                            updateStatus("Error generating report: " + e.getMessage());
                            JOptionPane.showMessageDialog(MainDashboard.this,
                                    "Error generating report: " + e.getMessage(),
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };

                worker.execute();
            }

            private void downloadReportWithFormat() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "No predictions available to generate report.",
                            "Error",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Show format selection dialog
                String[] formats = {"PDF", "HTML", "Text (Markdown)"};
                String selectedFormat = (String) JOptionPane.showInputDialog(
                        this,
                        "Select report format:",
                        "Report Format",
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        formats,
                        formats[0]
                );

                if (selectedFormat == null) {
                    return; // User cancelled
                }

                // Show progress bar
                progressBar.setVisible(true);
                progressBar.setIndeterminate(true);
                progressBar.setString("Generating " + selectedFormat + " report...");
                downloadReportButton.setEnabled(false);

                SwingWorker<String, Void> worker = new SwingWorker<>() {
                    @Override
                    protected String doInBackground() throws Exception {
                        updateProgress(10, "Preparing data...");
                        Thread.sleep(200);

                        updateProgress(30, "Generating AI analysis...");
                        String aiReport = intelligenceService.generateIntelligenceReport(currentPredictions);

                        updateProgress(60, "Creating " + selectedFormat + " report...");
                        String filePath;

                        switch (selectedFormat) {
                            case "PDF" -> {
                                filePath = reportExportService.generatePDFReport(currentPredictions, aiReport);
                                lastGeneratedReportFormat = "PDF";
                            }
                            case "HTML" -> {
                                filePath = reportExportService.generateHTMLReport(currentPredictions, aiReport);
                                lastGeneratedReportFormat = "HTML";
                            }
                            case "Text (Markdown)" -> {
                                filePath = reportExportService.generateMarkdownReport(currentPredictions, aiReport);
                                lastGeneratedReportFormat = "Markdown";
                            }
                            default -> throw new IllegalArgumentException("Unknown format: " + selectedFormat);
                        }

                        updateProgress(90, "Finalizing...");
                        Thread.sleep(200);

                        updateProgress(100, "Report generated!");
                        return filePath;
                    }

                    private void updateProgress(int value, String message) {
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(value);
                            progressBar.setString(message);
                            updateStatus(message);
                        });
                    }

                    @Override
                    protected void done() {
                        try {
                            String filePath = get();
                            lastGeneratedReportPath = filePath;

                            // Hide progress bar
                            progressBar.setVisible(false);
                            progressBar.setIndeterminate(false);
                            progressBar.setValue(0);
                            downloadReportButton.setEnabled(true);

                            updateStatus(selectedFormat + " report generated: " + new File(filePath).getName());

                            // Show success dialog with option to open file
                            int option = JOptionPane.showConfirmDialog(
                                    MainDashboard.this,
                                    selectedFormat + " report generated successfully!\n\n" +
                                            "File: " + new File(filePath).getName() + "\n" +
                                            "Location: " + filePath + "\n\n" +
                                            "Would you like to open the file?",
                                    "Report Generated",
                                    JOptionPane.YES_NO_OPTION,
                                    JOptionPane.INFORMATION_MESSAGE
                            );

                            if (option == JOptionPane.YES_OPTION) {
                                try {
                                    Desktop.getDesktop().open(new File(filePath));
                                } catch (Exception e) {
                                    JOptionPane.showMessageDialog(MainDashboard.this,
                                            "Could not open file: " + e.getMessage(),
                                            "Error",
                                            JOptionPane.WARNING_MESSAGE);
                                }
                            }

                        } catch (Exception e) {
                            progressBar.setVisible(false);
                            progressBar.setIndeterminate(false);
                            downloadReportButton.setEnabled(true);
                            updateStatus("Error generating report: " + e.getMessage());
                            JOptionPane.showMessageDialog(MainDashboard.this,
                                    "Error generating " + selectedFormat + " report: " + e.getMessage(),
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };

                worker.execute();
            }

            private void exportCSV() {
                if (currentPredictions == null || currentPredictions.isEmpty()) {
                    JOptionPane.showMessageDialog(this,
                            "No data to export.",
                            "Error",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }

                JFileChooser fileChooser = new JFileChooser();
                fileChooser.setDialogTitle("Export Predictions as CSV");
                fileChooser.setSelectedFile(new File("predictions_export.csv"));

                int result = fileChooser.showSaveDialog(this);
                if (result == JFileChooser.APPROVE_OPTION) {
                    File file = fileChooser.getSelectedFile();

                    try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                        writer.println("Date,Product,Predicted Price (TND),Confidence,Model,Status");

                        for (PricePrediction p : currentPredictions) {
                            writer.printf("%s,%s,%.2f,%.2f,%s,%s%n",
                                    p.predictionDate(),
                                    p.productType(),
                                    p.predictedPrice(),
                                    p.confidence(),
                                    p.modelName(),
                                    p.status()
                            );
                        }

                        updateStatus("Exported to: " + file.getName());
                        JOptionPane.showMessageDialog(this,
                                "Data exported successfully!",
                                "Success",
                                JOptionPane.INFORMATION_MESSAGE);

                    } catch (Exception e) {
                        updateStatus("Export error: " + e.getMessage());
                        JOptionPane.showMessageDialog(this,
                                "Error exporting: " + e.getMessage(),
                                "Error",
                                JOptionPane.ERROR_MESSAGE);
                    }
                }
            }

            private void styleButton(JButton button, Color bgColor, Color fgColor) {
                button.setBackground(bgColor);
                button.setForeground(fgColor);
                button.setFocusPainted(false);
                button.setOpaque(true);
                button.setBorderPainted(false);
                button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                button.setPreferredSize(new Dimension(button.getPreferredSize().width, 32));
                button.setCursor(new Cursor(Cursor.HAND_CURSOR));

                // Add hover effect
                button.addMouseListener(new java.awt.event.MouseAdapter() {
                    public void mouseEntered(java.awt.event.MouseEvent evt) {
                        button.setBackground(bgColor.darker());
                    }
                    public void mouseExited(java.awt.event.MouseEvent evt) {
                        button.setBackground(bgColor);
                    }
                });
            }

            private void updateStatus(String message) {
                if (statusLabel != null) {
                    statusLabel.setText(" " + message);
                }
                System.out.println(message);
            }

            // Main method
            public static void main(String[] args) {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    e.printStackTrace();
                }

                SwingUtilities.invokeLater(() -> {
                    new MainDashboard();
                });
            }
        }

