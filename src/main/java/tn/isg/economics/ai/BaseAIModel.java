package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.PredictionService;

import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

@AIService(provider = "Base", version = "1.0")
public abstract class BaseAIModel implements PredictionService {

    protected static final Logger logger = Logger.getLogger(BaseAIModel.class.getName());

    protected final String modelName;
    public boolean isLoaded;

    protected BaseAIModel(String modelName) {
        this.modelName = Objects.requireNonNull(modelName, "modelName");
        this.isLoaded = false;
    }

    @Override
    public abstract void loadModel() throws ModelException;

    @Override
    public abstract void unloadModel(); // This was missing!

    @Override
    public boolean isLoaded() {
        return isLoaded;
    }

    protected void validateInput(ExportData input) {
        if (input == null) {
            throw new IllegalArgumentException("Input cannot be null");
        }
        if (!isLoaded) {
            throw new IllegalStateException("Model not loaded. Call loadModel() first.");
        }
    }

    @Override
    public abstract PricePrediction predictPrice(ExportData input);

    @Override
    public List<PricePrediction> predictBatch(List<ExportData> inputs) {
        if (inputs == null) {
            throw new IllegalArgumentException("inputs cannot be null");
        }

        logger.info(() -> "Processing batch of " + inputs.size() + " inputs");
        return inputs.stream().map(this::predictPrice).toList();
    }

    @Override
    public double getModelAccuracy() {
        return 0.75;
    }

    public String getModelName() {
        return modelName;
    }

    public boolean isModelLoaded() {
        return isLoaded;
    }
}