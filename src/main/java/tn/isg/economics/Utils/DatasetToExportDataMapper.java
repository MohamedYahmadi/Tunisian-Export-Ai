package tn.isg.economics.Utils;

import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.MarketIndicator;
import tn.isg.economics.models.MixedExportRecord;
import tn.isg.economics.models.ProductType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DatasetToExportDataMapper {

    private static final Random rnd = new Random(42);

    private DatasetToExportDataMapper() {
    }

    public static List<ExportData> toExportData(List<MixedExportRecord> records) {
        if (records == null) {
            throw new IllegalArgumentException("records cannot be null");
        }

        List<ExportData> out = new ArrayList<>();

        for (MixedExportRecord r : records) {
            ProductType type = mapProduct(r.product());
            if (type == null) {
                continue;
            }

            LocalDate date = toDate(r.year(), r.month());
            MarketIndicator indicator = toIndicator(r.season());

            // Simple consistent mapping from "export value" to fields needed by ExportData.
            double pricePerTon = Math.max(200.0, r.exportValueMillionTnd() * 1.2);
            double volume = Math.max(10.0, r.exportValueMillionTnd() * 0.05);

            // Small deterministic noise (reproducible).
            pricePerTon *= (0.97 + rnd.nextDouble() * 0.06);
            volume *= (0.90 + rnd.nextDouble() * 0.20);

            String destination = r.isRealData() ? ("INS-" + r.source()) : ("SYN-" + r.source());

            out.add(new ExportData(
                    date,
                    type,
                    round2(pricePerTon),
                    round1(volume),
                    destination,
                    indicator
            ));
        }

        return out;
    }

    private static ProductType mapProduct(String p) {
        String v = p == null ? "" : p.trim().toUpperCase();
        return switch (v) {
            case "OLIVE_OIL" -> ProductType.OLIVE_OIL;
            case "DATES" -> ProductType.DATES;
            case "CITRUS", "CITRUS_FRUITS" -> ProductType.CITRUS_FRUITS;
            case "FISH_SEAFOOD" -> ProductType.FISH_SEAFOOD;
            default -> null;
        };
    }

    private static LocalDate toDate(int year, String month) {
        if (month == null) return LocalDate.of(year, 1, 1);

        String m = month.trim().toUpperCase();
        if ("ALL".equals(m) || "YEAR_TOTAL".equals(m)) {
            return LocalDate.of(year, 1, 1);
        }

        try {
            int mm = Integer.parseInt(m);
            if (mm < 1 || mm > 12) return LocalDate.of(year, 1, 1);
            return LocalDate.of(year, mm, 1);
        } catch (NumberFormatException e) {
            return LocalDate.of(year, 1, 1);
        }
    }

    private static MarketIndicator toIndicator(String season) {
        if (season == null) return MarketIndicator.UNPREDICTABLE;

        return switch (season.trim().toUpperCase()) {
            case "HIGH_SEASON" -> MarketIndicator.RISING;
            case "LOW_SEASON" -> MarketIndicator.FALLING;
            case "STABLE", "YEAR_TOTAL" -> MarketIndicator.STABLE;
            default -> MarketIndicator.UNPREDICTABLE;
        };
    }

    private static double round2(double x) {
        return Math.round(x * 100.0) / 100.0;
    }

    private static double round1(double x) {
        return Math.round(x * 10.0) / 10.0;
    }
}
