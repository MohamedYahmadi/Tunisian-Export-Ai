// File: tn/isg/economics/dashboard/models/DashboardStatistics.java
package tn.isg.economics.dashboard.models;

import lombok.Builder;
import lombok.Data;
import tn.isg.economics.models.PricePrediction;
import java.util.List;
import java.util.Map;

/**
 * Aggregated dashboard metrics and precomputed chart data derived from predictions.
 */
@Data
@Builder
public class DashboardStatistics {
    private double averagePrice;
    private double minPrice;
    private double maxPrice;
    private double standardDeviation;
    private Map<String, Double> productDistribution;
    private int totalPredictions;
    private double averageConfidence;
    private List<PricePrediction> predictions;

    // Chart-specific data
    private ChartData priceDistributionChart;
    private ChartData productComparisonChart;
    private ChartData confidenceTrendChart;
    private ChartData monthlyTrendChart;
}