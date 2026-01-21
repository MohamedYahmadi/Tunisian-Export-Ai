package tn.isg.economics.Utils;

import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.MixedExportRecord;
import tn.isg.economics.models.ProductType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DatasetToExportDataMapper {

    private static final Random rnd = new Random(42);
    private static final List<String> TUNISIAN_EXPORT_DESTINATIONS = List.of(
            "France", "Italy", "Germany", "Spain", "Libye", "Algerie",
            "Maroc", "USA", "UK", "Canada", "China", "Japan"
    );

    private DatasetToExportDataMapper() {
    }

    public static List<ExportData> toExportData(List<MixedExportRecord> records) {
        if (records == null) {
            throw new IllegalArgumentException("records cannot be null");
        }

        List<ExportData> out = new ArrayList<>();

        for (MixedExportRecord r : records) {
            try {
                ProductType type = mapProduct(r.product());
                if (type == null) {
                    continue;
                }

                LocalDate date = toDate(r.year(), r.month());

                // Convert export value in million TND to price per ton
                // Assuming 1 million TND export value corresponds to different volumes
                double exportValueMillionTnd = r.exportValueMillionTnd();

                // Different conversion factors per product
                double conversionFactor = getConversionFactor(type);
                double volume = exportValueMillionTnd * conversionFactor; // in million TND
                double pricePerTon = exportValueMillionTnd / volume * 1000; // Convert to price per ton

                // Add some realistic variation
                pricePerTon *= (0.95 + rnd.nextDouble() * 0.10);
                volume *= (0.90 + rnd.nextDouble() * 0.20);

                // Get random destination country
                String destination = TUNISIAN_EXPORT_DESTINATIONS.get(
                        rnd.nextInt(TUNISIAN_EXPORT_DESTINATIONS.size())
                );

                // Determine season from record
                String season = determineSeason(r.season(), date.getMonthValue(), type);

                out.add(new ExportData(
                        date,
                        type,
                        Math.round(volume * 100.0) / 100.0,
                        Math.round(pricePerTon * 100.0) / 100.0,
                        destination,
                        r.isRealData(),
                        season
                ));

            } catch (Exception e) {
                System.err.println("Warning: Failed to map record: " + r + " - " + e.getMessage());
            }
        }

        return out;
    }

    private static ProductType mapProduct(String p) {
        if (p == null) return null;

        String v = p.trim().toUpperCase();
        return switch (v) {
            case "OLIVE_OIL" -> ProductType.OLIVE_OIL;
            case "DATES" -> ProductType.DATES;
            case "CITRUS" -> ProductType.CITRUS;
            case "FISH_SEAFOOD" -> ProductType.FISH_SEAFOOD;
            default -> null;
        };
    }

    private static LocalDate toDate(int year, String month) {
        if (month == null || month.trim().isEmpty()) {
            return LocalDate.of(year, 6, 15); // Default to mid-year
        }

        String m = month.trim().toUpperCase();
        if ("ALL".equals(m) || "YEAR_TOTAL".equals(m)) {
            return LocalDate.of(year, 6, 15); // Use mid-year for annual data
        }

        try {
            int monthNum = Integer.parseInt(m);
            if (monthNum < 1 || monthNum > 12) {
                return LocalDate.of(year, 6, 15);
            }
            return LocalDate.of(year, monthNum, 15); // Middle of month
        } catch (NumberFormatException e) {
            return LocalDate.of(year, 6, 15);
        }
    }

    private static double getConversionFactor(ProductType productType) {
        return switch (productType) {
            case OLIVE_OIL -> 0.8;  // 1M TND export = 0.8M TND volume
            case DATES -> 0.9;      // 1M TND export = 0.9M TND volume
            case CITRUS -> 1.2;     // 1M TND export = 1.2M TND volume
            case FISH_SEAFOOD -> 0.7; // 1M TND export = 0.7M TND volume
        };
    }

    private static String determineSeason(String seasonFromRecord, int month, ProductType productType) {
        // If season is provided in record, use it
        if (seasonFromRecord != null && !seasonFromRecord.trim().isEmpty()) {
            String s = seasonFromRecord.trim().toUpperCase();
            if (s.equals("HIGH_SEASON") || s.equals("LOW_SEASON") ||
                    s.equals("STABLE") || s.equals("YEAR_TOTAL")) {
                return s;
            }
        }

        // Otherwise determine based on month and product
        switch (productType) {
            case OLIVE_OIL:
                if (month >= 10 && month <= 12) return "HIGH_SEASON";
                if (month >= 1 && month <= 3) return "LOW_SEASON";
                break;
            case DATES:
                if (month >= 9 && month <= 12) return "HIGH_SEASON";
                break;
            case CITRUS:
                if (month >= 1 && month <= 3) return "HIGH_SEASON";
                break;
            case FISH_SEAFOOD:
                if (month >= 6 && month <= 8) return "STABLE";
                break;
        }

        return "YEAR_TOTAL";
    }
}