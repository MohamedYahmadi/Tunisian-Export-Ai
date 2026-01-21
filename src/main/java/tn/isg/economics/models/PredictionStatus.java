package tn.isg.economics.models;

public enum PredictionStatus {
    COMPLETED("Completed"),
    LOW_CONFIDENCE("Low Confidence"),
    FAILED("Failed"),
    PENDING("Pending");

    private final String displayName;

    PredictionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}