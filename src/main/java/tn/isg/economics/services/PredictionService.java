package tn.isg.economics.services;

import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;

import java.util.List;

/**
 * Contract for price prediction services (load, predict single/batch, accuracy, lifecycle).
 */
public interface PredictionService {

    /**
     * Load underlying model resources (local or remote).
     * @throws ModelException when loading fails
     */
    void loadModel() throws ModelException;

    /**
     * Release model resources.
     */
    void unloadModel();

    /**
     * @return true if the model is currently loaded and ready to infer
     */
    boolean isLoaded();

    /**
     * Predict price for a single export datum.
     * @param input export features
     * @return price prediction with confidence
     */
    PricePrediction predictPrice(ExportData input);

    /**
     * Predict prices for a batch of export data.
     * @param inputs list of export features
     * @return list of predictions in input order
     */
    List<PricePrediction> predictBatch(List<ExportData> inputs);

    /**
     * @return nominal model accuracy if available
     */
    double getModelAccuracy();
}
