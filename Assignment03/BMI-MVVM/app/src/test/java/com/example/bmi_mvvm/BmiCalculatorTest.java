package com.example.assignment_02_bmi;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BmiCalculatorTest {

    private static final double DELTA = 1e-9;

    // ---- Cycle 1: BMI formula ----
    @Test
    public void bmi_isWeightKgDividedByHeightMetresSquared() {
        // 70 kg, 1.75 m -> 70 / 3.0625 = 22.857142857...
        assertEquals(70.0 / (1.75 * 1.75), BmiCalculator.calculateBmi(70.0, 175.0), DELTA);
    }

    // ---- Cycle 2: adult classification (WHO Western Pacific / Asian adults) ----
    @Test
    public void adult_below18_5_isUnderweight() {
        assertEquals(WeightCategory.UNDERWEIGHT, BmiCalculator.classifyAdult(18.4));
    }

    @Test
    public void adult_18_5_isNormal() {
        assertEquals(WeightCategory.NORMAL, BmiCalculator.classifyAdult(18.5));
    }

    @Test
    public void adult_22_9_isNormal() {
        assertEquals(WeightCategory.NORMAL, BmiCalculator.classifyAdult(22.9));
    }

    @Test
    public void adult_23_0_isOverweight() {
        assertEquals(WeightCategory.OVERWEIGHT, BmiCalculator.classifyAdult(23.0));
    }

    @Test
    public void adult_24_9_isOverweight() {
        assertEquals(WeightCategory.OVERWEIGHT, BmiCalculator.classifyAdult(24.9));
    }

    @Test
    public void adult_25_0_isObese() {
        assertEquals(WeightCategory.OBESE, BmiCalculator.classifyAdult(25.0));
    }

    @Test
    public void adult_normalAndOverweightAndObese_areNotSevere() {
        assertEquals(false, WeightCategory.NORMAL.isSevere());
        assertEquals(false, WeightCategory.OVERWEIGHT.isSevere());
        assertEquals(false, WeightCategory.OBESE.isSevere());
    }

    // ---- Cycle 3: child classification (BMI-for-age, 6-18, gender-specific) ----
    @Test
    public void child_boy6_bmi12_8_isSeverelyUnderweight() {
        assertEquals(WeightCategory.SEVERELY_UNDERWEIGHT,
                BmiCalculator.classifyChild(12.8, 6, Gender.MALE));
    }

    @Test
    public void child_boy6_bmi13_0_isUnderweight() {
        assertEquals(WeightCategory.UNDERWEIGHT,
                BmiCalculator.classifyChild(13.0, 6, Gender.MALE));
    }

    @Test
    public void child_boy6_bmi15_isNormal() {
        assertEquals(WeightCategory.NORMAL,
                BmiCalculator.classifyChild(15.0, 6, Gender.MALE));
    }

    @Test
    public void child_boy6_bmi20_isOverweight() {
        assertEquals(WeightCategory.OVERWEIGHT,
                BmiCalculator.classifyChild(20.0, 6, Gender.MALE));
    }

    @Test
    public void child_boy6_bmi21_5_isSeverelyOverweight() {
        assertEquals(WeightCategory.SEVERELY_OVERWEIGHT,
                BmiCalculator.classifyChild(21.5, 6, Gender.MALE));
    }

    @Test
    public void child_boy6_boundary18_8_isNormal_18_9_isOverweight() {
        assertEquals(WeightCategory.NORMAL,
                BmiCalculator.classifyChild(18.8, 6, Gender.MALE));
        assertEquals(WeightCategory.OVERWEIGHT,
                BmiCalculator.classifyChild(18.9, 6, Gender.MALE));
    }

    @Test
    public void child_girl14_bmi29_0_isSeverelyOverweight() {
        assertEquals(WeightCategory.SEVERELY_OVERWEIGHT,
                BmiCalculator.classifyChild(29.0, 14, Gender.FEMALE));
    }

    @Test
    public void child_girl14_bmi28_9_isOverweight() {
        assertEquals(WeightCategory.OVERWEIGHT,
                BmiCalculator.classifyChild(28.9, 14, Gender.FEMALE));
    }

    @Test
    public void child_girl18_bmi16_5_isUnderweight() {
        assertEquals(WeightCategory.UNDERWEIGHT,
                BmiCalculator.classifyChild(16.5, 18, Gender.FEMALE));
    }

    @Test
    public void child_boy17_bmi32_2_isSeverelyOverweight() {
        assertEquals(WeightCategory.SEVERELY_OVERWEIGHT,
                BmiCalculator.classifyChild(32.2, 17, Gender.MALE));
    }

    @Test
    public void child_boy17_bmi32_1_isOverweight() {
        assertEquals(WeightCategory.OVERWEIGHT,
                BmiCalculator.classifyChild(32.1, 17, Gender.MALE));
    }

    @Test
    public void child_severeCategories_reportSevere() {
        assertEquals(true, WeightCategory.SEVERELY_UNDERWEIGHT.isSevere());
        assertEquals(true, WeightCategory.SEVERELY_OVERWEIGHT.isSevere());
    }

    @Test(expected = IllegalArgumentException.class)
    public void child_age5_throwsIllegalArgument() {
        BmiCalculator.classifyChild(15.0, 5, Gender.MALE);
    }

    @Test(expected = IllegalArgumentException.class)
    public void child_age19_throwsIllegalArgument() {
        BmiCalculator.classifyChild(15.0, 19, Gender.FEMALE);
    }

    // ---- Cycle 4: unified assess() dispatch (age<=18 -> child chart) ----
    @Test
    public void assess_age18_usesChildChart() {
        // BMI = 86.7 / 1.70^2 = 30.0 -> boy 18 child chart: overweight (27.5-32.4)
        BmiResult r = BmiCalculator.assess(86.7, 170.0, 18, Gender.MALE);
        assertEquals(WeightCategory.OVERWEIGHT, r.getCategory());
        assertEquals(true, r.isChild());
    }

    @Test
    public void assess_age19_usesAdultChart() {
        // same BMI 30.0 -> adult chart: obese (>= 25)
        BmiResult r = BmiCalculator.assess(86.7, 170.0, 19, Gender.MALE);
        assertEquals(WeightCategory.OBESE, r.getCategory());
        assertEquals(false, r.isChild());
    }

    @Test
    public void assess_computesBmiFromWeightAndHeight() {
        BmiResult r = BmiCalculator.assess(70.0, 175.0, 30, Gender.FEMALE);
        assertEquals(BmiCalculator.calculateBmi(70.0, 175.0), r.getBmi(), DELTA);
    }

    @Test
    public void assess_age6_usesChildChart() {
        // BMI = 25 / 1.30^2 = 14.79 -> girl 6 acceptable (12.9-18.3)
        BmiResult r = BmiCalculator.assess(25.0, 130.0, 6, Gender.FEMALE);
        assertEquals(WeightCategory.NORMAL, r.getCategory());
        assertEquals(true, r.isChild());
    }

    @Test(expected = IllegalArgumentException.class)
    public void assess_age5_throws() {
        BmiCalculator.assess(25.0, 130.0, 5, Gender.MALE);
    }

    @Test(expected = IllegalArgumentException.class)
    public void assess_age121_throws() {
        BmiCalculator.assess(70.0, 175.0, 121, Gender.MALE);
    }

    @Test(expected = IllegalArgumentException.class)
    public void assess_zeroWeight_throws() {
        BmiCalculator.assess(0.0, 175.0, 30, Gender.MALE);
    }

    @Test(expected = IllegalArgumentException.class)
    public void assess_zeroHeight_throws() {
        BmiCalculator.assess(70.0, 0.0, 30, Gender.MALE);
    }

    @Test
    public void assess_severeChildCategory_reportsSevere() {
        // BMI = 25 / 1.45^2 = 11.89 < 12.9 -> boy 6 severely underweight
        BmiResult r = BmiCalculator.assess(25.0, 145.0, 6, Gender.MALE);
        assertEquals(true, r.getCategory().isSevere());
    }
}
