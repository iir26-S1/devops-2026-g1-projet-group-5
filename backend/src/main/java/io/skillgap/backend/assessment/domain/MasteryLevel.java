package io.skillgap.backend.assessment.domain;

import java.util.Arrays;

public enum MasteryLevel {
    L1(1, "Novice"),
    L2(2, "Advanced Beginner"),
    L3(3, "Competent"),
    L4(4, "Proficient"),
    L5(5, "Expert");

    private final int value;
    private final String label;

    MasteryLevel(int value, String label) {
        this.value = value;
        this.label = label;
    }

    public int value() {
        return value;
    }

    public String label() {
        return label;
    }

    public static MasteryLevel fromValue(int value) {
        return Arrays.stream(values())
                .filter(level -> level.value == value)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Mastery level must be between 1 and 5"));
    }
}
