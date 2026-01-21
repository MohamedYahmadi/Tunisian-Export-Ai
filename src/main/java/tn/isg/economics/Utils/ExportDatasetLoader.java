package tn.isg.economics.Utils;

import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.ProductType;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExportDatasetLoader {

    public static List<ExportData> loadFromResources(String resourcePath) {
        List<ExportData> exports = new ArrayList<>();

        try (InputStream is = ExportDatasetLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("❌ Resource not found: " + resourcePath);
                System.err.println("   Make sure the file exists at: src/main/resources/" + resourcePath);
                return exports;
            }

            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                boolean firstLine = true;
                int lineNumber = 0;

                while ((line = br.readLine()) != null) {
                    lineNumber++;
                    if (firstLine) {
                        firstLine = false;
                        continue; // Skip header
                    }

                    if (line.trim().isEmpty()) {
                        continue; // Skip empty lines
                    }

                    ExportData export = parseLine(line, lineNumber);
                    if (export != null) {
                        exports.add(export);
                    }
                }

                System.out.println("✅ Successfully loaded " + exports.size() + " export records from " + resourcePath);

            }
        } catch (Exception e) {
            System.err.println("❌ Error loading dataset from " + resourcePath + ": " + e.getMessage());
            e.printStackTrace();
        }

        return exports;
    }

    private static ExportData parseLine(String line, int lineNumber) {
        try {
            // Split by comma, but handle potential quoted fields
            String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

            if (parts.length < 7) {
                System.err.println("⚠️ Line " + lineNumber + " has " + parts.length + " columns (expected at least 7): " + line);
                return null;
            }

            // Clean and parse each field
            int year = Integer.parseInt(cleanField(parts[0]));
            String monthStr = cleanField(parts[1]);
            String productStr = cleanField(parts[2]);
            double exportValue = Double.parseDouble(cleanField(parts[3]));
            String season = cleanField(parts[4]);
            boolean isRealData = Boolean.parseBoolean(cleanField(parts[5]));
            String source = cleanField(parts[6]);

            // Convert product string to enum
            ProductType productType;
            try {
                productType = ProductType.valueOf(productStr);
            } catch (IllegalArgumentException e) {
                System.err.println("⚠️ Unknown product type '" + productStr + "' at line " + lineNumber);
                return null;
            }

            // Determine date (use middle of month for monthly data)
            int month;
            int day = 15; // Middle of month
            if (monthStr.equalsIgnoreCase("ALL")) {
                month = 6; // Use June for yearly totals
                day = 15;
            } else {
                try {
                    month = Integer.parseInt(monthStr);
                    if (month < 1 || month > 12) {
                        System.err.println("⚠️ Invalid month " + month + " at line " + lineNumber);
                        month = 6; // Default to June
                    }
                } catch (NumberFormatException e) {
                    System.err.println("⚠️ Invalid month format '" + monthStr + "' at line " + lineNumber);
                    month = 6; // Default to June
                }
            }

            LocalDate exportDate = LocalDate.of(year, month, day);

            // Convert export value (million TND) to volume
            // The export value is already in million TND, so use it as volume
            double volume = exportValue; // in million TND

            // Calculate price per ton based on product type and season
            double pricePerTon = calculatePricePerTon(productType, exportValue, season, year);

            return new ExportData(
                    exportDate,
                    productType,
                    volume, // volume in million TND
                    pricePerTon,
                    getDestinationCountry(source, isRealData), // Determine destination
                    isRealData,
                    season
            );

        } catch (Exception e) {
            System.err.println("❌ Error parsing line " + lineNumber + ": " + line);
            System.err.println("   Error: " + e.getMessage());
            return null;
        }
    }

    private static String cleanField(String field) {
        if (field == null) return "";
        return field.trim().replace("\"", "");
    }

    private static String getDestinationCountry(String source, boolean isRealData) {
        if (isRealData) {
            return "INS-" + source; // For real data, use the source
        } else {
            // For synthetic data, assign random destinations
            String[] destinations = {"France", "Italy", "Germany", "Spain", "Libye", "Algerie", "Maroc", "USA", "UK"};
            int hash = source.hashCode();
            return destinations[Math.abs(hash) % destinations.length];
        }
    }

    private static double calculatePricePerTon(ProductType productType, double exportValue, String season, int year) {
        // Different price calculations per product type
        // These are realistic approximations for Tunisian exports

        double basePricePerTon = switch (productType) {
            case OLIVE_OIL -> 12000.0;  // High value product
            case DATES -> 4500.0;       // Premium dates
            case CITRUS -> 1800.0;      // Citrus fruits
            case FISH_SEAFOOD -> 8500.0; // Seafood
        };

        // Adjust for season
        double seasonMultiplier = switch (season) {
            case "HIGH_SEASON" -> 1.3;
            case "LOW_SEASON" -> 0.7;
            case "STABLE" -> 1.0;
            default -> 1.0; // YEAR_TOTAL
        };

        // Adjust based on export value (higher value might mean better quality)
        double valueMultiplier = 1.0 + (exportValue / 10000.0);

        // Adjust for inflation over years
        double yearMultiplier = 1.0 + ((year - 2020) * 0.05); // 5% per year

        return basePricePerTon * seasonMultiplier * valueMultiplier * yearMultiplier;
    }

    public static void printDatasetSummary(List<ExportData> exports) {
        if (exports == null || exports.isEmpty()) {
            System.out.println("No export data available.");
            return;
        }

        System.out.println("\n📊 Dataset Summary:");
        System.out.println("Total records: " + exports.size());

        // Group by product
        exports.stream()
                .collect(java.util.stream.Collectors.groupingBy(ExportData::productType,
                        java.util.stream.Collectors.counting()))
                .forEach((product, count) ->
                        System.out.println("  • " + product.getFrenchName() + ": " + count + " records")
                );

        // Group by year
        exports.stream()
                .collect(java.util.stream.Collectors.groupingBy(e -> e.exportDate().getYear(),
                        java.util.stream.Collectors.counting()))
                .forEach((year, count) ->
                        System.out.println("  • Year " + year + ": " + count + " records")
                );
    }
}