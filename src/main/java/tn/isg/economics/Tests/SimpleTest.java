package tn.isg.economics.Tests;

import tn.isg.economics.ai.DJLPredictionService;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.models.*;

import java.time.LocalDate;
import java.util.List;

public class SimpleTest {
    public static void main(String[] args) throws Exception {
        System.out.println("=== SIMPLE PHASE 2 TEST ===\n");

        // 1. Create sample data
        ExportData export1 = new ExportData(
                LocalDate.now(),
                ProductType.OLIVE_OIL,
                3500.0,
                100.0,
                "France",
                MarketIndicator.RISING
        );

        // 2. Use DJL for prediction
        DJLPredictionService djl = new DJLPredictionService();
        djl.loadModel();

        PricePrediction prediction = djl.predictPrice(export1);

        System.out.println("DJL Prediction:");
        System.out.println("  Product: " + prediction.productType());
        System.out.println("  Price: $" + prediction.predictedPrice());
        System.out.println("  Confidence: " + (prediction.confidence() * 100) + "%");

        djl.unloadModel();

        // 3. Use LangChain4j for report
        System.out.println("\nLangChain4j Report:");
        LLMReportService llm = new LLMReportService();

        String report = llm.generateMarketReport(List.of(prediction));
        System.out.println(report);

        System.out.println("\n✅ Phase 2 works with dummy data and mock LLM!");
    }
}