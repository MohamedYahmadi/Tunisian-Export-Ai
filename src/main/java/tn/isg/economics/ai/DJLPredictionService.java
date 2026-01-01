package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.PredictionStatus;
import tn.isg.economics.models.ProductType;

import java.time.LocalDate;
import java.util.Map;
import java.util.Random;

@AIService(provider = "DJL", version = "0.25.0")
public class DJLPredictionService extends BaseAIModel {

    private final Random random = new Random(42);

    // Simple deterministic baseline for demo/exam
    private final Map<ProductType, Double> basePrices = Map.of(
            ProductType.OLIVE_OIL, 3650.0,
            ProductType.DATES, 2750.0,
            ProductType.CITRUS_FRUITS, 1620.0,
            ProductType.FISH_SEAFOOD, 2500.0,
            ProductType.WHEAT, 1280.0,
            ProductType.TOMATOES, 1850.0,
            ProductType.PEPPERS, 2350.0
    );

    public DJLPredictionService() {
        super("DJL-Price-Predictor");
    }

    @Override
    public void loadModel() throws ModelException {
        try {
            Thread.sleep(500); // simulate loading
            isLoaded = true;
            logger.info("DJL model loaded");
        } catch (Exception e) {
            throw new ModelException("Failed to load model", e);
        }
    }

    @Override
    public void unloadModel() {
        isLoaded = false;
        logger.info("DJL model unloaded");
    }

    @Override
    public PricePrediction predictPrice(ExportData input) {
        validateInput(input);

        double basePrice = basePrices.getOrDefault(input.productType(), 2000.0);

        // Random ±10% around base (reproducible)
        double predictedPrice = basePrice * (0.9 + random.nextDouble() * 0.2);

        // 70% to 90% confidence (reproducible)
        double confidence = 0.7 + (random.nextDouble() * 0.2);

        return new PricePrediction(
                LocalDate.now().plusDays(30),
                input.productType(),
                Math.round(predictedPrice * 100.0) / 100.0,
                Math.min(0.99, Math.max(0.0, confidence)),
                modelName,
                PredictionStatus.COMPLETED
        );
    }

    @Override
    public double getModelAccuracy() {
        return 0.75;
    }
}
