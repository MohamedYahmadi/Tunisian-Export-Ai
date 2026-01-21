// File: tn/isg/economics/dashboard/models/ChartData.java
package tn.isg.economics.dashboard.models;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ChartData {
    private String title;
    private List<String> labels;
    private List<Double> values;
    private Map<String, String> colors;
    private ChartType chartType;

    public enum ChartType {
        BAR, LINE, PIE, SCATTER
    }
}