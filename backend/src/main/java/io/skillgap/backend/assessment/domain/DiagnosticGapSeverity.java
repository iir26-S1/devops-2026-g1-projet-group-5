package io.skillgap.backend.assessment.domain;

public enum DiagnosticGapSeverity {
    CRITICAL_GAP,
    MODERATE_GAP,
    BENCHMARK_MET;

    public static DiagnosticGapSeverity fromDelta(int delta) {
        if (delta <= -2) {
            return CRITICAL_GAP;
        }
        if (delta == -1) {
            return MODERATE_GAP;
        }
        return BENCHMARK_MET;
    }
}
