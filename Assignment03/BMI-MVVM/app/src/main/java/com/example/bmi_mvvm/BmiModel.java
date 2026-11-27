package com.example.bmi_mvvm;

/**
 * MVVM Pattern - Model Layer
 * Pure Java BMI calculation logic, no Android dependencies.
 */
public class BmiModel {

    public static final int CHILD_MIN_AGE = 6;
    public static final int CHILD_MAX_AGE = 18;
    public static final int MAX_AGE = 120;

    // Child chart cut points (HPB Singapore, ages 6-18)
    private static final double[][] BOYS = {
            {12.9, 13.2, 18.9, 21.5},  // 6
            {13.1, 13.4, 19.9, 23.1},  // 7
            {13.3, 13.7, 21.0, 24.7},  // 8
            {13.6, 13.9, 21.9, 26.1},  // 9
            {13.9, 14.2, 22.8, 27.4},  // 10
            {14.2, 14.6, 23.7, 28.4},  // 11
            {14.5, 14.9, 24.4, 29.3},  // 12
            {14.8, 15.2, 25.1, 30.1},  // 13
            {15.1, 15.5, 25.6, 30.7},  // 14
            {15.4, 15.9, 26.2, 31.3},  // 15
            {15.7, 16.2, 26.6, 31.8},  // 16
            {16.0, 16.4, 27.1, 32.2},  // 17
            {16.2, 16.7, 27.5, 32.5},  // 18
    };

    private static final double[][] GIRLS = {
            {12.7, 12.9, 18.4, 20.6},  // 6
            {12.9, 13.2, 19.2, 21.9},  // 7
            {13.2, 13.5, 20.2, 23.2},  // 8
            {13.5, 13.8, 21.1, 24.5},  // 9
            {13.8, 14.2, 22.0, 25.7},  // 10
            {14.2, 14.5, 22.8, 26.7},  // 11
            {14.5, 14.9, 23.5, 27.6},  // 12
            {14.9, 15.3, 24.1, 28.4},  // 13
            {15.2, 15.6, 24.7, 29.0},  // 14
            {15.5, 15.9, 25.1, 29.5},  // 15
            {15.8, 16.2, 25.5, 29.8},  // 16
            {16.0, 16.4, 25.8, 30.1},  // 17
            {16.2, 16.6, 26.0, 30.4},  // 18
    };

    public static double calculateBmi(double weightKg, double heightCm) {
        double metres = heightCm / 100.0;
        return weightKg / (metres * metres);
    }

    public static WeightCategory classifyAdult(double bmi) {
        if (bmi < 18.5) return WeightCategory.UNDERWEIGHT;
        if (bmi < 23.0) return WeightCategory.NORMAL;
        if (bmi < 25.0) return WeightCategory.OVERWEIGHT;
        return WeightCategory.OBESE;
    }

    public static WeightCategory classifyChild(double bmi, int age, Gender gender) {
        if (age < CHILD_MIN_AGE || age > CHILD_MAX_AGE) {
            throw new IllegalArgumentException("Age outside child chart range");
        }
        double[] row = (gender == Gender.MALE ? BOYS : GIRLS)[age - CHILD_MIN_AGE];
        if (bmi < row[0]) return WeightCategory.SEVERELY_UNDERWEIGHT;
        if (bmi < row[1]) return WeightCategory.UNDERWEIGHT;
        if (bmi < row[2]) return WeightCategory.NORMAL;
        if (bmi < row[3]) return WeightCategory.OVERWEIGHT;
        return WeightCategory.SEVERELY_OVERWEIGHT;
    }

    public static BmiResult assess(double weightKg, double heightCm, int age, Gender gender) {
        if (weightKg <= 0) throw new IllegalArgumentException("Weight must be positive");
        if (heightCm <= 0) throw new IllegalArgumentException("Height must be positive");
        if (age < CHILD_MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException("Age must be between " + CHILD_MIN_AGE + " and " + MAX_AGE);
        }
        double bmi = calculateBmi(weightKg, heightCm);
        if (age <= CHILD_MAX_AGE) {
            return new BmiResult(bmi, classifyChild(bmi, age, gender), true);
        }
        return new BmiResult(bmi, classifyAdult(bmi), false);
    }
}
