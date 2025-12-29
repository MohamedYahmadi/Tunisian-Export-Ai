package tn.isg.economics.services;


import tn.isg.economics.models.ExportData;
import tn.isg.economics.models.PricePrediction;
import java.util.List;

public interface PredictionService {
    PricePrediction predictPrice(ExportData input);
    List<PricePrediction> predictBatch(List<ExportData> inputs);
    double getModelAccuracy();
}