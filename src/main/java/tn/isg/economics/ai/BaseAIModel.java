
package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.PredictionService;
import tn.isg.economics.exceptions.ModelException;
import java.util.List;
import java.util.logging.Logger;

@AIService(provider = "Base", version = "1.0")
public abstract class BaseAIModel implements PredictionService {
    protected static final Logger logger =
            Logger.getLogger(BaseAIModel.class.getName());

    protected String modelName;
    protected boolean isLoaded = false;

    public BaseAIModel(String modelName) {
        this.modelName = modelName;
    }

    // Abstract methods that concrete classes MUST implement
    public abstract void loadModel() throws ModelException;
    public abstract void unloadModel();

    // Common validation logic for all AI models
    protected void validateInput(ExportData input) {
        if (input == null) {
            throw new IllegalArgumentException("Input cannot be null");
        }
        if (!isLoaded) {
            throw new IllegalStateException("Model not loaded. Call loadModel() first.");
        }
    }

    // Template method for prediction (can be overridden)
    @Override
    public PricePrediction predictPrice(ExportData input) {
        validateInput(input);
        logger.info("Predicting price for: " + input.productType());
        return null; // To be implemented by subclasses
    }

    // Default implementation for batch prediction
    @Override
    public List<PricePrediction> predictBatch(List<ExportData> inputs) {
        logger.info("Processing batch of " + inputs.size() + " inputs");
        return inputs.stream()
                .map(this::predictPrice)
                .toList();
    }

    // Default model accuracy
    @Override
    public double getModelAccuracy() {
        return 0.75; // Default 75% accuracy
    }

    // Getters
    public String getModelName() {
        return modelName;
    }

    public boolean isModelLoaded() {
        return isLoaded;
    }
}