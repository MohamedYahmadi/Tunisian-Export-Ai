// TestQwenWithData.java
package tn.isg.economics.Utils;

import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.ProductType;
import tn.isg.economics.models.PredictionStatus;

import java.time.LocalDate;
import java.util.List;

public class TestQwenWithData {
    public static void main(String[] args) {
        System.out.println("🧪 Testing Qwen 3 with Real Data");
        System.out.println("=".repeat(50));

        LLMReportService qwen = new LLMReportService("qwen3:8b");

        if (qwen.isConnected()) {
            System.out.println("\n✅ Qwen 3 is connected and ready!");

            // Create real predictions for testing
            List<PricePrediction> predictions = createTestPredictions();
            System.out.println("\n📊 Created " + predictions.size() + " test predictions:");

            for (PricePrediction p : predictions) {
                System.out.printf("   • %s: $%.2f (%.1f%% confidence)%n",
                        p.productType().getFrenchName(),
                        p.predictedPrice(),
                        p.confidence() * 100);
            }

            // Test 1: Market Report
            System.out.println("\n1. 🤖 Generating Market Report...");
            System.out.println("-".repeat(40));
            String marketReport = qwen.generateMarketReport(predictions);
            System.out.println(marketReport);

            // Test 2: Summary
            System.out.println("\n2. 📋 Generating Executive Summary...");
            System.out.println("-".repeat(40));
            String summary = qwen.generateSummaryReport(predictions);
            System.out.println("Summary: " + summary);

            System.out.println("\n" + "✅".repeat(20));
            System.out.println("QWEN 3 AI INTEGRATION SUCCESSFUL!");
            System.out.println("✅".repeat(20));

        } else {
            System.out.println("\n❌ Qwen 3 not connected");
        }
    }

    private static List<PricePrediction> createTestPredictions() {
        return List.of(
                new PricePrediction(
                        LocalDate.now().plusDays(30),
                        ProductType.OLIVE_OIL,
                        3850.75,
                        0.88,
                        "DJL-Model",
                        PredictionStatus.COMPLETED
                ),
                new PricePrediction(
                        LocalDate.now().plusDays(45),
                        ProductType.DATES,
                        2950.50,
                        0.82,
                        "DJL-Model",
                        PredictionStatus.COMPLETED
                ),
                new PricePrediction(
                        LocalDate.now().plusDays(60),
                        ProductType.CITRUS_FRUITS,
                        1650.25,
                        0.75,
                        "DJL-Model",
                        PredictionStatus.COMPLETED
                )
        );
    }
}