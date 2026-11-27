package com.example.bmi_mvvm;

/**
 * MVVM Pattern - Model Layer (Data classes)
 */
public final class BmiResult {
    private final double bmi;
    private final WeightCategory category;
    private final boolean child;

    public BmiResult(double bmi, WeightCategory category, boolean child) {
        this.bmi = bmi;
        this.category = category;
        this.child = child;
    }

    public double getBmi() { return bmi; }
    public WeightCategory getCategory() { return category; }
    public boolean isChild() { return child; }
}
