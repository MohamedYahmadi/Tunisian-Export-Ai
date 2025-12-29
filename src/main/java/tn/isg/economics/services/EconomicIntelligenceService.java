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

    /**
     * Analyze export data and generate high-confidence predictions
     */
    public List<PricePrediction> analyzeExports(List<ExportData> exports) {
        log.info("Analyzing {} export records", exports.size());

        // Validate inputs
        if (exports == null || exports.isEmpty()) {
            log.warn("No export data provided for analysis");
            return List.of();
        }

        // Filter valid exports using Predicate (functional interface)
        Predicate<ExportData> isValidExport = export ->
                export.pricePerTon() > 0 && export.volume() > 0;

        List<ExportData> validExports = exports.stream()
                .filter(isValidExport)
                .collect(Collectors.toList());

        log.info("{} exports passed validation", validExports.size());

        if (validExports.isEmpty()) {
            return List.of();
        }

        // Generate predictions
        List<PricePrediction> predictions = predictionModel.predictBatch(validExports);

        // Filter high-confidence predictions (confidence > 70%)
        List<PricePrediction> highConfidencePredictions = predictions.stream()
                .filter(p -> p.confidence() > 0.7 && p.status() == PredictionStatus.COMPLETED)
                .collect(Collectors.toList());

        log.info("Generated {} predictions ({} high-confidence)",
                predictions.size(), highConfidencePredictions.size());

        return highConfidencePredictions;
    }

    /**
     * Generate market intelligence report using LLM
     */
    public String generateIntelligenceReport(List<PricePrediction> predictions) {
        log.info("Generating intelligence report for {} predictions", predictions.size());

        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for report generation.";
        }

        return reportService.generateMarketReport(predictions);
    }

    /**
     * Generate executive summary using LLM
     */
    public String generateExecutiveSummary(List<PricePrediction> predictions) {
        log.info("Generating executive summary for {} predictions", predictions.size());

        if (predictions == null || predictions.isEmpty()) {
            return "No predictions available for summary.";
        }

        return reportService.generateSummaryReport(predictions);
    }

    /**
     * Calculate statistics from predictions
     */
    public PredictionStatistics calculateStatistics(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            log.warn("No predictions available for statistics");
            return new PredictionStatistics(0, 0, 0, 0, 0, 0);
        }

        double avgPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .average()
                .orElse(0.0);

        double avgConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average()
                .orElse(0.0);

        double maxPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .max()
                .orElse(0.0);

        double minPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .min()
                .orElse(0.0);

        // Calculate success rate (COMPLETED predictions)
        long completedCount = predictions.stream()
                .filter(p -> p.status() == PredictionStatus.COMPLETED)
                .count();
        double successRate = predictions.size() > 0 ?
                (double) completedCount / predictions.size() : 0.0;

        return new PredictionStatistics(
                predictions.size(),
                avgPrice,
                avgConfidence,
                maxPrice,
                minPrice,
                successRate
        );
    }

    /**
     * Group predictions by product type
     */
    public Map<String, List<PricePrediction>> groupByProductType(List<PricePrediction> predictions) {
        return predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> p.productType().getFrenchName()
                ));
    }

    /**
     * Filter predictions by minimum confidence threshold
     */
    public List<PricePrediction> filterByConfidence(List<PricePrediction> predictions, double minConfidence) {
        return predictions.stream()
                .filter(p -> p.confidence() >= minConfidence)
                .collect(Collectors.toList());
    }

    /**
     * Get top N predictions by price
     */
    public List<PricePrediction> getTopPredictionsByPrice(List<PricePrediction> predictions, int limit) {
        return predictions.stream()
                .sorted((p1, p2) -> Double.compare(p2.predictedPrice(), p1.predictedPrice()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Record for statistics - immutable data holder
     */
    public record PredictionStatistics(
            int totalPredictions,
            double averagePrice,
            double averageConfidence,
            double maxPrice,
            double minPrice,
            double successRate
    ) {
        @Override
        public String toString() {
            return String.format(
                    "📊 Statistics:\n" +
                            "   • Total Predictions: %d\n" +
                            "   • Average Price: $%.2f\n" +
                            "   • Average Confidence: %.1f%%\n" +
                            "   • Price Range: $%.2f - $%.2f\n" +
                            "   • Success Rate: %.1f%%",
                    totalPredictions,
                    averagePrice,
                    averageConfidence * 100,
                    minPrice,
                    maxPrice,
                    successRate * 100
            );
        }
    }
}