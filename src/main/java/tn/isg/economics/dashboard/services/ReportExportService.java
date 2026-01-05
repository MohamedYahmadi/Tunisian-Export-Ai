package tn.isg.economics.dashboard.services;

import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.EconomicIntelligenceService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

// PDFBox 3.x font API
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

public class ReportExportService {

    private final EconomicIntelligenceService intelligenceService;

    public ReportExportService(EconomicIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    // -------------------- PDF (REAL, MULTI-PAGE, SAFE) --------------------

    public String generatePDFReport(List<PricePrediction> predictions, String aiAnalysis) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "Tunisian_Export_Report_" + timestamp + ".pdf";
        Path reportPath = Paths.get("reports", fileName);

        try {
            Files.createDirectories(reportPath.getParent());

            var stats = intelligenceService.calculateStatistics(predictions);

            try (PDDocument document = new PDDocument()) {

                PdfWriter writer = new PdfWriter(document);

                writer.writeTitle("TUNISIAN AGRICULTURAL EXPORT REPORT");
                writer.writeSmall("Generated: " + LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                writer.blankLine();

                writer.writeSection("STATISTICS");
                writer.writeBody("Total Predictions: " + stats.totalPredictions());
                writer.writeBody(String.format("Average Price: $%.2f per ton", stats.averagePrice()));
                writer.writeBody(String.format("Average Confidence: %.1f%%", stats.averageConfidence() * 100));
                writer.writeBody(String.format("Price Range: $%.2f - $%.2f", stats.minPrice(), stats.maxPrice()));
                writer.writeBody(String.format("Success Rate: %.1f%%", stats.successRate() * 100));
                writer.blankLine();

                writer.writeSection("AI MARKET INTELLIGENCE");
                String analysis = (aiAnalysis == null || aiAnalysis.isBlank())
                        ? "No AI analysis available (LLM may be slow or unavailable)."
                        : aiAnalysis;

                // IMPORTANT: sanitize to avoid PDFBox crash on unsupported unicode (e.g., U+2550 ═)
                analysis = sanitizeForPdfStandardFonts(analysis);

                writer.writeParagraphWrapped(analysis, 95);
                writer.blankLine();

                writer.writeSection("DETAILED PREDICTIONS");
                int limit = Math.min(predictions.size(), 40); // keep fast
                for (int i = 0; i < limit; i++) {
                    PricePrediction p = predictions.get(i);

                    String line = String.format(
                            "%d) %s | $%.2f/ton | Conf: %.1f%% | Date: %s",
                            i + 1,
                            safe(p.productType().getFrenchName()),
                            p.predictedPrice(),
                            p.confidence() * 100,
                            String.valueOf(p.predictionDate())
                    );

                    writer.writeBody(line);
                }

                if (predictions.size() > limit) {
                    writer.blankLine();
                    writer.writeSmall("(Showing " + limit + " predictions out of " + predictions.size() + ".)");
                }

                writer.close();
                document.save(reportPath.toFile());
            }

            return reportPath.toAbsolutePath().toString();

        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report: " + e.getMessage(), e);
        }
    }

    // -------------------- HTML --------------------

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
                            <h1>Tunisian Agricultural Export Intelligence Report</h1>
                            <p>Generated: %s</p>
                        </div>

                        <div class="section">
                            <h2>Statistics</h2>
                            <div class="stats">
                                <p><strong>Total Predictions:</strong> %d</p>
                                <p><strong>Average Price:</strong> $%.2f per ton</p>
                                <p><strong>Average Confidence:</strong> %.1f%%</p>
                                <p><strong>Price Range:</strong> $%.2f - $%.2f</p>
                                <p><strong>Success Rate:</strong> %.1f%%</p>
                            </div>
                        </div>

                        <div class="section">
                            <h2>AI Market Intelligence</h2>
                            <div class="ai-analysis">
                                <p>%s</p>
                            </div>
                        </div>

                        <div class="section">
                            <h2>Price Predictions</h2>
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
                    safe(p.productType().getFrenchName()),
                    p.predictedPrice(),
                    p.confidence() * 100,
                    String.valueOf(p.predictionDate())
            ));
        }
        return sb.toString();
    }

    // -------------------- MARKDOWN --------------------

    public String generateMarkdownReport(List<PricePrediction> predictions, String aiAnalysis) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = "Tunisian_Export_Report_" + timestamp + ".md";
        Path reportPath = Paths.get("reports", fileName);

        try {
            Files.createDirectories(reportPath.getParent());

            var stats = intelligenceService.calculateStatistics(predictions);

            String markdown = String.format("""
                    # Tunisian Agricultural Export Intelligence Report

                    **Generated:** %s

                    ## Statistics
                    - **Total Predictions:** %d
                    - **Average Price:** $%.2f per ton
                    - **Average Confidence:** %.1f%%
                    - **Price Range:** $%.2f - $%.2f
                    - **Success Rate:** %.1f%%

                    ## AI Market Intelligence
                    %s

                    ## Price Predictions
                    %s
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
                    "%d. %s%n" +
                            "   - Price: $%.2f per ton%n" +
                            "   - Confidence: %.1f%%%n" +
                            "   - Prediction Date: %s%n%n",
                    i + 1,
                    safe(p.productType().getFrenchName()),
                    p.predictedPrice(),
                    p.confidence() * 100,
                    String.valueOf(p.predictionDate())
            ));
        }
        return sb.toString();
    }

    // -------------------- PDF helper (multi-page writer) --------------------

    private static class PdfWriter {
        private final PDDocument document;

        private PDPage page;
        private PDPageContentStream cs;

        private final float marginLeft = 50;
        private final float startY = 750;
        private final float bottomY = 60;
        private float y;

        private final PDFont fontBody = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDFont fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private final PDFont fontItalic = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

        PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        void newPage() throws IOException {
            close();

            page = new PDPage(PDRectangle.LETTER);
            document.addPage(page);

            cs = new PDPageContentStream(document, page);
            cs.beginText();
            cs.newLineAtOffset(marginLeft, startY);
            cs.setLeading(14.5f);
            y = startY;
        }

        void ensureSpace(float nextLineHeight) throws IOException {
            if (y - nextLineHeight < bottomY) {
                cs.endText();
                cs.close();
                cs = null;
                newPage();
            }
        }

        void writeTitle(String text) throws IOException {
            ensureSpace(22);
            cs.setFont(fontBold, 16);
            showLine(text);
            y -= 18;
        }

        void writeSection(String text) throws IOException {
            ensureSpace(18);
            cs.setFont(fontBold, 12);
            showLine(text);
            y -= 14;
        }

        void writeBody(String text) throws IOException {
            ensureSpace(14);
            cs.setFont(fontBody, 10);
            showLine(text);
            y -= 14;
        }

        void writeSmall(String text) throws IOException {
            ensureSpace(14);
            cs.setFont(fontItalic, 9);
            showLine(text);
            y -= 14;
        }

        void blankLine() throws IOException {
            ensureSpace(14);
            cs.newLine();
            y -= 14;
        }

        void writeParagraphWrapped(String text, int maxCharsPerLine) throws IOException {
            List<String> lines = wrapText(text, maxCharsPerLine);
            for (String line : lines) {
                if (line.isEmpty()) blankLine();
                else writeBody(line);
            }
        }

        private void showLine(String text) throws IOException {
            // IMPORTANT: sanitize for PDF standard fonts to avoid crashes
            String safe = sanitizeForPdfStandardFonts(text);
            cs.showText(safe);
            cs.newLine();
        }

        void close() throws IOException {
            if (cs != null) {
                cs.endText();
                cs.close();
                cs = null;
            }
        }
    }

    // -------------------- TEXT SAFETY (prevents PDF crash) --------------------

    private static String sanitizeForPdfStandardFonts(String s) {
        if (s == null) return "";
        return s
                // common box drawing / separators that crash WinAnsiEncoding
                .replace('\u2550', '=')   // ═
                .replace('\u2551', '|')   // ║
                .replace('\u2500', '-')   // ─
                .replace('\u2502', '|')   // │
                // bullets + NBSP
                .replace('\u2022', '-')   // •
                .replace('\u00A0', ' ')   // non-breaking space
                // remove emojis and any remaining non-ASCII safely
                .replaceAll("[^\\x00-\\x7F]", "?");
    }

    private static String safe(String s) {
        return s == null ? "Unknown" : s;
    }

    private static List<String> wrapText(String text, int maxCharsPerLine) {
        List<String> lines = new ArrayList<>();
        if (text == null) return lines;

        String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
        String[] paragraphs = normalized.split("\n", -1);

        for (String paragraph : paragraphs) {
            String p = paragraph.trim();
            if (p.isEmpty()) {
                lines.add("");
                continue;
            }

            String[] words = p.split("\\s+");
            StringBuilder line = new StringBuilder();

            for (String w : words) {
                if (line.length() == 0) line.append(w);
                else if (line.length() + 1 + w.length() <= maxCharsPerLine) line.append(" ").append(w);
                else {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(w);
                }
            }
            if (!line.isEmpty()) lines.add(line.toString());
        }

        return lines;
    }
}
