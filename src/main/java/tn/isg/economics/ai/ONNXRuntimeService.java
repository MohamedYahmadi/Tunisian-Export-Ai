package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.MarketIndicator;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.PredictionStatus;
import tn.isg.economics.models.ProductType;

import java.time.LocalDate;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@AIService(provider = "ONNX Runtime", version = "1.16.0")
public class ONNXRuntimeService extends BaseAIModel {

    // Simulated ONNX model parameters (demo)
    private final Map<ProductType, Map<String, Double>> onnxModels = new ConcurrentHashMap<>();
    private final Random random = new Random(42);

    public ONNXRuntimeService() {
        super("ONNX-Price-Predictor");
        initializeONNXModels();
    }

    private void initializeONNXModels() {
        for (ProductType product : ProductType.values()) {
            Map<String, Double> modelParams = new ConcurrentHashMap<>();
            modelParams.put("base_price", getBasePriceForProduct(product));
            modelParams.put("season_factor", 1.0 + (random.nextDouble() * 0.3 - 0.15));
            modelParams.put("volatility_factor", 0.8 + (random.nextDouble() * 0.4));
            onnxModels.put(product, modelParams);
        }
    }

    private double getBasePriceForProduct(ProductType product) {
        return switch (product) {
            case OLIVE_OIL -> 3600.0;
            case DATES -> 2600.0;
            case CITRUS_FRUITS -> 1600.0;
            case FISH_SEAFOOD -> 2400.0;
            case WHEAT -> 1300.0;
            case TOMATOES -> 1900.0;
            case PEPPERS -> 2300.0;
        };
    }

    @Override
    public void loadModel() throws ModelException {
        try {
            Thread.sleep(800); // simulate loading
            isLoaded = true;
            logger.info("ONNX model loaded successfully: " + modelName);
        } catch (Exception e) {
            throw new ModelException("Failed to load ONNX model: " + e.getMessage(), e);
        }
    }

    @Override
    public void unloadModel() {
        onnxModels.clear();
        isLoaded = false;
        logger.info("ONNX model unloaded");
    }

    @Override
    public PricePrediction predictPrice(ExportData input) {
        validateInput(input);

        try {
            Map<String, Double> modelParams = onnxModels.get(input.productType());
            if (modelParams == null) {
                throw new IllegalArgumentException("No model for product: " + input.productType());
            }

            double predictedPrice = runONNXInference(input, modelParams);
            double confidence = calculateONNXConfidence(input);

            return new PricePrediction(
                    LocalDate.now().plusDays(45),
                    input.productType(),
                    predictedPrice,
                    confidence,
                    modelName,
                    PredictionStatus.COMPLETED
            );
        } catch (Exception e) {
            logger.severe("ONNX Prediction failed: " + e.getMessage());
            return new PricePrediction(
                    LocalDate.now(),
                    input.productType(),
                    0.0,
                    0.0,
                    modelName,
                    PredictionStatus.FAILED
            );
        }
    }

    private double runONNXInference(ExportData input, Map<String, Double> modelParams) {
        double basePrice = modelParams.getOrDefault("base_price", 2000.0);
        double seasonFactor = modelParams.getOrDefault("season_factor", 1.0);
        double volatilityFactor = modelParams.getOrDefault("volatility_factor", 1.0);

        double predicted = basePrice * seasonFactor;

        switch (input.indicator()) {
            case RISING -> predicted *= 1.12;
            case FALLING -> predicted *= 0.88;
            case VOLATILE -> predicted *= volatilityFactor;
            case UNPREDICTABLE -> predicted *= (0.7 + random.nextDouble() * 0.6);
            case STABLE -> {
                // no change
            }
        }

        if ("France".equalsIgnoreCase(input.destinationCountry())
                || "Germany".equalsIgnoreCase(input.destinationCountry())) {
            predicted *= 1.08;
        }

        return Math.round(predicted * 100.0) / 100.0;
    }

    private double calculateONNXConfidence(ExportData input) {
        double confidence = 0.75;

        if (input.productType() == ProductType.OLIVE_OIL || input.productType() == ProductType.DATES) {
            confidence += 0.10;
        }

        if (input.indicator() == MarketIndicator.STABLE) {
            confidence += 0.15;
        } else if (input.indicator() == MarketIndicator.VOLATILE) {
            confidence -= 0.25;
        }

        return Math.max(0.2, Math.min(0.98, confidence));
    }

    @Override
    public double getModelAccuracy() {
        return 0.85;
    }
}
