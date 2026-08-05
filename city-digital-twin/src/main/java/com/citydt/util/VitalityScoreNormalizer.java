package com.citydt.util;

import java.util.Collection;

/**
 * 活力分统一为 0–100。
 * 兼容历史种子数据中 0–1 刻度（例如 0.62）。
 */
public final class VitalityScoreNormalizer {

    private VitalityScoreNormalizer() {
    }

    /**
     * 若一批分数全部落在 [0, 1]，视为旧 0–1 刻度并整体 ×100；否则按 0–100 钳制。
     */
    public static boolean isLegacyUnitScale(Collection<? extends Number> scores) {
        if (scores == null || scores.isEmpty()) {
            return false;
        }
        for (Number n : scores) {
            if (n == null) {
                continue;
            }
            double v = n.doubleValue();
            if (v < 0 || v > 1.0) {
                return false;
            }
        }
        return true;
    }

    public static double toHundredScale(double score, boolean legacyUnitScale) {
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            return 0;
        }
        double scaled = legacyUnitScale ? score * 100.0 : score;
        return Math.min(100.0, Math.max(0.0, scaled));
    }

    public static double toHundredScale(double score) {
        if (score >= 0 && score <= 1.0) {
            return score * 100.0;
        }
        return Math.min(100.0, Math.max(0.0, score));
    }
}
