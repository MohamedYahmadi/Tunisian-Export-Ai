// File: tn/isg/economics/dashboard/view/components/ChartPanel.java
package tn.isg.economics.dashboard.view.components;

import tn.isg.economics.dashboard.models.ChartData;
import javax.swing.*;
import java.awt.*;
import java.text.DecimalFormat;

public class ChartPanel extends JPanel {
    private ChartData chartData;
    private final DecimalFormat decimalFormat = new DecimalFormat("#,##0.00");

    public ChartPanel() {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        setPreferredSize(new Dimension(400, 300));
    }

    public void setChartData(ChartData chartData) {
        this.chartData = chartData;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (chartData == null || chartData.getLabels() == null || chartData.getValues() == null) {
            drawNoDataMessage(g);
            return;
        }

        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawTitle(g2d);

        switch (chartData.getChartType()) {
            case BAR -> drawBarChart(g2d);
            case LINE -> drawLineChart(g2d);
            case PIE -> drawPieChart(g2d);
            default -> drawBarChart(g2d);
        }
    }

    private void drawTitle(Graphics2D g2d) {
        if (chartData.getTitle() != null) {
            g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
            g2d.setColor(new Color(50, 50, 50));
            FontMetrics fm = g2d.getFontMetrics();
            int titleWidth = fm.stringWidth(chartData.getTitle());
            int titleX = (getWidth() - titleWidth) / 2;
            g2d.drawString(chartData.getTitle(), titleX, 25);
        }
    }

    private void drawBarChart(Graphics2D g2d) {
        int width = getWidth() - 60;
        int height = getHeight() - 80;
        int barCount = chartData.getLabels().size();
        if (barCount == 0) return;

        // Compute bar width and spacing to fit many values
        int minBarWidth = 4;    // allow many bars
        int maxBarWidth = 60;   // cap so few bars don't look too wide
        int barWidth = Math.max(minBarWidth, Math.min(maxBarWidth, width / Math.max(1, barCount * 2)));
        int totalBarsWidth = barWidth * barCount;
        int remaining = Math.max(0, width - totalBarsWidth);
        int spacing = Math.max(2, Math.min(16, remaining / Math.max(1, barCount + 1)));
        int xStart = 40 + spacing;

        // Find max value for scaling
        double maxValue = chartData.getValues().stream()
                .max(Double::compare)
                .orElse(1.0);
        if (maxValue == 0) maxValue = 1;

        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        FontMetrics fm = g2d.getFontMetrics();

        // Draw grid lines and Y-axis values
        g2d.setColor(new Color(240, 240, 240));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        FontMetrics smallFm = g2d.getFontMetrics();
        
        // Determine if this is a price chart (values > 100 typically indicate prices)
        boolean isPriceChart = maxValue > 100;
        String yAxisLabel = isPriceChart ? "Price (DT)" : "Count";
        
        for (int i = 0; i <= 5; i++) {
            int y = 50 + (int)((i * height) / 5.0);
            g2d.drawLine(40, y, getWidth() - 20, y);
            
            // Draw Y-axis values
            if (isPriceChart) {
                double value = maxValue - (i * maxValue / 5.0);
                String valueText = decimalFormat.format(value);
                g2d.setColor(new Color(100, 100, 100));
                g2d.drawString(valueText, 5, y + 4);
                g2d.setColor(new Color(240, 240, 240));
            }
        }

        // Draw Y-axis label
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2d.drawString(yAxisLabel, 10, 30);

        for (int i = 0; i < barCount; i++) {
            int x = xStart + i * (barWidth + spacing);
            int barHeight = (int) ((chartData.getValues().get(i) / maxValue) * height);
            int y = 50 + height - barHeight;

            // Draw bar with gradient - use product-specific colors
            Color barColor = getBarColorForProduct(chartData.getLabels().get(i), i);
            GradientPaint gradient = new GradientPaint(
                    x, y, barColor,
                    x, y + barHeight, barColor.darker()
            );
            g2d.setPaint(gradient);
            g2d.fillRect(x, y, barWidth, barHeight);

            // Draw bar border
            g2d.setColor(new Color(100, 100, 100));
            g2d.drawRect(x, y, barWidth, barHeight);

            // Draw value on top
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String valueText;
            if (isPriceChart) {
                valueText = decimalFormat.format(chartData.getValues().get(i));
            } else {
                valueText = String.valueOf(chartData.getValues().get(i).intValue());
            }
            int textWidth = smallFm.stringWidth(valueText);
            g2d.drawString(valueText, x + (barWidth - textWidth) / 2, y - 5);

            // Draw label
            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            String label = chartData.getLabels().get(i);
            // Don't truncate labels for price charts, they're usually short
            if (!isPriceChart && label.length() > 10) {
                label = label.substring(0, 10) + "..";
            }
            int labelWidth = fm.stringWidth(label);
            g2d.drawString(label, x + (barWidth - labelWidth) / 2, getHeight() - 25);
        }
    }

    private void drawLineChart(Graphics2D g2d) {
        int width = getWidth() - 60;
        int height = getHeight() - 80;
        int pointCount = chartData.getValues().size();

        if (pointCount < 2) {
            g2d.setColor(Color.GRAY);
            g2d.drawString("Need at least 2 data points", getWidth()/2 - 60, getHeight()/2);
            return;
        }

        // Find min and max values
        double maxValue = chartData.getValues().stream()
                .max(Double::compare)
                .orElse(1.0);
        double minValue = chartData.getValues().stream()
                .min(Double::compare)
                .orElse(0.0);
        double range = maxValue - minValue;
        if (range == 0) range = 1;

        // Draw grid
        g2d.setColor(new Color(240, 240, 240));
        for (int i = 0; i <= 5; i++) {
            int y = 50 + (int)((i * height) / 5.0);
            g2d.drawLine(40, y, getWidth() - 20, y);
        }

        // Draw Y-axis label
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2d.drawString("Price (DT)", 10, 30);

        // Draw Y-axis values
        g2d.setColor(new Color(100, 100, 100));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        for (int i = 0; i <= 5; i++) {
            double value = maxValue - (i * range / 5);
            String valueText = decimalFormat.format(value) + " DT";
            int y = 50 + (int)((i * height) / 5.0);
            g2d.drawString(valueText, 5, y + 4);
        }

        // Determine line color based on title (product name)
        Color lineColor = getProductColor(chartData.getTitle());
        
        // Draw line
        g2d.setColor(lineColor);
        g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        int prevX = 40;
        int prevY = 50 + (int)(((maxValue - chartData.getValues().get(0)) / range) * height);

        for (int i = 1; i < pointCount; i++) {
            int x = 40 + (i * width / (pointCount - 1));
            int y = 50 + (int)(((maxValue - chartData.getValues().get(i)) / range) * height);

            g2d.drawLine(prevX, prevY, x, y);

            // Draw point with same color as line
            g2d.setColor(lineColor.darker());
            g2d.fillOval(x - 5, y - 5, 10, 10);
            g2d.setColor(lineColor);
            g2d.fillOval(x - 3, y - 3, 6, 6);

            prevX = x;
            prevY = y;
        }

        // Draw X-axis labels
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        for (int i = 0; i < pointCount; i++) {
            String label = chartData.getLabels().get(i);
            if (label.length() > 6) {
                label = label.substring(0, 6) + "..";
            }
            int x = 40 + (i * width / (pointCount - 1));
            int labelWidth = g2d.getFontMetrics().stringWidth(label);
            g2d.drawString(label, x - labelWidth/2, getHeight() - 30);

            // Draw vertical grid line
            g2d.setColor(new Color(220, 220, 220));
            g2d.drawLine(x, 50, x, 50 + height);
        }
    }

    private void drawPieChart(Graphics2D g2d) {
        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        int radius = Math.min(getWidth(), getHeight()) / 3 - 20;

        double total = chartData.getValues().stream()
                .mapToDouble(Double::doubleValue)
                .sum();
        if (total == 0) {
            drawNoDataMessage(g2d);
            return;
        }

        Color[] colors = {
                new Color(70, 130, 180),   // Steel Blue
                new Color(220, 20, 60),    // Crimson
                new Color(34, 139, 34),    // Forest Green
                new Color(255, 140, 0),    // Dark Orange
                new Color(138, 43, 226),   // Blue Violet
                new Color(255, 215, 0),    // Gold
                new Color(199, 21, 133),   // Medium Violet Red
                new Color(0, 191, 255)     // Deep Sky Blue
        };

        // Draw pie slices
        double startAngle = 0;
        for (int i = 0; i < chartData.getValues().size(); i++) {
            double value = chartData.getValues().get(i);
            double angle = 360 * (value / total);

            g2d.setColor(colors[i % colors.length]);
            g2d.fillArc(
                    centerX - radius, centerY - radius,
                    radius * 2, radius * 2,
                    (int) startAngle, (int) angle
            );

            // Draw slice border
            g2d.setColor(Color.WHITE);
            g2d.setStroke(new BasicStroke(2));
            g2d.drawArc(
                    centerX - radius, centerY - radius,
                    radius * 2, radius * 2,
                    (int) startAngle, (int) angle
            );

            startAngle += angle;
        }

        // Draw legend
        drawPieLegend(g2d, colors);
    }

    private void drawPieLegend(Graphics2D g2d, Color[] colors) {
        int legendX = getWidth() - 150;
        int legendY = 60;
        int boxSize = 12;
        int spacing = 20;

        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        double total = chartData.getValues().stream()
                .mapToDouble(Double::doubleValue)
                .sum();

        for (int i = 0; i < Math.min(chartData.getLabels().size(), 8); i++) {
            String label = chartData.getLabels().get(i);
            if (label.length() > 15) {
                label = label.substring(0, 15) + "..";
            }

            double percentage = (chartData.getValues().get(i) / total) * 100;
            String labelText = String.format("%s (%.1f%%)", label, percentage);

            // Draw color box
            g2d.setColor(colors[i % colors.length]);
            g2d.fillRect(legendX, legendY + i * spacing, boxSize, boxSize);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(legendX, legendY + i * spacing, boxSize, boxSize);

            // Draw label
            g2d.drawString(labelText, legendX + boxSize + 5, legendY + i * spacing + boxSize - 1);
        }
    }

    private void drawNoDataMessage(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(Color.GRAY);
        g2d.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        String message = "No chart data available";
        FontMetrics fm = g2d.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(message)) / 2;
        int y = getHeight() / 2;
        g2d.drawString(message, x, y);
    }

    private Color getProductColor(String title) {
        if (title == null) return new Color(70, 130, 180);
        
        // Product-specific colors
        if (title.contains("Huile") || title.contains("OLIVE")) {
            return new Color(34, 139, 34); // Forest Green
        } else if (title.contains("Dattes") || title.contains("DATES")) {
            return new Color(255, 140, 0); // Dark Orange
        } else if (title.contains("Agrumes") || title.contains("CITRUS")) {
            return new Color(70, 130, 180); // Steel Blue
        } else if (title.contains("Poissons") || title.contains("FISH")) {
            return new Color(138, 43, 226); // Blue Violet
        }
        
        return new Color(70, 130, 180); // Default blue
    }

    private Color getBarColorForProduct(String productName, int index) {
        Color[] defaultColors = {
                new Color(70, 130, 180),   // Steel Blue
                new Color(220, 20, 60),    // Crimson
                new Color(34, 139, 34),    // Forest Green
                new Color(255, 140, 0),    // Dark Orange
                new Color(138, 43, 226)    // Blue Violet
        };
        
        if (productName == null) return defaultColors[index % defaultColors.length];
        
        // Product-specific colors for bars
        if (productName.contains("Huile") || productName.contains("OLIVE")) {
            return new Color(34, 139, 34); // Forest Green
        } else if (productName.contains("Dattes") || productName.contains("DATES")) {
            return new Color(255, 140, 0); // Dark Orange
        } else if (productName.contains("Agrumes") || productName.contains("CITRUS")) {
            return new Color(70, 130, 180); // Steel Blue
        } else if (productName.contains("Poissons") || productName.contains("FISH")) {
            return new Color(138, 43, 226); // Blue Violet
        }
        
        return defaultColors[index % defaultColors.length]; // Default from array
    }
}

