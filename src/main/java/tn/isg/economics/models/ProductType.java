package tn.isg.economics.models;

public enum ProductType {
    OLIVE_OIL("Huile d'Olive"),
    DATES("Dattes"),
    CITRUS("Agrumes"),
    FISH_SEAFOOD("Poissons et Fruits de Mer");

    private final String frenchName;

    ProductType(String frenchName) {
        this.frenchName = frenchName;
    }

    public String getFrenchName() {
        return frenchName;
    }

    // Helper to get from string (for CSV parsing)
    public static ProductType fromString(String text) {
        for (ProductType type : ProductType.values()) {
            if (type.name().equalsIgnoreCase(text) || type.getFrenchName().equalsIgnoreCase(text)) {
                return type;
            }
        }
        throw new IllegalArgumentException("No product type found for: " + text);
    }
}