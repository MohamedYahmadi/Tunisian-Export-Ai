package tn.isg.economics.dashboard.services;

import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.EconomicIntelligenceService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

public class ReportExportService {

    private final EconomicIntelligenceService intelligenceService;

    public ReportExportService(EconomicIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    public String generatePDFReport(List<PricePrediction> predictions, String aiAnalysis) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "Tunisian_Export_Report_" + timestamp + ".pdf";
        Path reportPath = Paths.get("reports", fileName);

        try {
            Files.createDirectories(reportPath.getParent());

            // NOTE: Placeholder "PDF": writes plain text into a .pdf file.
            String pdfContent = createPDFContent(predictions, aiAnalysis);
            Files.writeString(reportPath, pdfContent);

            return reportPath.toAbsolutePath().toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report: " + e.getMessage(), e);
        }
    }

    private String createPDFContent(List<PricePrediction> predictions, String aiAnalysis) {
        var stats = intelligenceService.calculateStatistics(predictions);

        return String.format("""
                =============================================
                TUNISIAN AGRICULTURAL EXPORT REPORT (PDF)
                Generated: %s
                =============================================

                STATISTICS
                ----------
                Total Predictions: %d
                Average Price: $%.2f per ton
                Average Confidence: %.1f%%
                Price Range: $%.2f - $%.2f
                Success Rate: %.1f%%

                AI MARKET INTELLIGENCE
                ----------------------
                %s

                DETAILED PREDICTIONS
                --------------------
                %s

                =============================================
                End of Report
                =============================================
                """,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                stats.totalPredictions(),
                stats.averagePrice(),
                stats.averageConfidence() * 100,
                stats.minPrice(),
                stats.maxPrice(),
                stats.successRate() * 100,
                aiAnalysis == null ? "" : aiAnalysis,
                generatePredictionsText(predictions)
        );
    }

    public String generateHTMLReport(List<PricePrediction> predictions, String aiAnalysis) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "Tunisian_Export_Report_" + timestamp + ".html";
        Path reportPath = Paths.get("reports", fileName);

        try {
            Files.createDirectories(reportPath.getParent());

            var stats = intelligenceService.calculateStatistics(predictions);

            String analysisHtml = (aiAnalysis == null ? "" : aiAnalysis).replace("\n", "<br>");

            String htmlContent = String.format("""
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <title>Tunisian Agricultural Export Report</title>
                        <style>
                            body { font-family: Arial, sans-serif; margin: 40px; }
                            .header { text-align: center; border-bottom: 2px solid #0066cc; padding-bottom: 20px; }
                            .section { margin: 30px 0; }
                            h1 { color: #0066cc; }
                            h2 { color: #333; border-left: 4px solid #0066cc; padding-left: 10px; }
                            .stats { background-color: #f5f5f5; padding: 15px; border-radius: 5px; }
                            .prediction { border: 1px solid #ddd; padding: 10px; margin: 5px 0; border-radius: 3px; }
                            .ai-analysis { background-color: #e8f4f8; padding: 15px; border-radius: 5px; }
                            .footer { text-align: center; margin-top: 40px; color: #666; font-size: 12px; }
                        </style>
                    </head>
                    <body>
                        <div class="header">
                            <h1>🇹🇳 Tunisian Agricultural Export Intelligence Report</h1>
                            <p>Generated: %s</p>
                        </div>

                        <div class="section">
                            <h2>📊 Statistics</h2>
                            <div class="stats">
                                <p><strong>Total Predictions:</strong> %d</p>
                                <p><strong>Average Price:</strong> $%.2f per ton</p>
                                <p><strong>Average Confidence:</strong> %.1f%%</p>
                                <p><strong>Price Range:</strong> $%.2f - $%.2f</p>
                                <p><strong>Success Rate:</strong> %.1f%%</p>
                            </div>
                        </div>

                        <div class="section">
                            <h2>🤖 AI Market Intelligence</h2>
                            <div class="ai-analysis">
                                <p><em>Generated by Qwen 3 8B LLM via Ollama</em></p>
                                <p>%s</p>
                            </div>
                        </div>

                        <div class="section">
                            <h2>📈 Price Predictions</h2>
                            %s
                        </div>

                        <div class="footer">
                            <hr>
                            <p>Tunisian Agricultural AI Intelligence System | Exam Project 2025</p>
                        </div>
                    </body>
                    </html>
                    """,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    stats.totalPredictions(),
                    stats.averagePrice(),
                    stats.averageConfidence() * 100,
                    stats.minPrice(),
                    stats.maxPrice(),
                    stats.successRate() * 100,
                    analysisHtml,
                    generatePredictionHTML(predictions)
            );

            Files.writeString(reportPath, htmlContent);
            return reportPath.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate HTML report: " + e.getMessage(), e);
        }
    }

    private String generatePredictionHTML(List<PricePrediction> predictions) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < predictions.size(); i++) {
            PricePrediction p = predictions.get(i);
            sb.append(String.format("""
                    <div class="prediction">
                        <strong>%d. %s</strong><br>
                        Price: $%.2f per ton<br>
                        Confidence: %.1f%%<br>
                        Prediction Date: %s
                    </div>
                    """,
                    i + 1,
                    p.productType().getFrenchName(),
                    p.predictedPrice(),
                    p.confidence() * 100,
                    p.predictionDate()
            ));
        }
        return sb.toString();
    }

    public String generateMarkdownReport(List<PricePrediction> predictions, String aiAnalysis) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "Tunisian_Export_Report_" + timestamp + ".md";
        Path reportPath = Paths.get("reports", fileName);

        try {
            Files.createDirectories(reportPath.getParent());

            var stats = intelligenceService.calculateStatistics(predictions);

            String markdown = String.format("""
                    # 🇹🇳 Tunisian Agricultural Export Intelligence Report

                    **Generated:** %s

                    ## 📊 Statistics
                    - **Total Predictions:** %d
                    - **Average Price:** $%.2f per ton
                    - **Average Confidence:** %.1f%%
                    - **Price Range:** $%.2f - $%.2f
                    - **Success Rate:** %.1f%%

                    ## 🤖 AI Market Intelligence
                    *Generated by Qwen 3 8B LLM via Ollama*

                    %s

                    ## 📈 Price Predictions
                    %s

                    ---
                    *Tunisian Agricultural AI Intelligence System | Exam Project 2025*
                    """,
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    stats.totalPredictions(),
                    stats.averagePrice(),
                    stats.averageConfidence() * 100,
                    stats.minPrice(),
                    stats.maxPrice(),
                    stats.successRate() * 100,
                    aiAnalysis == null ? "" : aiAnalysis,
                    generatePredictionsText(predictions)
            );

            Files.writeString(reportPath, markdown);
            return reportPath.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate Markdown report: " + e.getMessage(), e);
        }
    }

    private String generatePredictionsText(List<PricePrediction> predictions) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < predictions.size(); i++) {
            PricePrediction p = predictions.get(i);
            sb.append(String.format(
                    "%d. **%s**%n" +
                            "   - Price: $%.2f per ton%n" +
                            "   - Confidence: %.1f%%%n" +
                            "   - Prediction Date: %s%n%n",
                    i + 1,
                    p.productType().getFrenchName(),
                    p.predictedPrice(),
                    p.confidence() * 100,
                    p.predictionDate()
            ));
        }
        return sb.toString();
    }
}
