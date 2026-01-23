package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.services.PredictionService;

import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Base abstraction for AI models providing prediction lifecycle hooks and shared validation.
 * Implementations must supply model loading/unloading and concrete prediction logic.
 */
@AIService(provider = "Base", version = "1.0")
public abstract class BaseAIModel implements PredictionService {

    protected static final Logger logger = Logger.getLogger(BaseAIModel.class.getName());

    protected final String modelName;
    public boolean isLoaded;

    /**
     * Creates a model wrapper with a given display name.
     * @param modelName human-readable model identifier
     */
    protected BaseAIModel(String modelName) {
        this.modelName = Objects.requireNonNull(modelName, "modelName");
        this.isLoaded = false;
    }

    /** {@inheritDoc} */
    @Override
    public abstract void loadModel() throws ModelException;

    /** {@inheritDoc} */
    @Override
    public abstract void unloadModel();

    /** {@inheritDoc} */
    @Override
    public boolean isLoaded() {
        return isLoaded;
    }

    /**
     * Validates a single export datum before inference.
     * @param input export features to score
     */
    protected void validateInput(ExportData input) {
        if (input == null) {
            throw new IllegalArgumentException("Input cannot be null");
        }
        if (!isLoaded) {
            throw new IllegalStateException("Model not loaded. Call loadModel() first.");
        }
    }

    /** {@inheritDoc} */
    @Override
    public abstract PricePrediction predictPrice(ExportData input);

    /** {@inheritDoc} */
    @Override
    public List<PricePrediction> predictBatch(List<ExportData> inputs) {
        if (inputs == null) {
            throw new IllegalArgumentException("inputs cannot be null");
        }

        logger.info(() -> "Processing batch of " + inputs.size() + " inputs");
        return inputs.stream().map(this::predictPrice).toList();
    }

    /** {@inheritDoc} */
    @Override
    public double getModelAccuracy() {
        return 0.75;
    }

    /**
     * @return display name of the model implementation
     */
    public String getModelName() {
        return modelName;
    }

    /**
     * @return true if the model has been loaded
     */
    public boolean isModelLoaded() {
        return isLoaded;
    }
}