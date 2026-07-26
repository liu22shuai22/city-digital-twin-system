package com.citydt.util;

import java.util.List;
import java.util.stream.Collectors;

public class GiniCalculator {

    public static double calculateGiniCoefficient(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0.0;
        }

        List<Double> sortedValues = values.stream()
                .filter(v -> v != null && v >= 0)
                .sorted()
                .collect(Collectors.toList());

        if (sortedValues.isEmpty()) {
            return 0.0;
        }

        int n = sortedValues.size();
        double sumOfDifferences = 0;
        double sumOfValues = sortedValues.stream().mapToDouble(Double::doubleValue).sum();

        if (sumOfValues == 0) {
            return 0.0;
        }

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                sumOfDifferences += Math.abs(sortedValues.get(i) - sortedValues.get(j));
            }
        }

        return sumOfDifferences / (2.0 * n * sumOfValues);
    }

    public static double calculateP20Distance(List<Double> sortedDistances) {
        if (sortedDistances == null || sortedDistances.isEmpty()) {
            return 0.0;
        }

        List<Double> sorted = sortedDistances.stream()
                .filter(v -> v != null && v >= 0)
                .sorted()
                .collect(Collectors.toList());

        if (sorted.isEmpty()) {
            return 0.0;
        }

        int p20Index = (int) Math.ceil(sorted.size() * 0.2) - 1;
        p20Index = Math.max(0, Math.min(p20Index, sorted.size() - 1));
        return sorted.get(p20Index);
    }

    public static double calculateBlindSpotRatio(List<Double> distances, double threshold) {
        if (distances == null || distances.isEmpty()) {
            return 0.0;
        }

        long blindSpotCount = distances.stream()
                .filter(d -> d != null && d > threshold)
                .count();

        return (double) blindSpotCount / distances.size();
    }
}