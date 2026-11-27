package com.example.bmi_mvvm;

public enum WeightCategory {
    SEVERELY_UNDERWEIGHT(true),
    UNDERWEIGHT(false),
    NORMAL(false),
    OVERWEIGHT(false),
    SEVERELY_OVERWEIGHT(true),
    OBESE(false);

    private final boolean severe;

    WeightCategory(boolean severe) {
        this.severe = severe;
    }

    public boolean isSevere() { return severe; }
}
