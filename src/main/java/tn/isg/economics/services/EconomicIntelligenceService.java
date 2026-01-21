package tn.isg.economics.services;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tn.isg.economics.ai.BaseAIModel;
import tn.isg.economics.ai.LLMReportService;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.PredictionStatus;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Getter
public class EconomicIntelligenceService {

    private final BaseAIModel predictionModel;
    private final LLMReportService reportService;

    public List<PricePrediction> analyzeExports(List<ExportData> exports) {
        if (exports == null || exports.isEmpty()) {
            log.warn("No export data provided for analysis");
            return List.of();
        }

        log.info("Analyzing {} export records using {}", exports.size(), predictionModel.getModelName());

        // Check if model is loaded
        if (!predictionModel.isLoaded()) {
            log.error("Prediction model is not loaded");
            throw new IllegalStateException("Prediction model is not loaded. Call loadModel() first.");
        }

        Predicate<ExportData> isValidExport = export ->
                export.pricePerTon() > 0 && export.volume() > 0;

        List<ExportData> validExports = exports.stream()
                .filter(isValidExport)
                .toList();

        log.info("{} exports passed validation", validExports.size());

        if (validExports.isEmpty()) {
            return List.of();
        }

        List<PricePrediction> predictions = predictionModel.predictBatch(validExports);

        // Get model info for logging
        String modelInfo = predictionModel.getModelName();
        log.info("{} generated {} predictions", modelInfo, predictions.size());

        // Return all predictions (including low confidence for analysis)
        return predictions;
    }

    public String generateIntelligenceReport(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for report generation.";
        }

        log.info("Generating intelligence report for {} predictions", predictions.size());
        return reportService.generateMarketReport(predictions);
    }

    public String generateExecutiveSummary(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for summary.";
        }

        log.info("Generating executive summary for {} predictions", predictions.size());
        return reportService.generateSummaryReport(predictions);
    }

    public PredictionStatistics calculateStatistics(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            log.warn("No predictions available for statistics");
            return new PredictionStatistics(0, 0, 0, 0, 0, 0, 0);
        }

        double avgPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .average().orElse(0.0);

        double avgConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average().orElse(0.0);

        double maxPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .max().orElse(0.0);

        double minPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .min().orElse(0.0);

        long completedCount = predictions.stream()
                .filter(p -> p.status() == PredictionStatus.COMPLETED)
                .count();

        long lowConfidenceCount = predictions.stream()
                .filter(p -> p.confidence() < 0.7)
                .count();

        double successRate = predictions.size() > 0 ?
                (double) completedCount / predictions.size() : 0.0;

        return new PredictionStatistics(
                predictions.size(),
                avgPrice,
                avgConfidence,
                maxPrice,
                minPrice,
                successRate,
                lowConfidenceCount
        );
    }

    public Map<String, List<PricePrediction>> groupByProductType(List<PricePrediction> predictions) {
        if (predictions == null) {
            throw new IllegalArgumentException("predictions cannot be null");
        }

        return predictions.stream()
                .collect(Collectors.groupingBy(p -> p.productType().getFrenchName()));
    }

    public List<PricePrediction> filterByConfidence(List<PricePrediction> predictions, double minConfidence) {
        if (predictions == null) {
            throw new IllegalArgumentException("predictions cannot be null");
        }

        return predictions.stream()
                .filter(p -> p.confidence() >= minConfidence)
                .toList();
    }

    public List<PricePrediction> getTopPredictionsByPrice(List<PricePrediction> predictions, int limit) {
        if (predictions == null) {
            throw new IllegalArgumentException("predictions cannot be null");
        }
        if (limit <= 0) {
            return List.of();
        }

        return predictions.stream()
                .sorted((p1, p2) -> Double.compare(p2.predictedPrice(), p1.predictedPrice()))
                .limit(limit)
                .toList();
    }

    public record PredictionStatistics(
            int totalPredictions,
            double averagePrice,
            double averageConfidence,
            double maxPrice,
            double minPrice,
            double successRate,
            long lowConfidenceCount
    ) {
        @Override
        public String toString() {
            return String.format(
                    "📊 Prediction Statistics:%n" +
                            " • Total Predictions: %d%n" +
                            " • Average Price: $%.2f/ton%n" +
                            " • Average Confidence: %.1f%%%n" +
                            " • Price Range: $%.2f - $%.2f%n" +
                            " • Success Rate: %.1f%%%n" +
                            " • Low Confidence (<70%%): %d predictions",
                    totalPredictions,
                    averagePrice,
                    averageConfidence * 100,
                    minPrice,
                    maxPrice,
                    successRate * 100,
                    lowConfidenceCount
            );
        }
    }

    // Helper method to get model status
    public String getModelStatus() {
        if (predictionModel == null) {
            return "Model not initialized";
        }
        return predictionModel.getModelName() + " (" +
                (predictionModel.isLoaded() ? "Loaded" : "Not Loaded") + ")";
    }

    // Helper method to check if model is ready
    public boolean isModelReady() {
        return predictionModel != null && predictionModel.isLoaded();
    }
}