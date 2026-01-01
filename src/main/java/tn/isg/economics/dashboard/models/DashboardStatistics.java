package tn.isg.economics.dashboard.models;

import java.util.Map;

public record DashboardStatistics(
        int totalPredictions,
        double averagePrice,
        double minPrice,
        double maxPrice,
        double standardDeviation,
        double averageConfidence,
        Map<String, Integer> productDistribution,
        Map<String, Integer> countryDistribution
) {

    public String getFormattedStats() {
        int productTypes = productDistribution == null ? 0 : productDistribution.size();
        int countryTypes = countryDistribution == null ? 0 : countryDistribution.size();

        return String.format(
                "📊 Dashboard Statistics:%n" +
                        "• Total Predictions: %d%n" +
                        "• Average Price: $%.2f%n" +
                        "• Price Range: $%.2f - $%.2f%n" +
                        "• Avg Confidence: %.1f%%%n" +
                        "• Products: %d types%n" +
                        "• Countries: %d destinations",
                totalPredictions,
                averagePrice,
                minPrice,
                maxPrice,
                averageConfidence * 100,
                productTypes,
                countryTypes
        );
    }
}
