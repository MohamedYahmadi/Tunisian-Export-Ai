package tn.isg.economics.models;

public record MixedExportRecord(
        int year,
        String month, // "ALL" or "01".."12"
        String product, // "OLIVE_OIL", "DATES", "CITRUS", "FISH_SEAFOOD"...
        double exportValueMillionTnd,
        String season, // "YEAR_TOTAL", "LOW_SEASON", "HIGH_SEASON", "STABLE"
        boolean isRealData,
        String source
) {}
