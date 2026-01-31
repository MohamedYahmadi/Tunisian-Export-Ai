    package tn.isg.economics.models;

    import java.time.LocalDate;
    import java.util.Objects;

    public record ExportData(
            LocalDate exportDate,
            ProductType productType,
            double volume,              // Export value in million TND
            double pricePerTon,         // Price per ton (calculated)
            String destinationCountry,  // Usually "Tunisia" for exports
            boolean isRealData,         // From your dataset
            String season               // From your dataset
    ) {
        public ExportData {
            Objects.requireNonNull(exportDate, "exportDate cannot be null");
            Objects.requireNonNull(productType, "productType cannot be null");
            Objects.requireNonNull(destinationCountry, "destinationCountry cannot be null");
            Objects.requireNonNull(season, "season cannot be null");

            if (volume < 0) {
                throw new IllegalArgumentException("Volume cannot be negative");
            }
            if (pricePerTon < 0) {
                throw new IllegalArgumentException("Price cannot be negative");
            }
        }

        // Constructor for backward compatibility
        public ExportData(LocalDate exportDate, ProductType productType, double volume, double pricePerTon, String destinationCountry, boolean isRealData) {
            this(exportDate, productType, volume, pricePerTon, destinationCountry, isRealData, "YEAR_TOTAL");
        }

        // Constructor for minimal required fields
        public ExportData(LocalDate exportDate, ProductType productType, double volume, double pricePerTon, String destinationCountry) {
            this(exportDate, productType, volume, pricePerTon, destinationCountry, true, "YEAR_TOTAL");
        }

        // Helper method to get year
        public int getYear() {
            return exportDate.getYear();
        }

        // Helper method to get month
        public int getMonth() {
            return exportDate.getMonthValue();
        }

        // Helper method to check if it's synthetic data
        public boolean isSynthetic() {
            return !isRealData;
        }

        // Helper method to calculate total value
        public double getTotalValue() {
            return volume * pricePerTon;
        }

        @Override
        public String toString() {
            return String.format(
                    "ExportData[date=%s, product=%s, volume=%.3fM TND, price=%.2f/ton, country=%s, realData=%s, season=%s]",
                    exportDate,
                    productType.getFrenchName(),
                    volume,
                    pricePerTon,
                    destinationCountry,
                    isRealData ? "Yes" : "No",
                    season
            );
        }
    }