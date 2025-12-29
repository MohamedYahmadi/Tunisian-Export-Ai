// AITest.java - Create this in a test folder or as a separate class
package tn.isg.economics.Tests;

import tn.isg.economics.ai.DJLPredictionService;
import tn.isg.economics.ai.ONNXRuntimeService;
import tn.isg.economics.models.*;
import tn.isg.economics.exceptions.ModelException;

import java.time.LocalDate;
import java.util.List;

public class AITest {
    public static void main(String[] args) {
        System.out.println("=== Phase 2: AI Model Integration Test ===\n");

        try {
            // Test 1: DJL Model
            System.out.println("1. Testing DJL Model:");
            testDJLModel();

            System.out.println("\n" + "=".repeat(50) + "\n");

            // Test 2: ONNX Model
            System.out.println("2. Testing ONNX Model:");
            testONNXModel();

            System.out.println("\n" + "=".repeat(50) + "\n");

            // Test 3: Batch Prediction
            System.out.println("3. Testing Batch Predictions:");
            testBatchPredictions();

        } catch (Exception e) {
            System.err.println("Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void testDJLModel() throws ModelException {
        DJLPredictionService djlService = new DJLPredictionService();
        djlService.loadModel();

        System.out.println("Model Name: " + djlService.getModelName());
        System.out.println("Accuracy: " + (djlService.getModelAccuracy() * 100) + "%");
        System.out.println("Loaded: " + djlService.isModelLoaded());

        // Create test data
        ExportData oliveOil = new ExportData(
                LocalDate.now(),
                ProductType.OLIVE_OIL,
                3500.0,
                150.0,
                "France",
                MarketIndicator.RISING
        );

        // Make prediction
        PricePrediction prediction = djlService.predictPrice(oliveOil);

        System.out.println("\nPrediction Result:");
        System.out.println("  Product: " + prediction.productType().getFrenchName());
        System.out.println("  Predicted Price: " + prediction.predictedPrice() + " USD/ton");
        System.out.println("  Confidence: " + (prediction.confidence() * 100) + "%");
        System.out.println("  Prediction Date: " + prediction.predictionDate());
        System.out.println("  Status: " + prediction.status());

        djlService.unloadModel();
    }

    private static void testONNXModel() throws ModelException {
        ONNXRuntimeService onnxService = new ONNXRuntimeService();
        onnxService.loadModel();

        System.out.println("Model Name: " + onnxService.getModelName());
        System.out.println("Accuracy: " + (onnxService.getModelAccuracy() * 100) + "%");

        // Create test data
        ExportData dates = new ExportData(
                LocalDate.now(),
                ProductType.DATES,
                2500.0,
                80.0,
                "Germany",
                MarketIndicator.STABLE
        );

        // Make prediction
        PricePrediction prediction = onnxService.predictPrice(dates);

        System.out.println("\nPrediction Result:");
        System.out.println("  Product: " + prediction.productType().getFrenchName());
        System.out.println("  Predicted Price: " + prediction.predictedPrice() + " USD/ton");
        System.out.println("  Confidence: " + (prediction.confidence() * 100) + "%");
        System.out.println("  Model: " + prediction.modelName());

        onnxService.unloadModel();
    }

    private static void testBatchPredictions() throws ModelException {
        DJLPredictionService service = new DJLPredictionService();
        service.loadModel();

        // Create multiple test exports
        List<ExportData> exports = List.of(
                new ExportData(
                        LocalDate.now(),
                        ProductType.OLIVE_OIL,
                        3500.0,
                        100.0,
                        "France",
                        MarketIndicator.RISING
                ),
                new ExportData(
                        LocalDate.now(),
                        ProductType.CITRUS_FRUITS,
                        1500.0,
                        200.0,
                        "Italy",
                        MarketIndicator.VOLATILE
                ),
                new ExportData(
                        LocalDate.now(),
                        ProductType.WHEAT,
                        1200.0,
                        300.0,
                        "Spain",
                        MarketIndicator.FALLING
                )
        );

        // Batch prediction
        List<PricePrediction> predictions = service.predictBatch(exports);

        System.out.println("Batch Predictions (" + predictions.size() + " items):");
        System.out.println("-".repeat(60));

        for (int i = 0; i < predictions.size(); i++) {
            PricePrediction p = predictions.get(i);
            System.out.printf("%d. %s: %.2f USD (%.1f%% confidence)%n",
                    i + 1,
                    p.productType().getFrenchName(),
                    p.predictedPrice(),
                    p.confidence() * 100
            );
        }

        // Statistics
        double avgConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average()
                .orElse(0.0);

        System.out.println("\nBatch Statistics:");
        System.out.println("  Average Confidence: " + (avgConfidence * 100) + "%");
        System.out.println("  Successful Predictions: " +
                predictions.stream().filter(p -> p.status() == PredictionStatus.COMPLETED).count());

        service.unloadModel();
    }
}