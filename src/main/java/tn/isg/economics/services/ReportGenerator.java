package tn.isg.economics.services;

import tn.isg.economics.models.PricePrediction;

import java.util.List;

public interface ReportGenerator {
    String generateMarketReport(List<PricePrediction> predictions);
    String generateSummaryReport(List<PricePrediction> predictions);
}
