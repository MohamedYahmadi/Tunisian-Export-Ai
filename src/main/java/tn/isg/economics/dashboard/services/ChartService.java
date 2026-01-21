// File: tn/isg/economics/dashboard/services/ChartService.java
package tn.isg.economics.dashboard.services;

import tn.isg.economics.dashboard.models.ChartData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.ProductType;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ChartService {

    public ChartData createPriceDistributionChart(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyChart("Price Distribution", ChartData.ChartType.BAR);
        }

        Map<String, Long> priceRanges = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> getPriceRange(p.predictedPrice()),
                        Collectors.counting()
                ));

        List<String> labels = new ArrayList<>(priceRanges.keySet());
        labels.sort(Comparator.comparing(this::getRangeOrder));

        List<Double> values = labels.stream()
                .map(label -> priceRanges.get(label).doubleValue())
                .collect(Collectors.toList());

        return ChartData.builder()
                .title("Price Distribution (TND/ton)")
                .labels(labels)
                .values(values)
                .chartType(ChartData.ChartType.BAR)
                .build();
    }

    public ChartData createProductComparisonChart(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyChart("Product Comparison", ChartData.ChartType.BAR);
        }

        Map<ProductType, Double> avgPrices = predictions.stream()
                .collect(Collectors.groupingBy(
                        PricePrediction::productType,
                        Collectors.averagingDouble(PricePrediction::predictedPrice)
                ));

        List<String> labels = avgPrices.keySet().stream()
                .map(Enum::name)
                .collect(Collectors.toList());
        List<Double> values = new ArrayList<>(avgPrices.values());

        return ChartData.builder()
                .title("Average Price by Product (TND)")
                .labels(labels)
                .values(values)
                .chartType(ChartData.ChartType.BAR)
                .build();
    }

    public ChartData createMonthlyTrendChart(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyChart("Monthly Trends", ChartData.ChartType.LINE);
        }

        Map<String, Double> monthlyAvg = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> p.predictionDate().format(DateTimeFormatter.ofPattern("MMM yyyy")),
                        Collectors.averagingDouble(PricePrediction::predictedPrice)
                ));

        // Sort by date
        List<String> labels = new ArrayList<>(monthlyAvg.keySet());
        labels.sort((a, b) -> {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yyyy");
                return java.time.YearMonth.parse(a, formatter)
                        .compareTo(java.time.YearMonth.parse(b, formatter));
            } catch (Exception e) {
                return a.compareTo(b);
            }
        });

        List<Double> values = labels.stream()
                .map(monthlyAvg::get)
                .collect(Collectors.toList());

        return ChartData.builder()
                .title("Monthly Price Trends")
                .labels(labels)
                .values(values)
                .chartType(ChartData.ChartType.LINE)
                .build();
    }

    public ChartData createConfidenceChart(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyChart("Confidence Levels", ChartData.ChartType.PIE);
        }

        Map<String, Long> confidenceRanges = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> getConfidenceRange(p.confidence()),
                        Collectors.counting()
                ));

        List<String> labels = new ArrayList<>(confidenceRanges.keySet());
        List<Double> values = confidenceRanges.values().stream()
                .map(Long::doubleValue)
                .collect(Collectors.toList());

        return ChartData.builder()
                .title("Prediction Confidence Levels")
                .labels(labels)
                .values(values)
                .chartType(ChartData.ChartType.PIE)
                .build();
    }

    public ChartData createProductVolumeChart(List<PricePrediction> predictions) {
        if (predictions == null || predictions.isEmpty()) {
            return createEmptyChart("Product Volume", ChartData.ChartType.PIE);
        }

        Map<String, Long> productCounts = predictions.stream()
                .collect(Collectors.groupingBy(
                        p -> p.productType().name(),
                        Collectors.counting()
                ));

        List<String> labels = new ArrayList<>(productCounts.keySet());
        List<Double> values = productCounts.values().stream()
                .map(Long::doubleValue)
                .collect(Collectors.toList());

        return ChartData.builder()
                .title("Predictions by Product Type")
                .labels(labels)
                .values(values)
                .chartType(ChartData.ChartType.PIE)
                .build();
    }

    private String getPriceRange(double price) {
        if (price < 1000) return "0-1K";
        if (price < 5000) return "1K-5K";
        if (price < 10000) return "5K-10K";
        if (price < 20000) return "10K-20K";
        if (price < 50000) return "20K-50K";
        return "50K+";
    }

    private int getRangeOrder(String range) {
        return switch (range) {
            case "0-1K" -> 1;
            case "1K-5K" -> 2;
            case "5K-10K" -> 3;
            case "10K-20K" -> 4;
            case "20K-50K" -> 5;
            case "50K+" -> 6;
            default -> 7;
        };
    }

    private String getConfidenceRange(double confidence) {
        if (confidence < 0.6) return "Low (<60%)";
        if (confidence < 0.8) return "Medium (60-80%)";
        if (confidence < 0.9) return "High (80-90%)";
        return "Very High (>90%)";
    }

    private ChartData createEmptyChart(String title, ChartData.ChartType chartType) {
        return ChartData.builder()
                .title(title + " (No Data)")
                .labels(List.of("No Data"))
                .values(List.of(1.0))
                .chartType(chartType)
                .build();
    }
}