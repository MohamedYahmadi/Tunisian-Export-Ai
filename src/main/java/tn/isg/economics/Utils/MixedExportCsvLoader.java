package tn.isg.economics.Utils;

import tn.isg.economics.models.MixedExportRecord;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class MixedExportCsvLoader {

    private MixedExportCsvLoader() {
    }

    public static List<MixedExportRecord> loadFromResources(String resourcePath) {
        try (InputStream in = MixedExportCsvLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalArgumentException("Dataset not found in resources: " + resourcePath);
            }

            List<MixedExportRecord> out = new ArrayList<>();

            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                boolean first = true;

                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;

                    if (first) {
                        first = false;
                        continue;
                    }

                    String[] p = line.split(",");
                    if (p.length != 7) {
                        throw new IllegalArgumentException("Bad CSV line (expected 7 columns): " + line);
                    }

                    int year = Integer.parseInt(p[0].trim());
                    String month = p[1].trim();
                    String product = p[2].trim();
                    double value = Double.parseDouble(p[3].trim());
                    String season = p[4].trim();
                    boolean isReal = Boolean.parseBoolean(p[5].trim());
                    String source = p[6].trim();

                    out.add(new MixedExportRecord(year, month, product, value, season, isReal, source));
                }
            }

            return out;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load dataset: " + resourcePath, e);
        }
    }
}
