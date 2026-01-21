package tn.isg.economics.ai;

import ai.onnxruntime.*;
import tn.isg.economics.annotations.AIService;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.PredictionStatus;
import tn.isg.economics.exceptions.ModelException;

import java.nio.FloatBuffer;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@AIService(provider = "ONNX Runtime", version = "1.16.0")
public class ONNXRuntimeService extends BaseAIModel {
    private OrtEnvironment env;
    private OrtSession session;

    public ONNXRuntimeService() {
        super("ONNX-Price-Predictor");
    }

    @Override
    public void loadModel() throws ModelException {
        try {
            env = OrtEnvironment.getEnvironment();
            OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
            // UPDATE THIS PATH to your actual ONNX file location
            session = env.createSession("C:/Users/m1ght/Documents/GitHub/cortex-scikit-onnx-boston-housing/model/linear_regression.onnx", opts);
            isLoaded = true;
            logger.info("ONNX model loaded successfully");
        } catch (Exception e) {
            throw new ModelException("Failed to load ONNX model", e);
        }
    }

    @Override
    public PricePrediction predictPrice(ExportData input) {
        validateInput(input);

        try {
            // Transform input to match Boston housing features (13 features)
            float[] tensorInput = new float[] {
                    (float) input.productType().ordinal(), // Feature 1
                    (float) input.pricePerTon() * 22,      // Feature 2
                    (float) input.volume() * 22,           // Feature 3
                    1.0f, 1.0f, 1.0f, 1.0f, 1.0f,         // Features 4-8
                    1.0f, 1.0f, 1.0f, 1.0f, 1.0f          // Features 9-13
            };

            // Create ONNX Tensor
            try (OnnxTensor inputTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(tensorInput), new long[]{1, 13})) {
                String inputName = session.getInputNames().iterator().next();
                Map<String, OnnxTensor> container = Map.of(inputName, inputTensor);

                // Run prediction
                try (OrtSession.Result results = session.run(container)) {
                    float[][] outputValue = (float[][]) results.get(0).getValue();
                    double predictedPrice = outputValue[0][0];
                    double dynamicConfidence = calculateConfidence(input.pricePerTon(), input.volume());

                    PredictionStatus status = dynamicConfidence < 0.8 ?
                            PredictionStatus.LOW_CONFIDENCE : PredictionStatus.COMPLETED;

                    return new PricePrediction(
                            LocalDate.now().plusDays(30),
                            input.productType(),
                            predictedPrice,
                            dynamicConfidence,
                            this.modelName,
                            status
                    );
                }
            }
        } catch (Exception e) {
            logger.severe("ONNX prediction failed: " + e.getMessage());
            return new PricePrediction(LocalDate.now(), input.productType(), 0.0, 0.0, modelName, PredictionStatus.FAILED);
        }
    }

    // Add this method if missing
    private double calculateConfidence(double pricePerTon, double volume) {
        // Simple confidence calculation
        double baseConfidence = 0.85;

        if (volume > 100) baseConfidence += 0.05;
        if (volume < 10) baseConfidence -= 0.05;
        if (pricePerTon > 10000) baseConfidence += 0.05;
        if (pricePerTon < 1000) baseConfidence -= 0.05;

        return Math.max(0.1, Math.min(0.95, baseConfidence));
    }

    @Override
    public List<PricePrediction> predictBatch(List<ExportData> inputs) {
        return inputs.stream()
                .map(this::predictPrice)
                .toList();
    }

    @Override
    public void unloadModel() {
        if (session != null) {
            try {
                session.close();
            } catch (Exception e) {
                logger.warning("Error closing ONNX session: " + e.getMessage());
            }
        }
        isLoaded = false;
        logger.info("ONNX model resources released");
    }
}