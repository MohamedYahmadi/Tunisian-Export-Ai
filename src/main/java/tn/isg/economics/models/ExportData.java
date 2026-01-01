package tn.isg.economics.models;

import java.time.LocalDate;
import java.util.Objects;

public record ExportData(
        LocalDate date,
        ProductType productType,
        double pricePerTon,
        double volume,
        String destinationCountry,
        MarketIndicator indicator
) {
    public ExportData {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(productType, "productType");
        Objects.requireNonNull(destinationCountry, "destinationCountry");
        Objects.requireNonNull(indicator, "indicator");

        if (pricePerTon < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        if (volume < 0) {
            throw new IllegalArgumentException("Volume cannot be negative");
        }
    }
}
