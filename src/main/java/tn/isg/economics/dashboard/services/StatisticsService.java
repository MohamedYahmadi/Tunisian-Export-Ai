// File: tn/isg/economics/dashboard/services/StatisticsService.java
package tn.isg.economics.dashboard.services;

import tn.isg.economics.dashboard.models.DashboardStatistics;
import tn.isg.economics.dashboard.models.ChartData;
import tn.isg.economics.models.PricePrediction;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class StatisticsService {
    private final ChartService chartService;

    public StatisticsService() {
        this.chartService = new ChartService();
    }

    public StatisticsService(ChartService chartService) {
        this.chartService = chartService;
    }

    public DashboardStatistics calculateStatistics(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyStatistics();
        }

        // Calculate basic statistics
        double averagePrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .average()
                .orElse(0.0);

        double minPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .min()
                .orElse(0.0);

        double maxPrice = predictions.stream()
                .mapToDouble(PricePrediction::predictedPrice)
                .max()
                .orElse(0.0);

        // Standard deviation
        double variance = predictions.stream()
                .mapToDouble(p -> Math.pow(p.predictedPrice() - averagePrice, 2))
                .average()
                .orElse(0.0);
        double standardDeviation = Math.sqrt(variance);

        // Product distribution (average price per product)
        Map<String, Double> productDistribution = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> p.productType().name(),
                        Collectors.averagingDouble(PricePrediction::predictedPrice)
                ));

        double averageConfidence = predictions.stream()
                .mapToDouble(PricePrediction::confidence)
                .average()
                .orElse(0.0);

        // Create charts
        ChartData priceDistribution = chartService.createPriceDistributionChart(predictions);
        ChartData productComparison = chartService.createProductComparisonChart(predictions);
        ChartData confidenceChart = chartService.createConfidenceChart(predictions);
        ChartData monthlyTrend = chartService.createMonthlyTrendChart(predictions);

        return DashboardStatistics.builder()
                .averagePrice(averagePrice)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .standardDeviation(standardDeviation)
                .productDistribution(productDistribution)
                .totalPredictions(predictions.size())
                .averageConfidence(averageConfidence)
                .predictions(predictions)
                .priceDistributionChart(priceDistribution)
                .productComparisonChart(productComparison)
                .confidenceTrendChart(confidenceChart)
                .monthlyTrendChart(monthlyTrend)
                .build();
    }

    public DashboardStatistics calculateFilteredStatistics(
            List<PricePrediction> predictions,
            Predicate<PricePrediction> filter
    ) {
        if (predictions == null) {
            return createEmptyStatistics();
        }

        List<PricePrediction> filtered = predictions.stream()
                .filter(filter)
                .collect(Collectors.toList());

        return calculateStatistics(filtered);
    }

    private DashboardStatistics createEmptyStatistics() {
        ChartData emptyChart = ChartData.builder()
                .title("No Data")
                .labels(List.of("No Data"))
                .values(List.of(1.0))
                .chartType(ChartData.ChartType.BAR)
                .build();

        return DashboardStatistics.builder()
                .averagePrice(0.0)
                .minPrice(0.0)
                .maxPrice(0.0)
                .standardDeviation(0.0)
                .productDistribution(new HashMap<>())
                .totalPredictions(0)
                .averageConfidence(0.0)
                .predictions(List.of())
                .priceDistributionChart(emptyChart)
                .productComparisonChart(emptyChart)
                .confidenceTrendChart(emptyChart)
                .monthlyTrendChart(emptyChart)
                .build();
    }
}