package tn.isg.economics.Utils;

import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.MarketIndicator;
import tn.isg.economics.models.ProductType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Utility class for generating realistic Tunisian agricultural export test data
 */
public class TestDataGenerator {

    private static final Random random = new Random(42); // Fixed seed for reproducible results

    // Major export destinations for Tunisia
    private static final String[] COUNTRIES = {
            "France", "Germany", "Italy", "Spain", "United Kingdom",
            "Netherlands", "Belgium", "Libya", "Algeria", "Morocco",
            "United States", "Canada", "Saudi Arabia", "UAE", "Qatar"
    };

    // Historical base prices for Tunisian products (USD/ton)
    private static final Map<ProductType, Double> BASE_PRICES = Map.of(
            ProductType.OLIVE_OIL, 3650.0,
            ProductType.DATES, 2750.0,
            ProductType.CITRUS_FRUITS, 1620.0,
            ProductType.WHEAT, 1280.0,
            ProductType.TOMATOES, 1850.0,
            ProductType.PEPPERS, 2350.0
    );

    // Typical export volumes (tons)
    private static final Map<ProductType, Double> TYPICAL_VOLUMES = Map.of(
            ProductType.OLIVE_OIL, 150.0,
            ProductType.DATES, 80.0,
            ProductType.CITRUS_FRUITS, 200.0,
            ProductType.WHEAT, 300.0,
            ProductType.TOMATOES, 120.0,
            ProductType.PEPPERS, 90.0
    );

    // Country preference by product
    private static final Map<ProductType, String[]> PREFERRED_COUNTRIES = Map.of(
            ProductType.OLIVE_OIL, new String[]{"France", "Italy", "Spain", "United States"},
            ProductType.DATES, new String[]{"Germany", "France", "United Kingdom", "Saudi Arabia"},
            ProductType.CITRUS_FRUITS, new String[]{"Netherlands", "Belgium", "Germany", "France"},
            ProductType.WHEAT, new String[]{"Libya", "Algeria", "Morocco"},
            ProductType.TOMATOES, new String[]{"France", "Germany", "United Kingdom"},
            ProductType.PEPPERS, new String[]{"Germany", "France", "Netherlands"}
    );

    /**
     * Generate realistic Tunisian agricultural export data
     */
    public static List<ExportData> generateSampleExports(int count) {
        List<ExportData> exports = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            ProductType product = getRandomProduct();
            exports.add(createExportData(product, i));
        }

        return exports;
    }

    /**
     * Generate exports for a specific date range
     */
    public static List<ExportData> generateHistoricalExports(int count, LocalDate startDate, LocalDate endDate) {
        List<ExportData> exports = new ArrayList<>();
        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);

        for (int i = 0; i < count; i++) {
            ProductType product = getRandomProduct();
            LocalDate randomDate = startDate.plusDays(random.nextInt((int) daysBetween + 1));
            exports.add(createExportData(product, i, randomDate));
        }

        return exports;
    }

    /**
     * Generate Tunisian-focused export data (more realistic)
     */
    public static List<ExportData> generateTunisianExports(int count) {
        List<ExportData> exports = new ArrayList<>();

        // Ensure all product types are represented
        ProductType[] allProducts = ProductType.values();
        int productsPerType = Math.max(1, count / allProducts.length);

        for (ProductType product : allProducts) {
            for (int i = 0; i < productsPerType && exports.size() < count; i++) {
                exports.add(createTunisianExport(product, exports.size()));
            }
        }

        // Fill remaining with random products
        while (exports.size() < count) {
            exports.add(createTunisianExport(getRandomProduct(), exports.size()));
        }

        return exports;
    }

    private static ExportData createExportData(ProductType product, int index) {
        return createExportData(product, index,
                LocalDate.now().minusDays(random.nextInt(365)));
    }

    private static ExportData createExportData(ProductType product, int index, LocalDate date) {
        double basePrice = BASE_PRICES.getOrDefault(product, 2000.0);
        double typicalVolume = TYPICAL_VOLUMES.getOrDefault(product, 100.0);

        // Add some randomness but keep realistic
        double price = basePrice * (0.85 + random.nextDouble() * 0.3);
        double volume = typicalVolume * (0.7 + random.nextDouble() * 0.6);

        String country = getPreferredCountry(product);
        MarketIndicator indicator = getRealisticMarketIndicator(product, date);

        return new ExportData(
                date,
                product,
                Math.round(price * 100.0) / 100.0, // Round to 2 decimals
                Math.round(volume * 10.0) / 10.0,  // Round to 1 decimal
                country,
                indicator
        );
    }

    private static ExportData createTunisianExport(ProductType product, int index) {
        double basePrice = BASE_PRICES.getOrDefault(product, 2000.0);
        double typicalVolume = TYPICAL_VOLUMES.getOrDefault(product, 100.0);

        // More realistic price variations based on product type
        double priceVariation = switch (product) {
            case OLIVE_OIL -> 0.90 + random.nextDouble() * 0.2;  // 10-30% variation
            case DATES -> 0.85 + random.nextDouble() * 0.3;      // 15-45% variation
            case FISH_SEAFOOD -> 0.88 + random.nextDouble() * 0.25; // 12–37% variation
            case CITRUS_FRUITS -> 0.80 + random.nextDouble() * 0.4; // 20-60% variation
            case WHEAT -> 0.75 + random.nextDouble() * 0.5;      // 25-75% variation
            case TOMATOES -> 0.70 + random.nextDouble() * 0.6;   // 30-90% variation
            case PEPPERS -> 0.85 + random.nextDouble() * 0.3;    // 15-45% variation
        };

        double price = basePrice * priceVariation;
        double volume = typicalVolume * (0.6 + random.nextDouble() * 0.8);

        String country = getPreferredCountry(product);

        // Seasonal market indicators
        MarketIndicator indicator = getSeasonalIndicator(product,
                LocalDate.now().minusDays(random.nextInt(365)));

        return new ExportData(
                LocalDate.now().minusDays(random.nextInt(365)),
                product,
                Math.round(price * 100.0) / 100.0,
                Math.round(volume * 10.0) / 10.0,
                country,
                indicator
        );
    }

    private static ProductType getRandomProduct() {
        ProductType[] products = ProductType.values();
        return products[random.nextInt(products.length)];
    }

    private static String getPreferredCountry(ProductType product) {
        String[] preferred = PREFERRED_COUNTRIES.get(product);
        if (preferred != null && preferred.length > 0) {
            return preferred[random.nextInt(preferred.length)];
        }
        return COUNTRIES[random.nextInt(COUNTRIES.length)];
    }

    private static MarketIndicator getRealisticMarketIndicator(ProductType product, LocalDate date) {
        // Simulate realistic market conditions
        int month = date.getMonthValue();

        // Olive oil is more stable, fruits more volatile
        return switch (product) {
            case OLIVE_OIL -> random.nextDouble() > 0.7 ? MarketIndicator.VOLATILE : MarketIndicator.STABLE;
            case FISH_SEAFOOD -> random.nextDouble() > 0.55 ? MarketIndicator.VOLATILE : MarketIndicator.STABLE;
            case DATES -> month == 9 || month == 10 ? MarketIndicator.RISING : MarketIndicator.STABLE; // Ramadan months
            case CITRUS_FRUITS -> random.nextDouble() > 0.6 ? MarketIndicator.VOLATILE : MarketIndicator.STABLE;
            case WHEAT -> MarketIndicator.UNPREDICTABLE; // Commodity markets
            case TOMATOES, PEPPERS -> random.nextDouble() > 0.5 ? MarketIndicator.VOLATILE : MarketIndicator.STABLE;
        };
    }

    private static MarketIndicator getSeasonalIndicator(ProductType product, LocalDate date) {
        int month = date.getMonthValue();

        // Seasonal patterns for Tunisian agriculture
        return switch (product) {
            case OLIVE_OIL ->
                    (month >= 10 && month <= 12) ? MarketIndicator.RISING : // Harvest season
                            (month >= 1 && month <= 3) ? MarketIndicator.STABLE :   // Stable post-harvest
                                    MarketIndicator.FALLING;

            case FISH_SEAFOOD ->
                    (month >= 6 && month <= 9) ? MarketIndicator.RISING : MarketIndicator.VOLATILE;


            case DATES ->
                    (month >= 8 && month <= 10) ? MarketIndicator.RISING : // Pre-Ramadan
                            MarketIndicator.STABLE;

            case CITRUS_FRUITS ->
                    (month >= 12 && month <= 4) ? MarketIndicator.RISING : // Winter season
                            MarketIndicator.FALLING;

            case WHEAT ->
                    (month >= 5 && month <= 7) ? MarketIndicator.RISING : // Harvest
                            MarketIndicator.VOLATILE;

            case TOMATOES ->
                    (month >= 6 && month <= 9) ? MarketIndicator.FALLING : // Summer abundance
                            MarketIndicator.RISING;

            case PEPPERS ->
                    (month >= 7 && month <= 10) ? MarketIndicator.STABLE :
                            MarketIndicator.VOLATILE;
        };
    }

    /**
     * Generate a single export for testing
     */
    public static ExportData createSingleExport(ProductType product) {
        return createTunisianExport(product, 0);
    }

    /**
     * Get product distribution statistics
     */
    public static Map<String, Integer> getProductDistribution(List<ExportData> exports) {
        return exports.stream()
                .collect(Collectors.groupingBy(
                        e -> e.productType().getFrenchName(),
                        Collectors.summingInt(e -> 1)
                ));
    }

    /**
     * Print export statistics
     */
    public static void printExportStats(List<ExportData> exports) {
        System.out.println("\n📊 Export Data Statistics:");
        System.out.println("-".repeat(40));
        System.out.println("Total Exports: " + exports.size());

        Map<String, Integer> productDist = getProductDistribution(exports);
        System.out.println("\nProduct Distribution:");
        productDist.forEach((product, count) ->
                System.out.printf("  • %-15s: %d exports%n", product, count)
        );

        double avgPrice = exports.stream()
                .mapToDouble(ExportData::pricePerTon)
                .average()
                .orElse(0.0);
        System.out.printf("%nAverage Price: $%.2f per ton%n", avgPrice);

        double totalVolume = exports.stream()
                .mapToDouble(ExportData::volume)
                .sum();
        System.out.printf("Total Volume: %.1f tons%n", totalVolume);
    }
}