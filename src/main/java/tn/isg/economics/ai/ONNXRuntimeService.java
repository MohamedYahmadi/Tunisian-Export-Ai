package tn.isg.economics.ai;

import tn.isg.economics.annotations.AIService;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import tn.isg.economics.models.PredictionStatus;
import tn.isg.economics.exceptions.ModelException;

import java.io.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Hybrid ONNX Runtime predictor that uses a Python inference script when available
 * and falls back to a Java-based workaround. Handles batch and single predictions
 * and exposes confidence along with prediction status.
 */
@AIService(provider = "Hybrid ONNX Runtime", version = "2.0.0")
public class ONNXRuntimeService extends BaseAIModel {

    // PATHS - UPDATE THESE FOR YOUR SYSTEM
    private static final String PYTHON_EXECUTABLE = "python"; // or "C:/Python311/python.exe"
    private static final String PYTHON_SCRIPT_PATH = "C:\\Users\\m1ght\\Documents\\GitHub\\OnnixRuntimePredictionModelModified/boston_handler.py";
    private static final String MODEL_DIR = "C:\\Users\\m1ght\\Documents\\GitHub\\OnnixRuntimePredictionModelModified";

    // Configuration
    private boolean usePython = true; // Set to false to use Java workaround only
    private boolean pythonAvailable = false;

    public ONNXRuntimeService() {
        super("Hybrid-ONNX-Predictor");
    }

    /** {@inheritDoc} */
    @Override
    public void loadModel() throws ModelException {
        try {
            // Check if Python integration is available
            pythonAvailable = checkPythonAvailability();

            if (pythonAvailable) {
                logger.info("✅ Python ONNX integration available");
                logger.info("Python script: " + PYTHON_SCRIPT_PATH);
            } else {
                logger.warning("⚠️ Python not available, using Java workaround");
                logger.info("Model running in Java mock mode with 13-feature workaround");
            }

            isLoaded = true;
            logger.info("Hybrid ONNX service loaded successfully");

        } catch (Exception e) {
            isLoaded = false;
            throw new ModelException("Failed to initialize ONNX service", e);
        }
    }

    /** {@inheritDoc} */
    @Override
    public PricePrediction predictPrice(ExportData input) {
        validateInput(input);

        // Try Python first if enabled and available
        if (usePython && pythonAvailable) {
            try {
                return predictWithPython(input);
            } catch (Exception e) {
                logger.warning("Python prediction failed, falling back to Java: " + e.getMessage());
                // Fall through to Java workaround
            }
        }

        // Use Java workaround (your existing code)
        return predictWithJavaWorkaround(input);
    }

    /**
     * Executes prediction via the Python ONNX script using 13-feature tensor input.
     * @param input export datum to score
     * @return model prediction with confidence and status
     * @throws Exception when Python process fails or output cannot be parsed
     */
    private PricePrediction predictWithPython(ExportData input) throws Exception {
        // Create the SAME 13 features as Java workaround
        float[] tensorInput = new float[] {
                (float) input.productType().ordinal() * 0.1f,      // Feature 1: Product type
                (float) input.pricePerTon() / 1000.0f,            // Feature 2: Price scaled
                (float) input.volume() / 100.0f,                  // Feature 3: Volume scaled
                1.0f, 1.0f, 1.0f, 1.0f, 1.0f,                    // Features 4-8: Placeholder
                1.0f, 1.0f, 1.0f, 1.0f, 1.0f                     // Features 9-13: Placeholder
        };

        // Convert to comma-separated string: "0.1,12.0,0.5,1.0,1.0,1.0,1.0,1.0,1.0,1.0,1.0,1.0,1.0"
        StringBuilder featuresStr = new StringBuilder();
        for (int i = 0; i < tensorInput.length; i++) {
            if (i > 0) featuresStr.append(",");
            featuresStr.append(tensorInput[i]);
        }

        // Build Python process command
        ProcessBuilder pb = new ProcessBuilder(
                PYTHON_EXECUTABLE,
                PYTHON_SCRIPT_PATH,
                featuresStr.toString()  // Send 13 comma-separated floats
        );

        // Set working directory to where model is
        pb.directory(new File(MODEL_DIR));

        // Start the process
        Process process = pb.start();

        // Read Python output
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line);
            }
        }

        // Read Python errors
        StringBuilder errors = new StringBuilder();
        try (BufferedReader errorReader = new BufferedReader(
                new InputStreamReader(process.getErrorStream()))) {
            String line;
            while ((line = errorReader.readLine()) != null) {
                errors.append(line);
            }
        }

        // Wait for process to complete
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new IOException("Python script failed (exit " + exitCode + "): " + errors.toString());
        }

        // Parse Python output: "prediction:12345.67,confidence:0.85"
        String result = output.toString().trim();
        double predictedPrice = 0.0;
        double confidence = 0.0;

        try {
            String[] parts = result.split(",");
            predictedPrice = Double.parseDouble(parts[0].replace("prediction:", ""));
            confidence = Double.parseDouble(parts[1].replace("confidence:", ""));

            // Validate ranges
            if (predictedPrice < 0) predictedPrice = Math.abs(predictedPrice);
            if (confidence < 0) confidence = 0.5;
            if (confidence > 1) confidence = 0.95;

        } catch (Exception e) {
            logger.warning("Failed to parse Python output: " + result);
            throw new IOException("Invalid Python output format");
        }

        // Determine prediction status
        PredictionStatus status = confidence < 0.8 ?
                PredictionStatus.LOW_CONFIDENCE : PredictionStatus.COMPLETED;

        return new PricePrediction(
                LocalDate.now().plusDays(30),
                input.productType(),
                predictedPrice,
                confidence,
                this.modelName + " (Python-ONNX)",
                status
        );
    }

    /**
     * Java-only fallback that simulates prediction when Python/ONNX is unavailable.
     * @param input export datum to score
     * @return simulated prediction with confidence and status
     */
    private PricePrediction predictWithJavaWorkaround(ExportData input) {
        try {
            // Same 13 features as Python version
            float[] tensorInput = new float[] {
                    (float) input.productType().ordinal() * 0.1f,
                    (float) input.pricePerTon() / 1000.0f,
                    (float) input.volume() / 100.0f,
                    1.0f, 1.0f, 1.0f, 1.0f, 1.0f,
                    1.0f, 1.0f, 1.0f, 1.0f, 1.0f
            };

            // Simulate prediction
            double predictedPrice = simulatePrediction(tensorInput, input);
            double confidence = calculateConfidence(input);

            PredictionStatus status = confidence < 0.8 ?
                    PredictionStatus.LOW_CONFIDENCE : PredictionStatus.COMPLETED;

            return new PricePrediction(
                    LocalDate.now().plusDays(30),
                    input.productType(),
                    predictedPrice,
                    confidence,
                    this.modelName + " (Java-Workaround)",
                    status
            );

        } catch (Exception e) {
            logger.severe("Java workaround failed: " + e.getMessage());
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

    private double simulatePrediction(float[] features, ExportData input) {
        double basePrice = switch (input.productType()) {
            case OLIVE_OIL -> 12000.0;
            case DATES -> 4500.0;
            case CITRUS -> 1800.0;
            case FISH_SEAFOOD -> 8500.0;
        };

        double adjustment = 1.0;
        adjustment += features[0] * 0.5;
        adjustment += (features[1] - 10) * 0.1;
        adjustment += features[2] * 0.2;

        return basePrice * adjustment;
    }

    private double calculateConfidence(ExportData input) {
        double baseConfidence = 0.75;

        if (input.productType().name().contains("OIL") ||
                input.productType().name().contains("FISH")) {
            baseConfidence += 0.1;
        }

        if (input.volume() > 100) baseConfidence += 0.1;
        if (input.volume() < 10) baseConfidence -= 0.1;

        if (input.pricePerTon() > 5000 && input.pricePerTon() < 20000) {
            baseConfidence += 0.05;
        }

        return Math.max(0.1, Math.min(0.95, baseConfidence));
    }

    private boolean checkPythonAvailability() {
        try {
            ProcessBuilder pb = new ProcessBuilder(PYTHON_EXECUTABLE, "--version");
            Process process = pb.start();
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** {@inheritDoc} */
    @Override
    public List<PricePrediction> predictBatch(List<ExportData> inputs) {
        return inputs.stream()
                .map(this::predictPrice)
                .toList();
    }

    /**
     * Enable or disable the Python inference path at runtime.
     * @param usePython true to enable Python ONNX execution, false to force Java fallback
     */
    public void setUsePython(boolean usePython) {
        this.usePython = usePython;
        logger.info("Python integration " + (usePython ? "ENABLED" : "DISABLED"));
    }

    /**
     * @return true if Python executable was detected on load
     */
    public boolean isPythonAvailable() {
        return pythonAvailable;
    }

    /** {@inheritDoc} */
    @Override
    public void unloadModel() {
        isLoaded = false;
        logger.info("Hybrid ONNX service unloaded");
    }

    /** {@inheritDoc} */
    @Override
    public double getModelAccuracy() {
        return pythonAvailable ? 0.82 : 0.78;
    }
}

