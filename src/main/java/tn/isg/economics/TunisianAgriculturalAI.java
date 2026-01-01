package tn.isg.economics;

import tn.isg.economics.Utils.DatasetToExportDataMapper;
import tn.isg.economics.Utils.MixedExportCsvLoader;
import tn.isg.economics.ai.DJLPredictionService;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.services.EconomicIntelligenceService;

public class TunisianAgriculturalAI {

    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("🇹🇳 TUNISIAN AGRICULTURAL AI INTELLIGENCE SYSTEM");
        System.out.println("🤖 Powered by DJL + Qwen 3 8B");
        System.out.println("=".repeat(70));

        try {
            System.out.println("\n🌿 Agricultural Export Price Prediction & Market Intelligence");
            System.out.println("📊 Using Deep Learning (DJL) + Qwen 3 8B LLM\n");

            System.out.println("1️⃣ LOADING PRICE PREDICTION MODEL...");
            DJLPredictionService djlService = new DJLPredictionService();
            djlService.loadModel();

            System.out.println(" ✅ DJL Model: " + djlService.getModelName());
            System.out.println(" 📈 Accuracy: " + String.format("%.1f%%", djlService.getModelAccuracy() * 100));

            System.out.println("\n2️⃣ CONNECTING TO QWEN 3 8B...");
            LLMReportService qwenService = new LLMReportService("qwen3:8b");

            if (!qwenService.isConnected()) {
                System.out.println(" ⚠️ Qwen 3 not available, using mock mode");
                System.out.println(" 💡 Tip: Run 'ollama serve' in another terminal");
            } else {
                System.out.println(" ✅ Qwen 3 8B Connected!");
                System.out.println(" 🎯 Parameters: 8 Billion");
            }

            System.out.println("\n3️⃣ INITIALIZING INTELLIGENCE SERVICE...");
            EconomicIntelligenceService intelligenceService =
                    new EconomicIntelligenceService(djlService, qwenService);
            System.out.println(" ✅ Service ready");

            System.out.println("\n4️⃣ LOADING MIXED (REAL + SYNTHETIC) DATASET...");
            var mixedRecords = MixedExportCsvLoader.loadFromResources("Data/mixed_exports.csv");
            var tunisianExports = DatasetToExportDataMapper.toExportData(mixedRecords);

            System.out.println(" ✅ Records loaded: " + mixedRecords.size());
            System.out.println(" ✅ ExportData usable rows: " + tunisianExports.size());

            System.out.println("\n5️⃣ 🤖 AI ANALYSIS IN PROGRESS...");
            var predictions = intelligenceService.analyzeExports(tunisianExports);

            var stats = intelligenceService.calculateStatistics(predictions);
            System.out.println("\n📊 ANALYSIS RESULTS:");
            System.out.println("=".repeat(40));
            System.out.printf(" 📈 Predictions returned: %d (input rows: %d)%n", stats.totalPredictions(), tunisianExports.size());
            System.out.printf(" 💰 Average predicted price: $%.2f%n", stats.averagePrice());
            System.out.printf(" 🎯 Average confidence: %.1f%%%n", stats.averageConfidence() * 100);
            System.out.printf(" 📏 Price range: $%.2f - $%.2f%n", stats.minPrice(), stats.maxPrice());

            System.out.println("\n6️⃣ 📝 GENERATING QWEN 3 AI REPORT...");
            String aiReport = intelligenceService.generateIntelligenceReport(predictions);
            System.out.println(aiReport);

            System.out.println("\n7️⃣ 🧹 SYSTEM CLEANUP...");
            djlService.unloadModel();

            System.out.println("\n" + "✅".repeat(30));
            System.out.println("🇹🇳 TUNISIAN AI SYSTEM EXECUTION COMPLETE");
            System.out.println("✅".repeat(30));

        } catch (ModelException e) {
            System.err.println("\n❌ MODEL ERROR: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("\n❌ SYSTEM ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
