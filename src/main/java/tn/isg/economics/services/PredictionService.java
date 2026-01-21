package tn.isg.economics.services;

import tn.isg.economics.exceptions.ModelException;
import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;

import java.util.List;

public interface PredictionService {

    void loadModel() throws ModelException;

    void unloadModel();

    boolean isLoaded();

    PricePrediction predictPrice(ExportData input);

    List<PricePrediction> predictBatch(List<ExportData> inputs);

    double getModelAccuracy();
}
