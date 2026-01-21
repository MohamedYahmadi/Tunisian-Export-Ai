package tn.isg.economics.models;

import java.time.LocalDate;
import java.util.Objects;

public record PricePrediction(
        LocalDate predictionDate,
        ProductType productType,
        double predictedPrice,
        double confidence,
        String modelName,
        PredictionStatus status
) {
    public PricePrediction {
        Objects.requireNonNull(predictionDate, "predictionDate cannot be null");
        Objects.requireNonNull(productType, "productType cannot be null");
        Objects.requireNonNull(modelName, "modelName cannot be null");
        Objects.requireNonNull(status, "status cannot be null");

        if (predictedPrice < 0) {
            throw new IllegalArgumentException("Predicted price cannot be negative");
        }
        if (confidence < 0 || confidence > 1) {
            throw new IllegalArgumentException("Confidence must be between 0 and 1");
        }
    }

    // Helper method to check if prediction is reliable
    public boolean isReliable() {
        return confidence >= 0.7 && status == PredictionStatus.COMPLETED;
    }

    // Helper method to get confidence percentage
    public double getConfidencePercentage() {
        return confidence * 100;
    }

    @Override
    public String toString() {
        return String.format(
                "PricePrediction[date=%s, product=%s, price=%.2f, confidence=%.1f%%, model=%s, status=%s]",
                predictionDate,
                productType.getFrenchName(),
                predictedPrice,
                getConfidencePercentage(),
                modelName,
                status
        );
    }
}