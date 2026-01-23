// File: tn/isg/economics/dashboard/models/ChartData.java
package tn.isg.economics.dashboard.models;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * Immutable chart payload used by the dashboard renderer. Carries labels, values,
 * optional colors, and the chart rendering type.
 */
@Data
@Builder
public class ChartData {
    private String title;
    private List<String> labels;
    private List<Double> values;
    private Map<String, String> colors;
    private ChartType chartType;

    /**
     * Supported chart rendering types.
     */
    public enum ChartType {
        BAR, LINE, PIE, SCATTER
    }
}