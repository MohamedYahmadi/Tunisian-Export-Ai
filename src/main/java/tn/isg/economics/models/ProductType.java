package tn.isg.economics.models;

public enum ProductType {
    OLIVE_OIL("Huile d'olive"),
    DATES("Dattes"),
    CITRUS_FRUITS("Agrumes"),
    FISH_SEAFOOD("Poissons & fruits de mer"),
    WHEAT("Blé"),
    TOMATOES("Tomates"),
    PEPPERS("Piments");

    private final String frenchName;

    ProductType(String frenchName) {
        this.frenchName = frenchName;
    }

    public String getFrenchName() {
        return frenchName;
    }
}
