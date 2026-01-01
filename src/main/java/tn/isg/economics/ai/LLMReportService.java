package tn.isg.economics.ai;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.output.Response;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.ReportGenerator;

import java.time.Duration;
import java.util.List;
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
        System.out.println("🚀 Initializing Qwen 3 8B AI Model...");
        System.out.println(" Model: " + modelName);
        System.out.println(" Endpoint: http://localhost:11434");

        try {
            this.chatModel = OllamaChatModel.builder()
                    .baseUrl("http://localhost:11434")
                    .modelName(modelName)
                    .temperature(0.7)
                    .timeout(Duration.ofSeconds(60))
                    .numPredict(500)
                    .build();

            System.out.println("🔄 Testing Qwen 3 connection...");
            String testResponse = this.chatModel.generate("Say only: CONNECTED");

            this.isConnected = (testResponse != null && !testResponse.isBlank());
            if (testResponse != null) {
                System.out.println("✅ Qwen response: \"" + testResponse.trim() + "\"");
            }
        } catch (Exception e) {
            System.err.println("❌ Failed to connect to Qwen 3: " + e.getMessage());
            this.chatModel = createMockModel();
            this.isConnected = false;
        }
    }

    @Override
    public String generateMarketReport(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for report generation.";
        }

        System.out.println("\n📤 Requesting market analysis from Qwen 3...");
        System.out.println(" Predictions: " + predictions.size());

        String prompt = createQwenFriendlyPrompt(predictions);

        try {
            System.out.println(" ⌛ Waiting for Qwen 3 analysis...");
            long startTime = System.currentTimeMillis();

            String response = chatModel.generate(prompt);

            long endTime = System.currentTimeMillis();

            if (response == null || response.trim().isEmpty() || response.length() < 10) {
                throw new RuntimeException("Qwen 3 returned empty or very short response");
            }

            System.out.println("✅ Qwen 3 analysis received in " + (endTime - startTime) + "ms");
            System.out.println(" Response length: " + response.length() + " characters");

            return formatQwenReport(response, predictions);
        } catch (Exception e) {
            System.err.println("❌ Qwen 3 market analysis failed: " + e.getMessage());
            return generateEnhancedFallbackReport(predictions);
        }
    }

    private String createQwenFriendlyPrompt(List<PricePrediction> predictions) {
        StringBuilder sb = new StringBuilder();

        sb.append("You are an expert in Tunisian agricultural economics. ");
        sb.append("Analyze these export price predictions and provide a market intelligence report.\n\n");
        sb.append("DATA:\n");

        for (int i = 0; i < predictions.size(); i++) {
            PricePrediction p = predictions.get(i);
            sb.append(String.format(
                    "%d. %s: $%.2f per ton (confidence: %.1f%%)%n",
                    i + 1,
                    p.productType().getFrenchName(),
                    p.predictedPrice(),
                    p.confidence() * 100
            ));
        }

        double avgPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .average()
                .orElse(0.0);

        sb.append("\nSTATISTICS:\n");
        sb.append(String.format("- Average price: $%.2f per ton%n", avgPrice));
        sb.append(String.format("- Number of predictions: %d%n", predictions.size()));

        sb.append("\nINSTRUCTIONS:\n");
        sb.append("Provide a concise market analysis report with these sections:\n");
        sb.append("1. Price Trends\n");
        sb.append("2. Market Opportunities\n");
        sb.append("3. Risk Assessment\n");
        sb.append("4. Recommendations\n\n");
        sb.append("Keep it professional and focused on Tunisian agriculture. ");
        sb.append("Write in English. Response should be 150-200 words.\n\n");
        sb.append("REPORT:");

        return sb.toString();
    }

    @Override
    public String generateSummaryReport(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available.";
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("Summarize these ")
                .append(predictions.size())
                .append(" Tunisian agricultural export price predictions in 2-3 sentences:");

        for (int i = 0; i < Math.min(predictions.size(), 3); i++) {
            PricePrediction p = predictions.get(i);
            prompt.append(String.format("%n%d. %s: $%.2f", i + 1, p.productType().getFrenchName(), p.predictedPrice()));
        }

        try {
            String response = chatModel.generate(prompt.toString());
            if (response == null || response.trim().isEmpty()) {
                return generateFallbackSummary(predictions);
            }
            return response.trim();
        } catch (Exception e) {
            return generateFallbackSummary(predictions);
        }
    }

    private String formatQwenReport(String response, List<PricePrediction> predictions) {
        return "\n" + "=".repeat(70) + "\n" +
                "🤖 QWEN 3 8B AI MARKET INTELLIGENCE REPORT\n" +
                "📊 " + predictions.size() + " Tunisian Agricultural Predictions\n" +
                "=".repeat(70) + "\n\n" +
                response.trim() + "\n\n" +
                "=".repeat(70) + "\n" +
                "✅ AI Analysis Complete | " + java.time.LocalDate.now() + "\n" +
                "=".repeat(70);
    }

    private String generateEnhancedFallbackReport(List<PricePrediction> predictions) {
        double avgPrice = predictions.stream().mapToDouble(PricePrediction::predictedPrice).average().orElse(0.0);
        double avgConfidence = predictions.stream().mapToDouble(PricePrediction::confidence).average().orElse(0.0);
        double maxPrice = predictions.stream().mapToDouble(PricePrediction::predictedPrice).max().orElse(0.0);

        String bestProduct = predictions.stream()
                .filter(p -> Double.compare(p.predictedPrice(), maxPrice) == 0)
                .map(p -> p.productType().getFrenchName())
                .findFirst()
                .orElse("Unknown");

        return String.format(
                "📊 ENHANCED MARKET ANALYSIS%n" +
                        "%s%n%n" +
                        "🤖 Note: Qwen 3 analysis was unavailable. This fallback demonstrates the AI integration architecture.%n%n" +
                        "📈 Statistical Analysis:%n" +
                        "• Products Analyzed: %s%n" +
                        "• Average Price: $%.2f per ton%n" +
                        "• Average Confidence: %.1f%%%n" +
                        "• Highest Value Product: %s at $%.2f%n%n" +
                        "💼 Business Insights:%n" +
                        "1. Olive oil often shows strong price positioning%n" +
                        "2. Dates can maintain consistent export value%n" +
                        "3. Citrus fruits may offer volume opportunities%n" +
                        "4. European markets remain important destinations%n",
                "=".repeat(50),
                predictions.stream()
                        .map(p -> p.productType().getFrenchName())
                        .distinct()
                        .collect(Collectors.joining(", ")),
                avgPrice,
                avgConfidence * 100,
                bestProduct,
                maxPrice
        );
    }

    private String generateFallbackSummary(List<PricePrediction> predictions) {
        return String.format(
                "AI Summary: Analysis of %d Tunisian agricultural exports shows varying price trends across products. " +
                        "Overall market conditions appear stable with opportunities for export optimization.",
                predictions.size()
        );
    }

    private ChatLanguageModel createMockModel() {
        return new ChatLanguageModel() {
            @Override
            public String generate(String prompt) {
                return "MOCK: Qwen 3 is not available. AI integration architecture is demonstrated.";
            }

            @Override
            public Response<AiMessage> generate(List<dev.langchain4j.data.message.ChatMessage> messages) {
                return Response.from(AiMessage.from("Mock response"));
            }
        };
    }

    public boolean isConnected() {
        return isConnected;
    }

    public String getModelInfo() {
        return "Qwen 3 8B - " + (isConnected ? "Connected" : "Not Connected");
    }
}
