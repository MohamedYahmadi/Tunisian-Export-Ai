package tn.isg.economics.ai;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.ReportGenerator;

import java.time.Duration;
import java.time.LocalDate;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LLMReportService implements ReportGenerator {

    private ChatLanguageModel chatModel;
    private final String modelName;
    private boolean isConnected;

    public LLMReportService() {
        this("qwen3:8b");
    }

    public LLMReportService(String modelName) {
        this.modelName = modelName;
        this.isConnected = false;
        initializeModel();
    }

    private void initializeModel() {
        System.out.println("Initializing LLM Model...");
        System.out.println("Model: " + modelName);
        System.out.println("Endpoint: http://localhost:11434");

        try {
            this.chatModel = OllamaChatModel.builder()
                    .baseUrl("http://localhost:11434")
                    .modelName(modelName)
                    .temperature(0.6)
                    .timeout(Duration.ofSeconds(300))
                    .numPredict(1200)
                    .build();

            System.out.println("Testing LLM connection...");
            String testResponse = this.chatModel.generate("Reply with only the word CONNECTED.");

            if (testResponse != null && testResponse.toUpperCase().contains("CONNECTED")) {
                this.isConnected = true;
                System.out.println("LLM connected successfully!");
                System.out.println("Response: " + testResponse.trim());
            } else {
                this.isConnected = true; // connection is OK even if response isn't perfect
                System.out.println("LLM connected (non-standard test response): " +
                        (testResponse == null ? "null" : testResponse.trim()));
            }

        } catch (Exception e) {
            System.err.println("Failed to connect to LLM: " + e.getMessage());
            this.chatModel = createMockModel();
            this.isConnected = false;
        }
    }

    @Override
    public String generateMarketReport(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for report generation.";
        }

        System.out.println("Requesting comprehensive market analysis from LLM...");
        System.out.println("Predictions: " + predictions.size());

        String prompt = createStructuredPrompt(predictions);

        try {
            long start = System.currentTimeMillis();
            String response = chatModel.generate(prompt);
            long end = System.currentTimeMillis();

            if (response == null || response.trim().isEmpty() || response.trim().length() < 50) {
                throw new RuntimeException("LLM returned empty/short report");
            }

            System.out.println("LLM report received in " + (end - start) + " ms");
            System.out.println("Response length: " + response.length() + " chars");

            return formatReport(response, predictions);

        } catch (Exception e) {
            System.err.println("LLM market report failed: " + e.getMessage());
            return generateEnhancedFallbackReport(predictions, e.getMessage());
        }
    }

    @Override
    public String generateSummaryReport(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available.";
        }

        String prompt = createSummaryPrompt(predictions);

        try {
            String response = chatModel.generate(prompt);
            if (response == null || response.trim().isEmpty()) {
                return generateFallbackSummary(predictions);
            }
            return response.trim();
        } catch (Exception e) {
            return generateFallbackSummary(predictions);
        }
    }

    // -------------------- PROMPTS --------------------

    private String createStructuredPrompt(List<PricePrediction> predictions) {
        Map<String, DoubleSummaryStatistics> statsByProduct = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> safeProductName(p),
                        Collectors.summarizingDouble(PricePrediction::predictedPrice)
                ));

        Map<String, Double> avgConfidenceByProduct = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> safeProductName(p),
                        Collectors.averagingDouble(PricePrediction::confidence)
                ));

        DoubleSummaryStatistics globalPriceStats = predictions.stream()
                .collect(Collectors.summarizingDouble(PricePrediction::predictedPrice));

        double globalAvgConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average()
                .orElse(0.0);

        StringBuilder sb = new StringBuilder();

        sb.append("ROLE: You are an expert in Tunisian agricultural economics and export strategy.\n");
        sb.append("TASK: Generate a comprehensive market intelligence report.\n\n");

        sb.append("=== INPUT DATA: PRICE PREDICTIONS ===\n");
        for (int i = 0; i < predictions.size(); i++) {
            PricePrediction p = predictions.get(i);
            sb.append(String.format(
                    "%d) Product: %s | Predicted price: $%.2f per ton | Confidence: %.1f%% | Model: %s\n",
                    i + 1,
                    safeProductName(p),
                    p.predictedPrice(),
                    p.confidence() * 100.0,
                    safeModelName(p)
            ));
        }

        sb.append("\n=== COMPUTED STATISTICS (USE THESE IN THE REPORT) ===\n");
        sb.append(String.format("Global: avg=$%.2f, min=$%.2f, max=$%.2f, avg_confidence=%.1f%%\n",
                globalPriceStats.getAverage(),
                globalPriceStats.getMin(),
                globalPriceStats.getMax(),
                globalAvgConfidence * 100.0
        ));

        sb.append("\nBy product:\n");
        statsByProduct.forEach((product, s) -> {
            double c = avgConfidenceByProduct.getOrDefault(product, 0.0);
            sb.append(String.format("- %s: avg=$%.2f, min=$%.2f, max=$%.2f, avg_confidence=%.1f%%\n",
                    product,
                    s.getAverage(),
                    s.getMin(),
                    s.getMax(),
                    c * 100.0
            ));
        });

        sb.append("\n=== REPORT FORMAT REQUIREMENTS ===\n");
        sb.append("Write the report in English.\n");
        sb.append("Use clear section headers and bullet points where helpful.\n");
        sb.append("Do NOT write everything in one paragraph.\n");
        sb.append("Target length: 700-1000 words.\n\n");

        sb.append("Include EXACTLY these sections (in this order):\n");
        sb.append("1) EXECUTIVE SUMMARY (2-4 sentences)\n");
        sb.append("2) MARKET CONTEXT (2-3 paragraphs; Tunisia export perspective)\n");
        sb.append("3) PRICE TRENDS ANALYSIS (product-by-product; mention confidence)\n");
        sb.append("4) MARKET OPPORTUNITIES (actionable opportunities)\n");
        sb.append("5) RISK ASSESSMENT (volatility/uncertainty; low confidence points)\n");
        sb.append("6) STRATEGIC RECOMMENDATIONS (clear, numbered recommendations)\n");
        sb.append("7) STATISTICS TABLE (text table: product | avg price | min | max | avg confidence)\n");
        sb.append("8) CONCLUSION (1-2 sentences)\n\n");

        sb.append("IMPORTANT:\n");
        sb.append("- Use USD and 'per ton' units.\n");
        sb.append("- Refer to confidence as percentages.\n");
        sb.append("- Make recommendations specific to Tunisian exporters.\n");

        return sb.toString();
    }

    private String createSummaryPrompt(List<PricePrediction> predictions) {
        DoubleSummaryStatistics priceStats = predictions.stream()
                .collect(Collectors.summarizingDouble(PricePrediction::predictedPrice));
        double avgConf = predictions.stream().mapToDouble(PricePrediction::confidence).average().orElse(0.0);

        String products = predictions.stream()
                .map(this::safeProductName)
                .distinct()
                .collect(Collectors.joining(", "));

        return """
                You are an economic analyst.
                Write an executive summary in 3-4 sentences about Tunisian agricultural export price predictions.
                Include:
                - Mention products: %s
                - Total predictions: %d
                - Average price: $%.2f per ton
                - Price range: $%.2f - $%.2f per ton
                - Average confidence: %.1f%%
                Write in English, professional tone.
                """.formatted(
                products,
                predictions.size(),
                priceStats.getAverage(),
                priceStats.getMin(),
                priceStats.getMax(),
                avgConf * 100.0
        );
    }

    // -------------------- FORMATTERS --------------------

    private String formatReport(String response, List<PricePrediction> predictions) {
        return "════════════════════════════════════════════════════════════════════\n" +
                "TUNISIAN AGRICULTURAL EXPORT MARKET INTELLIGENCE REPORT\n" +
                "AI-Powered Analysis (LLM) | Date: " + LocalDate.now() + "\n" +
                "Predictions analyzed: " + predictions.size() + "\n" +
                "Model: " + modelName + " | Connection: " + (isConnected ? "Connected" : "Not connected") + "\n" +
                "════════════════════════════════════════════════════════════════════\n\n" +
                response.trim() + "\n\n" +
                "════════════════════════════════════════════════════════════════════\n" +
                "Generated by: Tunisian Agricultural Export Price Prediction & Market Intelligence System\n" +
                "════════════════════════════════════════════════════════════════════";
    }

    // -------------------- FALLBACK REPORT --------------------

    private String generateEnhancedFallbackReport(List<PricePrediction> predictions, String reason) {
        Map<String, DoubleSummaryStatistics> statsByProduct = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> safeProductName(p),
                        Collectors.summarizingDouble(PricePrediction::predictedPrice)
                ));

        Map<String, Double> avgConfidenceByProduct = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> safeProductName(p),
                        Collectors.averagingDouble(PricePrediction::confidence)
                ));

        DoubleSummaryStatistics global = predictions.stream()
                .collect(Collectors.summarizingDouble(PricePrediction::predictedPrice));

        double globalAvgConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average()
                .orElse(0.0);

        long lowConfidenceCount = predictions.stream()
                .filter(p -> p.confidence() < 0.75)
                .count();

        String topProduct = statsByProduct.entrySet().stream()
                .max((a, b) -> Double.compare(a.getValue().getAverage(), b.getValue().getAverage()))
                .map(Map.Entry::getKey)
                .orElse("Unknown");

        StringBuilder sb = new StringBuilder();

        sb.append("════════════════════════════════════════════════════════════════════\n");
        sb.append("TUNISIAN AGRICULTURAL EXPORT MARKET INTELLIGENCE REPORT\n");
        sb.append("Fallback Statistical Report | Date: ").append(LocalDate.now()).append("\n");
        sb.append("Reason: ").append(reason == null ? "LLM unavailable" : reason).append("\n");
        sb.append("════════════════════════════════════════════════════════════════════\n\n");

        sb.append("1) EXECUTIVE SUMMARY\n");
        sb.append("This report analyzes ").append(predictions.size()).append(" Tunisian agricultural export price predictions. ");
        sb.append("Overall average price is $").append(String.format("%.2f", global.getAverage())).append(" per ton, ");
        sb.append("with average confidence ").append(String.format("%.1f", globalAvgConfidence * 100.0)).append("%. ");
        sb.append("The strongest value signal appears in ").append(topProduct).append(".\n\n");

        sb.append("2) MARKET CONTEXT\n");
        sb.append("Tunisian agricultural exports are sensitive to global commodity cycles, seasonal patterns, and demand from key markets.\n");
        sb.append("Using AI-driven predictions can support better export timing, pricing decisions, and risk management.\n\n");

        sb.append("3) PRICE TRENDS ANALYSIS\n");
        statsByProduct.forEach((product, s) -> {
            double c = avgConfidenceByProduct.getOrDefault(product, 0.0);
            sb.append(String.format("- %s: avg=$%.2f/ton (min=$%.2f, max=$%.2f), avg confidence=%.1f%%\n",
                    product, s.getAverage(), s.getMin(), s.getMax(), c * 100.0));
        });
        sb.append("\n");

        sb.append("4) MARKET OPPORTUNITIES\n");
        sb.append("- Prioritize high-value products with stable/high confidence signals.\n");
        sb.append("- Consider premium positioning for products with higher predicted averages.\n\n");

        sb.append("5) RISK ASSESSMENT\n");
        sb.append("- Low-confidence predictions (<75%): ").append(lowConfidenceCount).append(" cases.\n");
        sb.append("- Lower confidence suggests higher uncertainty (possible volatility or insufficient signals).\n\n");

        sb.append("6) STRATEGIC RECOMMENDATIONS\n");
        sb.append("1. Focus near-term contracts on high-confidence products and diversify the remaining portfolio.\n");
        sb.append("2. Use confidence as a decision threshold for pricing (higher confidence = firmer pricing).\n");
        sb.append("3. Monitor volatility signals and keep flexibility in delivery/volume commitments.\n\n");

        sb.append("7) STATISTICS TABLE\n");
        sb.append("Product | Avg Price | Min | Max | Avg Confidence\n");
        sb.append("------- | --------- | --- | --- | --------------\n");
        statsByProduct.forEach((product, s) -> {
            double c = avgConfidenceByProduct.getOrDefault(product, 0.0);
            sb.append(String.format("%s | $%.2f | $%.2f | $%.2f | %.1f%%\n",
                    product, s.getAverage(), s.getMin(), s.getMax(), c * 100.0));
        });
        sb.append("\n");

        sb.append("8) CONCLUSION\n");
        sb.append("Use these insights to optimize export timing and pricing while managing uncertainty through diversification and confidence-based thresholds.\n\n");

        sb.append("════════════════════════════════════════════════════════════════════\n");
        sb.append("System: AI-Powered Tunisian Economic Intelligence (Java + LangChain4j + Ollama)\n");
        sb.append("════════════════════════════════════════════════════════════════════\n");

        return sb.toString();
    }

    private String generateFallbackSummary(List<PricePrediction> predictions) {
        DoubleSummaryStatistics s = predictions.stream()
                .collect(Collectors.summarizingDouble(PricePrediction::predictedPrice));
        double avgConf = predictions.stream().mapToDouble(PricePrediction::confidence).average().orElse(0.0);

        return String.format(
                "Executive Summary: Analysis of %d Tunisian agricultural export price predictions shows an average of $%.2f per ton (range: $%.2f–$%.2f) with average confidence %.1f%%.",
                predictions.size(),
                s.getAverage(),
                s.getMin(),
                s.getMax(),
                avgConf * 100.0
        );
    }

    // -------------------- UTIL --------------------

    private String safeProductName(PricePrediction p) {
        try {
            if (p == null || p.productType() == null) return "Unknown";
            String name = p.productType().getFrenchName();
            return name == null || name.isBlank() ? p.productType().name() : name;
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private String safeModelName(PricePrediction p) {
        try {
            if (p == null) return "Unknown";
            String name = p.modelName();
            return (name == null || name.isBlank()) ? "Unknown" : name;
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private ChatLanguageModel createMockModel() {
        return new ChatLanguageModel() {
            @Override
            public String generate(String prompt) {
                return "MOCK RESPONSE: LLM not available. Report generated using fallback statistical analysis.";
            }

            @Override
            public Response<AiMessage> generate(List<ChatMessage> messages) {
                return Response.from(AiMessage.from("MOCK RESPONSE: LLM not available."));
            }
        };
    }

    public boolean isConnected() {
        return isConnected;
    }

    public String getModelInfo() {
        return modelName + " - " + (isConnected ? "Connected" : "Not Connected");
    }
}
