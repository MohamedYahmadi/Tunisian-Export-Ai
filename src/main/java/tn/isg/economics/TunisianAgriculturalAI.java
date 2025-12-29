// TunisianAgriculturalAI.java
package tn.isg.economics;

import tn.isg.economics.ai.DJLPredictionService;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.services.EconomicIntelligenceService;
import tn.isg.economics.Utils.TestDataGenerator;
import tn.isg.economics.exceptions.ModelException;

public class TunisianAgriculturalAI {
    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("🇹🇳 TUNISIAN AGRICULTURAL AI INTELLIGENCE SYSTEM");
        System.out.println("🤖 Powered by DJL + Qwen 3 8B");
        System.out.println("=".repeat(70));

        try {
            // Banner
            System.out.println("\n" +
                    "████████╗██╗   ██╗███╗   ██╗██╗███████╗██╗ █████╗ ███╗   ██╗\n" +
                    "╚══██╔══╝██║   ██║████╗  ██║██║██╔════╝██║██╔══██╗████╗  ██║\n" +
                    "   ██║   ██║   ██║██╔██╗ ██║██║███████╗██║███████║██╔██╗ ██║\n" +
                    "   ██║   ██║   ██║██║╚██╗██║██║╚════██║██║██╔══██║██║╚██╗██║\n" +
                    "   ██║   ╚██████╔╝██║ ╚████║██║███████║██║██║  ██║██║ ╚████║\n" +
                    "   ╚═╝    ╚═════╝ ╚═╝  ╚═══╝╚═╝╚══════╝╚═╝╚═╝  ╚═╝╚═╝  ╚═══╝\n");

            System.out.println("🌿 Agricultural Export Price Prediction & Market Intelligence");
            System.out.println("📊 Using Deep Learning (DJL) + Qwen 3 8B LLM\n");

            // Step 1: Initialize DJL for price predictions
            System.out.println("1️⃣ LOADING PRICE PREDICTION MODEL...");
            DJLPredictionService djlService = new DJLPredictionService();
            djlService.loadModel();
            System.out.println("   ✅ DJL Model: " + djlService.getModelName());
            System.out.println("   📈 Accuracy: " + String.format("%.1f%%", djlService.getModelAccuracy() * 100));

            // Step 2: Initialize Qwen 3 for report generation
            System.out.println("\n2️⃣ CONNECTING TO QWEN 3 8B...");
            LLMReportService qwenService = new LLMReportService("qwen3:8b");

            if (!qwenService.isConnected()) {
                System.out.println("   ⚠️  Qwen 3 not available, using mock mode");
                System.out.println("   💡 Tip: Run 'ollama serve' in another terminal");
            } else {
                System.out.println("   ✅ Qwen 3 8B Connected!");
                System.out.println("   💾 Model size: 5.2 GB");
                System.out.println("   🎯 Parameters: 8 Billion");
            }

            // Step 3: Create main intelligence service
            System.out.println("\n3️⃣ INITIALIZING INTELLIGENCE SERVICE...");
            EconomicIntelligenceService intelligenceService =
                    new EconomicIntelligenceService(djlService, qwenService);
            System.out.println("   ✅ Service ready");

            // Step 4: Generate realistic Tunisian export data
            System.out.println("\n4️⃣ GENERATING TUNISIAN EXPORT DATA...");
            var tunisianExports = TestDataGenerator.generateSampleExports(3);

            System.out.println("\n   📋 EXPORT OVERVIEW:");
            System.out.println("   " + "-".repeat(50));
            tunisianExports.forEach(export ->
                    System.out.printf("   🌱 %-15s → 🇫🇷 %-12s %6.0f tons @ $%-7.0f [%s]%n",
                            export.productType().getFrenchName(),
                            export.destinationCountry(),
                            export.volume(),
                            export.pricePerTon(),
                            export.indicator()
                    )
            );

            // Step 5: AI Analysis
            System.out.println("\n5️⃣ 🤖 AI ANALYSIS IN PROGRESS...");
            var predictions = intelligenceService.analyzeExports(tunisianExports);

            // Step 6: Statistics
            var stats = intelligenceService.calculateStatistics(predictions);
            System.out.println("\n   📊 ANALYSIS RESULTS:");
            System.out.println("   " + "=".repeat(40));
            System.out.printf("   📈 High-confidence predictions: %d/%d%n",
                    stats.totalPredictions(), tunisianExports.size());
            System.out.printf("   💰 Average price: $%.2f per ton%n", stats.averagePrice());
            System.out.printf("   🎯 Average confidence: %.1f%%%n", stats.averageConfidence() * 100);
            System.out.printf("   📏 Price range: $%.2f - $%.2f%n",
                    stats.minPrice(), stats.maxPrice());

            // Step 7: Generate Qwen 3 AI Report
            System.out.println("\n6️⃣ 📝 GENERATING QWEN 3 AI REPORT...");
            System.out.println("   " + "🔄".repeat(25));

            String aiReport = intelligenceService.generateIntelligenceReport(predictions);
            System.out.println(aiReport);

            // Step 8: Cleanup
            System.out.println("\n7️⃣ 🧹 SYSTEM CLEANUP...");
            djlService.unloadModel();

            // Final output
            System.out.println("\n" + "✅".repeat(30));
            System.out.println("🇹🇳 TUNISIAN AI SYSTEM EXECUTION COMPLETE");
            System.out.println("✅".repeat(30));
            System.out.println("\n📅 " + java.time.LocalDateTime.now());
            System.out.println("💾 Memory used: " +
                    (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024) + " MB");

        } catch (ModelException e) {
            System.err.println("\n❌ MODEL ERROR: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("\n❌ SYSTEM ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}